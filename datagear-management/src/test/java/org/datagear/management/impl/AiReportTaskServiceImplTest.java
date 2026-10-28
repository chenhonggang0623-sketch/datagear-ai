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

package org.datagear.management.impl;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Date;

import org.datagear.management.domain.AiReportTaskEntity;
import org.datagear.management.service.impl.AiReportTaskServiceImpl;
import org.junit.Test;

/**
 * {@linkplain AiReportTaskServiceImpl}单元测试类。
 *
 * @author datagear@163.com
 *
 */
public class AiReportTaskServiceImplTest extends ServiceImplTestSupport
{
	private final AiReportTaskServiceImpl service;

	public AiReportTaskServiceImplTest()
	{
		super();

		this.service = new AiReportTaskServiceImpl(getSqlSessionFactory(), getDialect());
	}

	@Test
	public void testClaimAndRelease()
	{
		String id = "ai-report-task-claim-test";

		try
		{
			this.service.add(buildTask(id));

			Date now = new Date();
			Date expireBefore = new Date(now.getTime() - 60 * 1000L);

			assertTrue(this.service.tryClaim(id, now, expireBefore));
			// 已被占用且未过期，其他实例不可再次抢占
			assertFalse(this.service.tryClaim(id, new Date(now.getTime() + 1000L), expireBefore));

			assertTrue(this.service.releaseClaim(id));
			assertTrue(this.service.tryClaim(id, now, expireBefore));
		}
		finally
		{
			this.service.deleteById(id);
		}
	}

	@Test
	public void testClaimExpired()
	{
		String id = "ai-report-task-claim-expired-test";

		try
		{
			this.service.add(buildTask(id));

			Date firstClaim = new Date(System.currentTimeMillis() - 2 * 60 * 60 * 1000L);

			assertTrue(this.service.tryClaim(id, firstClaim, new Date(firstClaim.getTime() - 60 * 1000L)));

			// 占用时间早于失效边界，视为实例异常退出，允许重新抢占
			Date later = new Date();
			Date expireBefore = new Date(later.getTime() - 60 * 60 * 1000L);

			assertTrue(this.service.tryClaim(id, later, expireBefore));
		}
		finally
		{
			this.service.deleteById(id);
		}
	}

	protected AiReportTaskEntity buildTask(String id)
	{
		AiReportTaskEntity task = new AiReportTaskEntity(id);
		task.setName("claim-test");
		task.setCron("0 0 * * * ?");
		task.setEnabled(true);
		task.setCreateUserId("user-for-test");
		task.setCreateTime(new Date());

		return task;
	}
}
