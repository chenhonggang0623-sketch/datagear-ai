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

package org.datagear.ai.schema;

import java.util.List;

/**
 * 列统计信息提供者。
 * <p>
 * 仅在管理员开启「发送字段统计信息」时使用，返回的必须是聚合值，不得包含任何原始数据值。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public interface StatisticsProvider
{
	/**
	 * 获取指定表的列统计信息。
	 *
	 * @param schemaId
	 *            数据源ID
	 * @param tableName
	 *            表名
	 * @return 无法统计时返回空列表，不得抛出异常中断生成流程
	 */
	List<ColumnStatistics> getStatistics(String schemaId, String tableName);
}
