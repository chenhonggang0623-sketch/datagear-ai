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

package org.datagear.ai.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.datagear.ai.AiRequest;
import org.datagear.ai.AiRequestException;
import org.datagear.ai.AiResponse;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

/**
 * {@linkplain OpenAiCompatibleClient}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class OpenAiCompatibleClientTest
{
	private HttpServer server;

	private int port;

	private volatile String requestBody;

	private volatile String authorization;

	private volatile String requestUri;

	private volatile int responseStatus = 200;

	private volatile String responseBody = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"SELECT 1\"}}]}";

	private volatile String retryAfter = null;

	@Before
	public void setUp() throws IOException
	{
		this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		this.port = this.server.getAddress().getPort();

		this.server.createContext("/", new HttpHandler()
		{
			@Override
			public void handle(HttpExchange exchange) throws IOException
			{
				requestUri = exchange.getRequestURI().toString();
				authorization = exchange.getRequestHeaders().getFirst("Authorization");
				requestBody = read(exchange.getRequestBody());

				byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);

				if (retryAfter != null)
					exchange.getResponseHeaders().set("Retry-After", retryAfter);

				exchange.sendResponseHeaders(responseStatus, bytes.length);

				OutputStream out = exchange.getResponseBody();
				out.write(bytes);
				out.close();
			}
		});

		this.server.start();
	}

	@After
	public void tearDown()
	{
		if (this.server != null)
			this.server.stop(0);
	}

	@Test
	public void testComplete() throws Exception
	{
		OpenAiCompatibleClient client = new OpenAiCompatibleClient();

		AiRequest request = new AiRequest("http://127.0.0.1:" + this.port + "/v1/", "sk-test", "test-model",
				"system prompt", "user prompt");
		request.setMaxTokens(512);

		String content = client.complete(request);

		assertEquals("SELECT 1", content);
		assertEquals("/v1/chat/completions", this.requestUri);
		assertEquals("Bearer sk-test", this.authorization);
		assertTrue(this.requestBody.contains("\"model\":\"test-model\""));
		assertTrue(this.requestBody.contains("\"max_tokens\":512"));
		assertTrue(this.requestBody.contains("\"role\":\"system\""));
		assertTrue(this.requestBody.contains("\"role\":\"user\""));
		assertTrue(this.requestBody.contains("user prompt"));
	}

	@Test
	public void testCompleteWithCompletionsPath() throws Exception
	{
		OpenAiCompatibleClient client = new OpenAiCompatibleClient();

		AiRequest request = new AiRequest("http://127.0.0.1:" + this.port + "/chat/completions", null, "m", null,
				"hello");

		assertEquals("SELECT 1", client.complete(request));
		assertEquals("/chat/completions", this.requestUri);
		assertEquals(null, this.authorization);
		assertTrue(!this.requestBody.contains("\"role\":\"system\""));
	}

	@Test
	public void testErrorStatus() throws Exception
	{
		this.responseStatus = 500;
		this.responseBody = "{\"error\":\"boom\"}";

		OpenAiCompatibleClient client = new OpenAiCompatibleClient();

		try
		{
			client.complete(new AiRequest("http://127.0.0.1:" + this.port + "/v1", null, "m", null, "hi"));
			fail("expected AiRequestException");
		}
		catch (AiRequestException e)
		{
			assertTrue(e.getMessage().contains("500"));
			assertTrue(e.getMessage().contains("boom"));
		}
	}

	@Test
	public void testRateLimitStatus() throws Exception
	{
		this.responseStatus = 429;
		this.responseBody = "{\"error\":\"rate limited\"}";
		this.retryAfter = "2";

		OpenAiCompatibleClient client = new OpenAiCompatibleClient();

		try
		{
			client.complete(new AiRequest("http://127.0.0.1:" + this.port + "/v1", null, "m", null, "hi"));
			fail("expected AiRequestException");
		}
		catch (AiRequestException e)
		{
			assertTrue(e.isRateLimited());
			assertEquals(429, e.getStatusCode());
			assertEquals(2000L, e.getRetryAfterMs());
		}
	}

	@Test
	public void testCompleteWithUsage() throws Exception
	{
		this.responseBody = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"ok\"}}],"
				+ "\"usage\":{\"prompt_tokens\":11,\"completion_tokens\":7}}";

		OpenAiCompatibleClient client = new OpenAiCompatibleClient();
		AiResponse response = client
				.completeWithUsage(new AiRequest("http://127.0.0.1:" + this.port + "/v1", null, "m", null, "hi"));

		assertEquals("ok", response.getContent());
		assertEquals(11, response.getPromptTokens());
		assertEquals(7, response.getCompletionTokens());
		assertEquals(18, response.getTotalTokens());
	}

	@Test
	public void testStreamComplete() throws Exception
	{
		this.responseBody = "data: {\"choices\":[{\"delta\":{\"content\":\"你\"}}]}\n\n"
				+ "data: {\"choices\":[{\"delta\":{\"content\":\"好\"}}]}\n\n"
				+ "data: {\"choices\":[],\"usage\":{\"prompt_tokens\":3,\"completion_tokens\":2}}\n\n"
				+ "data: [DONE]\n\n";

		final StringBuilder streamed = new StringBuilder();
		OpenAiCompatibleClient client = new OpenAiCompatibleClient();
		AiResponse response = client.streamComplete(
				new AiRequest("http://127.0.0.1:" + this.port + "/v1", null, "m", null, "hi"),
				delta -> streamed.append(delta));

		assertEquals("你好", response.getContent());
		assertEquals("你好", streamed.toString());
		assertEquals(3, response.getPromptTokens());
		assertEquals(2, response.getCompletionTokens());
		assertTrue(this.requestBody.contains("\"stream\":true"));
		assertTrue(this.requestBody.contains("\"include_usage\":true"));
	}

	@Test
	public void testStreamFallbackForNonSseResponse() throws Exception
	{
		final StringBuilder streamed = new StringBuilder();
		OpenAiCompatibleClient client = new OpenAiCompatibleClient();
		AiResponse response = client.streamComplete(
				new AiRequest("http://127.0.0.1:" + this.port + "/v1", null, "m", null, "hi"),
				delta -> streamed.append(delta));

		assertEquals("SELECT 1", response.getContent());
		assertEquals("SELECT 1", streamed.toString());
	}

	@Test
	public void testInvalidResponse() throws Exception
	{
		this.responseBody = "{}";

		OpenAiCompatibleClient client = new OpenAiCompatibleClient();

		try
		{
			client.complete(new AiRequest("http://127.0.0.1:" + this.port + "/v1", null, "m", null, "hi"));
			fail("expected AiRequestException");
		}
		catch (AiRequestException e)
		{
			assertTrue(e.getMessage().contains("choices"));
		}
	}

	protected static String read(InputStream in) throws IOException
	{
		ByteArrayOutputStream out = new ByteArrayOutputStream();

		try
		{
			byte[] buffer = new byte[4096];
			int count;

			while ((count = in.read(buffer)) > -1)
				out.write(buffer, 0, count);
		}
		finally
		{
			in.close();
		}

		return new String(out.toByteArray(), StandardCharsets.UTF_8);
	}
}
