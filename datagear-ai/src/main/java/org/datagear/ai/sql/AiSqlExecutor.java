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

package org.datagear.ai.sql;

/**
 * 只读SQL执行器。
 * <p>
 * 实现必须自行完成只读校验、数据权限校验，并拒绝访问平台内置系统库。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public interface AiSqlExecutor
{
	/** 默认返回行数上限 */
	int DEFAULT_MAX_ROWS = 1000;

	/** 默认执行超时秒数 */
	int DEFAULT_TIMEOUT_SECONDS = 30;

	/**
	 * 执行只读查询SQL。
	 *
	 * @param userId
	 *            发起执行的用户ID，用于并发控制
	 * @param schemaId
	 *            数据源ID
	 * @param sql
	 *            只读查询SQL
	 * @param maxRows
	 *            返回行数上限
	 * @param timeoutSeconds
	 *            执行超时秒数
	 * @return
	 */
	SqlExecutionResult execute(String userId, String schemaId, String sql, int maxRows, int timeoutSeconds);
}
