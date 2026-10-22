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

import java.util.List;

import org.datagear.ai.dashboard.DashboardPlan.PlannedChart;
import org.datagear.util.StringUtil;

/**
 * 看板HTML拼装器。
 * <p>
 * 按固定CSS Grid模板拼装看板HTML，图表占位使用{@code dg-chart-widget}属性，由平台看板渲染器替换。
 * 图表位置与尺寸完全由代码生成，不拼接模型输出的HTML。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class DashboardHtmlBuilder
{
	/** 图表部件ID前缀 */
	public static final String CHART_WIDGET_ID_PREFIX = "ai-chart-";

	/**
	 * 拼装看板HTML。
	 *
	 * @param plan
	 *            看板计划
	 * @param preview
	 *            是否为预览模式，预览模式追加占位样式，保存时应传{@code false}
	 * @return
	 */
	public String build(DashboardPlan plan, boolean preview)
	{
		StringBuilder sb = new StringBuilder();

		sb.append("<!DOCTYPE html>\n");
		sb.append("<html>\n<head>\n<meta charset=\"UTF-8\">\n");
		sb.append("<title>").append(escapeHtml(plan.getTitle())).append("</title>\n");
		appendStyle(sb, plan, preview);
		sb.append("</head>\n<body>\n");

		sb.append("<div class=\"dg-grid\">\n");

		List<PlannedChart> charts = plan.getCharts();

		for (int i = 0; i < charts.size(); i++)
			appendChart(sb, charts.get(i), i, plan.getGridColumns());

		sb.append("</div>\n</body>\n</html>\n");

		return sb.toString();
	}

	protected void appendStyle(StringBuilder sb, DashboardPlan plan, boolean preview)
	{
		sb.append("<style>\n");
		sb.append("html,body{margin:0;padding:0;background:#f7f8fa;font-family:sans-serif;}\n");
		sb.append(".dg-grid{display:grid;grid-template-columns:repeat(").append(plan.getGridColumns())
				.append(",1fr);gap:12px;padding:12px;}\n");
		sb.append(".dg-chart{background:#fff;border:1px solid #e3e6eb;border-radius:6px;")
				.append("padding:8px;box-sizing:border-box;min-height:120px;}\n");
		sb.append(".dg-chart-title{font-size:14px;font-weight:bold;color:#333;margin-bottom:6px;}\n");

		if (preview)
		{
			sb.append(".dg-chart-widget{min-height:240px;display:flex;align-items:center;")
					.append("justify-content:center;color:#9aa1ab;border:1px dashed #cfd5dd;")
					.append("border-radius:4px;}\n");
		}

		sb.append("</style>\n");
	}

	protected void appendChart(StringBuilder sb, PlannedChart chart, int index, int gridColumns)
	{
		int col = Math.max(0, Math.min(chart.getCol(), gridColumns - 1));
		int colSpan = Math.max(1, Math.min(chart.getColSpan(), gridColumns - col));
		int row = Math.max(0, chart.getRow());
		int rowSpan = Math.max(1, chart.getRowSpan());

		sb.append("<div class=\"dg-chart\" style=\"grid-column:").append(col + 1).append(" / span ")
				.append(colSpan).append(";grid-row:").append(row + 1).append(" / span ").append(rowSpan)
				.append(";\">\n");

		if (!StringUtil.isEmpty(chart.getTitle()))
			sb.append("<div class=\"dg-chart-title\">").append(escapeHtml(chart.getTitle())).append("</div>\n");

		String widgetId = (StringUtil.isEmpty(chart.getWidgetId())
				? CHART_WIDGET_ID_PREFIX + (index + 1)
				: chart.getWidgetId());

		sb.append("<div dg-chart-widget=\"").append(widgetId)
				.append("\" style=\"height:300px;\"></div>\n");

		sb.append("</div>\n");
	}

	protected String escapeHtml(String text)
	{
		if (text == null)
			return "";

		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}
}
