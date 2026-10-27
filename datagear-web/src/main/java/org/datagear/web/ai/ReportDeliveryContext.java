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

import java.util.ArrayList;
import java.util.List;

import org.datagear.management.domain.AiReportTaskEntity;
import org.datagear.util.StringUtil;

/**
 * 报表投递上下文。
 *
 * @author datagear@163.com
 *
 */
public class ReportDeliveryContext
{
	/** 任务 */
	private AiReportTaskEntity task;

	/** 看板标题 */
	private String dashboardTitle;

	/** 看板链接 */
	private String link;

	/** 投递说明 */
	private String message;

	/** 收件人用户ID */
	private List<String> recipients = new ArrayList<String>();

	public ReportDeliveryContext()
	{
		super();
	}

	public AiReportTaskEntity getTask()
	{
		return task;
	}

	public void setTask(AiReportTaskEntity task)
	{
		this.task = task;
	}

	public String getDashboardTitle()
	{
		return dashboardTitle;
	}

	public void setDashboardTitle(String dashboardTitle)
	{
		this.dashboardTitle = dashboardTitle;
	}

	public String getLink()
	{
		return link;
	}

	public void setLink(String link)
	{
		this.link = link;
	}

	public String getMessage()
	{
		return message;
	}

	public void setMessage(String message)
	{
		this.message = message;
	}

	public List<String> getRecipients()
	{
		return recipients;
	}

	public void setRecipients(List<String> recipients)
	{
		this.recipients = (recipients == null ? new ArrayList<String>() : recipients);
	}

	/**
	 * 解析收件人列表。
	 *
	 * @param text
	 *            逗号分隔
	 * @return
	 */
	public static List<String> parseRecipients(String text)
	{
		List<String> re = new ArrayList<String>();

		if (StringUtil.isEmpty(text))
			return re;

		for (String item : text.split(","))
		{
			String value = item.trim();

			if (!value.isEmpty() && !re.contains(value))
				re.add(value);
		}

		return re;
	}
}
