/*
 * Copyright 2018-present datagear.tech
 *
 * This file is part of DataGear.
 *
 * DataGear is free software: you can redistribute it and/or modify it under the terms of
 * the GNU Lesser General Public License as published by the Free Software Foundation,
 * either version 3 of the License, or (at your option) any later version.
 *
 * DataGear is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License along with DataGear.
 * If not, see <https://www.gnu.org/licenses/>.
 */

package org.datagear.ai.sql;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SQL口径提取器。
 * <p>
 * 从只读SQL中提取表、连接、过滤条件、时间范围、分组与排序，用于向用户展示本次回答的计算口径，
 * 便于用户自行核对结果是否符合预期。
 * </p>
 * <p>
 * 只做文本层面的启发式提取，不解析SQL语法树；输入必须是已通过只读校验的单条查询。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class SqlLineageExtractor
{
	protected static final Pattern TABLE_PATTERN = Pattern
			.compile("\\b(?:from|join)\\s+([`\"\\[]?[A-Za-z_][\\w.]*[`\"\\]]?)", Pattern.CASE_INSENSITIVE);

	protected static final Pattern WHERE_PATTERN = Pattern.compile("\\bwhere\\b(.+?)(\\bgroup\\s+by\\b|\\border\\s+by\\b|\\blimit\\b|$)",
			Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

	protected static final Pattern GROUP_PATTERN = Pattern.compile("\\bgroup\\s+by\\b(.+?)(\\border\\s+by\\b|\\blimit\\b|$)",
			Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

	protected static final Pattern ORDER_PATTERN = Pattern.compile("\\border\\s+by\\b(.+?)(\\blimit\\b|$)",
			Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

	protected static final Pattern LIMIT_PATTERN = Pattern.compile("\\blimit\\s+(\\d+)", Pattern.CASE_INSENSITIVE);

	/** 判定为时间条件的片段特征 */
	protected static final Pattern TIME_HINT_PATTERN = Pattern
			.compile("\\d{4}-\\d{2}-\\d{2}|date|year|month|between", Pattern.CASE_INSENSITIVE);

	/**
	 * 提取口径。
	 *
	 * @param sql
	 * @return
	 */
	public SqlLineage extract(String sql)
	{
		SqlLineage lineage = new SqlLineage();

		if (sql == null || sql.trim().isEmpty())
			return lineage;

		String normalized = sql.replaceAll("\\s+", " ").trim();

		Set<String> tables = new LinkedHashSet<String>();
		Matcher tableMatcher = TABLE_PATTERN.matcher(normalized);

		while (tableMatcher.find())
		{
			String table = stripQuotes(tableMatcher.group(1));

			if (!table.isEmpty())
				tables.add(table);
		}

		lineage.setTables(new ArrayList<String>(tables));

		List<String> filters = splitConditions(extractGroup(normalized, WHERE_PATTERN));

		for (String filter : filters)
		{
			if (TIME_HINT_PATTERN.matcher(filter).find())
				lineage.getTimeConditions().add(filter);
			else
				lineage.getFilters().add(filter);
		}

		lineage.setGroupBy(splitConditions(extractGroup(normalized, GROUP_PATTERN)));
		lineage.setOrderBy(splitConditions(extractGroup(normalized, ORDER_PATTERN)));

		Matcher limitMatcher = LIMIT_PATTERN.matcher(normalized);

		if (limitMatcher.find())
			lineage.setLimit(limitMatcher.group(1));

		return lineage;
	}

	protected String extractGroup(String sql, Pattern pattern)
	{
		Matcher matcher = pattern.matcher(sql);

		if (!matcher.find())
			return "";

		String text = matcher.group(1);

		return (text == null ? "" : text.trim());
	}

	/**
	 * 按顶层 AND 拆分条件；括号内的 AND 不拆分。
	 */
	protected List<String> splitConditions(String text)
	{
		List<String> re = new ArrayList<String>();

		if (text == null || text.trim().isEmpty())
			return re;

		StringBuilder current = new StringBuilder();
		int depth = 0;

		for (int i = 0; i < text.length(); i++)
		{
			char c = text.charAt(i);

			if (c == '(')
				depth++;
			else if (c == ')')
				depth = (depth > 0 ? depth - 1 : 0);

			if (depth == 0 && matchesAnd(text, i))
			{
				addCondition(re, current.toString());
				current.setLength(0);
				i += 2;
				continue;
			}

			current.append(c);
		}

		addCondition(re, current.toString());

		return re;
	}

	protected boolean matchesAnd(String text, int index)
	{
		if (index + 2 >= text.length())
			return false;

		String upper = text.toUpperCase(Locale.ROOT);

		if (!upper.startsWith("AND", index))
			return false;

		boolean before = (index == 0 || !Character.isLetterOrDigit(text.charAt(index - 1)));
		boolean after = !Character.isLetterOrDigit(text.charAt(index + 3));

		return before && after;
	}

	protected void addCondition(List<String> conditions, String text)
	{
		String condition = (text == null ? "" : text.trim());

		if (condition.isEmpty())
			return;

		conditions.add(condition);
	}

	protected String stripQuotes(String identifier)
	{
		String re = identifier.trim();

		if (re.startsWith("`") || re.startsWith("\"") || re.startsWith("["))
			re = re.substring(1);

		if (re.endsWith("`") || re.endsWith("\"") || re.endsWith("]"))
			re = re.substring(0, re.length() - 1);

		return re.trim();
	}

	/**
	 * 计算口径。
	 */
	public static class SqlLineage
	{
		/** 涉及的表 */
		private List<String> tables = new ArrayList<String>();

		/** 非时间类过滤条件 */
		private List<String> filters = new ArrayList<String>();

		/** 时间范围类条件 */
		private List<String> timeConditions = new ArrayList<String>();

		/** 分组字段 */
		private List<String> groupBy = new ArrayList<String>();

		/** 排序 */
		private List<String> orderBy = new ArrayList<String>();

		/** 行数上限 */
		private String limit = null;

		public List<String> getTables()
		{
			return tables;
		}

		public void setTables(List<String> tables)
		{
			this.tables = tables;
		}

		public List<String> getFilters()
		{
			return filters;
		}

		public void setFilters(List<String> filters)
		{
			this.filters = filters;
		}

		public List<String> getTimeConditions()
		{
			return timeConditions;
		}

		public void setTimeConditions(List<String> timeConditions)
		{
			this.timeConditions = timeConditions;
		}

		public List<String> getGroupBy()
		{
			return groupBy;
		}

		public void setGroupBy(List<String> groupBy)
		{
			this.groupBy = groupBy;
		}

		public List<String> getOrderBy()
		{
			return orderBy;
		}

		public void setOrderBy(List<String> orderBy)
		{
			this.orderBy = orderBy;
		}

		public String getLimit()
		{
			return limit;
		}

		public void setLimit(String limit)
		{
			this.limit = limit;
		}
	}
}
