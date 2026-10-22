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

/**
 * 大模型请求参数。
 *
 * @author datagear@163.com
 *
 */
public class AiRequest
{
	/** OpenAI兼容接口地址，比如：{@code https://api.example.com/v1} */
	private String baseUrl;

	/** 密钥 */
	private String apiKey;

	/** 模型标识 */
	private String model;

	/** 系统提示词 */
	private String systemPrompt;

	/** 用户提示词 */
	private String userPrompt;

	/** 超时秒数 */
	private int timeoutSeconds = 60;

	/** 最大输出token数 */
	private int maxTokens = 2048;

	public AiRequest()
	{
		super();
	}

	public AiRequest(String baseUrl, String apiKey, String model, String systemPrompt, String userPrompt)
	{
		super();
		this.baseUrl = baseUrl;
		this.apiKey = apiKey;
		this.model = model;
		this.systemPrompt = systemPrompt;
		this.userPrompt = userPrompt;
	}

	public String getBaseUrl()
	{
		return baseUrl;
	}

	public void setBaseUrl(String baseUrl)
	{
		this.baseUrl = baseUrl;
	}

	public String getApiKey()
	{
		return apiKey;
	}

	public void setApiKey(String apiKey)
	{
		this.apiKey = apiKey;
	}

	public String getModel()
	{
		return model;
	}

	public void setModel(String model)
	{
		this.model = model;
	}

	public String getSystemPrompt()
	{
		return systemPrompt;
	}

	public void setSystemPrompt(String systemPrompt)
	{
		this.systemPrompt = systemPrompt;
	}

	public String getUserPrompt()
	{
		return userPrompt;
	}

	public void setUserPrompt(String userPrompt)
	{
		this.userPrompt = userPrompt;
	}

	public int getTimeoutSeconds()
	{
		return timeoutSeconds;
	}

	public void setTimeoutSeconds(int timeoutSeconds)
	{
		this.timeoutSeconds = timeoutSeconds;
	}

	public int getMaxTokens()
	{
		return maxTokens;
	}

	public void setMaxTokens(int maxTokens)
	{
		this.maxTokens = maxTokens;
	}
}
