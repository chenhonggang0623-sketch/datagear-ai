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

import java.util.List;

import org.junit.Test;

/**
 * {@linkplain TextKeywords}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class TextKeywordsTest
{
	@Test
	public void testExtractCjkBigrams()
	{
		List<String> tokens = TextKeywords.extract("客户订单金额");

		assertTrue(tokens.contains("客户"));
		assertTrue(tokens.contains("订单"));
		assertTrue(tokens.contains("金额"));
	}

	@Test
	public void testExtractLatin()
	{
		List<String> tokens = TextKeywords.extract("SELECT customer_name FROM t_order");

		assertTrue(tokens.contains("select"));
		assertTrue(tokens.contains("customer"));
		assertTrue(tokens.contains("order"));
	}

	@Test
	public void testExtractEmpty()
	{
		assertEquals(0, TextKeywords.extract(null).size());
		assertEquals(0, TextKeywords.extract("").size());
	}

	@Test
	public void testScore()
	{
		List<String> tokens = TextKeywords.extract("统计客户订单金额");

		assertTrue(TextKeywords.score(tokens, "按客户统计订单金额") >= 3);
		assertEquals(0, TextKeywords.score(tokens, "库存预警"));
	}
}
