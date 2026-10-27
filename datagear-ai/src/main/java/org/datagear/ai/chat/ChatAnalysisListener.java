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

import org.datagear.ai.sql.SqlExecutionResult;

/**
 * 分析工作台过程监听器。
 *
 * @author datagear@163.com
 *
 */
public interface ChatAnalysisListener
{
	/** 空实现 */
	ChatAnalysisListener NONE = new ChatAnalysisListener()
	{
	};

	/**
	 * 生成SQL后回调。
	 *
	 * @param sql
	 */
	default void onSql(String sql)
	{
	}

	/**
	 * 查询执行完成后回调。
	 *
	 * @param result
	 */
	default void onResult(SqlExecutionResult result)
	{
	}

	/**
	 * 结论文本增量回调。
	 *
	 * @param delta
	 */
	default void onAnswerDelta(String delta)
	{
	}
}
