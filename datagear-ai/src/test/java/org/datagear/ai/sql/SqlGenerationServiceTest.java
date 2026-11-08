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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiRequest;
import org.datagear.ai.AiRequestException;
import org.datagear.ai.schema.ColumnStatistics;
import org.datagear.ai.schema.SchemaProvider;
import org.datagear.management.domain.AiGenRecordEntity;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.management.service.AiGenRecordService;
import org.datagear.meta.Column;
import org.datagear.meta.PrimaryKey;
import org.datagear.meta.Table;
import org.junit.Test;

/**
 * {@linkplain SqlGenerationService}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class SqlGenerationServiceTest
{
	@Test
	public void testGenerateSuccess()
	{
		StubAiClient client = new StubAiClient("SELECT id, name FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertTrue(result.isSuccess());
		assertEquals("SELECT id, name FROM t_order", result.getSql());
		assertNotNull(result.getRecordId());
		assertEquals(1, client.getCallCount());
		assertEquals(1, records.size());

		AiGenRecordEntity record = records.get(0);
		assertEquals(AiGenRecordEntity.TYPE_SQL, record.getType());
		assertEquals("u1", record.getUserId());
		assertEquals("s1", record.getSchemaId());
		assertEquals("p1", record.getProviderId());
		assertNull(record.getError());
		assertFalse(record.isAdopted());
		assertTrue(record.getTableContext().contains("t_order"));
	}

	@Test
	public void testGenerateRetryOnce()
	{
		StubAiClient client = new StubAiClient("DELETE FROM t_order", "```sql\nSELECT * FROM t_order\n```");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertTrue(result.isSuccess());
		assertEquals("SELECT * FROM t_order", result.getSql());
		assertEquals(2, client.getCallCount());
		assertEquals(1, records.size());
	}

	@Test
	public void testGenerateInvalidTwice()
	{
		StubAiClient client = new StubAiClient("DELETE FROM t_order", "SELECT * FROM information_schema.tables");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertFalse(result.isSuccess());
		assertNull(result.getSql());
		assertNotNull(result.getError());
		assertEquals(2, client.getCallCount());
		assertEquals(1, records.size());

		AiGenRecordEntity record = records.get(0);
		assertNotNull(record.getError());
		assertEquals("SELECT * FROM information_schema.tables", record.getResult());
	}

	@Test
	public void testGenerateNetworkErrorRetryOnce()
	{
		StubAiClient client = new StubAiClient();
		client.setError(new AiRequestException("connect timed out"));
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("connect timed out"));
		assertEquals(2, client.getCallCount());
		assertEquals(1, records.size());
	}

	@Test
	public void testPrecompileFailureRetryOnce()
	{
		StubAiClient client = new StubAiClient("SELECT * FROM t_order", "SELECT id FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		final int[] calls = new int[] { 0 };
		service.setPrecompileChecker((schemaId, sql) ->
		{
			return (calls[0]++ == 0 ? "Unknown column 'x'" : null);
		});

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertTrue(result.isSuccess());
		assertEquals(2, client.getCallCount());
		assertTrue(client.getLastRequest().getUserPrompt().contains("Unknown column"));
		assertTrue(client.getLastRequest().getUserPrompt().contains("大小写与引号"));
	}

	@Test
	public void testRateLimit()
	{
		StubAiClient client = new StubAiClient("SELECT 1 FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);
		service.setRateLimiter(new SlidingWindowRateLimiter(3));

		for (int i = 0; i < 3; i++)
			assertTrue(service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单").isSuccess());

		SqlGenerationResult rejected = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertFalse(rejected.isSuccess());
		assertTrue(rejected.getError().contains("频繁"));
		assertEquals(3, client.getCallCount());
		assertEquals(3, records.size());
	}

	@Test
	public void testStatisticsIncludedWhenEnabled()
	{
		StubAiClient client = new StubAiClient("SELECT 1 FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);
		service.setStatisticsProvider((schemaId, tableName) ->
		{
			ColumnStatistics stat = new ColumnStatistics("id");
			stat.setRowCount(10);
			stat.setNonNullCount(10);
			stat.setMinValue("1");
			stat.setMaxValue("10");

			return Arrays.asList(stat);
		});

		AiProviderEntity provider = provider();
		provider.setSampleStats(true);

		SqlGenerationResult result = service.generate(provider, "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertTrue(result.isSuccess());
		assertTrue(client.getLastRequest().getUserPrompt().contains("统计信息（非原始数据）"));
		assertTrue(client.getLastRequest().getUserPrompt().contains("id 非空率100%"));
	}

	@Test
	public void testStatisticsOmittedWhenDisabled()
	{
		StubAiClient client = new StubAiClient("SELECT 1 FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);
		service.setStatisticsProvider((schemaId, tableName) -> Arrays.asList(new ColumnStatistics("id")));

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertTrue(result.isSuccess());
		assertFalse(client.getLastRequest().getUserPrompt().contains("统计信息"));
	}

	@Test
	public void testStatisticsOmittedWhenEgressDisabled()
	{
		StubAiClient client = new StubAiClient("SELECT 1 FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);
		service.setStatisticsProvider((schemaId, tableName) -> Arrays.asList(new ColumnStatistics("id")));
		service.setResultEgressService(egress(false));

		AiProviderEntity provider = provider();
		provider.setSampleStats(true);

		SqlGenerationResult result = service.generate(provider, "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertTrue(result.isSuccess());
		assertFalse(client.getLastRequest().getUserPrompt().contains("统计信息"));
	}

	@Test
	public void testStatisticsIncludedWhenEgressEnabled()
	{
		StubAiClient client = new StubAiClient("SELECT 1 FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);
		service.setStatisticsProvider((schemaId, tableName) ->
		{
			ColumnStatistics stat = new ColumnStatistics("id");
			stat.setRowCount(10);
			stat.setNonNullCount(10);
			stat.setSampleValues(Arrays.asList("已支付", "待支付"));

			return Arrays.asList(stat);
		});
		service.setResultEgressService(egress(true));

		AiProviderEntity provider = provider();
		provider.setSampleStats(true);

		SqlGenerationResult result = service.generate(provider, "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertTrue(result.isSuccess());
		assertTrue(client.getLastRequest().getUserPrompt().contains("已支付"));
	}

	protected org.datagear.management.service.AiResultEgressService egress(boolean enabled)
	{
		return new org.datagear.management.service.AiResultEgressService()
		{
			@Override
			public boolean isEnabled(String schemaId)
			{
				return enabled;
			}

			@Override
			public boolean setEnabled(String schemaId, boolean value)
			{
				return true;
			}

			@Override
			public void add(org.datagear.management.domain.AiResultEgressEntity entity)
			{
			}

			@Override
			public boolean update(org.datagear.management.domain.AiResultEgressEntity entity)
			{
				return true;
			}

			@Override
			public boolean deleteById(String id)
			{
				return true;
			}

			@Override
			public boolean[] deleteByIds(String[] ids)
			{
				return new boolean[ids.length];
			}

			@Override
			public org.datagear.management.domain.AiResultEgressEntity getById(String id)
			{
				return null;
			}

			@Override
			public java.util.List<org.datagear.management.domain.AiResultEgressEntity> query(
					org.datagear.management.util.Query query)
			{
				return new java.util.ArrayList<org.datagear.management.domain.AiResultEgressEntity>();
			}

			@Override
			public org.datagear.util.query.PagingData<org.datagear.management.domain.AiResultEgressEntity> pagingQuery(
					org.datagear.management.util.PagingQuery pagingQuery)
			{
				return new org.datagear.util.query.PagingData<org.datagear.management.domain.AiResultEgressEntity>();
			}
		};
	}

	@Test
	public void testRetryWhenGroupingMissing()
	{
		StubAiClient client = new StubAiClient("SELECT SUM(ORD_AMT) FROM t_order",
				"SELECT STORE_ID, SUM(ORD_AMT) FROM t_order GROUP BY STORE_ID");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"),
				"各门店的订单金额");

		assertTrue(result.isSuccess());
		assertEquals(2, client.getCallCount());
		assertTrue(result.getSql().contains("GROUP BY"));
		assertTrue(client.getLastRequest().getUserPrompt().contains("没有分组"));
	}

	@Test
	public void testTableNotFound()
	{
		StubAiClient client = new StubAiClient("SELECT 1");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_missing"), "查询");

		assertFalse(result.isSuccess());
		assertEquals(0, client.getCallCount());
		assertEquals(0, records.size());
	}

	@Test
	public void testGenerateIncludesHistoryBlock()
	{
		StubAiClient client = new StubAiClient("SELECT id FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		List<SqlHistoryMessage> history = Arrays.asList(
				new SqlHistoryMessage(SqlHistoryMessage.ROLE_USER, "按月统计订单", null),
				new SqlHistoryMessage(SqlHistoryMessage.ROLE_ASSISTANT, null, "SELECT id FROM t_order"));

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "改成按季度",
				history);

		assertTrue(result.isSuccess());

		String prompt = client.getLastRequest().getUserPrompt();
		assertTrue(prompt.contains("## 历史对话"));
		assertTrue(prompt.contains("按月统计订单"));
		assertTrue(prompt.contains("SELECT id FROM t_order"));

		int historyIndex = prompt.indexOf("## 历史对话");
		int requirementIndex = prompt.lastIndexOf("需求：改成按季度");
		assertTrue(historyIndex > -1);
		assertTrue(requirementIndex > historyIndex);
	}

	@Test
	public void testGenerateCompressesOldHistory()
	{
		StubAiClient client = new StubAiClient("SELECT id FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		StringBuilder oldRequirement = new StringBuilder();

		for (int i = 0; i < 500; i++)
			oldRequirement.append('甲');

		List<SqlHistoryMessage> history = new ArrayList<SqlHistoryMessage>();
		history.add(new SqlHistoryMessage(SqlHistoryMessage.ROLE_USER, oldRequirement.toString(), null));
		history.add(new SqlHistoryMessage(SqlHistoryMessage.ROLE_ASSISTANT, null, "SELECT old_secret FROM t_order"));
		history.add(new SqlHistoryMessage(SqlHistoryMessage.ROLE_USER, "第二轮需求", null));
		history.add(new SqlHistoryMessage(SqlHistoryMessage.ROLE_ASSISTANT, null, "SELECT round2 FROM t_order"));
		history.add(new SqlHistoryMessage(SqlHistoryMessage.ROLE_USER, "第三轮需求", null));
		history.add(new SqlHistoryMessage(SqlHistoryMessage.ROLE_ASSISTANT, null, "SELECT round3 FROM t_order"));
		history.add(new SqlHistoryMessage(SqlHistoryMessage.ROLE_USER, "第四轮需求", null));
		history.add(new SqlHistoryMessage(SqlHistoryMessage.ROLE_ASSISTANT, null, "SELECT round4 FROM t_order"));

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "当前需求",
				history);

		assertTrue(result.isSuccess());

		String prompt = client.getLastRequest().getUserPrompt();
		assertTrue(prompt.contains("## 更早对话"));
		assertTrue(prompt.contains(oldRequirement.substring(0, 200)));
		assertFalse(prompt.contains(oldRequirement.toString()));
		assertFalse(prompt.contains("SELECT old_secret"));
		assertTrue(prompt.contains("第二轮需求"));
		assertTrue(prompt.contains("SELECT round2"));
		assertTrue(prompt.contains("SELECT round4"));
	}

	@Test
	public void testGenerateHistoryTooLongRejected()
	{
		StubAiClient client = new StubAiClient("SELECT id FROM t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		List<SqlHistoryMessage> history = new ArrayList<SqlHistoryMessage>();

		for (int i = 0; i < 21; i++)
			history.add(new SqlHistoryMessage(SqlHistoryMessage.ROLE_USER, "需求" + i, null));

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单",
				history);

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("历史对话过长"));
		assertEquals(0, client.getCallCount());
		assertEquals(0, records.size());
	}

	@Test
	public void testGenerateFailureReturnsSelectedTables()
	{
		StubAiClient client = new StubAiClient("DELETE FROM t_order", "DROP TABLE t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertFalse(result.isSuccess());
		assertEquals(Arrays.asList("t_order"), result.getSelectedTables());
	}

	@Test
	public void testGenerateFailureReturnsFailedSql()
	{
		StubAiClient client = new StubAiClient("DELETE FROM t_order", "DROP TABLE t_order");
		List<AiGenRecordEntity> records = new ArrayList<AiGenRecordEntity>();

		SqlGenerationService service = newService(client, records);

		SqlGenerationResult result = service.generate(provider(), "u1", "s1", Arrays.asList("t_order"), "查询订单");

		assertFalse(result.isSuccess());
		assertEquals("DROP TABLE t_order", result.getFailedSql());
	}

	protected SqlGenerationService newService(AiClient client, List<AiGenRecordEntity> records)
	{
		SqlGenerationService service = new SqlGenerationService();
		service.setAiClient(client);
		service.setSchemaProvider(new StubSchemaProvider());
		service.setGenRecordService(recordService(records));

		return service;
	}

	protected AiProviderEntity provider()
	{
		AiProviderEntity provider = new AiProviderEntity("p1");
		provider.setName("test");
		provider.setBaseUrl("http://localhost/v1");
		provider.setModel("test-model");
		provider.setApiKey("sk-test");
		provider.setTimeout(30);
		provider.setMaxTokens(1024);

		return provider;
	}

	protected AiGenRecordService recordService(final List<AiGenRecordEntity> records)
	{
		return (AiGenRecordService) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { AiGenRecordService.class }, (proxy, method, args) ->
				{
					if ("add".equals(method.getName()))
					{
						records.add((AiGenRecordEntity) args[0]);
						return null;
					}

					return null;
				});
	}

	/**
	 * 顺序返回预设输出的客户端。
	 */
	protected static class StubAiClient implements AiClient
	{
		private final List<String> outputs;

		private int callCount = 0;

		private RuntimeException error;

		private AiRequest lastRequest;

		public StubAiClient(String... outputs)
		{
			super();
			this.outputs = Arrays.asList(outputs);
		}

		public int getCallCount()
		{
			return callCount;
		}

		public void setError(RuntimeException error)
		{
			this.error = error;
		}

		public AiRequest getLastRequest()
		{
			return this.lastRequest;
		}

		@Override
		public String complete(AiRequest request)
		{
			this.lastRequest = request;
			this.callCount++;

			if (this.error != null)
				throw this.error;

			int index = this.callCount - 1;

			if (index >= this.outputs.size())
				index = this.outputs.size() - 1;

			return this.outputs.get(index);
		}
	}

	/**
	 * 提供单张订单表的元数据桩。
	 */
	protected static class StubSchemaProvider implements SchemaProvider
	{
		private final Map<String, Table> tables = new HashMap<String, Table>();

		public StubSchemaProvider()
		{
			super();

			Table table = new Table();
			table.setName("t_order");
			table.setComment("订单表");
			table.setColumns(new Column[] { column("id", "BIGINT", false), column("name", "VARCHAR", true) });
			table.setPrimaryKey(new PrimaryKey(new String[] { "id" }));

			this.tables.put("t_order", table);
		}

		@Override
		public List<org.datagear.meta.SimpleTable> getTables(String schemaId)
		{
			List<org.datagear.meta.SimpleTable> tables = new ArrayList<org.datagear.meta.SimpleTable>();

			for (Table table : this.tables.values())
				tables.add(new org.datagear.meta.SimpleTable(table.getName(), table.getType()));

			return tables;
		}

		@Override
		public Table getTable(String schemaId, String tableName)
		{
			return this.tables.get(tableName);
		}

		@Override
		public String getDialect(String schemaId)
		{
			return "MySQL";
		}

		protected static Column column(String name, String typeName, boolean nullable)
		{
			Column column = new Column();
			column.setName(name);
			column.setTypeName(typeName);
			column.setNullable(nullable);

			return column;
		}
	}
}
