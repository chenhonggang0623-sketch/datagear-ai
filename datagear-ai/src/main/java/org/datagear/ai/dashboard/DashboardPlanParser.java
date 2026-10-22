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

package org.datagear.ai.dashboard;

import java.io.IOException;

import org.datagear.ai.AiException;
import org.datagear.analysis.support.JsonSupport;

/**
 * 看板计划解析器。
 *
 * @author datagear@163.com
 *
 */
public class DashboardPlanParser
{
	protected static final String JSON_FENCE = "```";

	/**
	 * 解析模型输出为看板计划。
	 * <p>
	 * 兼容 Markdown 代码块包裹的 JSON。
	 * </p>
	 *
	 * @param output
	 * @return
	 * @throws AiException
	 *             输出不是合法JSON时抛出
	 */
	public DashboardPlan parse(String output)
	{
		if (output == null)
			throw new AiException("看板计划为空");

		String json = output.trim();
		int fenceStart = json.indexOf(JSON_FENCE);

		if (fenceStart > -1)
		{
			int contentStart = json.indexOf('\n', fenceStart + JSON_FENCE.length());

			if (contentStart > -1)
			{
				int fenceEnd = json.indexOf(JSON_FENCE, contentStart + 1);

				if (fenceEnd > -1)
					json = json.substring(contentStart + 1, fenceEnd).trim();
			}
		}

		try
		{
			DashboardPlan plan = JsonSupport.parse(json, DashboardPlan.class);

			if (plan == null)
				throw new AiException("看板计划为空");

			return plan;
		}
		catch (IOException e)
		{
			throw new AiException("解析看板计划失败：" + e.getMessage(), e);
		}
	}
}
