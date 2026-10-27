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

/**
 * 报表投递通道。
 * <p>
 * 首期只实现站内消息，SMTP 邮件后续以新实现类接入，不改变调度与任务模型。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public interface ReportDeliveryChannel
{
	/**
	 * 通道名称。
	 *
	 * @return
	 */
	String getName();

	/**
	 * 投递报表。
	 *
	 * @param context
	 * @throws Exception
	 */
	void deliver(ReportDeliveryContext context) throws Exception;
}
