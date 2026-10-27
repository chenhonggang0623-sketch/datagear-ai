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

import org.datagear.management.domain.AiResultEgressEntity;

/**
 * {@linkplain AiResultEgressEntity}业务服务接口。
 *
 * @author datagear@163.com
 *
 */
public interface AiResultEgressService extends EntityService<String, AiResultEgressEntity>
{
	/**
	 * 判断数据源是否允许向模型发送结果行。
	 *
	 * @param schemaId
	 * @return
	 */
	boolean isEnabled(String schemaId);

	/**
	 * 设置数据源是否允许向模型发送结果行。
	 *
	 * @param schemaId
	 * @param enabled
	 * @return
	 */
	boolean setEnabled(String schemaId, boolean enabled);
}
