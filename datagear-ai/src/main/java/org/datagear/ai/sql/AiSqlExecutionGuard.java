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

package org.datagear.ai.sql;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 按用户限制并发SQL执行的守卫。
 * <p>
 * 同一用户同一时刻只允许一个执行请求。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiSqlExecutionGuard
{
	private ConcurrentMap<String, Long> _executing = new ConcurrentHashMap<String, Long>();

	/**
	 * 尝试获取执行资格。
	 *
	 * @param userId
	 * @return 已存在执行中的请求时返回{@code false}
	 */
	public boolean tryAcquire(String userId)
	{
		if (userId == null)
			return false;

		return (this._executing.putIfAbsent(userId, System.currentTimeMillis()) == null);
	}

	/**
	 * 释放执行资格。
	 *
	 * @param userId
	 */
	public void release(String userId)
	{
		if (userId == null)
			return;

		this._executing.remove(userId);
	}

	/**
	 * 判断指定用户是否有执行中的请求。
	 *
	 * @param userId
	 * @return
	 */
	public boolean isExecuting(String userId)
	{
		return (userId != null && this._executing.containsKey(userId));
	}
}
