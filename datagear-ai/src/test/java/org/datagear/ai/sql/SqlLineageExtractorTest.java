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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * {@linkplain SqlLineageExtractor}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class SqlLineageExtractorTest
{
	@Test
	public void testExtractTablesAndJoins()
	{
		SqlLineageExtractor extractor = new SqlLineageExtractor();

		SqlLineageExtractor.SqlLineage lineage = extractor.extract(
				"SELECT s.NAME, SUM(o.AMT) FROM `orders` o JOIN T_STORE_INFO s ON o.STORE_ID = s.ID GROUP BY s.NAME");

		assertEquals(2, lineage.getTables().size());
		assertTrue(lineage.getTables().contains("orders"));
		assertTrue(lineage.getTables().contains("T_STORE_INFO"));
	}

	@Test
	public void testExtractFiltersAndTimeRange()
	{
		SqlLineageExtractor extractor = new SqlLineageExtractor();

		SqlLineageExtractor.SqlLineage lineage = extractor.extract(
				"SELECT COUNT(*) FROM T_ORD_MAIN WHERE STS_CD = '已支付' AND ORD_DT >= '2025-01-01' AND ORD_DT < '2026-01-01'");

		assertEquals(1, lineage.getFilters().size());
		assertEquals("STS_CD = '已支付'", lineage.getFilters().get(0));
		assertEquals(2, lineage.getTimeConditions().size());
	}

	@Test
	public void testNestedAndNotSplit()
	{
		SqlLineageExtractor extractor = new SqlLineageExtractor();

		SqlLineageExtractor.SqlLineage lineage = extractor.extract(
				"SELECT * FROM t WHERE (a = 1 AND b = 2) AND c = 3");

		assertEquals(2, lineage.getFilters().size());
		assertEquals("(a = 1 AND b = 2)", lineage.getFilters().get(0));
		assertEquals("c = 3", lineage.getFilters().get(1));
	}

	@Test
	public void testGroupOrderLimit()
	{
		SqlLineageExtractor extractor = new SqlLineageExtractor();

		SqlLineageExtractor.SqlLineage lineage = extractor.extract(
				"SELECT CAT_CD, COUNT(*) c FROM T_PROD_INFO GROUP BY CAT_CD ORDER BY c DESC LIMIT 5");

		assertEquals(1, lineage.getGroupBy().size());
		assertEquals("CAT_CD", lineage.getGroupBy().get(0));
		assertEquals(1, lineage.getOrderBy().size());
		assertEquals("5", lineage.getLimit());
	}

	@Test
	public void testEmptySql()
	{
		SqlLineageExtractor extractor = new SqlLineageExtractor();

		SqlLineageExtractor.SqlLineage lineage = extractor.extract(null);

		assertTrue(lineage.getTables().isEmpty());
		assertTrue(lineage.getFilters().isEmpty());
		assertTrue(lineage.getTimeConditions().isEmpty());
	}
}
