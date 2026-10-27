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

import org.datagear.management.domain.AiTokenUsageEntity;

/**
 * {@linkplain AiTokenUsageEntity}业务服务接口。
 *
 * @author datagear@163.com
 *
 */
public interface AiTokenUsageService extends EntityService<String, AiTokenUsageEntity>
{
	/**
	 * 获取用户指定日期的token用量。
	 *
	 * @param userId
	 * @param usageDate
	 *            格式yyyy-MM-dd
	 * @return
	 */
	long getTokens(String userId, String usageDate);

	/**
	 * 累加用户指定日期的token用量。
	 *
	 * @param userId
	 * @param usageDate
	 *            格式yyyy-MM-dd
	 * @param tokens
	 */
	void addTokens(String userId, String usageDate, long tokens);
}
