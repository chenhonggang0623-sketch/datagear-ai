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
 * AI定时报表任务实体。
 *
 * @author datagear@163.com
 *
 */
public class AiReportTaskEntity extends AbstractStringIdEntity implements CreateTimeEntity
{
	private static final long serialVersionUID = 1L;

	/** 任务名称 */
	private String name;

	/** Quartz cron 表达式 */
	private String cron;

	/** 目标看板ID */
	private String dashboardId;

	/** 收件人用户ID，逗号分隔 */
	private String recipients;

	/** 是否启用 */
	private boolean enabled = true;

	/** 创建用户ID */
	private String createUserId;

	/** 创建时间 */
	private Date createTime = null;

	/** 上次执行时间 */
	private Date lastRunTime = null;

	/** 上次执行结果 */
	private String lastResult = null;

	public AiReportTaskEntity()
	{
		super();
	}

	public AiReportTaskEntity(String id)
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

	public String getCron()
	{
		return cron;
	}

	public void setCron(String cron)
	{
		this.cron = cron;
	}

	public String getDashboardId()
	{
		return dashboardId;
	}

	public void setDashboardId(String dashboardId)
	{
		this.dashboardId = dashboardId;
	}

	public String getRecipients()
	{
		return recipients;
	}

	public void setRecipients(String recipients)
	{
		this.recipients = recipients;
	}

	public boolean isEnabled()
	{
		return enabled;
	}

	public void setEnabled(boolean enabled)
	{
		this.enabled = enabled;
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

	public Date getLastRunTime()
	{
		return lastRunTime;
	}

	public void setLastRunTime(Date lastRunTime)
	{
		this.lastRunTime = lastRunTime;
	}

	public String getLastResult()
	{
		return lastResult;
	}

	public void setLastResult(String lastResult)
	{
		this.lastResult = lastResult;
	}
}
