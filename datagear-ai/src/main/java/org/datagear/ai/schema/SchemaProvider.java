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

import org.datagear.meta.SimpleTable;
import org.datagear.meta.Table;

/**
 * 数据源元数据提供者。
 * <p>
 * 具体实现位于Web层，复用平台现有的数据源元数据解析与缓存能力，避免AI模块依赖Web层。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public interface SchemaProvider
{
	/**
	 * 获取数据源下的表列表（仅表名与注释）。
	 *
	 * @param schemaId
	 *            数据源ID
	 * @return
	 */
	List<SimpleTable> getTables(String schemaId);

	/**
	 * 获取指定表的完整元数据（含列、主键）。
	 *
	 * @param schemaId
	 *            数据源ID
	 * @param tableName
	 *            表名
	 * @return 表不存在时返回{@code null}
	 */
	Table getTable(String schemaId, String tableName);

	/**
	 * 获取数据源对应的数据库方言名称，比如：{@code mysql}、{@code postgresql}。
	 *
	 * @param schemaId
	 *            数据源ID
	 * @return 无法识别时返回{@code null}
	 */
	String getDialect(String schemaId);
}
