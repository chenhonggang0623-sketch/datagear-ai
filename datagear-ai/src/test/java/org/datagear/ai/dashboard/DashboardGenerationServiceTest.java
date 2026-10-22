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

package org.datagear.ai.dashboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiRequest;
import org.datagear.ai.sql.SlidingWindowRateLimiter;
import org.datagear.management.domain.AiProviderEntity;
import org.junit.Test;

/**
 * {@linkplain DashboardGenerationService}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class DashboardGenerationServiceTest
{
	protected static final List<ChartPluginInfo> PLUGINS = Arrays.asList(
			new ChartPluginInfo("org.datagear.v2.bar", "基本柱状图"),
			new ChartPluginInfo("org.datagear.v2.pie", "基本饼图"));

	protected static final List<String> FIELDS = Arrays.asList("CUSTOMER_NAME", "TOTAL");

	protected static String validJson()
	{
		return "{\"title\":\"订单看板\",\"gridColumns\":12,\"charts\":["
				+ "{\"title\":\"客户订单金额\",\"pluginId\":\"org.datagear.v2.bar\",\"fields\":[\"CUSTOMER_NAME\",\"TOTAL\"],"
				+ "\"config\":{},\"row\":0,\"col\":0,\"rowSpan\":1,\"colSpan\":12}]}";
	}

	protected static String invalidPluginJson()
	{
		return validJson().replace("org.datagear.v2.bar", "org.datagear.v2.bad");
	}

	@Test
	public void testGenerateSuccess()
	{
		StubAiClient client = new StubAiClient(validJson());
		DashboardGenerationService service = new DashboardGenerationService(client);

		DashboardGenerationResult result = service.generate(provider(), "u1", "按客户看订单金额", "### T_ORDER",
				FIELDS, PLUGINS);

		assertTrue(result.isSuccess());
		assertFalse(result.isDegraded());
		assertNotNull(result.getPlan());
		assertEquals(1, client.getCallCount());
		assertTrue(client.getLastRequest().getUserPrompt().contains("org.datagear.v2.bar"));
		assertTrue(client.getLastRequest().getUserPrompt().contains("CUSTOMER_NAME, TOTAL"));
	}

	@Test
	public void testGenerateRetryOnce()
	{
		StubAiClient client = new StubAiClient(invalidPluginJson(), validJson());
		DashboardGenerationService service = new DashboardGenerationService(client);

		DashboardGenerationResult result = service.generate(provider(), "u1", "按客户看订单金额", null, FIELDS, PLUGINS);

		assertTrue(result.isSuccess());
		assertEquals(2, client.getCallCount());
		assertTrue(client.getLastRequest().getUserPrompt().contains("未通过校验"));
		assertTrue(client.getLastRequest().getUserPrompt().contains("不可用"));
	}

	@Test
	public void testGenerateDegraded()
	{
		StubAiClient client = new StubAiClient(invalidPluginJson(), "not json");
		DashboardGenerationService service = new DashboardGenerationService(client);

		DashboardGenerationResult result = service.generate(provider(), "u1", "按客户看订单金额", null, FIELDS, PLUGINS);

		assertFalse(result.isSuccess());
		assertTrue(result.isDegraded());
		assertTrue(result.getError().contains("看板生成失败"));
		assertEquals(2, client.getCallCount());
	}

	@Test
	public void testNoPlugins()
	{
		StubAiClient client = new StubAiClient(validJson());
		DashboardGenerationService service = new DashboardGenerationService(client);

		DashboardGenerationResult result = service.generate(provider(), "u1", "需求", null, FIELDS,
				Arrays.asList());

		assertFalse(result.isSuccess());
		assertEquals(0, client.getCallCount());
	}

	@Test
	public void testRateLimit()
	{
		StubAiClient client = new StubAiClient(validJson());
		DashboardGenerationService service = new DashboardGenerationService(client);
		service.setRateLimiter(new SlidingWindowRateLimiter(2));

		assertTrue(service.generate(provider(), "u1", "需求", null, FIELDS, PLUGINS).isSuccess());
		assertTrue(service.generate(provider(), "u1", "需求", null, FIELDS, PLUGINS).isSuccess());

		DashboardGenerationResult rejected = service.generate(provider(), "u1", "需求", null, FIELDS, PLUGINS);

		assertFalse(rejected.isSuccess());
		assertTrue(rejected.getError().contains("频繁"));
		assertEquals(2, client.getCallCount());
	}

	protected AiProviderEntity provider()
	{
		AiProviderEntity provider = new AiProviderEntity("p1");
		provider.setBaseUrl("http://localhost/v1");
		provider.setModel("test-model");
		provider.setTimeout(30);
		provider.setMaxTokens(1024);

		return provider;
	}

	protected static class StubAiClient implements AiClient
	{
		private final List<String> outputs;

		private int callCount = 0;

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

		public AiRequest getLastRequest()
		{
			return lastRequest;
		}

		@Override
		public String complete(AiRequest request)
		{
			this.lastRequest = request;
			this.callCount++;

			int index = this.callCount - 1;

			if (index >= this.outputs.size())
				index = this.outputs.size() - 1;

			return this.outputs.get(index);
		}
	}
}
