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

package org.datagear.ai.chat;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * {@linkplain ChatReportHtmlBuilder}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class ChatReportHtmlBuilderTest
{
	@Test
	public void testBuild()
	{
		ChatReportHtmlBuilder builder = new ChatReportHtmlBuilder();

		List<String> columns = Arrays.asList("REGION", "TOTAL");
		List<List<String>> rows = Arrays.asList(Arrays.asList("华东", "<script>"), Arrays.asList("华北", "800"));

		String html = builder.build("区域金额", "华东最高", "SELECT 1", columns, rows, false);

		assertTrue(html.contains("<title>区域金额</title>"));
		assertTrue(html.contains("华东最高"));
		assertTrue(html.contains("SELECT 1"));
		assertTrue(html.contains("<th>REGION</th>"));
		assertTrue(html.contains("<td>华东</td>"));

		// 结果值必须转义
		assertTrue(html.contains("&lt;script&gt;"));
		assertFalse(html.contains("<script>"));
		assertFalse(html.contains("已按行数上限截断"));
	}

	@Test
	public void testTruncatedNote()
	{
		ChatReportHtmlBuilder builder = new ChatReportHtmlBuilder();

		String html = builder.build("报表", "结论", null, Arrays.asList("A"), new ArrayList<List<String>>(), true);

		assertTrue(html.contains("已按行数上限截断"));
		assertFalse(html.contains("查询SQL"));
	}

	@Test
	public void testMaxRenderRows()
	{
		ChatReportHtmlBuilder builder = new ChatReportHtmlBuilder();

		List<List<String>> rows = new ArrayList<List<String>>();

		for (int i = 0; i < ChatReportHtmlBuilder.MAX_RENDER_ROWS + 10; i++)
			rows.add(Arrays.asList(String.valueOf(i)));

		String html = builder.build("报表", "结论", "SELECT 1", Arrays.asList("A"), rows, false);

		assertTrue(html.contains("<td>0</td>"));
		assertTrue(html.contains("<td>" + (ChatReportHtmlBuilder.MAX_RENDER_ROWS - 1) + "</td>"));
		assertFalse(html.contains("<td>" + ChatReportHtmlBuilder.MAX_RENDER_ROWS + "</td>"));
	}
}
