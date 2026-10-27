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

import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import org.mybatis.spring.SqlSessionTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AI数据保留清理服务。
 *
 * @author datagear@163.com
 *
 */
public class AiCleanupService
{
	private static final Logger logger = LoggerFactory.getLogger(AiCleanupService.class);

	public static final String SQL_NAMESPACE = "org.datagear.web.ai.AiUsageMapper";

	/** 会话保留天数 */
	private int sessionDays = 90;

	/** 生成记录保留天数 */
	private int genRecordDays = 180;

	/** 定时任务历史保留天数 */
	private int taskHistoryDays = 30;

	private SqlSessionTemplate sqlSessionTemplate;

	public AiCleanupService()
	{
		super();
	}

	public AiCleanupService(SqlSessionTemplate sqlSessionTemplate)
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

	public int getSessionDays()
	{
		return sessionDays;
	}

	public void setSessionDays(int sessionDays)
	{
		this.sessionDays = sessionDays;
	}

	public int getGenRecordDays()
	{
		return genRecordDays;
	}

	public void setGenRecordDays(int genRecordDays)
	{
		this.genRecordDays = genRecordDays;
	}

	public int getTaskHistoryDays()
	{
		return taskHistoryDays;
	}

	public void setTaskHistoryDays(int taskHistoryDays)
	{
		this.taskHistoryDays = taskHistoryDays;
	}

	/**
	 * 执行清理。
	 *
	 * @return 各表删除行数
	 */
	public Map<String, Object> cleanup()
	{
		Map<String, Object> re = new LinkedHashMap<String, Object>();

		Date sessionBefore = daysBefore(this.sessionDays);
		Date genBefore = daysBefore(this.genRecordDays);
		Date historyBefore = daysBefore(this.taskHistoryDays);

		re.put("chatMessages", deleteBefore("deleteChatMessagesBefore", sessionBefore));
		re.put("chatSessions", deleteBefore("deleteChatSessionsBefore", sessionBefore));
		re.put("genRecords", deleteBefore("deleteGenRecordsBefore", genBefore));
		re.put("taskHistory", deleteBefore("deleteTaskHistoryBefore", historyBefore));

		logger.info("AI cleanup finished: {}", re);

		return re;
	}

	protected int deleteBefore(String statement, Date before)
	{
		Map<String, Object> params = new LinkedHashMap<String, Object>();
		params.put("before", before);

		try
		{
			return this.sqlSessionTemplate.delete(SQL_NAMESPACE + "." + statement, params);
		}
		catch (Exception e)
		{
			logger.warn("AI cleanup [" + statement + "] failed", e);
			return 0;
		}
	}

	protected Date daysBefore(int days)
	{
		Calendar calendar = Calendar.getInstance();
		calendar.add(Calendar.DAY_OF_MONTH, -days);

		return calendar.getTime();
	}
}
