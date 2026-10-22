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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.datagear.ai.dashboard.DashboardPlan.PlannedChart;

/**
 * 看板计划校验器。
 *
 * @author datagear@163.com
 *
 */
public class DashboardPlanValidator
{
	/** 网格列数上限 */
	public static final int MAX_GRID_COLUMNS = 24;

	/**
	 * 校验看板计划。
	 *
	 * @param plan
	 * @param chartPlugins
	 *            允许的图表插件
	 * @param dataSetFields
	 *            数据集可用字段名
	 * @return 错误信息列表，空列表表示校验通过
	 */
	public List<String> validate(DashboardPlan plan, List<ChartPluginInfo> chartPlugins, List<String> dataSetFields)
	{
		List<String> errors = new ArrayList<String>();

		if (plan == null)
		{
			errors.add("看板计划为空");
			return errors;
		}

		if (plan.getGridColumns() < 1 || plan.getGridColumns() > MAX_GRID_COLUMNS)
			errors.add("网格列数必须在1到" + MAX_GRID_COLUMNS + "之间");

		List<PlannedChart> charts = plan.getCharts();

		if (charts.isEmpty())
		{
			errors.add("看板至少需要一个图表");
			return errors;
		}

		Set<String> allowedPlugins = new HashSet<String>();

		if (chartPlugins != null)
		{
			for (ChartPluginInfo plugin : chartPlugins)
				allowedPlugins.add(plugin.getId());
		}

		Set<String> allowedFields = new HashSet<String>();

		if (dataSetFields != null)
			allowedFields.addAll(dataSetFields);

		for (int i = 0; i < charts.size(); i++)
		{
			PlannedChart chart = charts.get(i);
			String prefix = "第" + (i + 1) + "个图表";

			if (!allowedPlugins.contains(chart.getPluginId()))
				errors.add(prefix + "的图表类型[" + chart.getPluginId() + "]不可用");

			if (chart.getFields().isEmpty())
				errors.add(prefix + "未绑定字段");

			for (String field : chart.getFields())
			{
				if (!allowedFields.contains(field))
					errors.add(prefix + "绑定了不存在的字段[" + field + "]");
			}

			if (chart.getRow() < 0 || chart.getCol() < 0)
				errors.add(prefix + "的位置不能为负数");

			if (chart.getRowSpan() < 1 || chart.getColSpan() < 1)
				errors.add(prefix + "的跨行跨列数不能小于1");

			if (chart.getCol() + chart.getColSpan() > plan.getGridColumns())
				errors.add(prefix + "超出了网格范围");
		}

		appendOverlapErrors(charts, errors);

		return errors;
	}

	protected void appendOverlapErrors(List<PlannedChart> charts, List<String> errors)
	{
		for (int i = 0; i < charts.size(); i++)
		{
			for (int j = i + 1; j < charts.size(); j++)
			{
				if (isOverlap(charts.get(i), charts.get(j)))
				{
					errors.add("第" + (i + 1) + "个图表与第" + (j + 1) + "个图表位置重叠");
				}
			}
		}
	}

	protected boolean isOverlap(PlannedChart a, PlannedChart b)
	{
		boolean rowOverlap = a.getRow() < b.getRow() + b.getRowSpan() && b.getRow() < a.getRow() + a.getRowSpan();
		boolean colOverlap = a.getCol() < b.getCol() + b.getColSpan() && b.getCol() < a.getCol() + a.getColSpan();

		return rowOverlap && colOverlap;
	}
}
