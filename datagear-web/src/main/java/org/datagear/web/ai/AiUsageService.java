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
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.mybatis.spring.SqlSessionTemplate;

/**
 * AI平台指标查询服务。
 * <p>
 * 只使用固定查询与固定时间范围，不提供自定义SQL入口。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiUsageService
{
	public static final String SQL_NAMESPACE = "org.datagear.web.ai.AiUsageMapper";

	/** 允许的时间范围 */
	public static final int[] ALLOWED_DAYS = new int[] { 7, 30, 90 };

	/** 统计行数的固定表名 */
	public static final String[] TABLE_NAMES = new String[] { "DATAGEAR_AI_CHAT_SESSION",
			"DATAGEAR_AI_CHAT_MESSAGE", "DATAGEAR_AI_GEN_RECORD", "DATAGEAR_AI_TOKEN_USAGE",
			"DATAGEAR_AI_REPORT_TASK", "DATAGEAR_AI_REPORT_TASK_HISTORY", "DATAGEAR_AI_NOTIFICATION" };

	private SqlSessionTemplate sqlSessionTemplate;

	private AiUsageCalculator calculator = new AiUsageCalculator();

	public AiUsageService()
	{
		super();
	}

	public AiUsageService(SqlSessionTemplate sqlSessionTemplate)
	{
		super();
		this.sqlSessionTemplate = sqlSessionTemplate;
	}

	public SqlSessionTemplate getSqlSessionTemplate()
	{
		return sqlSessionTemplate;
	}

	public void setSqlSessionTemplate(SqlSessionTemplate sqlSessionTemplate)
	{
		this.sqlSessionTemplate = sqlSessionTemplate;
	}

	public AiUsageCalculator getCalculator()
	{
		return calculator;
	}

	public void setCalculator(AiUsageCalculator calculator)
	{
		this.calculator = calculator;
	}

	/**
	 * 查询指标报告。
	 *
	 * @param days
	 *            只允许 7、30、90
	 * @return
	 */
	public AiUsageReport report(int days)
	{
		if (!isAllowedDays(days))
			days = ALLOWED_DAYS[0];

		Date now = new Date();

		Calendar start = Calendar.getInstance();
		start.setTime(now);
		start.set(Calendar.HOUR_OF_DAY, 0);
		start.set(Calendar.MINUTE, 0);
		start.set(Calendar.SECOND, 0);
		start.set(Calendar.MILLISECOND, 0);
		start.add(Calendar.DAY_OF_MONTH, -(days - 1));

		Date startTime = start.getTime();
		String startDate = new SimpleDateFormat("yyyy-MM-dd").format(startTime);

		Map<String, Object> params = new HashMap<String, Object>();
		params.put("startTime", startTime);
		params.put("startDate", startDate);

		List<Map<String, Object>> genRows = this.sqlSessionTemplate
				.selectList(SQL_NAMESPACE + ".genRecords", params);
		List<Map<String, Object>> tokenRows = this.sqlSessionTemplate
				.selectList(SQL_NAMESPACE + ".tokenUsage", params);
		List<Map<String, Object>> chatRows = this.sqlSessionTemplate
				.selectList(SQL_NAMESPACE + ".chatMessages", params);

		return this.calculator.calculate(days, genRows, tokenRows, chatRows, now);
	}

	/**
	 * 查询各表行数。
	 * <p>
	 * 表名来自固定白名单，不接受外部输入。
	 * </p>
	 *
	 * @return
	 */
	public List<Map<String, Object>> tableCounts()
	{
		List<Map<String, Object>> re = new java.util.ArrayList<Map<String, Object>>();

		for (String tableName : TABLE_NAMES)
		{
			Map<String, Object> params = new HashMap<String, Object>();
			params.put("tableName", tableName);

			Object count = this.sqlSessionTemplate.selectOne(SQL_NAMESPACE + ".countTable", params);

			Map<String, Object> item = new java.util.LinkedHashMap<String, Object>();
			item.put("name", tableName);
			item.put("rowCount", (count instanceof Number ? ((Number) count).longValue() : 0L));

			re.add(item);
		}

		return re;
	}

	public boolean isAllowedDays(int days)
	{
		for (int allowed : ALLOWED_DAYS)
		{
			if (allowed == days)
				return true;
		}

		return false;
	}
}
