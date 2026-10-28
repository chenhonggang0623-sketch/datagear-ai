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

package org.datagear.management.service;

import java.util.Date;
import java.util.List;

import org.datagear.management.domain.AiReportTaskEntity;
import org.datagear.management.util.PagingQuery;
import org.datagear.util.query.PagingData;

/**
 * {@linkplain AiReportTaskEntity}业务服务接口。
 *
 * @author datagear@163.com
 *
 */
public interface AiReportTaskService extends EntityService<String, AiReportTaskEntity>
{
	/**
	 * 获取全部启用任务。
	 *
	 * @return
	 */
	List<AiReportTaskEntity> getEnabledTasks();

	/**
	 * 分页查询指定创建用户的任务。
	 *
	 * @param createUserId
	 * @param pagingQuery
	 * @return
	 */
	PagingData<AiReportTaskEntity> pagingQueryByUser(String createUserId, PagingQuery pagingQuery);

	/**
	 * 抢占任务执行权，用于多实例部署时避免重复执行。
	 *
	 * @param id
	 * @param now
	 *            当前时间
	 * @param expireBefore
	 *            早于此时间的占用视为失效
	 * @return 抢占成功返回{@code true}
	 */
	boolean tryClaim(String id, Date now, Date expireBefore);

	/**
	 * 释放任务执行权。
	 *
	 * @param id
	 * @return
	 */
	boolean releaseClaim(String id);

	/**
	 * 修改启用状态。
	 *
	 * @param id
	 * @param enabled
	 * @return
	 */
	boolean updateEnabled(String id, boolean enabled);

	/**
	 * 更新上次执行结果。
	 *
	 * @param id
	 * @param lastRunTime
	 * @param lastResult
	 * @return
	 */
	boolean updateLastResult(String id, Date lastRunTime, String lastResult);
}
