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
 * SQL预编译检查器。
 * <p>
 * 只读校验通过后，交给数据库预编译一次，用于发现字段不存在、表不存在等语义错误。
 * 预编译不执行查询，不返回任何数据。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public interface SqlPrecompileChecker
{
	/**
	 * 预编译SQL。
	 *
	 * @param schemaId
	 *            数据源ID
	 * @param sql
	 *            只读SQL
	 * @return 成功返回{@code null}，失败返回错误信息
	 */
	String check(String schemaId, String sql);
}
