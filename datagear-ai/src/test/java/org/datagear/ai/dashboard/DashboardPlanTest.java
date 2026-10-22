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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.datagear.ai.AiException;
import org.junit.Test;

/**
 * {@linkplain DashboardPlanParser}与{@linkplain DashboardPlanValidator}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class DashboardPlanTest
{
	protected final DashboardPlanParser parser = new DashboardPlanParser();

	protected final DashboardPlanValidator validator = new DashboardPlanValidator();

	protected static final List<ChartPluginInfo> PLUGINS = Arrays.asList(
			new ChartPluginInfo("org.datagear.v2.bar", "基本柱状图"),
			new ChartPluginInfo("org.datagear.v2.pie", "基本饼图"));

	protected static final List<String> FIELDS = Arrays.asList("CUSTOMER_NAME", "TOTAL");

	@Test
	public void testParsePlainJson()
	{
		DashboardPlan plan = this.parser.parse(json());

		assertEquals("订单看板", plan.getTitle());
		assertEquals(12, plan.getGridColumns());
		assertEquals(1, plan.getCharts().size());
		assertEquals("org.datagear.v2.bar", plan.getCharts().get(0).getPluginId());
		assertEquals(Arrays.asList("CUSTOMER_NAME", "TOTAL"), plan.getCharts().get(0).getFields());
	}

	@Test
	public void testParseFencedJson()
	{
		DashboardPlan plan = this.parser.parse("```json\n" + json() + "\n```");

		assertEquals(1, plan.getCharts().size());
	}

	@Test(expected = AiException.class)
	public void testParseInvalidJson()
	{
		this.parser.parse("not a json");
	}

	@Test
	public void testValidateOk()
	{
		List<String> errors = this.validator.validate(this.parser.parse(json()), PLUGINS, FIELDS);

		assertEquals(new ArrayList<String>(), errors);
	}

	@Test
	public void testValidateUnknownPlugin()
	{
		String json = json().replace("org.datagear.v2.bar", "org.datagear.v2.unknown");

		List<String> errors = this.validator.validate(this.parser.parse(json), PLUGINS, FIELDS);

		assertTrue(errors.size() > 0);
		assertTrue(errors.get(0).contains("不可用"));
	}

	@Test
	public void testValidateUnknownField()
	{
		String json = json().replace("\"CUSTOMER_NAME\"", "\"NOT_EXISTS\"");

		List<String> errors = this.validator.validate(this.parser.parse(json), PLUGINS, FIELDS);

		assertTrue(errors.get(0).contains("不存在的字段"));
	}

	@Test
	public void testValidateOverlap()
	{
		String two = "{\"title\":\"t\",\"gridColumns\":12,\"charts\":["
				+ chart("A", 0, 0, 12) + "," + chart("B", 0, 0, 12) + "]}";

		List<String> errors = this.validator.validate(this.parser.parse(two), PLUGINS, FIELDS);

		assertTrue(errors.get(0).contains("重叠"));
	}

	@Test
	public void testValidateOutOfGrid()
	{
		String two = "{\"title\":\"t\",\"gridColumns\":12,\"charts\":[" + chart("A", 0, 8, 6) + "]}";

		List<String> errors = this.validator.validate(this.parser.parse(two), PLUGINS, FIELDS);

		assertTrue(errors.get(0).contains("超出了网格范围"));
	}

	protected static String chart(String title, int row, int col, int colSpan)
	{
		return "{\"title\":\"" + title + "\",\"pluginId\":\"org.datagear.v2.bar\",\"fields\":[\"CUSTOMER_NAME\",\"TOTAL\"],"
				+ "\"config\":{},\"row\":" + row + ",\"col\":" + col + ",\"rowSpan\":1,\"colSpan\":" + colSpan + "}";
	}

	protected static String json()
	{
		return "{\"title\":\"订单看板\",\"gridColumns\":12,\"charts\":["
				+ "{\"title\":\"客户订单金额\",\"pluginId\":\"org.datagear.v2.bar\",\"fields\":[\"CUSTOMER_NAME\",\"TOTAL\"],"
				+ "\"config\":{},\"row\":0,\"col\":0,\"rowSpan\":1,\"colSpan\":6}]}";
	}
}
