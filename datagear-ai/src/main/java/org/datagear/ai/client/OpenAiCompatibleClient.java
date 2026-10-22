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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiRequest;
import org.datagear.ai.AiRequestException;
import org.datagear.analysis.support.JsonSupport;
import org.datagear.util.StringUtil;

/**
 * OpenAI兼容协议客户端。
 * <p>
 * 调用{@code POST {baseUrl}/chat/completions}，返回{@code choices[0].message.content}。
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
		if (StringUtil.isEmpty(request.getBaseUrl()))
			throw new AiRequestException("AI base URL is required");

		if (StringUtil.isEmpty(request.getModel()))
			throw new AiRequestException("AI model is required");

		String url = buildCompletionsUrl(request.getBaseUrl());

		HttpURLConnection connection = null;

		try
		{
			connection = (HttpURLConnection) new URL(url).openConnection();
			connection.setRequestMethod("POST");
			connection.setConnectTimeout(this.connectTimeout);
			connection.setReadTimeout(request.getTimeoutSeconds() * 1000);
			connection.setDoOutput(true);
			connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

			if (!StringUtil.isEmpty(request.getApiKey()))
				connection.setRequestProperty("Authorization", "Bearer " + request.getApiKey());

			byte[] requestBody = buildRequestBody(request).getBytes(StandardCharsets.UTF_8);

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
				throw new AiRequestException(
						"AI request failed, status [" + status + "], response: " + abbreviate(errorBody));
			}

			String responseBody = readBody(connection.getInputStream());

			return parseContent(responseBody);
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

	protected String buildRequestBody(AiRequest request) throws AiRequestException
	{
		Map<String, Object> body = new LinkedHashMap<String, Object>();

		body.put("model", request.getModel());
		body.put("max_tokens", request.getMaxTokens());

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
	protected String parseContent(String responseBody) throws AiRequestException
	{
		Map<String, Object> response;

		try
		{
			response = JsonSupport.parse(responseBody, Map.class);
		}
		catch (IOException e)
		{
			throw new AiRequestException("Parse AI response failed: " + e.getMessage(), e);
		}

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

		return String.valueOf(contentObj);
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
