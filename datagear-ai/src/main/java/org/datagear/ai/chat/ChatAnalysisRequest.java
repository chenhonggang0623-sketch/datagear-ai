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

import java.util.ArrayList;
import java.util.List;

import org.datagear.ai.dashboard.ChartPluginInfo;
import org.datagear.management.domain.AiChatMessageEntity;
import org.datagear.management.domain.AiProviderEntity;

/**
 * 分析工作台请求。
 *
 * @author datagear@163.com
 *
 */
public class ChatAnalysisRequest
{
	/** 模型配置 */
	private AiProviderEntity provider;

	/** 用户ID */
	private String userId;

	/** 数据源ID */
	private String schemaId;

	/** 本轮问题 */
	private String question;

	/** 历史消息，按时间升序 */
	private List<AiChatMessageEntity> history = new ArrayList<AiChatMessageEntity>();

	/** 是否允许发送结果行 */
	private boolean allowResultRows = false;

	/** 返回行数上限 */
	private int maxRows = 1000;

	/** 执行超时秒数 */
	private int timeoutSeconds = 30;

	/** 发送的样本行数 */
	private int sampleRows = 20;

	/** 单个值最大长度 */
	private int maxValueLength = 500;

	/** 单会话最大轮次 */
	private int maxTurns = 20;

	/** 允许的图表插件 */
	private List<ChartPluginInfo> chartPlugins = new ArrayList<ChartPluginInfo>();

	public ChatAnalysisRequest()
	{
		super();
	}

	public AiProviderEntity getProvider()
	{
		return provider;
	}

	public void setProvider(AiProviderEntity provider)
	{
		this.provider = provider;
	}

	public String getUserId()
	{
		return userId;
	}

	public void setUserId(String userId)
	{
		this.userId = userId;
	}

	public String getSchemaId()
	{
		return schemaId;
	}

	public void setSchemaId(String schemaId)
	{
		this.schemaId = schemaId;
	}

	public String getQuestion()
	{
		return question;
	}

	public void setQuestion(String question)
	{
		this.question = question;
	}

	public List<AiChatMessageEntity> getHistory()
	{
		return history;
	}

	public void setHistory(List<AiChatMessageEntity> history)
	{
		this.history = (history == null ? new ArrayList<AiChatMessageEntity>() : history);
	}

	public boolean isAllowResultRows()
	{
		return allowResultRows;
	}

	public void setAllowResultRows(boolean allowResultRows)
	{
		this.allowResultRows = allowResultRows;
	}

	public int getMaxRows()
	{
		return maxRows;
	}

	public void setMaxRows(int maxRows)
	{
		this.maxRows = maxRows;
	}

	public int getTimeoutSeconds()
	{
		return timeoutSeconds;
	}

	public void setTimeoutSeconds(int timeoutSeconds)
	{
		this.timeoutSeconds = timeoutSeconds;
	}

	public int getSampleRows()
	{
		return sampleRows;
	}

	public void setSampleRows(int sampleRows)
	{
		this.sampleRows = sampleRows;
	}

	public int getMaxValueLength()
	{
		return maxValueLength;
	}

	public void setMaxValueLength(int maxValueLength)
	{
		this.maxValueLength = maxValueLength;
	}

	public int getMaxTurns()
	{
		return maxTurns;
	}

	public void setMaxTurns(int maxTurns)
	{
		this.maxTurns = maxTurns;
	}

	public List<ChartPluginInfo> getChartPlugins()
	{
		return chartPlugins;
	}

	public void setChartPlugins(List<ChartPluginInfo> chartPlugins)
	{
		this.chartPlugins = (chartPlugins == null ? new ArrayList<ChartPluginInfo>() : chartPlugins);
	}
}
