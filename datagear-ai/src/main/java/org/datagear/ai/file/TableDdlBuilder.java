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

package org.datagear.ai.file;

import java.util.List;

/**
 * 建表SQL构造器。
 * <p>
 * 仅支持可移植的基础类型，标识符按方言引用。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class TableDdlBuilder
{
	public static final String DIALECT_MYSQL = "mysql";

	public static final String DIALECT_POSTGRESQL = "postgresql";

	public static final String DIALECT_ORACLE = "oracle";

	public static final String DIALECT_SQLSERVER = "sqlserver";

	public static final String DIALECT_GENERIC = "generic";

	/** DECIMAL总位数 */
	public static final int DECIMAL_PRECISION = 18;

	/** VARCHAR长度上限 */
	public static final int MAX_VARCHAR_LENGTH = 4000;

	/** 表名、列名最大长度 */
	public static final int MAX_NAME_LENGTH = 100;

	/**
	 * 构造建表语句。
	 *
	 * @param table
	 * @param dialect
	 * @return
	 */
	public String buildCreateTable(FileTable table, String dialect)
	{
		List<FileColumn> columns = table.getColumns();

		if (columns == null || columns.isEmpty())
			throw new IllegalArgumentException("[table.columns] must not be empty");

		StringBuilder sb = new StringBuilder();
		sb.append("CREATE TABLE ").append(quote(table.getTableName(), dialect)).append(" (");

		for (int i = 0; i < columns.size(); i++)
		{
			if (i > 0)
				sb.append(", ");

			FileColumn column = columns.get(i);

			sb.append(quote(column.getName(), dialect)).append(" ").append(buildColumnType(column));
			sb.append(column.isNullable() ? " NULL" : " NOT NULL");
		}

		sb.append(")");

		return sb.toString();
	}

	/**
	 * 构造插入语句，列顺序与{@linkplain FileTable#getColumns()}一致。
	 *
	 * @param table
	 * @param dialect
	 * @return
	 */
	public String buildInsert(FileTable table, String dialect)
	{
		List<FileColumn> columns = table.getColumns();

		StringBuilder sb = new StringBuilder();
		sb.append("INSERT INTO ").append(quote(table.getTableName(), dialect)).append(" (");

		for (int i = 0; i < columns.size(); i++)
		{
			if (i > 0)
				sb.append(", ");

			sb.append(quote(columns.get(i).getName(), dialect));
		}

		sb.append(") VALUES (");

		for (int i = 0; i < columns.size(); i++)
		{
			if (i > 0)
				sb.append(", ");

			sb.append("?");
		}

		sb.append(")");

		return sb.toString();
	}

	/**
	 * 构造查询语句。
	 *
	 * @param tableName
	 * @param dialect
	 * @return
	 */
	public String buildSelect(String tableName, String dialect)
	{
		return "SELECT * FROM " + quote(tableName, dialect);
	}

	protected String buildColumnType(FileColumn column)
	{
		String type = column.getType();

		if (FileColumn.TYPE_INT.equals(type))
			return "INTEGER";

		if (FileColumn.TYPE_BIGINT.equals(type))
			return "BIGINT";

		if (FileColumn.TYPE_DECIMAL.equals(type))
			return "DECIMAL(" + DECIMAL_PRECISION + "," + Math.max(column.getDecimalDigits(), 0) + ")";

		if (FileColumn.TYPE_DATE.equals(type))
			return "DATE";

		if (FileColumn.TYPE_TIMESTAMP.equals(type))
			return "TIMESTAMP";

		int length = column.getLength();

		if (length < 1)
			length = 255;

		if (length > MAX_VARCHAR_LENGTH)
			length = MAX_VARCHAR_LENGTH;

		return "VARCHAR(" + length + ")";
	}

	/**
	 * 按方言引用标识符。
	 *
	 * @param name
	 * @param dialect
	 * @return
	 */
	public String quote(String name, String dialect)
	{
		String safe = (name == null ? "" : name);

		if (DIALECT_MYSQL.equals(dialect))
			return "`" + safe.replace("`", "``") + "`";

		if (DIALECT_SQLSERVER.equals(dialect))
			return "[" + safe.replace("]", "]]") + "]";

		return "\"" + safe.replace("\"", "\"\"") + "\"";
	}

	/**
	 * 校验表名、列名是否合法。
	 *
	 * @param name
	 * @return
	 */
	public boolean isValidName(String name)
	{
		if (name == null || name.length() == 0 || name.length() > MAX_NAME_LENGTH)
			return false;

		for (int i = 0; i < name.length(); i++)
		{
			char c = name.charAt(i);

			if (Character.isWhitespace(c) || c == '.' || c == '/' || c == '\\' || c == '"' || c == '`'
					|| c == '[' || c == ']' || c == ';')
				return false;
		}

		return true;
	}
}
