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

import org.datagear.management.domain.AiUserQuotaEntity;

/**
 * {@linkplain AiUserQuotaEntity}业务服务接口。
 *
 * @author datagear@163.com
 *
 */
public interface AiUserQuotaService extends EntityService<String, AiUserQuotaEntity>
{
	/**
	 * 获取用户配额。
	 *
	 * @param userId
	 * @param defaultQuota
	 *            用户未配置时返回此值
	 * @return
	 */
	int getDailyTokenQuota(String userId, int defaultQuota);

	/**
	 * 设置用户配额。
	 *
	 * @param userId
	 * @param dailyTokenQuota
	 */
	void setDailyTokenQuota(String userId, int dailyTokenQuota);
}
