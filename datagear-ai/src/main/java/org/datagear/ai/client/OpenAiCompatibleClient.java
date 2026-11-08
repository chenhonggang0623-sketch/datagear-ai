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

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiRequest;
import org.datagear.ai.AiRequestException;
import org.datagear.ai.AiResponse;
import org.datagear.analysis.support.JsonSupport;
import org.datagear.util.StringUtil;

/**
 * OpenAI兼容协议客户端。
 * <p>
 * 调用{@code POST {baseUrl}/chat/completions}，返回{@code choices[0].message.content}。
 * 支持非流式与SSE流式两种模式。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class OpenAiCompatibleClient implements AiClient
{
	/** 默认接口路径 */
	public static final String DEFAULT_COMPLETIONS_PATH = "/chat/completions";

	/** 错误响应体保留的最大长度 */
	public static final int ERROR_BODY_MAX_LENGTH = 500;

	/** SSE流原始数据保留的最大长度，超出后丢弃，仅用于非SSE响应回退解析 */
	public static final int SSE_RAW_MAX_LENGTH = 1024 * 1024;

	/** SSE数据行前缀 */
	protected static final String SSE_DATA_PREFIX = "data:";

	/** SSE结束标记 */
	protected static final String SSE_DONE = "[DONE]";

	/** 连接超时（毫秒） */
	private int connectTimeout = 10000;

	public OpenAiCompatibleClient()
	{
		super();
	}

	public OpenAiCompatibleClient(int connectTimeout)
	{
		super();
		this.connectTimeout = connectTimeout;
	}

	public int getConnectTimeout()
	{
		return connectTimeout;
	}

	public void setConnectTimeout(int connectTimeout)
	{
		this.connectTimeout = connectTimeout;
	}

	@Override
	public String complete(AiRequest request) throws AiRequestException
	{
		return completeWithUsage(request).getContent();
	}

	@Override
	public AiResponse completeWithUsage(AiRequest request) throws AiRequestException
	{
		String responseBody = send(request, false, false);

		return parseResponse(responseBody);
	}

	@Override
	public AiResponse streamComplete(AiRequest request, Consumer<String> onContent) throws AiRequestException
	{
		try
		{
			return sendStream(request, onContent);
		}
		catch (AiRequestException e)
		{
			// 部分兼容接口不支持stream_options或流式响应，回落到非流式
			AiResponse response = completeWithUsage(request);

			if (onContent != null && response.getContent() != null && !response.getContent().isEmpty())
				onContent.accept(response.getContent());

			return response;
		}
	}

	/**
	 * 发送请求并返回响应体。
	 *
	 * @param request
	 * @param stream
	 * @param includeUsage
	 * @return
	 * @throws AiRequestException
	 */
	protected String send(AiRequest request, boolean stream, boolean includeUsage) throws AiRequestException
	{
		HttpURLConnection connection = null;

		try
		{
			connection = openConnection(request);

			byte[] requestBody = buildRequestBody(request, stream, includeUsage)
					.getBytes(StandardCharsets.UTF_8);

			OutputStream out = connection.getOutputStream();

			try
			{
				out.write(requestBody);
				out.flush();
			}
			finally
			{
				out.close();
			}

			int status = connection.getResponseCode();

			if (status < 200 || status >= 300)
			{
				String errorBody = readBody(connection.getErrorStream());
				throwStatusException(connection, status, errorBody);
			}

			return readBody(connection.getInputStream());
		}
		catch (AiRequestException e)
		{
			throw e;
		}
		catch (IOException e)
		{
			throw new AiRequestException("AI request failed: " + e.getMessage(), e);
		}
		finally
		{
			if (connection != null)
				connection.disconnect();
		}
	}

	/**
	 * 流式发送请求，逐段回调文本。
	 *
	 * @param request
	 * @param onContent
	 * @return
	 * @throws AiRequestException
	 */
	protected AiResponse sendStream(AiRequest request, Consumer<String> onContent) throws AiRequestException
	{
		HttpURLConnection connection = null;

		try
		{
			connection = openConnection(request);

			byte[] requestBody = buildRequestBody(request, true, true).getBytes(StandardCharsets.UTF_8);

			OutputStream out = connection.getOutputStream();

			try
			{
				out.write(requestBody);
				out.flush();
			}
			finally
			{
				out.close();
			}

			int status = connection.getResponseCode();

			if (status < 200 || status >= 300)
			{
				String errorBody = readBody(connection.getErrorStream());
				throwStatusException(connection, status, errorBody);
			}

			return readStream(connection.getInputStream(), request, onContent);
		}
		catch (AiRequestException e)
		{
			throw e;
		}
		catch (IOException e)
		{
			throw new AiRequestException("AI request failed: " + e.getMessage(), e);
		}
		finally
		{
			if (connection != null)
				connection.disconnect();
		}
	}

	/**
	 * 抛出包含HTTP状态码与重试等待时间的异常。
	 *
	 * @param connection
	 * @param status
	 * @param errorBody
	 * @throws AiRequestException
	 */
	protected void throwStatusException(HttpURLConnection connection, int status, String errorBody)
			throws AiRequestException
	{
		throw new AiRequestException(
				"AI request failed, status [" + status + "], response: " + abbreviate(errorBody), status,
				parseRetryAfter(connection.getHeaderField("Retry-After")));
	}

	/**
	 * 解析{@code Retry-After}响应头，仅支持秒数格式。
	 *
	 * @param value
	 * @return 无法解析时返回{@link AiRequestException#UNKNOWN_RETRY_AFTER_MS}
	 */
	protected long parseRetryAfter(String value)
	{
		if (StringUtil.isEmpty(value))
			return AiRequestException.UNKNOWN_RETRY_AFTER_MS;

		try
		{
			long seconds = Long.parseLong(value.trim());

			return (seconds <= 0 ? AiRequestException.UNKNOWN_RETRY_AFTER_MS : seconds * 1000L);
		}
		catch (NumberFormatException e)
		{
			return AiRequestException.UNKNOWN_RETRY_AFTER_MS;
		}
	}

	protected HttpURLConnection openConnection(AiRequest request) throws IOException, AiRequestException
	{
		if (StringUtil.isEmpty(request.getBaseUrl()))
			throw new AiRequestException("AI base URL is required");

		if (StringUtil.isEmpty(request.getModel()))
			throw new AiRequestException("AI model is required");

		String url = buildCompletionsUrl(request.getBaseUrl());

		HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
		connection.setRequestMethod("POST");
		connection.setConnectTimeout(this.connectTimeout);
		connection.setReadTimeout(request.getTimeoutSeconds() * 1000);
		connection.setDoOutput(true);
		connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

		if (!StringUtil.isEmpty(request.getApiKey()))
			connection.setRequestProperty("Authorization", "Bearer " + request.getApiKey());

		return connection;
	}

	/**
	 * 读取SSE流。
	 *
	 * @param in
	 * @param onContent
	 * @return
	 * @throws IOException
	 */
	protected AiResponse readStream(InputStream in, AiRequest request, Consumer<String> onContent) throws IOException
	{
		StringBuilder content = new StringBuilder();
		StringBuilder raw = new StringBuilder();
		int promptTokens = -1;
		int completionTokens = -1;
		int dataCount = 0;

		BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));

		try
		{
			String line;

			while ((line = reader.readLine()) != null)
			{
				if (raw.length() < SSE_RAW_MAX_LENGTH)
					raw.append(line).append('\n');

				if (!line.startsWith(SSE_DATA_PREFIX))
					continue;

				String data = line.substring(SSE_DATA_PREFIX.length()).trim();

				if (data.isEmpty())
					continue;

				if (SSE_DONE.equals(data))
					break;

				dataCount++;

				Map<String, Object> chunk = parseJsonMap(data);

				if (chunk == null)
					continue;

				String delta = readDeltaContent(chunk);

				if (delta != null && !delta.isEmpty())
				{
					content.append(delta);

					if (onContent != null)
						onContent.accept(delta);
				}

				int[] usage = readUsage(chunk);

				if (usage != null)
				{
					promptTokens = usage[0];
					completionTokens = usage[1];
				}
			}
		}
		finally
		{
			reader.close();
		}

		// 没有收到任何SSE数据行，按普通JSON响应处理
		if (dataCount == 0)
		{
			AiResponse response = parseResponse(raw.toString());

			if (onContent != null && response.getContent() != null && !response.getContent().isEmpty())
				onContent.accept(response.getContent());

			return response;
		}

		// 兼容接口未返回usage时按字符数估算，保证配额可用
		if (promptTokens < 0)
			promptTokens = estimateTokens(request.getSystemPrompt()) + estimateTokens(request.getUserPrompt());

		if (completionTokens < 0)
			completionTokens = estimateTokens(content.toString());

		return new AiResponse(content.toString(), promptTokens, completionTokens);
	}

	protected int estimateTokens(String text)
	{
		if (text == null || text.isEmpty())
			return 0;

		return Math.max(1, text.length() / 4);
	}

	/**
	 * 构造请求地址。
	 * <p>
	 * {@code baseUrl} 已包含 {@code /chat/completions} 时原样使用，否则追加默认路径。
	 * </p>
	 *
	 * @param baseUrl
	 * @return
	 */
	protected String buildCompletionsUrl(String baseUrl)
	{
		String url = baseUrl.trim();

		while (url.endsWith("/"))
			url = url.substring(0, url.length() - 1);

		if (url.endsWith(DEFAULT_COMPLETIONS_PATH))
			return url;

		return url + DEFAULT_COMPLETIONS_PATH;
	}

	protected String buildRequestBody(AiRequest request, boolean stream, boolean includeUsage)
			throws AiRequestException
	{
		Map<String, Object> body = new LinkedHashMap<String, Object>();

		body.put("model", request.getModel());
		body.put("max_tokens", request.getMaxTokens());

		if (stream)
		{
			body.put("stream", true);

			if (includeUsage)
			{
				Map<String, Object> streamOptions = new LinkedHashMap<String, Object>();
				streamOptions.put("include_usage", true);
				body.put("stream_options", streamOptions);
			}
		}

		List<Map<String, String>> messages = new ArrayList<Map<String, String>>();

		if (!StringUtil.isEmpty(request.getSystemPrompt()))
			messages.add(message("system", request.getSystemPrompt()));

		messages.add(message("user", request.getUserPrompt()));

		body.put("messages", messages);

		try
		{
			return JsonSupport.generate(body);
		}
		catch (IOException e)
		{
			throw new AiRequestException("Build AI request body failed: " + e.getMessage(), e);
		}
	}

	protected Map<String, String> message(String role, String content)
	{
		Map<String, String> message = new LinkedHashMap<String, String>();
		message.put("role", role);
		message.put("content", content);

		return message;
	}

	@SuppressWarnings("unchecked")
	protected AiResponse parseResponse(String responseBody) throws AiRequestException
	{
		Map<String, Object> response = parseJsonMap(responseBody);

		if (response == null)
			throw new AiRequestException("Parse AI response failed: empty response");

		Object choicesObj = response.get("choices");

		if (!(choicesObj instanceof List) || ((List<?>) choicesObj).isEmpty())
			throw new AiRequestException("AI response has no choices");

		Object firstObj = ((List<?>) choicesObj).get(0);

		if (!(firstObj instanceof Map))
			throw new AiRequestException("AI response choice format invalid");

		Object messageObj = ((Map<String, Object>) firstObj).get("message");

		if (!(messageObj instanceof Map))
			throw new AiRequestException("AI response message format invalid");

		Object contentObj = ((Map<String, Object>) messageObj).get("content");

		if (contentObj == null)
			throw new AiRequestException("AI response content is empty");

		AiResponse aiResponse = new AiResponse(String.valueOf(contentObj));
		int[] usage = readUsage(response);

		if (usage != null)
		{
			aiResponse.setPromptTokens(usage[0]);
			aiResponse.setCompletionTokens(usage[1]);
		}

		return aiResponse;
	}

	@SuppressWarnings("unchecked")
	protected String readDeltaContent(Map<String, Object> chunk)
	{
		Object choicesObj = chunk.get("choices");

		if (!(choicesObj instanceof List) || ((List<?>) choicesObj).isEmpty())
			return null;

		Object firstObj = ((List<?>) choicesObj).get(0);

		if (!(firstObj instanceof Map))
			return null;

		Object deltaObj = ((Map<String, Object>) firstObj).get("delta");

		if (!(deltaObj instanceof Map))
			return null;

		Object contentObj = ((Map<String, Object>) deltaObj).get("content");

		return (contentObj == null ? null : String.valueOf(contentObj));
	}

	@SuppressWarnings("unchecked")
	protected int[] readUsage(Map<String, Object> response)
	{
		if (response == null)
			return null;

		Object usageObj = response.get("usage");

		if (!(usageObj instanceof Map))
			return null;

		Map<String, Object> usage = (Map<String, Object>) usageObj;
		Integer promptTokens = toInteger(usage.get("prompt_tokens"));
		Integer completionTokens = toInteger(usage.get("completion_tokens"));

		if (promptTokens == null || completionTokens == null)
			return null;

		return new int[] { promptTokens, completionTokens };
	}

	protected Integer toInteger(Object value)
	{
		if (value instanceof Number)
			return ((Number) value).intValue();

		return null;
	}

	@SuppressWarnings("unchecked")
	protected Map<String, Object> parseJsonMap(String text)
	{
		if (StringUtil.isEmpty(text))
			return null;

		try
		{
			return JsonSupport.parse(text, Map.class);
		}
		catch (IOException e)
		{
			return null;
		}
	}

	protected String readBody(InputStream in) throws IOException
	{
		if (in == null)
			return "";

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

	protected String abbreviate(String text)
	{
		if (text == null)
			return "";

		if (text.length() <= ERROR_BODY_MAX_LENGTH)
			return text;

		return text.substring(0, ERROR_BODY_MAX_LENGTH) + "...";
	}
}
