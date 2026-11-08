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
 * AI分析会话消息实体。
 * <p>
 * 只保存结果的列名、类型与统计信息，不保存完整结果集。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiChatMessageEntity extends AbstractStringIdEntity implements CreateTimeEntity
{
	private static final long serialVersionUID = 1L;

	/** 角色：用户 */
	public static final String ROLE_USER = "USER";

	/** 角色：助手 */
	public static final String ROLE_ASSISTANT = "ASSISTANT";

	/** 角色：系统 */
	public static final String ROLE_SYSTEM = "SYSTEM";

	/** 会话ID */
	private String sessionId;

	/** 角色 */
	private String role;

	/** 消息内容 */
	private String content;

	/** 执行的SQL */
	private String sql;

	/** 结果列与统计信息（JSON） */
	private String resultSummary;

	/** 提示词token数，-1表示未知 */
	private int promptTokens = -1;

	/** 输出token数，-1表示未知 */
	private int completionTokens = -1;

	/** 耗时（毫秒） */
	private long costMs = 0;

	/** 失败原因 */
	private String error;

	/** 计算口径，非持久化字段，读取消息时按SQL即时提取 */
	private Object lineage = null;

	/** 创建时间 */
	private Date createTime = null;

	public AiChatMessageEntity()
	{
		super();
	}

	public AiChatMessageEntity(String id)
	{
		super(id);
	}

	public String getSessionId()
	{
		return sessionId;
	}

	public void setSessionId(String sessionId)
	{
		this.sessionId = sessionId;
	}

	public String getRole()
	{
		return role;
	}

	public void setRole(String role)
	{
		this.role = role;
	}

	public String getContent()
	{
		return content;
	}

	public void setContent(String content)
	{
		this.content = content;
	}

	public String getSql()
	{
		return sql;
	}

	public void setSql(String sql)
	{
		this.sql = sql;
	}

	public String getResultSummary()
	{
		return resultSummary;
	}

	public void setResultSummary(String resultSummary)
	{
		this.resultSummary = resultSummary;
	}

	public int getPromptTokens()
	{
		return promptTokens;
	}

	public void setPromptTokens(int promptTokens)
	{
		this.promptTokens = promptTokens;
	}

	public int getCompletionTokens()
	{
		return completionTokens;
	}

	public void setCompletionTokens(int completionTokens)
	{
		this.completionTokens = completionTokens;
	}

	public long getCostMs()
	{
		return costMs;
	}

	public void setCostMs(long costMs)
	{
		this.costMs = costMs;
	}

	public String getError()
	{
		return error;
	}

	public void setError(String error)
	{
		this.error = error;
	}

	public Object getLineage()
	{
		return lineage;
	}

	public void setLineage(Object lineage)
	{
		this.lineage = lineage;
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
