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
 * AI数据保留清理Quartz任务。
 *
 * @author datagear@163.com
 *
 */
public class AiCleanupJob implements Job
{
	private static volatile AiCleanupService cleanupService;

	public AiCleanupJob()
	{
		super();
	}

	public static AiCleanupService getCleanupService()
	{
		return cleanupService;
	}

	public static void setCleanupService(AiCleanupService cleanupService)
	{
		AiCleanupJob.cleanupService = cleanupService;
	}

	@Override
	public void execute(JobExecutionContext context) throws JobExecutionException
	{
		AiCleanupService service = cleanupService;

		if (service == null)
			throw new JobExecutionException("清理服务未初始化");

		service.cleanup();
	}
}
