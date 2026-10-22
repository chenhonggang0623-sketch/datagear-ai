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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.datagear.ai.dashboard.DashboardPlan.PlannedChart;
import org.junit.Test;

/**
 * {@linkplain DashboardHtmlBuilder}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class DashboardHtmlBuilderTest
{
	protected final DashboardHtmlBuilder builder = new DashboardHtmlBuilder();

	@Test
	public void testBuildSingleChart()
	{
		DashboardPlan plan = new DashboardPlan();
		plan.setTitle("订单看板");

		PlannedChart chart = new PlannedChart();
		chart.setTitle("客户金额");
		chart.setPluginId("org.datagear.v2.bar");
		chart.setRow(0);
		chart.setCol(0);
		chart.setColSpan(12);

		plan.getCharts().add(chart);

		String html = builder.build(plan, false);

		assertTrue(html.contains("<title>订单看板</title>"));
		assertTrue(html.contains("grid-template-columns:repeat(12,1fr)"));
		assertTrue(html.contains("grid-column:1 / span 12;grid-row:1 / span 1;"));
		assertTrue(html.contains("dg-chart-widget=\"ai-chart-1\""));
		assertTrue(html.contains("客户金额"));
	}

	@Test
	public void testBuildTwoCharts()
	{
		DashboardPlan plan = new DashboardPlan();

		PlannedChart a = new PlannedChart();
		a.setRow(0);
		a.setCol(0);
		a.setColSpan(6);

		PlannedChart b = new PlannedChart();
		b.setRow(0);
		b.setCol(6);
		b.setColSpan(6);

		plan.getCharts().add(a);
		plan.getCharts().add(b);

		String html = builder.build(plan, false);

		assertTrue(html.contains("grid-column:1 / span 6;grid-row:1 / span 1;"));
		assertTrue(html.contains("grid-column:7 / span 6;grid-row:1 / span 1;"));
		assertTrue(html.contains("dg-chart-widget=\"ai-chart-2\""));
	}

	@Test
	public void testBuildEscapesTitle()
	{
		DashboardPlan plan = new DashboardPlan();
		plan.setTitle("<script>alert(1)</script>");

		PlannedChart chart = new PlannedChart();
		chart.setTitle("<b>x</b>");
		plan.getCharts().add(chart);

		String html = builder.build(plan, false);

		assertFalse(html.contains("<script>alert(1)</script>"));
		assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
		assertTrue(html.contains("&lt;b&gt;x&lt;/b&gt;"));
	}

	@Test
	public void testPreviewStyle()
	{
		DashboardPlan plan = new DashboardPlan();
		plan.getCharts().add(new PlannedChart());

		String preview = builder.build(plan, true);
		String save = builder.build(plan, false);

		assertTrue(preview.contains("border:1px dashed"));
		assertFalse(save.contains("border:1px dashed"));
	}

	@Test
	public void testOutOfGridClamped()
	{
		DashboardPlan plan = new DashboardPlan();

		PlannedChart chart = new PlannedChart();
		chart.setCol(10);
		chart.setColSpan(12);
		plan.getCharts().add(chart);

		String html = builder.build(plan, false);

		assertTrue(html.contains("grid-column:11 / span 2;"));
	}
}
