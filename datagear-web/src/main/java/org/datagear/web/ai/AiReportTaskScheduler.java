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

import java.util.List;

import org.datagear.management.domain.AiReportTaskEntity;
import org.datagear.management.service.AiReportTaskService;
import org.datagear.util.StringUtil;
import org.quartz.CronExpression;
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
 * AI定时报表调度器。
 * <p>
 * 使用已有 Quartz 做进程内 cron 调度，启动时加载全部启用任务。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiReportTaskScheduler implements ApplicationRunner
{
	private static final Logger logger = LoggerFactory.getLogger(AiReportTaskScheduler.class);

	/** 任务名前缀 */
	public static final String JOB_NAME_PREFIX = "ai-report-task-";

	/** 触发器名前缀 */
	public static final String TRIGGER_NAME_PREFIX = "ai-report-trigger-";

	private Scheduler scheduler;

	private AiReportTaskService reportTaskService;

	private AiReportExecutionService executionService;

	public AiReportTaskScheduler()
	{
		super();
	}

	public AiReportTaskScheduler(Scheduler scheduler, AiReportTaskService reportTaskService,
			AiReportExecutionService executionService)
	{
		super();
		this.scheduler = scheduler;
		this.reportTaskService = reportTaskService;
		this.executionService = executionService;

		AiReportTaskJob.setExecutionService(executionService);
	}

	public Scheduler getScheduler()
	{
		return scheduler;
	}

	public void setScheduler(Scheduler scheduler)
	{
		this.scheduler = scheduler;
	}

	public AiReportTaskService getReportTaskService()
	{
		return reportTaskService;
	}

	public void setReportTaskService(AiReportTaskService reportTaskService)
	{
		this.reportTaskService = reportTaskService;
	}

	public AiReportExecutionService getExecutionService()
	{
		return executionService;
	}

	public void setExecutionService(AiReportExecutionService executionService)
	{
		this.executionService = executionService;
		AiReportTaskJob.setExecutionService(executionService);
	}

	@Override
	public void run(ApplicationArguments args)
	{
		AiReportTaskJob.setExecutionService(this.executionService);

		try
		{
			List<AiReportTaskEntity> tasks = this.reportTaskService.getEnabledTasks();

			for (AiReportTaskEntity task : tasks)
			{
				try
				{
					schedule(task);
				}
				catch (Exception e)
				{
					logger.warn("Schedule AI report task [{}] failed", task.getId(), e);
				}
			}
		}
		catch (Exception e)
		{
			logger.warn("Load AI report tasks failed", e);
		}
	}

	/**
	 * 注册或更新任务调度。
	 *
	 * @param task
	 * @throws Exception
	 */
	public void schedule(AiReportTaskEntity task) throws Exception
	{
		if (!task.isEnabled())
		{
			unschedule(task.getId());
			return;
		}

		if (StringUtil.isEmpty(task.getCron()) || !CronExpression.isValidExpression(task.getCron()))
			throw new IllegalArgumentException("无效的cron表达式：" + task.getCron());

		JobKey jobKey = buildJobKey(task.getId());
		TriggerKey triggerKey = buildTriggerKey(task.getId());

		if (this.scheduler.checkExists(jobKey))
			this.scheduler.deleteJob(jobKey);

		JobDetail job = JobBuilder.newJob(AiReportTaskJob.class).withIdentity(jobKey)
				.usingJobData(AiReportTaskJob.DATA_TASK_ID, task.getId()).build();

		Trigger trigger = TriggerBuilder.newTrigger().withIdentity(triggerKey)
				.withSchedule(CronScheduleBuilder.cronSchedule(task.getCron())
						.withMisfireHandlingInstructionDoNothing())
				.build();

		this.scheduler.scheduleJob(job, trigger);
	}

	/**
	 * 取消任务调度。
	 *
	 * @param taskId
	 */
	public void unschedule(String taskId)
	{
		try
		{
			JobKey jobKey = buildJobKey(taskId);

			if (this.scheduler.checkExists(jobKey))
				this.scheduler.deleteJob(jobKey);
		}
		catch (Exception e)
		{
			logger.warn("Unschedule AI report task [{}] failed", taskId, e);
		}
	}

	/**
	 * 立即执行一次。
	 *
	 * @param taskId
	 * @return
	 */
	public boolean runNow(String taskId)
	{
		return this.executionService.execute(taskId);
	}

	public static JobKey buildJobKey(String taskId)
	{
		return new JobKey(JOB_NAME_PREFIX + taskId);
	}

	public static TriggerKey buildTriggerKey(String taskId)
	{
		return new TriggerKey(TRIGGER_NAME_PREFIX + taskId);
	}
}
