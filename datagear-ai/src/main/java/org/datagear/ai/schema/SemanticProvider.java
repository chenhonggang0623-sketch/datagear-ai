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
 * 语义层提供者。
 * <p>
 * 具体实现位于Web层，从平台持久化数据读取语义条目。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public interface SemanticProvider
{
	/**
	 * 获取指定数据源的全部语义条目。
	 *
	 * @param schemaId
	 * @return 无语义时返回空列表，不能返回{@code null}
	 */
	List<SemanticEntry> getSemantics(String schemaId);
}
