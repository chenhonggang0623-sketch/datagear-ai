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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.datagear.util.StringUtil;

/**
 * AI平台指标计算器。
 * <p>
 * 只做内存聚合，不执行自定义SQL；输入数据由固定查询按时间范围取得。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiUsageCalculator
{
	/** 排行条目数量 */
	public static final int RANK_LIMIT = 10;

	/** 失败原因最大长度 */
	public static final int FAILURE_REASON_LENGTH = 80;

	protected static final Pattern TABLE_NAME_PATTERN = Pattern.compile("^###\\s+([^\\s（(]+)",
			Pattern.MULTILINE);

	/**
	 * 计算指标。
	 *
	 * @param days
	 * @param genRows
	 * @param tokenRows
	 * @param chatRows
	 * @param now
	 * @return
	 */
	public AiUsageReport calculate(int days, List<Map<String, Object>> genRows,
			List<Map<String, Object>> tokenRows, List<Map<String, Object>> chatRows, Date now)
	{
		AiUsageReport report = new AiUsageReport();
		report.setDays(days);

		long totalCost = 0;
		Map<String, Integer> providerCounts = new LinkedHashMap<String, Integer>();
		Map<String, Integer> schemaCounts = new LinkedHashMap<String, Integer>();
		Map<String, Integer> tableCounts = new LinkedHashMap<String, Integer>();
		Map<String, Integer> failureCounts = new LinkedHashMap<String, Integer>();
		Map<String, Long> trendGen = new LinkedHashMap<String, Long>();
		Map<String, Long> trendChat = new LinkedHashMap<String, Long>();
		Map<String, Long> trendTokens = new LinkedHashMap<String, Long>();

		SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");

		for (String date : buildDateRange(days, now))
		{
			trendGen.put(date, 0L);
			trendChat.put(date, 0L);
			trendTokens.put(date, 0L);
		}

		if (genRows != null)
		{
			report.setGenTotal(genRows.size());

			for (Map<String, Object> row : genRows)
			{
				if (isTruthy(row.get("adopted")))
					report.setAdopted(report.getAdopted() + 1);

				if (isTruthy(row.get("corrected")))
					report.setCorrected(report.getCorrected() + 1);

				String error = asString(row.get("error"));

				if (!StringUtil.isEmpty(error))
					report.setFailed(report.getFailed() + 1);

				totalCost += asLong(row.get("costMs"));

				String providerId = asString(row.get("providerId"));

				if (StringUtil.isEmpty(providerId))
					providerId = "未指定";

				increase(providerCounts, providerId);

				String schemaId = asString(row.get("schemaId"));

				if (!StringUtil.isEmpty(schemaId))
					increase(schemaCounts, schemaId);

				for (String tableName : extractTables(asString(row.get("tableContext"))))
					increase(tableCounts, tableName);

				if (!StringUtil.isEmpty(error))
					increase(failureCounts, normalizeFailure(error));

				Date createTime = asDate(row.get("createTime"));

				if (createTime != null)
				{
					String date = dateFormat.format(createTime);

					if (trendGen.containsKey(date))
						trendGen.put(date, trendGen.get(date) + 1);
				}
			}
		}

		if (genRows != null && !genRows.isEmpty())
			report.setAvgCostMs(totalCost / genRows.size());

		if (tokenRows != null)
		{
			Map<String, Long> userTokens = new LinkedHashMap<String, Long>();

			for (Map<String, Object> row : tokenRows)
			{
				long tokens = asLong(row.get("tokens"));
				report.setTokenTotal(report.getTokenTotal() + tokens);

				String userId = asString(row.get("userId"));

				if (StringUtil.isEmpty(userId))
					userId = "未知";

				userTokens.put(userId, (userTokens.containsKey(userId) ? userTokens.get(userId) : 0L) + tokens);

				String date = asString(row.get("usageDate"));

				if (date != null && trendTokens.containsKey(date))
					trendTokens.put(date, trendTokens.get(date) + tokens);
			}

			report.setQuotaRanks(longRank(userTokens, "userId", RANK_LIMIT));
		}

		if (chatRows != null)
		{
			for (Map<String, Object> row : chatRows)
			{
				if (!"ASSISTANT".equalsIgnoreCase(asString(row.get("role"))))
					continue;

				report.setChatCount(report.getChatCount() + 1);

				Date createTime = asDate(row.get("createTime"));

				if (createTime != null)
				{
					String date = dateFormat.format(createTime);

					if (trendChat.containsKey(date))
						trendChat.put(date, trendChat.get(date) + 1);
				}
			}
		}

		report.setAdoptionRate(percent(report.getAdopted(), report.getGenTotal()));
		report.setCorrectionRate(percent(report.getCorrected(), report.getAdopted()));
		report.setFailureRate(percent(report.getFailed(), report.getGenTotal()));

		List<Map<String, Object>> trend = new ArrayList<Map<String, Object>>();

		for (String date : trendGen.keySet())
		{
			Map<String, Object> item = new LinkedHashMap<String, Object>();
			item.put("date", date);
			item.put("gen", trendGen.get(date));
			item.put("chat", trendChat.get(date));
			item.put("tokens", trendTokens.get(date));

			trend.add(item);
		}

		report.setTrend(trend);
		report.setProviders(intRank(providerCounts, "providerId", RANK_LIMIT));
		report.setSchemas(intRank(schemaCounts, "schemaId", RANK_LIMIT));
		report.setTables(intRank(tableCounts, "table", RANK_LIMIT));
		report.setFailures(intRank(failureCounts, "reason", RANK_LIMIT));

		return report;
	}

	protected List<String> buildDateRange(int days, Date now)
	{
		List<String> re = new ArrayList<String>();

		Calendar calendar = Calendar.getInstance();
		calendar.setTime(now);
		calendar.set(Calendar.HOUR_OF_DAY, 0);
		calendar.set(Calendar.MINUTE, 0);
		calendar.set(Calendar.SECOND, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		calendar.add(Calendar.DAY_OF_MONTH, -(days - 1));

		SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");

		for (int i = 0; i < days; i++)
		{
			re.add(format.format(calendar.getTime()));
			calendar.add(Calendar.DAY_OF_MONTH, 1);
		}

		return re;
	}

	protected Set<String> extractTables(String tableContext)
	{
		Set<String> re = new LinkedHashSet<String>();

		if (StringUtil.isEmpty(tableContext))
			return re;

		Matcher matcher = TABLE_NAME_PATTERN.matcher(tableContext);

		while (matcher.find())
			re.add(matcher.group(1).trim());

		return re;
	}

	protected String normalizeFailure(String error)
	{
		String re = error.replace("\r", " ").replace("\n", " ").replace("|", "/").trim();

		if (re.length() > FAILURE_REASON_LENGTH)
			re = re.substring(0, FAILURE_REASON_LENGTH) + "...";

		return re;
	}

	protected void increase(Map<String, Integer> map, String key)
	{
		Integer value = map.get(key);
		map.put(key, (value == null ? 1 : value + 1));
	}

	protected List<Map<String, Object>> intRank(Map<String, Integer> map, String nameKey, int limit)
	{
		List<Map.Entry<String, Integer>> entries = new ArrayList<Map.Entry<String, Integer>>(map.entrySet());
		entries.sort(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed());

		List<Map<String, Object>> re = new ArrayList<Map<String, Object>>();

		for (int i = 0; i < entries.size() && i < limit; i++)
			re.add(AiUsageReport.rankItem(nameKey, entries.get(i).getKey(), entries.get(i).getValue()));

		return re;
	}

	protected List<Map<String, Object>> longRank(Map<String, Long> map, String nameKey, int limit)
	{
		List<Map.Entry<String, Long>> entries = new ArrayList<Map.Entry<String, Long>>(map.entrySet());
		entries.sort(Comparator.<Map.Entry<String, Long>>comparingLong(Map.Entry::getValue).reversed());

		List<Map<String, Object>> re = new ArrayList<Map<String, Object>>();

		for (int i = 0; i < entries.size() && i < limit; i++)
			re.add(AiUsageReport.rankItem(nameKey, entries.get(i).getKey(), entries.get(i).getValue()));

		return re;
	}

	protected int percent(int value, int total)
	{
		return (total <= 0 ? 0 : value * 100 / total);
	}

	protected boolean isTruthy(Object value)
	{
		if (value == null)
			return false;

		if (value instanceof Boolean)
			return ((Boolean) value).booleanValue();

		return "true".equals(String.valueOf(value).trim().toLowerCase(Locale.ROOT));
	}

	protected String asString(Object value)
	{
		return (value == null ? null : String.valueOf(value));
	}

	protected long asLong(Object value)
	{
		if (value instanceof Number)
			return ((Number) value).longValue();

		if (value != null)
		{
			try
			{
				return Long.parseLong(String.valueOf(value).trim());
			}
			catch (NumberFormatException e)
			{
			}
		}

		return 0;
	}

	protected Date asDate(Object value)
	{
		if (value instanceof Date)
			return (Date) value;

		return null;
	}
}
