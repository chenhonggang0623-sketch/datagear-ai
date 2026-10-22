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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * {@linkplain ExampleSelector}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class ExampleSelectorTest
{
	@Test
	public void testSelectRelevant()
	{
		ExampleSelector selector = new ExampleSelector();

		List<SemanticEntry> examples = Arrays.asList(
				example("按客户统计订单金额", "SELECT customer, SUM(amount) FROM orders GROUP BY customer"),
				example("查询库存低于安全线的商品", "SELECT * FROM stock WHERE qty < safety"),
				example("订单状态分布", "SELECT status, COUNT(*) FROM orders GROUP BY status"));

		List<SemanticEntry> selected = selector.select("统计每个客户的订单总金额", examples);

		assertTrue(selected.size() >= 1);
		assertEquals("按客户统计订单金额", selected.get(0).getExampleQuestion());
	}

	@Test
	public void testSelectIgnoresUnrelated()
	{
		ExampleSelector selector = new ExampleSelector();

		List<SemanticEntry> examples = Arrays.asList(
				example("查询库存低于安全线的商品", "SELECT * FROM stock WHERE qty < safety"));

		List<SemanticEntry> selected = selector.select("统计客户地区分布", examples);

		assertTrue(selected.isEmpty());
	}

	@Test
	public void testSelectAtMostMax()
	{
		ExampleSelector selector = new ExampleSelector();

		List<SemanticEntry> examples = new ArrayList<SemanticEntry>();

		for (int i = 0; i < 10; i++)
			examples.add(example("统计客户订单金额" + i, "SELECT 1"));

		List<SemanticEntry> selected = selector.select("统计客户订单金额", examples);

		assertEquals(ExampleSelector.MAX_EXAMPLES, selected.size());
	}

	@Test
	public void testSkipIncompleteExample()
	{
		ExampleSelector selector = new ExampleSelector();

		SemanticEntry empty = new SemanticEntry();
		empty.setType(SemanticEntry.TYPE_EXAMPLE);
		empty.setExampleQuestion("统计客户订单金额");

		List<SemanticEntry> selected = selector.select("统计客户订单金额", Arrays.asList(empty));

		assertTrue(selected.isEmpty());
	}

	protected static SemanticEntry example(String question, String sql)
	{
		SemanticEntry entry = new SemanticEntry();
		entry.setType(SemanticEntry.TYPE_EXAMPLE);
		entry.setExampleQuestion(question);
		entry.setExampleSql(sql);

		return entry;
	}
}
