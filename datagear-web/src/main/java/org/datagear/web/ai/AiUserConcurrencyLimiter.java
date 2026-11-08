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

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * AI分析任务的用户级并发限制器。
 * <p>
 * 同一用户同时只允许配置数量的分析任务执行，用于控制配额竞争与单用户资源占用。
 * </p>
 * <p>
 * 注意：计数为进程内实现。多实例部署时每个节点独立计数，实际并发上限为
 * {@code maxPerUser * 实例数}；如需全局上限，需前置网关限流或改为分布式实现。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiUserConcurrencyLimiter
{
	private final int maxPerUser;

	private final ConcurrentMap<String, AtomicInteger> counts = new ConcurrentHashMap<String, AtomicInteger>();

	public AiUserConcurrencyLimiter(int maxPerUser)
	{
		super();
		this.maxPerUser = (maxPerUser < 1 ? 1 : maxPerUser);
	}

	public int getMaxPerUser()
	{
		return maxPerUser;
	}

	/**
	 * 尝试占用一个执行名额。
	 *
	 * @param userId
	 * @return 占用成功返回{@code true}，已达上限返回{@code false}
	 */
	public boolean tryAcquire(String userId)
	{
		AtomicInteger counter = this.counts.computeIfAbsent(userId, k -> new AtomicInteger(0));

		while (true)
		{
			int current = counter.get();

			if (current >= this.maxPerUser)
				return false;

			if (counter.compareAndSet(current, current + 1))
				return true;
		}
	}

	/**
	 * 释放执行名额。
	 *
	 * @param userId
	 */
	public void release(String userId)
	{
		AtomicInteger counter = this.counts.get(userId);

		if (counter == null)
			return;

		if (counter.decrementAndGet() <= 0)
			this.counts.remove(userId, counter);
	}
}
