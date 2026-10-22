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
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

		for (Table table : tables)
		{
			appendTable(sb, table, tableSemantics.get(table.getName()), columnSemantics);

			if (statisticsByTable != null)
				appendStatistics(sb, statisticsByTable.get(table.getName()));

			sb.append("\n");
		}

		return sb.toString();
	}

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
		if (statistics == null || statistics.isEmpty())
			return;

		sb.append("统计信息（非原始数据）：");

		boolean first = true;

		for (ColumnStatistics stat : statistics)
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
			for (Column column : columns)
			{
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
			}
		}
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
