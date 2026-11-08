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

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI平台指标报告。
 *
 * @author datagear@163.com
 *
 */
public class AiUsageReport implements Serializable
{
	private static final long serialVersionUID = 1L;

	/** 统计天数 */
	private int days = 7;

	/** 生成次数 */
	private int genTotal = 0;

	/** 采纳次数 */
	private int adopted = 0;

	/** 采纳时被用户修正过SQL的数量 */
	private int corrected = 0;

	/** 修正率，占采纳数的百分比 */
	private int correctionRate = 0;

	/** 失败次数 */
	private int failed = 0;

	/** 采纳率（百分比） */
	private int adoptionRate = 0;

	/** 失败率（百分比） */
	private int failureRate = 0;

	/** 平均耗时（毫秒） */
	private long avgCostMs = 0;

	/** token 总量 */
	private long tokenTotal = 0;

	/** 工作台消息数 */
	private int chatCount = 0;

	/** 按天趋势 */
	private List<Map<String, Object>> trend = new ArrayList<Map<String, Object>>();

	/** 按 provider 分布 */
	private List<Map<String, Object>> providers = new ArrayList<Map<String, Object>>();

	/** 高频数据源 */
	private List<Map<String, Object>> schemas = new ArrayList<Map<String, Object>>();

	/** 高频表 */
	private List<Map<String, Object>> tables = new ArrayList<Map<String, Object>>();

	/** 失败原因 */
	private List<Map<String, Object>> failures = new ArrayList<Map<String, Object>>();

	/** 配额消耗排行 */
	private List<Map<String, Object>> quotaRanks = new ArrayList<Map<String, Object>>();

	public AiUsageReport()
	{
		super();
	}

	public int getDays()
	{
		return days;
	}

	public void setDays(int days)
	{
		this.days = days;
	}

	public int getGenTotal()
	{
		return genTotal;
	}

	public void setGenTotal(int genTotal)
	{
		this.genTotal = genTotal;
	}

	public int getCorrected()
	{
		return corrected;
	}

	public void setCorrected(int corrected)
	{
		this.corrected = corrected;
	}

	public int getCorrectionRate()
	{
		return correctionRate;
	}

	public void setCorrectionRate(int correctionRate)
	{
		this.correctionRate = correctionRate;
	}

	public int getAdopted()
	{
		return adopted;
	}

	public void setAdopted(int adopted)
	{
		this.adopted = adopted;
	}

	public int getFailed()
	{
		return failed;
	}

	public void setFailed(int failed)
	{
		this.failed = failed;
	}

	public int getAdoptionRate()
	{
		return adoptionRate;
	}

	public void setAdoptionRate(int adoptionRate)
	{
		this.adoptionRate = adoptionRate;
	}

	public int getFailureRate()
	{
		return failureRate;
	}

	public void setFailureRate(int failureRate)
	{
		this.failureRate = failureRate;
	}

	public long getAvgCostMs()
	{
		return avgCostMs;
	}

	public void setAvgCostMs(long avgCostMs)
	{
		this.avgCostMs = avgCostMs;
	}

	public long getTokenTotal()
	{
		return tokenTotal;
	}

	public void setTokenTotal(long tokenTotal)
	{
		this.tokenTotal = tokenTotal;
	}

	public int getChatCount()
	{
		return chatCount;
	}

	public void setChatCount(int chatCount)
	{
		this.chatCount = chatCount;
	}

	public List<Map<String, Object>> getTrend()
	{
		return trend;
	}

	public void setTrend(List<Map<String, Object>> trend)
	{
		this.trend = trend;
	}

	public List<Map<String, Object>> getProviders()
	{
		return providers;
	}

	public void setProviders(List<Map<String, Object>> providers)
	{
		this.providers = providers;
	}

	public List<Map<String, Object>> getSchemas()
	{
		return schemas;
	}

	public void setSchemas(List<Map<String, Object>> schemas)
	{
		this.schemas = schemas;
	}

	public List<Map<String, Object>> getTables()
	{
		return tables;
	}

	public void setTables(List<Map<String, Object>> tables)
	{
		this.tables = tables;
	}

	public List<Map<String, Object>> getFailures()
	{
		return failures;
	}

	public void setFailures(List<Map<String, Object>> failures)
	{
		this.failures = failures;
	}

	public List<Map<String, Object>> getQuotaRanks()
	{
		return quotaRanks;
	}

	public void setQuotaRanks(List<Map<String, Object>> quotaRanks)
	{
		this.quotaRanks = quotaRanks;
	}

	/**
	 * 构造排序后的排行条目。
	 *
	 * @param nameKey
	 * @param name
	 * @param count
	 * @return
	 */
	public static Map<String, Object> rankItem(String nameKey, String name, long count)
	{
		Map<String, Object> map = new LinkedHashMap<String, Object>();
		map.put(nameKey, name);
		map.put("count", count);

		return map;
	}
}
