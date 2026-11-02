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

package org.datagear.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/**
 * {@linkplain AiClientRetry}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class AiClientRetryTest
{
	@Test
	public void testRetryOnRateLimitWithRetryAfter() throws AiRequestException
	{
		List<Long> delays = new ArrayList<Long>();
		List<AiRequest> requests = new ArrayList<AiRequest>();
		AiClient client = new StubAiClient(requests, new AiRequestException("status [429]", 429, 100L), "ok");

		String result = AiClientRetry.complete(client, new AiRequest(), delays::add);

		assertEquals("ok", result);
		assertEquals(2, requests.size());
		assertEquals(1, delays.size());
		assertEquals(Long.valueOf(100L), delays.get(0));
	}

	@Test
	public void testRateLimitUsesExponentialBackoff() throws AiRequestException
	{
		List<Long> delays = new ArrayList<Long>();
		List<AiRequest> requests = new ArrayList<AiRequest>();
		AiClient client = new StubAiClient(requests, new AiRequestException("status [429]", 429, -1L), null);

		try
		{
			AiClientRetry.complete(client, new AiRequest(), delays::add);
			fail();
		}
		catch (AiRequestException e)
		{
			assertTrue(e.isRateLimited());
		}

		assertEquals(AiClientRetry.MAX_RATE_LIMIT_ATTEMPTS, requests.size());
		assertEquals(3, delays.size());
		assertEquals(Long.valueOf(5000L), delays.get(0));
		assertEquals(Long.valueOf(10000L), delays.get(1));
		assertEquals(Long.valueOf(20000L), delays.get(2));
	}

	@Test
	public void testNetworkErrorRetriesOnce() throws AiRequestException
	{
		List<Long> delays = new ArrayList<Long>();
		List<AiRequest> requests = new ArrayList<AiRequest>();
		AiClient client = new StubAiClient(requests, new AiRequestException("connect timed out"), null);

		try
		{
			AiClientRetry.complete(client, new AiRequest(), delays::add);
			fail();
		}
		catch (AiRequestException e)
		{
			assertTrue(!e.isRateLimited());
		}

		assertEquals(AiClientRetry.MAX_ATTEMPTS, requests.size());
		assertEquals(AiClientRetry.MAX_ATTEMPTS - 1, delays.size());
		assertEquals(Long.valueOf(AiClientRetry.RETRY_DELAY_MS), delays.get(0));
	}

	@Test
	public void testNonRetryableStatus() throws AiRequestException
	{
		List<Long> delays = new ArrayList<Long>();
		List<AiRequest> requests = new ArrayList<AiRequest>();
		AiClient client = new StubAiClient(requests, new AiRequestException("status [400]", 400, -1L), null);

		try
		{
			AiClientRetry.complete(client, new AiRequest(), delays::add);
			fail();
		}
		catch (AiRequestException e)
		{
			assertEquals(400, e.getStatusCode());
		}

		assertEquals(1, requests.size());
		assertTrue(delays.isEmpty());
	}

	protected static class StubAiClient implements AiClient
	{
		private final List<AiRequest> requests;

		private final AiRequestException error;

		private final String result;

		public StubAiClient(List<AiRequest> requests, AiRequestException error, String result)
		{
			super();
			this.requests = requests;
			this.error = error;
			this.result = result;
		}

		@Override
		public String complete(AiRequest request)
		{
			this.requests.add(request);

			if (this.requests.size() == 1 || this.result == null)
				throw this.error;

			return this.result;
		}
	}
}
