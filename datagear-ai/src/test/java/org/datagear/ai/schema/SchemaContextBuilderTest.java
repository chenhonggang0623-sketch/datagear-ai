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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.datagear.meta.Column;
import org.datagear.meta.PrimaryKey;
import org.datagear.meta.Table;
import org.junit.Test;

/**
 * {@linkplain SchemaContextBuilder}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class SchemaContextBuilderTest
{
	@Test
	public void testBuild()
	{
		SchemaContextBuilder builder = new SchemaContextBuilder();

		Table order = new Table();
		order.setName("t_order");
		order.setComment("订单表");
		order.setColumns(new Column[] { column("id", "BIGINT", 19, 0, false, "订单ID"),
				column("customer_name", "VARCHAR", 100, 0, false, "客户名称"),
				column("remark", "VARCHAR", 500, 0, true, null) });
		order.setPrimaryKey(new PrimaryKey(new String[] { "id" }));

		Table customer = new Table();
		customer.setName("t_customer");
		customer.setColumns(new Column[] { column("id", "BIGINT", 19, 0, false, null) });

		String context = builder.build(Arrays.asList(order, customer));

		assertTrue(context.contains("### t_order（订单表）"));
		assertTrue(context.contains("- id BIGINT(19) NOT NULL [PK] 订单ID"));
		assertTrue(context.contains("- customer_name VARCHAR(100) NOT NULL 客户名称"));
		assertTrue(context.contains("- remark VARCHAR(500) NULL"));
		assertTrue(context.contains("### t_customer"));
	}

	@Test
	public void testBuildIgnoresInvalidColumnSize()
	{
		SchemaContextBuilder builder = new SchemaContextBuilder();

		Table table = new Table();
		table.setName("t_sqlite");
		table.setColumns(new Column[] { column("id", "INTEGER", 2000000000, 10, true, null) });

		String context = builder.build(Arrays.asList(table));

		assertTrue(context.contains("- id INTEGER NULL"));
	}

	@Test
	public void testBuildWithStatistics()
	{
		SchemaContextBuilder builder = new SchemaContextBuilder();

		Table table = new Table();
		table.setName("t_order");
		table.setColumns(new Column[] { column("id", "BIGINT", 19, 0, false, null),
				column("customer_name", "VARCHAR", 100, 0, false, null) });

		ColumnStatistics idStat = new ColumnStatistics("id");
		idStat.setRowCount(100);
		idStat.setNonNullCount(100);
		idStat.setMinValue("1");
		idStat.setMaxValue("100");

		ColumnStatistics nameStat = new ColumnStatistics("customer_name");
		nameStat.setRowCount(100);
		nameStat.setNonNullCount(80);
		nameStat.setDistinctCount(7);
		nameStat.addSampleValue("华东");
		nameStat.addSampleValue("华北");

		java.util.Map<String, java.util.List<ColumnStatistics>> statistics = new java.util.HashMap<String, java.util.List<ColumnStatistics>>();
		statistics.put("t_order", Arrays.asList(idStat, nameStat));

		String context = builder.build(Arrays.asList(table), statistics);

		assertTrue(context.contains("统计信息（非原始数据）"));
		assertTrue(context.contains("id 非空率100%，范围[1, 100]"));
		assertTrue(context.contains("customer_name 非空率80%，去重值数量7"));
		assertTrue(context.contains("取值[华东, 华北]"));
	}

	@Test
	public void testBuildPrioritizesKeywordColumns()
	{
		SchemaContextBuilder builder = new SchemaContextBuilder();

		Table table = new Table();
		table.setName("t_order");
		table.setColumns(new Column[] { column("id", "BIGINT", 19, 0, false, "订单ID"),
				column("remark", "VARCHAR", 500, 0, true, "备注"),
				column("amount", "DECIMAL", 12, 2, false, "订单金额") });
		table.setPrimaryKey(new PrimaryKey(new String[] { "id" }));

		String context = builder.build(Arrays.asList(table), null, null, Arrays.asList("金额"));

		int idIndex = context.indexOf("- id ");
		int amountIndex = context.indexOf("- amount ");
		int remarkIndex = context.indexOf("- remark ");

		assertTrue(idIndex >= 0 && amountIndex > idIndex);
		assertTrue(remarkIndex > amountIndex);
	}

	@Test
	public void testBuildCapsWideTableColumns()
	{
		SchemaContextBuilder builder = new SchemaContextBuilder();

		Column[] columns = new Column[SchemaContextBuilder.MAX_COLUMNS_PER_TABLE + 10];

		for (int i = 0; i < columns.length; i++)
			columns[i] = column("c" + i, "VARCHAR", 20, 0, true, null);

		Table table = new Table();
		table.setName("t_wide");
		table.setColumns(columns);

		String context = builder.build(Arrays.asList(table));

		assertTrue(context.contains("- c0 "));
		assertTrue(context.contains("- c" + (SchemaContextBuilder.MAX_COLUMNS_PER_TABLE - 1) + " "));
		assertTrue(!context.contains("- c" + SchemaContextBuilder.MAX_COLUMNS_PER_TABLE + " "));
		assertTrue(context.contains("另有 10 列未展示"));
	}

	@Test
	public void testBuildFairShareAcrossWideTables()
	{
		SchemaContextBuilder builder = new SchemaContextBuilder();

		java.util.List<Table> tables = new java.util.ArrayList<Table>();

		for (int t = 0; t < 8; t++)
		{
			Column[] columns = new Column[200];

			for (int i = 0; i < columns.length; i++)
				columns[i] = column("c" + i, "VARCHAR", 20, 0, true, null);

			Table table = new Table();
			table.setName("t_wide_" + t);
			table.setColumns(columns);
			tables.add(table);
		}

		String context = builder.build(tables);

		// 600 / 8 = 75 列每表，剩余 125 列省略
		assertTrue(context.contains("另有 125 列未展示"));
	}

	@Test(expected = IllegalArgumentException.class)
	public void testBuildEmpty()
	{
		new SchemaContextBuilder().build(Arrays.asList());
	}

	@Test
	public void testNormalizeDialect()
	{
		SchemaContextBuilder builder = new SchemaContextBuilder();

		assertEquals(SchemaContextBuilder.DIALECT_MYSQL, builder.normalizeDialect("MySQL"));
		assertEquals(SchemaContextBuilder.DIALECT_MYSQL, builder.normalizeDialect("MariaDB"));
		assertEquals(SchemaContextBuilder.DIALECT_POSTGRESQL, builder.normalizeDialect("PostgreSQL"));
		assertEquals(SchemaContextBuilder.DIALECT_ORACLE, builder.normalizeDialect("Oracle"));
		assertEquals(SchemaContextBuilder.DIALECT_GENERIC, builder.normalizeDialect("H2"));
		assertEquals(SchemaContextBuilder.DIALECT_GENERIC, builder.normalizeDialect(null));
	}

	protected static Column column(String name, String typeName, int size, int decimalDigits, boolean nullable,
			String comment)
	{
		Column column = new Column();
		column.setName(name);
		column.setTypeName(typeName);
		column.setSize(size);
		column.setDecimalDigits(decimalDigits);
		column.setNullable(nullable);
		column.setComment(comment);

		return column;
	}

	@Test
	public void testBuildWithSemantics()
	{
		SchemaContextBuilder builder = new SchemaContextBuilder();

		Table customer = new Table();
		customer.setName("t_cust");
		customer.setColumns(new Column[] { column("c_name", "VARCHAR", 100, 0, false, null) });

		SemanticEntry tableSemantic = semantic(SemanticEntry.TYPE_TABLE, "t_cust", null, "客户",
				"客户档案,客户主表", "客户基础信息");

		SemanticEntry columnSemantic = semantic(SemanticEntry.TYPE_COLUMN, "t_cust", "c_name", "客户名称",
				"客户名", "签约主体名称");

		SemanticEntry term = semantic(SemanticEntry.TYPE_TERM, null, null, "活跃客户", null,
				"近90天有订单的客户");

		String context = builder.build(Arrays.asList(customer), null,
				Arrays.asList(tableSemantic, columnSemantic, term));

		assertTrue(context.contains("## 业务术语"));
		assertTrue(context.contains("- 活跃客户：近90天有订单的客户"));
		assertTrue(context.contains("### t_cust [业务名：客户；同义词：客户档案,客户主表；说明：客户基础信息]"));
		assertTrue(context.contains("- c_name VARCHAR(100) NOT NULL [业务名：客户名称；同义词：客户名；说明：签约主体名称]"));
	}

	protected static SemanticEntry semantic(String type, String tableName, String columnName, String name,
			String synonyms, String definition)
	{
		SemanticEntry entry = new SemanticEntry();
		entry.setType(type);
		entry.setTableName(tableName);
		entry.setColumnName(columnName);
		entry.setName(name);
		entry.setSynonyms(synonyms);
		entry.setDefinition(definition);

		return entry;
	}
}
