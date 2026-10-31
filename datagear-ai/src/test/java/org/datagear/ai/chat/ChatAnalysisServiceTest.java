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

package org.datagear.ai.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiRequest;
import org.datagear.ai.AiResponse;
import org.datagear.ai.dashboard.ChartPluginInfo;
import org.datagear.ai.schema.SchemaProvider;
import org.datagear.ai.sql.AiSqlExecutor;
import org.datagear.ai.sql.SqlExecutionResult;
import org.datagear.ai.sql.SqlPrecompileChecker;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.meta.Column;
import org.datagear.meta.SimpleTable;
import org.datagear.meta.Table;
import org.junit.Test;

/**
 * {@linkplain ChatAnalysisService}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class ChatAnalysisServiceTest
{
	private static final String SQL = "SELECT REGION, SUM(AMOUNT) AS TOTAL FROM ORDERS GROUP BY REGION";

	protected static String defaultPlanJson()
	{
		return "{\"answer\":\"\",\"sql\":\"" + SQL
				+ "\",\"chart\":{\"pluginId\":\"bar\",\"title\":\"区域金额\",\"fields\":[\"REGION\",\"TOTAL\"]}}";
	}

	@Test
	public void testAnalyzeWithSqlAndEgressOff() throws Exception
	{
		FakeAiClient aiClient = new FakeAiClient();
		FakeSqlExecutor executor = new FakeSqlExecutor(SqlExecutionResult.success(
				Arrays.asList("REGION", "TOTAL"), Arrays.asList("VARCHAR", "DECIMAL"),
				Arrays.asList(Arrays.asList("north", "100")), false, 5));

		ChatAnalysisService service = buildService(aiClient, executor);

		ChatAnalysisRequest request = buildRequest(false);
		RecordingListener listener = new RecordingListener();

		ChatAnalysisResult result = service.analyze(request, listener);

		assertTrue(result.getError(), result.isSuccess());
		assertEquals(SQL, result.getSql());
		assertEquals("北部金额100", result.getAnswer());
		assertEquals(Arrays.asList("REGION", "TOTAL"), listener.columns);
		assertTrue(listener.sqlCalled);
		assertTrue(listener.resultCalled);
		assertEquals(1, aiClient.streamCalls);
		assertEquals(30, result.getPromptTokens());
		assertEquals(13, result.getCompletionTokens());

		// 未开启外发时，结论提示词不含结果行
		assertFalse(aiClient.lastResultPrompt.contains("north"));
		assertTrue(aiClient.lastResultPrompt.contains("未开启结果行发送"));
	}

	@Test
	public void testAnalyzeWithEgressOn() throws Exception
	{
		FakeAiClient aiClient = new FakeAiClient();
		FakeSqlExecutor executor = new FakeSqlExecutor(SqlExecutionResult.success(
				Arrays.asList("REGION", "TOTAL"), Arrays.asList("VARCHAR", "DECIMAL"),
				Arrays.asList(Arrays.asList("north", "100")), false, 5));

		ChatAnalysisService service = buildService(aiClient, executor);

		ChatAnalysisRequest request = buildRequest(true);

		ChatAnalysisResult result = service.analyze(request, ChatAnalysisListener.NONE);

		assertTrue(result.getError(), result.isSuccess());
		assertTrue(aiClient.lastResultPrompt.contains("<result-data>"));
		assertTrue(aiClient.lastResultPrompt.contains("north"));
	}

	@Test
	public void testInvalidChartDropped() throws Exception
	{
		FakeAiClient aiClient = new FakeAiClient();
		aiClient.setPlanJson("{\"answer\":\"\",\"sql\":\"" + SQL
				+ "\",\"chart\":{\"pluginId\":\"pie\",\"title\":\"占比\",\"fields\":[\"REGION\"]}}");

		FakeSqlExecutor executor = new FakeSqlExecutor(SqlExecutionResult.success(
				Arrays.asList("REGION", "TOTAL"), Arrays.asList("VARCHAR", "DECIMAL"),
				Arrays.asList(Arrays.asList("north", "100")), false, 5));

		ChatAnalysisService service = buildService(aiClient, executor);

		ChatAnalysisResult result = service.analyze(buildRequest(false), ChatAnalysisListener.NONE);

		assertTrue(result.getError(), result.isSuccess());
		assertNull(result.getChart());
	}

	@Test
	public void testSqlExecutionFailure() throws Exception
	{
		FakeAiClient aiClient = new FakeAiClient();
		FakeSqlExecutor executor = new FakeSqlExecutor(SqlExecutionResult.failure("SQL执行失败：语法错误", 3));

		ChatAnalysisService service = buildService(aiClient, executor);

		ChatAnalysisResult result = service.analyze(buildRequest(false), ChatAnalysisListener.NONE);

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("语法错误"));
		assertEquals(0, aiClient.streamCalls);
	}

	@Test
	public void testNoSqlAnswer() throws Exception
	{
		FakeAiClient aiClient = new FakeAiClient();
		aiClient.setPlanJson("{\"answer\":\"订单表共有两个区域。\",\"sql\":\"\"}");

		ChatAnalysisService service = buildService(aiClient, new FakeSqlExecutor(null));

		ChatAnalysisResult result = service.analyze(buildRequest(false), ChatAnalysisListener.NONE);

		assertTrue(result.getError(), result.isSuccess());
		assertEquals("订单表共有两个区域。", result.getAnswer());
		assertNull(result.getExecution());
		assertEquals(0, aiClient.streamCalls);
	}

	@Test
	public void testWriteSqlRejectedAndRetried() throws Exception
	{
		FakeAiClient aiClient = new FakeAiClient("{\"answer\":\"\",\"sql\":\"DELETE FROM ORDERS\"}",
				defaultPlanJson());
		FakeSqlExecutor executor = new FakeSqlExecutor(SqlExecutionResult.success(
				Arrays.asList("REGION", "TOTAL"), Arrays.asList("VARCHAR", "DECIMAL"),
				Arrays.asList(Arrays.asList("north", "100")), false, 5));

		ChatAnalysisService service = buildService(aiClient, executor);

		ChatAnalysisResult result = service.analyze(buildRequest(false), new RecordingListener());

		assertTrue(result.getError(), result.isSuccess());
		assertEquals(SQL, result.getSql());
		assertEquals(2, aiClient.getPlanCalls());
	}

	@Test
	public void testPrecompileFailureRetriesOnce() throws Exception
	{
		FakeAiClient aiClient = new FakeAiClient("{\"answer\":\"\",\"sql\":\"SELECT MISSING FROM ORDERS\"}",
				defaultPlanJson());
		FakeSqlExecutor executor = new FakeSqlExecutor(SqlExecutionResult.success(
				Arrays.asList("REGION", "TOTAL"), Arrays.asList("VARCHAR", "DECIMAL"),
				Arrays.asList(Arrays.asList("north", "100")), false, 5));

		ChatAnalysisService service = buildService(aiClient, executor);
		service.setSqlPrecompileChecker(new SqlPrecompileChecker()
		{
			@Override
			public String check(String schemaId, String sql)
			{
				return (sql.contains("MISSING") ? "column MISSING does not exist" : null);
			}
		});

		ChatAnalysisResult result = service.analyze(buildRequest(false), new RecordingListener());

		assertTrue(result.getError(), result.isSuccess());
		assertEquals(SQL, result.getSql());
		assertEquals(2, aiClient.getPlanCalls());
	}

	protected ChatAnalysisService buildService(AiClient aiClient, AiSqlExecutor executor)
	{
		ChatAnalysisService service = new ChatAnalysisService(aiClient, new FakeSchemaProvider(), executor);

		return service;
	}

	protected ChatAnalysisRequest buildRequest(boolean allowResultRows)
	{
		AiProviderEntity provider = new AiProviderEntity("p1");
		provider.setName("test");
		provider.setBaseUrl("http://localhost");
		provider.setModel("m");

		ChatAnalysisRequest request = new ChatAnalysisRequest();
		request.setProvider(provider);
		request.setUserId("u1");
		request.setSchemaId("s1");
		request.setQuestion("各区域订单金额");
		request.setAllowResultRows(allowResultRows);
		request.setChartPlugins(Arrays.asList(new ChartPluginInfo("bar", "柱状图")));

		return request;
	}

	private static class FakeAiClient implements AiClient
	{
		private String[] planJsons = new String[] { defaultPlanJson() };

		private int planCalls = 0;

		private int streamCalls = 0;

		private String lastResultPrompt = "";

		public FakeAiClient()
		{
			super();
		}

		public FakeAiClient(String... planJsons)
		{
			super();
			this.planJsons = planJsons;
		}

		public int getPlanCalls()
		{
			return planCalls;
		}

		public void setPlanJson(String planJson)
		{
			this.planJsons = new String[] { planJson };
		}

		@Override
		public String complete(AiRequest request)
		{
			return "summary";
		}

		@Override
		public AiResponse completeWithUsage(AiRequest request)
		{
			int index = Math.min(this.planCalls, this.planJsons.length - 1);
			this.planCalls++;

			return new AiResponse(this.planJsons[index], 10, 5);
		}

		@Override
		public AiResponse streamComplete(AiRequest request, Consumer<String> onContent)
		{
			this.streamCalls++;
			this.lastResultPrompt = request.getUserPrompt();

			onContent.accept("北部金额");
			onContent.accept("100");

			return new AiResponse("北部金额100", 20, 8);
		}
	}

	private static class FakeSchemaProvider implements SchemaProvider
	{
		@Override
		public List<SimpleTable> getTables(String schemaId)
		{
			return Arrays.asList(new SimpleTable("ORDERS", "TABLE"));
		}

		@Override
		public Table getTable(String schemaId, String tableName)
		{
			return new Table("ORDERS", "TABLE",
					new Column[] { new Column("REGION", Types.VARCHAR), new Column("TOTAL", Types.DECIMAL) });
		}

		@Override
		public String getDialect(String schemaId)
		{
			return "MySQL";
		}
	}

	private static class FakeSqlExecutor implements AiSqlExecutor
	{
		private final SqlExecutionResult result;

		FakeSqlExecutor(SqlExecutionResult result)
		{
			this.result = result;
		}

		@Override
		public SqlExecutionResult execute(String userId, String schemaId, String sql, int maxRows,
				int timeoutSeconds)
		{
			return this.result;
		}
	}

	private static class RecordingListener implements ChatAnalysisListener
	{
		private boolean sqlCalled = false;

		private boolean resultCalled = false;

		private List<String> columns = new ArrayList<String>();

		@Override
		public void onSql(String sql)
		{
			this.sqlCalled = true;
		}

		@Override
		public void onResult(SqlExecutionResult result)
		{
			this.resultCalled = true;
			this.columns = result.getColumns();
		}
	}
}
