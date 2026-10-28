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

package org.datagear.web.controller;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.datagear.ai.AiException;
import org.datagear.management.domain.AiNotificationEntity;
import org.datagear.management.domain.AiReportTaskEntity;
import org.datagear.management.domain.AiReportTaskHistoryEntity;
import org.datagear.management.domain.User;
import org.datagear.management.service.AiNotificationService;
import org.datagear.management.service.AiReportTaskHistoryService;
import org.datagear.management.service.AiReportTaskService;
import org.datagear.management.util.PagingQuery;
import org.datagear.util.IDUtil;
import org.datagear.util.StringUtil;
import org.datagear.util.query.PagingData;
import org.datagear.web.ai.AiCleanupService;
import org.datagear.web.ai.AiReportTaskScheduler;
import org.datagear.web.ai.AiUsageReport;
import org.datagear.web.ai.AiUsageService;
import org.quartz.CronExpression;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import static org.datagear.web.controller.AiForms.*;

/**
 * AI报表任务、站内通知与平台指标控制器。
 *
 * @author datagear@163.com
 *
 */
@Controller
@RequestMapping("/ai")
public class AiReportController extends AbstractController
{
	private static final Logger LOGGER = LoggerFactory.getLogger(AiReportController.class);

	@Autowired
	private AiReportTaskService aiReportTaskService;

	@Autowired
	private AiReportTaskHistoryService aiReportTaskHistoryService;

	@Autowired
	private AiReportTaskScheduler aiReportTaskScheduler;

	@Autowired
	private AiNotificationService aiNotificationService;

	@Autowired
	private AiUsageService aiUsageService;

