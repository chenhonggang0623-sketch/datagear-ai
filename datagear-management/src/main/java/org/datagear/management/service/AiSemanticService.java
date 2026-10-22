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

package org.datagear.management.service;

import java.util.List;

import org.datagear.management.domain.AiSemanticEntity;

/**
 * {@linkplain AiSemanticEntity}业务服务接口。
 *
 * @author datagear@163.com
 *
 */
public interface AiSemanticService extends EntityService<String, AiSemanticEntity>
{
	/**
	 * 获取指定数据源的所有语义条目。
	 *
	 * @param schemaId
	 * @return
	 */
	List<AiSemanticEntity> getBySchemaId(String schemaId);

	/**
	 * 获取指定数据源、指定类型的语义条目。
	 *
	 * @param schemaId
	 * @param type
	 * @return
	 */
	List<AiSemanticEntity> getBySchemaId(String schemaId, String type);
}
