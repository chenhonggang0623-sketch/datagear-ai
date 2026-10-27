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

import java.util.Date;

import org.datagear.management.domain.AiNotificationEntity;
import org.datagear.management.service.AiNotificationService;
import org.datagear.util.IDUtil;

/**
 * 站内消息投递通道。
 *
 * @author datagear@163.com
 *
 */
public class InAppReportDeliveryChannel implements ReportDeliveryChannel
{
	public static final String NAME = "IN_APP";

	private AiNotificationService notificationService;

	public InAppReportDeliveryChannel()
	{
		super();
	}

	public InAppReportDeliveryChannel(AiNotificationService notificationService)
	{
		super();
		this.notificationService = notificationService;
	}

	public AiNotificationService getNotificationService()
	{
		return notificationService;
	}

	public void setNotificationService(AiNotificationService notificationService)
	{
		this.notificationService = notificationService;
	}

	@Override
	public String getName()
	{
		return NAME;
	}

	@Override
	public void deliver(ReportDeliveryContext context)
	{
		Date now = new Date();

		for (String userId : context.getRecipients())
		{
			AiNotificationEntity notification = new AiNotificationEntity(IDUtil.uuid());
			notification.setUserId(userId);
			notification.setTitle("定时报表：" + context.getTask().getName());
			notification.setContent(context.getMessage());
			notification.setLink(context.getLink());
			notification.setRead(false);
			notification.setCreateTime(now);

			this.notificationService.add(notification);
		}
	}
}
