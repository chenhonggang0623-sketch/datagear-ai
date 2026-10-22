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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 简单滑动窗口频次限制器。
 * <p>
 * 按用户统计每分钟的调用次数，仅用于防止误触和滥用，不做精确计费。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class SlidingWindowRateLimiter
{
	/** 默认每分钟允许次数 */
	public static final int DEFAULT_MAX_PER_MINUTE = 5;

	private static final long WINDOW_MS = 60L * 1000L;

	private final int maxPerMinute;

	private final Map<String, Deque<Long>> records = new ConcurrentHashMap<String, Deque<Long>>();

	public SlidingWindowRateLimiter()
	{
		this(DEFAULT_MAX_PER_MINUTE);
	}

	public SlidingWindowRateLimiter(int maxPerMinute)
	{
		super();
		this.maxPerMinute = maxPerMinute;
	}

	public int getMaxPerMinute()
	{
		return maxPerMinute;
	}

	/**
	 * 尝试获取一次调用许可。
	 *
	 * @param key
	 *            用户标识
	 * @return 允许时返回{@code true}，并计入本次调用；否则返回{@code false}
	 */
	public boolean tryAcquire(String key)
	{
		if (this.maxPerMinute <= 0)
			return true;

		long now = System.currentTimeMillis();

		Deque<Long> timestamps = this.records.get(key);

		if (timestamps == null)
		{
			Deque<Long> created = new ArrayDeque<Long>(this.maxPerMinute + 1);
			timestamps = this.records.putIfAbsent(key, created);

			if (timestamps == null)
				timestamps = created;
		}

		synchronized (timestamps)
		{
			removeExpired(timestamps, now);

			if (timestamps.size() >= this.maxPerMinute)
				return false;

			timestamps.addLast(now);

			return true;
		}
	}

	protected void removeExpired(Deque<Long> timestamps, long now)
	{
		while (!timestamps.isEmpty())
		{
			Long first = timestamps.peekFirst();

			if (first != null && now - first < WINDOW_MS)
				break;

			timestamps.pollFirst();
		}
	}
}
