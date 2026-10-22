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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

/**
 * {@linkplain TableDdlBuilder}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class TableDdlBuilderTest
{
	@Test
	public void testBuildCreateTableMySql()
	{
		TableDdlBuilder builder = new TableDdlBuilder();

		FileTable table = new FileTable();
		table.setTableName("客户表");
		table.setColumns(Arrays.asList(column("客户名称", FileColumn.TYPE_VARCHAR, 100),
				column("金额", FileColumn.TYPE_DECIMAL, 0)));

		String sql = builder.buildCreateTable(table, TableDdlBuilder.DIALECT_MYSQL);

		assertTrue(sql.startsWith("CREATE TABLE `客户表` ("));
		assertTrue(sql.contains("`客户名称` VARCHAR(100) NULL"));
		assertTrue(sql.contains("`金额` DECIMAL(18,2) NULL"));
	}

	@Test
	public void testBuildCreateTablePostgreSql()
	{
		TableDdlBuilder builder = new TableDdlBuilder();

		FileTable table = new FileTable();
		table.setTableName("t_order");
		table.setColumns(Arrays.asList(column("id", FileColumn.TYPE_BIGINT, 0)));

		String sql = builder.buildCreateTable(table, TableDdlBuilder.DIALECT_POSTGRESQL);

		assertEquals("CREATE TABLE \"t_order\" (\"id\" BIGINT NULL)", sql);
	}

	@Test
	public void testBuildInsert()
	{
		TableDdlBuilder builder = new TableDdlBuilder();

		FileTable table = new FileTable();
		table.setTableName("t_order");
		table.setColumns(Arrays.asList(column("id", FileColumn.TYPE_INT, 0), column("name", FileColumn.TYPE_VARCHAR, 50)));

		assertEquals("INSERT INTO \"t_order\" (\"id\", \"name\") VALUES (?, ?)",
				builder.buildInsert(table, TableDdlBuilder.DIALECT_GENERIC));
	}

	@Test
	public void testIsValidName()
	{
		TableDdlBuilder builder = new TableDdlBuilder();

		assertTrue(builder.isValidName("客户表_2025"));
		assertFalse(builder.isValidName("a b"));
		assertFalse(builder.isValidName("a.b"));
		assertFalse(builder.isValidName("a\"b"));
		assertFalse(builder.isValidName(""));
	}

	protected static FileColumn column(String name, String type, int length)
	{
		FileColumn column = new FileColumn(name, type);
		column.setLength(length);

		return column;
	}
}
