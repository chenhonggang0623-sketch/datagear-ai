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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/**
 * {@linkplain AiUsageCalculator}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class AiUsageCalculatorTest
{
	@Test
	public void testCalculate()
	{
		Date now = new Date();

		Calendar yesterday = Calendar.getInstance();
		yesterday.setTime(now);
		yesterday.add(Calendar.DAY_OF_MONTH, -1);

		List<Map<String, Object>> genRows = new ArrayList<Map<String, Object>>();
		genRows.add(genRow("p1", "s1", true, null, 10, "### customers（客户）\n### orders（订单）", now));
		genRows.add(genRow("p1", "s2", false, "SQL执行失败：列不存在", 20, "### orders（订单）", now));
		genRows.add(genRow("p2", "s1", false, null, 30, null, yesterday.getTime()));

		List<Map<String, Object>> tokenRows = new ArrayList<Map<String, Object>>();
		tokenRows.add(tokenRow("u1", "2026-10-27", 100));
		tokenRows.add(tokenRow("u2", "2026-10-26", 50));

		List<Map<String, Object>> chatRows = new ArrayList<Map<String, Object>>();
		Map<String, Object> chat = new LinkedHashMap<String, Object>();
		chat.put("role", "ASSISTANT");
		chat.put("createTime", now);
		chatRows.add(chat);

		AiUsageReport report = new AiUsageCalculator().calculate(7, genRows, tokenRows, chatRows, now);

		assertEquals(3, report.getGenTotal());
		assertEquals(1, report.getAdopted());
		assertEquals(1, report.getFailed());
		assertEquals(33, report.getAdoptionRate());
		assertEquals(33, report.getFailureRate());
		assertEquals(20, report.getAvgCostMs());
		assertEquals(150, report.getTokenTotal());
		assertEquals(1, report.getChatCount());
		assertEquals(7, report.getTrend().size());

		assertEquals("p1", report.getProviders().get(0).get("providerId"));
		assertEquals(2L, report.getProviders().get(0).get("count"));

		assertEquals("orders", report.getTables().get(0).get("table"));
		assertEquals(2L, report.getTables().get(0).get("count"));
		assertEquals("customers", report.getTables().get(1).get("table"));

		assertEquals("u1", report.getQuotaRanks().get(0).get("userId"));
		assertEquals(100L, report.getQuotaRanks().get(0).get("count"));
		assertTrue(((String) report.getFailures().get(0).get("reason")).contains("列不存在"));
	}

	protected Map<String, Object> genRow(String providerId, String schemaId, boolean adopted, String error,
			long costMs, String tableContext, Date createTime)
	{
		Map<String, Object> row = new LinkedHashMap<String, Object>();
		row.put("providerId", providerId);
		row.put("schemaId", schemaId);
		row.put("adopted", adopted);
		row.put("error", error);
		row.put("costMs", costMs);
		row.put("tableContext", tableContext);
		row.put("createTime", createTime);

		return row;
	}

	protected Map<String, Object> tokenRow(String userId, String usageDate, long tokens)
	{
		Map<String, Object> row = new LinkedHashMap<String, Object>();
		row.put("userId", userId);
		row.put("usageDate", usageDate);
		row.put("tokens", tokens);

		return row;
	}
}
