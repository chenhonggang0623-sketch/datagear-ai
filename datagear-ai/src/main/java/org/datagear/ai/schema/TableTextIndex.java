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
import java.util.Map;

/**
 * 数据源全量表检索索引。
 * <p>
 * 提供每张表的检索文本（表名、注释、列名、列注释）与分列提示文本，
 * 用于上千张表时按字段语义召回，避免只靠表名或候选池遗漏相关表。
 * 实现方负责缓存与失效。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public interface TableTextIndex
{
	/**
	 * 获取全部表的检索文本。
	 *
	 * @param schemaId
	 *            数据源ID
	 * @return 表名 - 文本，索引不可用时应返回{@code null}或空
	 */
	Map<String, String> getTableTexts(String schemaId);

	/**
	 * 获取全部表的列提示文本。
	 *
	 * @param schemaId
	 *            数据源ID
	 * @return 表名 - 列的“列名 注释”文本列表
	 */
	Map<String, List<String>> getTableColumns(String schemaId);
}
