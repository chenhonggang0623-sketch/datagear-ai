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

import org.datagear.management.domain.AiChatSessionEntity;
import org.datagear.management.util.PagingQuery;
import org.datagear.util.query.PagingData;

/**
 * {@linkplain AiChatSessionEntity}业务服务接口。
 *
 * @author datagear@163.com
 *
 */
public interface AiChatSessionService extends EntityService<String, AiChatSessionEntity>
{
	/**
	 * 分页查询指定用户的会话。
	 *
	 * @param userId
	 *            用户ID，为{@code null}时不限制
	 * @param pagingQuery
	 * @return
	 */
	PagingData<AiChatSessionEntity> pagingQueryByUser(String userId, PagingQuery pagingQuery);

	/**
	 * 修改会话标题。
	 *
	 * @param id
	 * @param title
	 * @return
	 */
	boolean updateTitle(String id, String title);

	/**
	 * 更新会话的最后更新时间。
	 *
	 * @param id
	 * @return
	 */
	boolean touch(String id);
}
