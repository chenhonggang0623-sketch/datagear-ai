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

package org.datagear.web.ai;

import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

/**
 * AI定时报表Quartz任务。
 * <p>
 * Quartz 创建任务实例时不保证由 Spring 注入依赖，因此通过静态持有者取得执行服务。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiReportTaskJob implements Job
{
	public static final String DATA_TASK_ID = "taskId";

	private static volatile AiReportExecutionService executionService;

	public AiReportTaskJob()
	{
		super();
	}

	public static AiReportExecutionService getExecutionService()
	{
		return executionService;
	}

	public static void setExecutionService(AiReportExecutionService executionService)
	{
		AiReportTaskJob.executionService = executionService;
	}

	@Override
	public void execute(JobExecutionContext context) throws JobExecutionException
	{
		String taskId = context.getMergedJobDataMap().getString(DATA_TASK_ID);

		if (taskId == null)
			return;

		AiReportExecutionService service = executionService;

		if (service == null)
			throw new JobExecutionException("报表执行服务未初始化");

		service.execute(taskId);
	}
}
