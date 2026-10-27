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

import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.TriggerKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

/**
 * AI数据保留清理调度器。
 * <p>
 * 每天凌晨执行一次，与定时报表共用 Quartz 调度器。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiCleanupScheduler implements ApplicationRunner
{
	private static final Logger logger = LoggerFactory.getLogger(AiCleanupScheduler.class);

	public static final String JOB_NAME = "ai-cleanup-job";

	public static final String TRIGGER_NAME = "ai-cleanup-trigger";

	/** 每天凌晨 */
	public static final String CRON = "0 0 0 * * ?";

	private Scheduler scheduler;

	private AiCleanupService cleanupService;

	public AiCleanupScheduler()
	{
		super();
	}

	public AiCleanupScheduler(Scheduler scheduler, AiCleanupService cleanupService)
	{
		super();
		this.scheduler = scheduler;
		this.cleanupService = cleanupService;

		AiCleanupJob.setCleanupService(cleanupService);
	}

	public Scheduler getScheduler()
	{
		return scheduler;
	}

	public void setScheduler(Scheduler scheduler)
	{
		this.scheduler = scheduler;
	}

	public AiCleanupService getCleanupService()
	{
		return cleanupService;
	}

	public void setCleanupService(AiCleanupService cleanupService)
	{
		this.cleanupService = cleanupService;
		AiCleanupJob.setCleanupService(cleanupService);
	}

	@Override
	public void run(ApplicationArguments args)
	{
		AiCleanupJob.setCleanupService(this.cleanupService);

		try
		{
			JobKey jobKey = new JobKey(JOB_NAME);
			TriggerKey triggerKey = new TriggerKey(TRIGGER_NAME);

			if (this.scheduler.checkExists(jobKey))
				this.scheduler.deleteJob(jobKey);

			JobDetail job = JobBuilder.newJob(AiCleanupJob.class).withIdentity(jobKey).build();

			Trigger trigger = TriggerBuilder.newTrigger().withIdentity(triggerKey)
					.withSchedule(CronScheduleBuilder.cronSchedule(CRON)
							.withMisfireHandlingInstructionDoNothing())
					.build();

			this.scheduler.scheduleJob(job, trigger);
		}
		catch (Exception e)
		{
			logger.warn("Schedule AI cleanup job failed", e);
		}
	}
}
