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

package org.datagear.management.domain;

import java.util.Date;

/**
 * AI模型配置实体。
 *
 * @author datagear@163.com
 *
 */
public class AiProviderEntity extends AbstractStringIdEntity implements CreateTimeEntity
{
	private static final long serialVersionUID = 1L;

	/** 默认超时秒数 */
	public static final int DEFAULT_TIMEOUT = 60;

	/** 默认最大输出token数 */
	public static final int DEFAULT_MAX_TOKENS = 2048;

	/** 名称 */
	private String name;

	/** OpenAI兼容接口地址，比如：{@code https://api.example.com/v1} */
	private String baseUrl;

	/** 模型标识 */
	private String model;

	/** 密钥 */
	private String apiKey;

	/** 请求超时秒数 */
	private int timeout = DEFAULT_TIMEOUT;

	/** 最大输出token数 */
	private int maxTokens = DEFAULT_MAX_TOKENS;

	/** 是否启用 */
	private boolean enabled = true;

	/** 是否在提示词中发送字段统计信息 */
	private boolean sampleStats = false;

	/** 是否允许向模型发送查询结果行 */
	private boolean sendResultRows = false;

	/** 每用户每日token配额，0表示不限制 */
	private int dailyTokenQuota = 0;

	/** 创建用户ID */
	private String createUserId;

	/** 创建时间 */
	private Date createTime = null;

	public AiProviderEntity()
	{
		super();
	}

	public AiProviderEntity(String id)
	{
		super(id);
	}

	public String getName()
	{
		return name;
	}

	public void setName(String name)
	{
		this.name = name;
	}

	public String getBaseUrl()
	{
		return baseUrl;
	}

	public void setBaseUrl(String baseUrl)
	{
		this.baseUrl = baseUrl;
	}

	public String getModel()
	{
		return model;
	}

	public void setModel(String model)
	{
		this.model = model;
	}

	public String getApiKey()
	{
		return apiKey;
	}

	public void setApiKey(String apiKey)
	{
		this.apiKey = apiKey;
	}

	public int getTimeout()
	{
		return timeout;
	}

	public void setTimeout(int timeout)
	{
		this.timeout = timeout;
	}

	public int getMaxTokens()
	{
		return maxTokens;
	}

	public void setMaxTokens(int maxTokens)
	{
		this.maxTokens = maxTokens;
	}

	public boolean isEnabled()
	{
		return enabled;
	}

	public void setEnabled(boolean enabled)
	{
		this.enabled = enabled;
	}

	public boolean isSampleStats()
	{
		return sampleStats;
	}

	public void setSampleStats(boolean sampleStats)
	{
		this.sampleStats = sampleStats;
	}

	public boolean isSendResultRows()
	{
		return sendResultRows;
	}

	public void setSendResultRows(boolean sendResultRows)
	{
		this.sendResultRows = sendResultRows;
	}

	public int getDailyTokenQuota()
	{
		return dailyTokenQuota;
	}

	public void setDailyTokenQuota(int dailyTokenQuota)
	{
		this.dailyTokenQuota = dailyTokenQuota;
	}

	public String getCreateUserId()
	{
		return createUserId;
	}

	public void setCreateUserId(String createUserId)
	{
		this.createUserId = createUserId;
	}

	@Override
	public Date getCreateTime()
	{
		return createTime;
	}

	@Override
	public void setCreateTime(Date createTime)
	{
		this.createTime = createTime;
	}
}
