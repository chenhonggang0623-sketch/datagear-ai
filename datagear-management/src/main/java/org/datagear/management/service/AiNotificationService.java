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

import org.datagear.management.domain.AiNotificationEntity;
import org.datagear.management.util.PagingQuery;
import org.datagear.util.query.PagingData;

/**
 * {@linkplain AiNotificationEntity}业务服务接口。
 *
 * @author datagear@163.com
 *
 */
public interface AiNotificationService extends EntityService<String, AiNotificationEntity>
{
	/**
	 * 分页查询指定用户的通知。
	 *
	 * @param userId
	 * @param pagingQuery
	 * @return
	 */
	PagingData<AiNotificationEntity> pagingQueryByUser(String userId, PagingQuery pagingQuery);

	/**
	 * 标记通知已读。
	 *
	 * @param userId
	 * @param ids
	 * @return
	 */
	int markRead(String userId, String[] ids);

	/**
	 * 统计未读数量。
	 *
	 * @param userId
	 * @return
	 */
	long countUnread(String userId);
}
