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

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.datagear.management.domain.AiReportTaskEntity;
import org.datagear.management.domain.AiReportTaskHistoryEntity;
import org.datagear.management.domain.HtmlTplDashboardWidgetEntity;
import org.datagear.management.domain.User;
import org.datagear.management.service.AiReportTaskHistoryService;
import org.datagear.management.service.AiReportTaskService;
import org.datagear.management.service.HtmlTplDashboardWidgetEntityService;
import org.datagear.management.service.PermissionDeniedException;
import org.datagear.management.service.UserService;
import org.datagear.util.IDUtil;
import org.datagear.util.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 定时报表执行服务。
 * <p>
 * 校验目标看板 → 组装投递内容 → 逐个通道投递（失败重试一次）→ 记录历史与任务结果。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiReportExecutionService
{
	private static final Logger LOGGER = LoggerFactory.getLogger(AiReportExecutionService.class);

	/** 单个通道最大投递次数 */
	public static final int MAX_DELIVERY_ATTEMPTS = 2;

	/** 结果说明最大长度 */
	public static final int MAX_MESSAGE_LENGTH = 1000;

	private AiReportTaskService reportTaskService;

	private AiReportTaskHistoryService historyService;

	private HtmlTplDashboardWidgetEntityService dashboardWidgetEntityService;

	private UserService userService;

	private List<ReportDeliveryChannel> deliveryChannels = new ArrayList<ReportDeliveryChannel>();

	private PlatformTransactionManager transactionManager;

	/** 任务占用有效期（毫秒），超时视为实例异常退出，允许其他实例重新领取 */
	private long claimExpireMillis = 30 * 60 * 1000L;

	public AiReportExecutionService()
	{
		super();
	}

	public long getClaimExpireMillis()
	{
		return claimExpireMillis;
	}

	public void setClaimExpireMillis(long claimExpireMillis)
	{
		this.claimExpireMillis = claimExpireMillis;
	}

	public PlatformTransactionManager getTransactionManager()
	{
		return transactionManager;
	}

	public void setTransactionManager(PlatformTransactionManager transactionManager)
	{
		this.transactionManager = transactionManager;
	}

	public AiReportTaskService getReportTaskService()
	{
		return reportTaskService;
	}

	public void setReportTaskService(AiReportTaskService reportTaskService)
	{
		this.reportTaskService = reportTaskService;
	}

	public AiReportTaskHistoryService getHistoryService()
	{
		return historyService;
	}

	public void setHistoryService(AiReportTaskHistoryService historyService)
	{
		this.historyService = historyService;
	}

	public HtmlTplDashboardWidgetEntityService getDashboardWidgetEntityService()
	{
		return dashboardWidgetEntityService;
	}

	public void setDashboardWidgetEntityService(
			HtmlTplDashboardWidgetEntityService dashboardWidgetEntityService)
	{
		this.dashboardWidgetEntityService = dashboardWidgetEntityService;
	}

	public UserService getUserService()
	{
		return userService;
	}

	public void setUserService(UserService userService)
	{
		this.userService = userService;
	}

	public List<ReportDeliveryChannel> getDeliveryChannels()
	{
		return deliveryChannels;
	}

	public void setDeliveryChannels(List<ReportDeliveryChannel> deliveryChannels)
	{
		this.deliveryChannels = (deliveryChannels == null ? new ArrayList<ReportDeliveryChannel>()
				: deliveryChannels);
	}

	/**
	 * 执行任务。
	 *
	 * @param taskId
	 * @return
	 */
	public boolean execute(String taskId)
	{
		AiReportTaskEntity task = this.reportTaskService.getById(taskId);

		if (task == null)
			return false;

		Date startTime = new Date();
		Date expireBefore = new Date(startTime.getTime() - this.claimExpireMillis);

		// 多实例部署时通过数据库抢占，避免同一任务被多个实例重复执行
		if (!this.reportTaskService.tryClaim(taskId, startTime, expireBefore))
		{
			LOGGER.info("报表任务正在由其他实例执行，跳过本轮，taskId=" + taskId);

			return false;
		}

		try
		{
			return doExecute(task, taskId, startTime);
		}
		finally
		{
			try
			{
				this.reportTaskService.releaseClaim(taskId);
			}
			catch (Exception e)
			{
				LOGGER.warn("释放报表任务占用失败，taskId=" + taskId, e);
			}
		}
	}

	protected boolean doExecute(AiReportTaskEntity task, String taskId, Date startTime)
	{
		AiReportTaskHistoryEntity history = new AiReportTaskHistoryEntity(IDUtil.uuid());
		history.setTaskId(taskId);
		history.setStartTime(startTime);
		history.setSuccess(false);

		this.historyService.add(history);

		String message;
		boolean success;

		try
		{
			HtmlTplDashboardWidgetEntity dashboard = this.dashboardWidgetEntityService
					.getById(task.getDashboardId());

			if (dashboard == null)
			{
				message = "目标看板不存在";
				success = false;
			}
			else
			{
				List<String> recipients = ReportDeliveryContext.parseRecipients(task.getRecipients());

				if (recipients.isEmpty() && !StringUtil.isEmpty(task.getCreateUserId()))
					recipients.add(task.getCreateUserId());

				List<String> permittedRecipients = filterPermittedRecipients(dashboard, recipients);

				if (permittedRecipients.isEmpty())
				{
					message = (recipients.isEmpty() ? "未配置收件人" : "收件人均无看板访问权限");
					success = false;
				}
				else
				{
					ReportDeliveryContext context = new ReportDeliveryContext();
					context.setTask(task);
					context.setDashboardTitle(dashboard.getName());
					context.setLink("/dv/" + dashboard.getId());
					context.setRecipients(permittedRecipients);
					context.setMessage("报表【" + dashboard.getName() + "】已生成，点击查看：" + context.getLink());

					success = deliver(context);

					message = (success ? "投递成功，收件人：" + String.join(",", permittedRecipients)
							: "投递失败，请查看系统日志");
				}
			}
		}
		catch (Exception e)
		{
			message = "执行失败：" + e.getMessage();
			success = false;
		}

		message = truncate(message);

		Date endTime = new Date();
		history.setEndTime(endTime);
		history.setSuccess(success);
		history.setMessage(message);

		try
		{
			persistResult(history, taskId, endTime, message);
		}
		catch (Exception e)
		{
			LOGGER.warn("记录报表执行结果失败，taskId=" + taskId, e);
		}

		return success;
	}

	/**
	 * 保存执行历史与任务最近结果。
	 * <p>
	 * 两条写入必须同成同败，否则任务可能停在“执行中”或历史与任务状态不一致。
	 * </p>
	 *
	 * @param history
	 * @param taskId
	 * @param endTime
	 * @param message
	 */
	protected void persistResult(final AiReportTaskHistoryEntity history, final String taskId, final Date endTime,
			final String message)
	{
		if (this.transactionManager == null)
		{
			this.historyService.update(history);
			this.reportTaskService.updateLastResult(taskId, endTime, message);

			return;
		}

		new TransactionTemplate(this.transactionManager).executeWithoutResult(status ->
		{
			this.historyService.update(history);
			this.reportTaskService.updateLastResult(taskId, endTime, message);
		});
	}

	/**
	 * 过滤出对目标看板仍有访问权限的收件人。
	 *
	 * @param dashboard
	 * @param recipients
	 * @return
	 */
	protected List<String> filterPermittedRecipients(HtmlTplDashboardWidgetEntity dashboard,
			List<String> recipients)
	{
		List<String> re = new ArrayList<String>();

		if (this.userService == null)
			return recipients;

		for (String userId : recipients)
		{
			try
			{
				User user = this.userService.getByIdSimple(userId);

				if (user == null || user.isAnonymous())
					continue;

				if (this.dashboardWidgetEntityService.getById(user, dashboard.getId()) != null)
					re.add(userId);
			}
			catch (PermissionDeniedException e)
			{
				// 无权限，跳过
			}
			catch (Exception e)
			{
				// 查询失败，跳过
			}
		}

		return re;
	}

	protected boolean deliver(ReportDeliveryContext context)
	{
		if (this.deliveryChannels.isEmpty())
			return false;

		boolean anySuccess = false;

		for (ReportDeliveryChannel channel : this.deliveryChannels)
		{
			boolean delivered = false;

			for (int attempt = 0; attempt < MAX_DELIVERY_ATTEMPTS && !delivered; attempt++)
			{
				try
				{
					channel.deliver(context);
					delivered = true;
				}
				catch (Exception e)
				{
					// 重试一次
				}
			}

			if (delivered)
				anySuccess = true;
		}

		return anySuccess;
	}

	protected String truncate(String message)
	{
		if (message == null)
			return null;

		return (message.length() > MAX_MESSAGE_LENGTH ? message.substring(0, MAX_MESSAGE_LENGTH) : message);
	}
}
