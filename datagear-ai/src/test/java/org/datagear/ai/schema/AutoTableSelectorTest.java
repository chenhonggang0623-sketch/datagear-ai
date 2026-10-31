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

import org.datagear.ai.AiClient;
import org.datagear.ai.AiRequest;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.meta.SimpleTable;
import org.junit.Test;

/**
 * {@linkplain AutoTableSelector}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class AutoTableSelectorTest
{
	@Test
	public void testFewTablesUseAll()
	{
		StubAiClient client = new StubAiClient("{\"tables\":[]}");
		AutoTableSelector selector = new AutoTableSelector(client);

		List<String> selected = selector.select(provider(), tables(5), "查询订单");

		assertEquals(5, selected.size());
		assertEquals(0, client.getCallCount());
	}

	@Test
	public void testModelSelect()
	{
		StubAiClient client = new StubAiClient("```json\n{\"tables\":[\"t_table_1\",\"t_table_2\",\"not_exists\"]}\n```");
		AutoTableSelector selector = new AutoTableSelector(client);

		List<String> selected = selector.select(provider(), tables(30), "查询订单和客户");

		assertEquals(2, selected.size());
		assertTrue(selected.contains("t_table_1"));
		assertTrue(selected.contains("t_table_2"));
		assertEquals(1, client.getCallCount());
		assertTrue(client.getLastRequest().getUserPrompt().contains("t_table_1"));
	}

	@Test
	public void testModelInvalidFallbackToKeyword()
	{
		StubAiClient client = new StubAiClient("not json");
		AutoTableSelector selector = new AutoTableSelector(client);

		List<SimpleTable> tables = tables(30);

		SimpleTable order = new SimpleTable("t_order", "TABLE");
		order.setComment("订单");
		tables.add(order);

		List<String> selected = selector.select(provider(), tables, "统计 订单 金额");

		assertTrue(selected.contains("t_order"));
	}

	@Test
	public void testSemanticKeywordFallback()
	{
		StubAiClient client = new StubAiClient("not json");
		AutoTableSelector selector = new AutoTableSelector(client);

		List<SimpleTable> tables = tables(30);

		SimpleTable cust = new SimpleTable("t_cust", "TABLE");
		tables.add(cust);

		SemanticEntry semantic = new SemanticEntry();
		semantic.setType(SemanticEntry.TYPE_TABLE);
		semantic.setTableName("t_cust");
		semantic.setName("客户");
		semantic.setSynonyms("客户档案,客户主表");

		List<String> selected = selector.select(provider(), tables, "统计客户数量", Arrays.asList(semantic));

		assertTrue(selected.contains("t_cust"));
	}

	@Test
	public void testNarrowCandidatesKeepsMatchedTables()
	{
		AutoTableSelector selector = new AutoTableSelector();

		List<SimpleTable> tables = tables(150);

		SimpleTable order = new SimpleTable("zzz_order", "TABLE");
		order.setComment("订单");
		tables.add(order);

		List<SimpleTable> candidates = selector.narrowCandidates(tables, "订单", new java.util.HashMap<String, String>());

		assertEquals(AutoTableSelector.MAX_CANDIDATES, candidates.size());
		assertEquals("zzz_order", candidates.get(0).getName());
	}

	@Test
	public void testColumnTextImprovesRecall()
	{
		AutoTableSelector selector = new AutoTableSelector();

		List<SimpleTable> tables = tables(150);

		SimpleTable hidden = new SimpleTable("t_hidden", "TABLE");
		tables.add(hidden);

		TableTextProvider textProvider = new TableTextProvider()
		{
			@Override
			public java.util.Map<String, String> getTableTexts(List<String> tableNames)
			{
				java.util.Map<String, String> re = new java.util.HashMap<String, String>();

				for (String tableName : tableNames)
				{
					if ("t_hidden".equals(tableName))
						re.put(tableName, "order_amount 订单金额");
				}

				return re;
			}
		};

		List<SimpleTable> candidates = selector.narrowCandidates(tables, "统计订单金额",
				new java.util.HashMap<String, String>(), textProvider);

		assertEquals("t_hidden", candidates.get(0).getName());
	}

	@Test
	public void testTextIndexRecallsColumnOnlyTable()
	{
		AutoTableSelector selector = new AutoTableSelector();

		List<SimpleTable> tables = tables(150);

		SimpleTable hidden = new SimpleTable("t_hidden", "TABLE");
		tables.add(hidden);

		final java.util.Map<String, String> texts = new java.util.HashMap<String, String>();
		final java.util.Map<String, List<String>> columns = new java.util.HashMap<String, List<String>>();

		for (SimpleTable table : tables)
			texts.put(table.getName(), table.getName());

		texts.put("t_hidden", "t_hidden order_amount 订单金额");
		columns.put("t_hidden", Arrays.asList("order_amount 订单金额", "status 状态"));

		selector.setTableTextIndex(new TableTextIndex()
		{
			@Override
			public java.util.Map<String, String> getTableTexts(String schemaId)
			{
				return texts;
			}

			@Override
			public java.util.Map<String, List<String>> getTableColumns(String schemaId)
			{
				return columns;
			}
		});

		TableSelectionResult trace = selector.selectWithTrace(provider(), tables, "统计订单金额", null, null, "s1");

		assertEquals("t_hidden", trace.getCandidateTables().get(0));
		assertTrue(trace.getCandidateTables().size() <= AutoTableSelector.MAX_CANDIDATES);
	}

	@Test
	public void testModelPromptContainsColumnHints()
	{
		StubAiClient client = new StubAiClient("{\"tables\":[\"t_hidden\"]}");
		AutoTableSelector selector = new AutoTableSelector(client);

		List<SimpleTable> tables = tables(150);

		SimpleTable hidden = new SimpleTable("t_hidden", "TABLE");
		tables.add(hidden);

		final java.util.Map<String, String> texts = new java.util.HashMap<String, String>();
		final java.util.Map<String, List<String>> columns = new java.util.HashMap<String, List<String>>();

		for (SimpleTable table : tables)
			texts.put(table.getName(), table.getName());

		texts.put("t_hidden", "t_hidden order_amount 订单金额");
		columns.put("t_hidden", Arrays.asList("order_amount 订单金额"));

		selector.setTableTextIndex(new TableTextIndex()
		{
			@Override
			public java.util.Map<String, String> getTableTexts(String schemaId)
			{
				return texts;
			}

			@Override
			public java.util.Map<String, List<String>> getTableColumns(String schemaId)
			{
				return columns;
			}
		});

		selector.selectWithTrace(provider(), tables, "统计订单金额", null, null, "s1");

		assertTrue(client.getLastRequest().getUserPrompt().contains("order_amount 订单金额"));
	}

	@Test
	public void testEmptyRequirementNoCrash()
	{
		StubAiClient client = new StubAiClient("{}");
		AutoTableSelector selector = new AutoTableSelector(client);

		List<String> selected = selector.select(provider(), tables(30), "");

		assertTrue(selected.size() <= AutoTableSelector.MAX_SELECTED_TABLES);
	}

	protected static List<SimpleTable> tables(int count)
	{
		List<SimpleTable> tables = new ArrayList<SimpleTable>(count);

		for (int i = 0; i < count; i++)
			tables.add(new SimpleTable("t_table_" + i, "TABLE"));

		return tables;
	}

	protected static AiProviderEntity provider()
	{
		AiProviderEntity provider = new AiProviderEntity("p1");
		provider.setBaseUrl("http://localhost/v1");
		provider.setModel("m");
		provider.setTimeout(30);
		provider.setMaxTokens(1024);

		return provider;
	}

	protected static class StubAiClient implements AiClient
	{
		private final String output;

		private int callCount = 0;

		private AiRequest lastRequest;

		public StubAiClient(String output)
		{
			super();
			this.output = output;
		}

		public int getCallCount()
		{
			return callCount;
		}

		public AiRequest getLastRequest()
		{
			return lastRequest;
		}

		@Override
		public String complete(AiRequest request)
		{
			this.lastRequest = request;
			this.callCount++;

			return this.output;
		}
	}
}
