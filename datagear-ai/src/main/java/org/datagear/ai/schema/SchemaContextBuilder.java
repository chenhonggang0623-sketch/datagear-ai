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

package org.datagear.ai.schema;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.datagear.meta.Column;
import org.datagear.meta.PrimaryKey;
import org.datagear.meta.Table;
import org.datagear.util.StringUtil;

/**
 * 表结构上下文组装器。
 * <p>
 * 只输出表结构信息，不包含任何数据行。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class SchemaContextBuilder
{
	/** 方言：通用 */
	public static final String DIALECT_GENERIC = "generic";

	/** 方言：MySQL */
	public static final String DIALECT_MYSQL = "mysql";

	/** 方言：PostgreSQL */
	public static final String DIALECT_POSTGRESQL = "postgresql";

	/** 方言：Oracle */
	public static final String DIALECT_ORACLE = "oracle";

	/**
	 * 组装表结构上下文。
	 *
	 * @param tables
	 *            参与生成的表，不能为空
	 * @return
	 */
	public String build(List<Table> tables)
	{
		return build(tables, null);
	}

	/**
	 * 组装表结构上下文，可附带列统计信息。
	 *
	 * @param tables
	 *            参与生成的表，不能为空
	 * @param statisticsByTable
	 *            表名 - 列统计信息，为{@code null}时不输出统计信息
	 * @return
	 */
	public String build(List<Table> tables, Map<String, List<ColumnStatistics>> statisticsByTable)
	{
		return build(tables, statisticsByTable, null);
	}

	/**
	 * 组装表结构上下文，可附带列统计信息与语义层。
	 *
	 * @param tables
	 *            参与生成的表，不能为空
	 * @param statisticsByTable
	 *            表名 - 列统计信息，为{@code null}时不输出统计信息
	 * @param semantics
	 *            语义条目，为{@code null}时不输出
	 * @return
	 */
	public String build(List<Table> tables, Map<String, List<ColumnStatistics>> statisticsByTable,
			List<SemanticEntry> semantics)
	{
		return build(tables, statisticsByTable, semantics, null);
	}

	/**
	 * 组装表结构上下文，可按需求关键词优先展示相关列。
	 * <p>
	 * 宽表场景下按单表与总量上限裁剪列：主键、命中需求关键词的列优先，其余按原顺序补齐；
	 * 被裁剪的列以一行说明代替，避免模型臆造未展示字段。
	 * </p>
	 *
	 * @param tables
	 *            参与生成的表，不能为空
	 * @param statisticsByTable
	 *            表名 - 列统计信息，为{@code null}时不输出统计信息
	 * @param semantics
	 *            语义条目，为{@code null}时不输出
	 * @param keywords
	 *            需求关键词，为{@code null}或空时不参与排序
	 * @return
	 */
	public String build(List<Table> tables, Map<String, List<ColumnStatistics>> statisticsByTable,
			List<SemanticEntry> semantics, List<String> keywords)
	{
		if (tables == null || tables.isEmpty())
			throw new IllegalArgumentException("[tables] must not be empty");

		Map<String, SemanticEntry> tableSemantics = new HashMap<String, SemanticEntry>();
		Map<String, SemanticEntry> columnSemantics = new HashMap<String, SemanticEntry>();
		List<SemanticEntry> terms = new ArrayList<SemanticEntry>();

		if (semantics != null)
		{
			for (SemanticEntry entry : semantics)
			{
				if (SemanticEntry.TYPE_TABLE.equals(entry.getType()) && entry.getTableName() != null)
					tableSemantics.put(entry.getTableName(), entry);
				else if (SemanticEntry.TYPE_COLUMN.equals(entry.getType()) && entry.getTableName() != null
						&& entry.getColumnName() != null)
					columnSemantics.put(columnKey(entry.getTableName(), entry.getColumnName()), entry);
				else if (SemanticEntry.TYPE_TERM.equals(entry.getType()))
					terms.add(entry);
			}
		}

		StringBuilder sb = new StringBuilder();

		appendTerms(sb, terms);

		int remainingColumns = MAX_TOTAL_COLUMNS;

		for (int i = 0; i < tables.size(); i++)
		{
			Table table = tables.get(i);

			// 按剩余表数均分总预算，保证后面的表不被前面的宽表挤占
			int fairShare = remainingColumns / Math.max(tables.size() - i, 1);
			int limit = Math.min(MAX_COLUMNS_PER_TABLE, Math.max(fairShare, Math.min(remainingColumns,
					MIN_COLUMNS_PER_TABLE)));

			Set<String> shownColumns = new LinkedHashSet<String>();

			appendTable(sb, table, tableSemantics.get(table.getName()), columnSemantics, keywords, limit,
					shownColumns);

			remainingColumns -= shownColumns.size();

			if (statisticsByTable != null)
				appendStatistics(sb, statisticsByTable.get(table.getName()), shownColumns);

			sb.append("\n");
		}

		return sb.toString();
	}

	/** 单表最多输出的列数，避免宽表撑爆上下文 */
	public static final int MAX_COLUMNS_PER_TABLE = 120;

	/** 单表最少保留的列数，预算不足时仍优先展示主键与关键词列 */
	public static final int MIN_COLUMNS_PER_TABLE = 20;

	/** 统计信息中每列最多输出的去重取值数 */
	public static final int MAX_STAT_SAMPLE_VALUES = 10;

	/** 全部表合计最多输出的列数 */
	public static final int MAX_TOTAL_COLUMNS = 600;

	protected static String columnKey(String tableName, String columnName)
	{
		return tableName + "." + columnName;
	}

	protected void appendTerms(StringBuilder sb, List<SemanticEntry> terms)
	{
		if (terms == null || terms.isEmpty())
			return;

		sb.append("## 业务术语\n");

		for (SemanticEntry term : terms)
		{
			sb.append("- ").append(term.getName());

			if (!StringUtil.isEmpty(term.getSynonyms()))
				sb.append("（同义词：").append(term.getSynonyms()).append("）");

			if (!StringUtil.isEmpty(term.getDefinition()))
				sb.append("：").append(term.getDefinition());

			sb.append("\n");
		}

		sb.append("\n");
	}

	protected void appendSemanticNote(StringBuilder sb, SemanticEntry entry)
	{
		if (entry == null)
			return;

		StringBuilder note = new StringBuilder();

		if (!StringUtil.isEmpty(entry.getName()))
			note.append("业务名：").append(entry.getName());

		if (!StringUtil.isEmpty(entry.getSynonyms()))
		{
			if (note.length() > 0)
				note.append("；");

			note.append("同义词：").append(entry.getSynonyms());
		}

		if (!StringUtil.isEmpty(entry.getDefinition()))
		{
			if (note.length() > 0)
				note.append("；");

			note.append("说明：").append(entry.getDefinition());
		}

		if (note.length() > 0)
			sb.append(" [").append(note).append("]");
	}


	protected void appendStatistics(StringBuilder sb, List<ColumnStatistics> statistics)
	{
		appendStatistics(sb, statistics, null);
	}

	protected void appendStatistics(StringBuilder sb, List<ColumnStatistics> statistics, Set<String> allowedColumns)
	{
		if (statistics == null || statistics.isEmpty())
			return;

		List<ColumnStatistics> selected = new ArrayList<ColumnStatistics>(statistics.size());

		for (ColumnStatistics stat : statistics)
		{
			if (allowedColumns == null || allowedColumns.contains(stat.getColumnName()))
				selected.add(stat);
		}

		if (selected.isEmpty())
			return;

		sb.append("统计信息（非原始数据）：");

		boolean first = true;

		for (ColumnStatistics stat : selected)
		{
			if (!first)
				sb.append("；");

			first = false;

			sb.append(stat.getColumnName()).append(" ");

			if (stat.getRowCount() > 0)
				sb.append("非空率")
						.append(Math.round((stat.getNonNullCount() * 100.0) / stat.getRowCount())).append("%");

			if (stat.getMinValue() != null || stat.getMaxValue() != null)
			{
				sb.append("，范围[").append(stat.getMinValue() == null ? "" : stat.getMinValue()).append(", ")
						.append(stat.getMaxValue() == null ? "" : stat.getMaxValue()).append("]");
			}

			if (stat.getDistinctCount() > -1)
				sb.append("，去重值数量").append(stat.getDistinctCount());

			if (stat.getMinLength() > -1)
				sb.append("，长度").append(stat.getMinLength()).append("-").append(stat.getMaxLength());

			if (stat.getSampleValues() != null && !stat.getSampleValues().isEmpty())
			{
				sb.append("，取值[");

				int printed = 0;

				for (String value : stat.getSampleValues())
				{
					if (printed >= MAX_STAT_SAMPLE_VALUES)
						break;

					if (printed > 0)
						sb.append(", ");

					sb.append(value);
					printed++;
				}

				sb.append("]");
			}
		}

		sb.append("\n");
	}

	protected void appendTable(StringBuilder sb, Table table)
	{
		appendTable(sb, table, null, null);
	}

	protected void appendTable(StringBuilder sb, Table table, SemanticEntry tableSemantic,
			Map<String, SemanticEntry> columnSemantics)
	{
		appendTable(sb, table, tableSemantic, columnSemantics, null, Integer.MAX_VALUE, new LinkedHashSet<String>());
	}

	protected void appendTable(StringBuilder sb, Table table, SemanticEntry tableSemantic,
			Map<String, SemanticEntry> columnSemantics, List<String> keywords, int limit, Set<String> shownColumns)
	{
		sb.append("### ");
		sb.append(table.getName());

		if (!StringUtil.isEmpty(table.getComment()))
			sb.append("（").append(table.getComment()).append("）");

		appendSemanticNote(sb, tableSemantic);

		sb.append("\n");

		List<String> primaryKeyColumns = getPrimaryKeyColumns(table);

		Column[] columns = table.getColumns();

		if (columns != null)
		{
			List<Column> ordered = orderColumns(columns, primaryKeyColumns, columnSemantics, table.getName(), keywords);

			int shown = 0;

			for (Column column : ordered)
			{
				if (shown >= limit)
					break;

				sb.append("- ");
				sb.append(column.getName());
				sb.append(" ");
				sb.append(buildColumnType(column));
				sb.append(column.isNullable() ? " NULL" : " NOT NULL");

				if (primaryKeyColumns.contains(column.getName()))
					sb.append(" [PK]");

				if (!StringUtil.isEmpty(column.getComment()))
					sb.append(" ").append(column.getComment());

				if (columnSemantics != null)
					appendSemanticNote(sb, columnSemantics.get(columnKey(table.getName(), column.getName())));

				sb.append("\n");

				shownColumns.add(column.getName());
				shown++;
			}

			int omitted = ordered.size() - shown;

			if (omitted > 0)
			{
				sb.append("- …（另有 ").append(omitted)
						.append(" 列未展示，如需使用请在问题中指明字段名）\n");
			}
		}
	}

	/**
	 * 列排序：主键、命中需求关键词的列优先，其余保持原始顺序。
	 */
	protected List<Column> orderColumns(Column[] columns, List<String> primaryKeyColumns,
			Map<String, SemanticEntry> columnSemantics, String tableName, List<String> keywords)
	{
		List<Column> ordered = new ArrayList<Column>(columns.length);
		List<Column> matched = new ArrayList<Column>();
		List<Column> rest = new ArrayList<Column>();

		for (Column column : columns)
		{
			if (primaryKeyColumns.contains(column.getName()))
				ordered.add(column);
			else if (matchesKeywords(column, columnSemantics, tableName, keywords))
				matched.add(column);
			else
				rest.add(column);
		}

		ordered.addAll(matched);
		ordered.addAll(rest);

		return ordered;
	}

	protected boolean matchesKeywords(Column column, Map<String, SemanticEntry> columnSemantics, String tableName,
			List<String> keywords)
	{
		if (keywords == null || keywords.isEmpty())
			return false;

		StringBuilder text = new StringBuilder();
		text.append(column.getName());

		if (!StringUtil.isEmpty(column.getComment()))
			text.append(" ").append(column.getComment());

		if (columnSemantics != null)
		{
			SemanticEntry semantic = columnSemantics.get(columnKey(tableName, column.getName()));

			if (semantic != null)
			{
				if (!StringUtil.isEmpty(semantic.getName()))
					text.append(" ").append(semantic.getName());

				if (!StringUtil.isEmpty(semantic.getSynonyms()))
					text.append(" ").append(semantic.getSynonyms());
			}
		}

		String lower = text.toString().toLowerCase(Locale.ROOT);

		for (String keyword : keywords)
		{
			if (!StringUtil.isEmpty(keyword) && lower.contains(keyword.toLowerCase(Locale.ROOT)))
				return true;
		}

		return false;
	}

	/** 列长度上限，超过此值视为驱动返回的无效长度（部分驱动用大数表示不限长度） */
	public static final int MAX_VALID_COLUMN_SIZE = 1000000;

	protected String buildColumnType(Column column)
	{
		StringBuilder sb = new StringBuilder();

		sb.append(column.getTypeName());

		int size = column.getSize();

		if (size > 0 && size < MAX_VALID_COLUMN_SIZE)
		{
			sb.append("(").append(size);

			if (column.getDecimalDigits() > 0)
				sb.append(",").append(column.getDecimalDigits());

			sb.append(")");
		}

		return sb.toString();
	}

	protected List<String> getPrimaryKeyColumns(Table table)
	{
		PrimaryKey primaryKey = table.getPrimaryKey();

		if (primaryKey == null || primaryKey.getColumnNames() == null)
			return new ArrayList<String>();

		return Arrays.asList(primaryKey.getColumnNames());
	}

	/**
	 * 将数据库名称归一为提示词方言名。
	 *
	 * @param databaseName
	 *            数据库名称，比如：{@code MySQL}、{@code PostgreSQL}
	 * @return 未识别时返回{@linkplain #DIALECT_GENERIC}
	 */
	public String normalizeDialect(String databaseName)
	{
		if (StringUtil.isEmpty(databaseName))
			return DIALECT_GENERIC;

		String name = databaseName.trim().toLowerCase(Locale.ROOT);

		if (name.contains("mysql") || name.contains("mariadb"))
			return DIALECT_MYSQL;

		if (name.contains("postgres"))
			return DIALECT_POSTGRESQL;

		if (name.contains("oracle"))
			return DIALECT_ORACLE;

		return DIALECT_GENERIC;
	}
}
