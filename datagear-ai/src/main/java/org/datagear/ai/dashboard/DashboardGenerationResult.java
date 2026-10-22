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

import java.io.Serializable;

/**
 * 看板生成结果。
 *
 * @author datagear@163.com
 *
 */
public class DashboardGenerationResult implements Serializable
{
	private static final long serialVersionUID = 1L;

	/** 是否成功 */
	private boolean success = false;

	/** 看板计划 */
	private DashboardPlan plan = null;

	/** 错误信息 */
	private String error = null;

	/** 是否已降级（生成失败，仅建议保留数据集） */
	private boolean degraded = false;

	public DashboardGenerationResult()
	{
		super();
	}

	public DashboardGenerationResult(DashboardPlan plan)
	{
		super();
		this.success = true;
		this.plan = plan;
	}

	public DashboardGenerationResult(String error, boolean degraded)
	{
		super();
		this.error = error;
		this.degraded = degraded;
	}

	public boolean isSuccess()
	{
		return success;
	}

	public void setSuccess(boolean success)
	{
		this.success = success;
	}

	public DashboardPlan getPlan()
	{
		return plan;
	}

	public void setPlan(DashboardPlan plan)
	{
		this.plan = plan;
	}

	public String getError()
	{
		return error;
	}

	public void setError(String error)
	{
		this.error = error;
	}

	public boolean isDegraded()
	{
		return degraded;
	}

	public void setDegraded(boolean degraded)
	{
		this.degraded = degraded;
	}
}