	@Autowired
	private AiCleanupService aiCleanupService;

/*-------------------------------------------------------------------*/
/* 定时报表任务 */
/*-------------------------------------------------------------------*/

@RequestMapping("/reportTask/manage")
public String reportTaskManage()
{
	return "/ai/ai_report_task_table";
}

@RequestMapping(value = "/reportTask/pagingQueryData", produces = CONTENT_TYPE_JSON)
@ResponseBody
public PagingData<AiReportTaskEntity> reportTaskPagingQueryData(
		@RequestBody(required = false) PagingQuery pagingQuery) throws Throwable
{
	User user = getCurrentUserNotAnonymous();
	PagingQuery pq = (pagingQuery == null ? new PagingQuery() : pagingQuery);

	if (user.isAdmin())
		return this.aiReportTaskService.pagingQuery(pq);

	return this.aiReportTaskService.pagingQueryByUser(user.getId(), pq);
}

@RequestMapping(value = "/reportTask/saveAdd", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
@ResponseBody
public Map<String, Object> reportTaskSaveAdd(@RequestBody AiReportTaskForm form) throws Throwable
{
	AiReportTaskEntity task = new AiReportTaskEntity(IDUtil.uuid());
	applyReportTaskForm(task, form);
	task.setCreateUserId(getCurrentUserNotAnonymous().getId());
	task.setCreateTime(new Date());

	this.aiReportTaskService.add(task);

	try
	{
		this.aiReportTaskScheduler.schedule(task);
	}
	catch (Exception e)
	{
		LOGGER.warn("新增报表任务后调度失败，taskId=" + task.getId(), e);

		throw new AiException("任务已保存，但调度失败：" + e.getMessage());
	}

	return successId(task.getId());
}

@RequestMapping(value = "/reportTask/saveEdit", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
@ResponseBody
public Map<String, Object> reportTaskSaveEdit(@RequestBody AiReportTaskForm form) throws Throwable
{
	AiReportTaskEntity task = getOwnedReportTask(form.getId());

	applyReportTaskForm(task, form);

	this.aiReportTaskService.update(task);

	try
	{
		this.aiReportTaskScheduler.schedule(task);
	}
	catch (Exception e)
	{
		LOGGER.warn("更新报表任务后调度失败，taskId=" + task.getId(), e);

		throw new AiException("任务已保存，但调度失败：" + e.getMessage());
	}

	return successId(task.getId());
}

@RequestMapping(value = "/reportTask/delete", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
@ResponseBody
public Map<String, Object> reportTaskDelete(@RequestBody AiDeleteForm form) throws Throwable
{
	List<String> ids = (form.getIds() == null ? new ArrayList<String>() : form.getIds());

	for (String id : ids)
	{
		getOwnedReportTask(id);

		this.aiReportTaskScheduler.unschedule(id);
		this.aiReportTaskService.deleteById(id);
	}

	Map<String, Object> re = new LinkedHashMap<String, Object>();
	re.put("success", true);

	return re;
}

@RequestMapping(value = "/reportTask/setEnabled", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
@ResponseBody
public Map<String, Object> reportTaskSetEnabled(@RequestBody AiReportTaskEnabledForm form) throws Throwable
{
	AiReportTaskEntity task = getOwnedReportTask(form.getId());

	this.aiReportTaskService.updateEnabled(task.getId(), form.isEnabled());

	try
	{
		this.aiReportTaskScheduler.schedule(this.aiReportTaskService.getById(task.getId()));
	}
	catch (Exception e)
	{
		LOGGER.warn("修改任务启用状态后调度失败，taskId=" + task.getId(), e);

		this.aiReportTaskScheduler.unschedule(task.getId());
	}

	Map<String, Object> re = new LinkedHashMap<String, Object>();
	re.put("success", true);

	return re;
}

@RequestMapping(value = "/reportTask/runNow", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
@ResponseBody
public Map<String, Object> reportTaskRunNow(@RequestBody AiReportTaskEnabledForm form) throws Throwable
{
	getOwnedReportTask(form.getId());

	boolean success = this.aiReportTaskScheduler.runNow(form.getId());

	Map<String, Object> re = new LinkedHashMap<String, Object>();
	re.put("success", success);

	return re;
}

@RequestMapping(value = "/reportTask/history", produces = CONTENT_TYPE_JSON)
@ResponseBody
public List<AiReportTaskHistoryEntity> reportTaskHistory(@RequestParam("taskId") String taskId)
		throws Throwable
{
	getOwnedReportTask(taskId);

	return this.aiReportTaskHistoryService.getByTask(taskId);
}

/**
 * 获取当前用户有权访问的报表任务。
 * <p>
 * 非管理员只能访问自己创建的任务，避免通过任务ID越权操作他人任务与历史记录。
 * </p>
 *
 * @param id
 * @return
 * @throws Throwable
 */
protected AiReportTaskEntity getOwnedReportTask(String id) throws Throwable
{
	User user = getCurrentUserNotAnonymous();
	AiReportTaskEntity task = this.aiReportTaskService.getById(id);

	if (task == null || !canAccessReportTask(user, task))
		throw new AiException("任务不存在");

	return task;
}

protected boolean canAccessReportTask(User user, AiReportTaskEntity task)
{
	if (user.isAdmin())
		return true;

	return task.getCreateUserId() != null && task.getCreateUserId().equals(user.getId());
}

protected void applyReportTaskForm(AiReportTaskEntity task, AiReportTaskForm form)
{
	if (StringUtil.isEmpty(form.getName()))
		throw new AiException("任务名称不能为空");

	if (StringUtil.isEmpty(form.getCron()) || !CronExpression.isValidExpression(form.getCron()))
		throw new AiException("cron表达式无效");

	if (StringUtil.isEmpty(form.getDashboardId()))
		throw new AiException("目标看板不能为空");

	task.setName(form.getName().trim());
	task.setCron(form.getCron().trim());
	task.setDashboardId(form.getDashboardId());
	task.setRecipients(form.getRecipients());
	task.setEnabled(form.isEnabled());
}

/*-------------------------------------------------------------------*/
/* 站内通知 */
/*-------------------------------------------------------------------*/

@RequestMapping("/notification/manage")
public String notificationManage()
{
	return "/ai/ai_notification_table";
}

@RequestMapping(value = "/notification/pagingQueryData", produces = CONTENT_TYPE_JSON)
@ResponseBody
public PagingData<AiNotificationEntity> notificationPagingQueryData(
		@RequestBody(required = false) PagingQuery pagingQuery) throws Throwable
{
	User user = getCurrentUserNotAnonymous();

	return this.aiNotificationService.pagingQueryByUser(user.getId(),
			pagingQuery == null ? new PagingQuery() : pagingQuery);
}

@RequestMapping(value = "/notification/markRead", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
@ResponseBody
public Map<String, Object> notificationMarkRead(@RequestBody AiDeleteForm form) throws Throwable
{
	User user = getCurrentUserNotAnonymous();
	String[] ids = (form.getIds() == null ? new String[0] : form.getIds().toArray(new String[0]));

	this.aiNotificationService.markRead(user.getId(), ids);

	Map<String, Object> re = new LinkedHashMap<String, Object>();
	re.put("success", true);

	return re;
}

@RequestMapping(value = "/notification/unreadCount", produces = CONTENT_TYPE_JSON)
@ResponseBody
public Map<String, Object> notificationUnreadCount() throws Throwable
{
	User user = getCurrentUserNotAnonymous();

	Map<String, Object> re = new LinkedHashMap<String, Object>();
	re.put("count", this.aiNotificationService.countUnread(user.getId()));

	return re;
}

/*-------------------------------------------------------------------*/
/* 平台指标与清理 */
/*-------------------------------------------------------------------*/

@RequestMapping("/usage/manage")
public String usageManage()
{
	return "/ai/ai_usage";
}

@RequestMapping(value = "/usage/report", produces = CONTENT_TYPE_JSON)
@ResponseBody
public AiUsageReport usageReport(@RequestParam(value = "days", defaultValue = "7") int days)
		throws Throwable
{
	return this.aiUsageService.report(days);
}

@RequestMapping(value = "/usage/tableStats", produces = CONTENT_TYPE_JSON)
@ResponseBody
public List<Map<String, Object>> usageTableStats() throws Throwable
{
	return this.aiUsageService.tableCounts();
}

@RequestMapping(value = "/usage/cleanup", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
@ResponseBody
public Map<String, Object> usageCleanup() throws Throwable
{
	Map<String, Object> re = new LinkedHashMap<String, Object>();
	re.put("success", true);
	re.put("deleted", this.aiCleanupService.cleanup());

	return re;
}
	/**
	 * 获取当前用户，匿名用户直接拒绝。
	 *
	 * @return
	 */
	protected User getCurrentUserNotAnonymous()
	{
		User user = getCurrentUser();

		if (user.isAnonymous())
			throw new org.datagear.management.service.PermissionDeniedException("请先登录");

		return user;
	}

	protected Map<String, Object> successId(String id)
	{
		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);
		re.put("id", id);

		return re;
	}
}
