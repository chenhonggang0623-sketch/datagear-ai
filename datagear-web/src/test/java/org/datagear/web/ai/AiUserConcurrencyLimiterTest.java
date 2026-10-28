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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * {@linkplain AiUserConcurrencyLimiter}单元测试类。
 *
 * @author datagear@163.com
 *
 */
public class AiUserConcurrencyLimiterTest
{
	@Test
	public void testAcquireAndRelease()
	{
		AiUserConcurrencyLimiter limiter = new AiUserConcurrencyLimiter(1);

		assertTrue(limiter.tryAcquire("u1"));
		assertFalse(limiter.tryAcquire("u1"));

		limiter.release("u1");

		assertTrue(limiter.tryAcquire("u1"));
	}

	@Test
	public void testUsersAreIsolated()
	{
		AiUserConcurrencyLimiter limiter = new AiUserConcurrencyLimiter(1);

		assertTrue(limiter.tryAcquire("u1"));
		assertTrue(limiter.tryAcquire("u2"));
	}

	@Test
	public void testReleaseWithoutAcquire()
	{
		AiUserConcurrencyLimiter limiter = new AiUserConcurrencyLimiter(1);

		limiter.release("u1");

		assertTrue(limiter.tryAcquire("u1"));
	}

	@Test
	public void testMaxPerUser()
	{
		AiUserConcurrencyLimiter limiter = new AiUserConcurrencyLimiter(2);

		assertTrue(limiter.tryAcquire("u1"));
		assertTrue(limiter.tryAcquire("u1"));
		assertFalse(limiter.tryAcquire("u1"));

		limiter.release("u1");
		limiter.release("u1");

		assertTrue(limiter.tryAcquire("u1"));
	}
}
