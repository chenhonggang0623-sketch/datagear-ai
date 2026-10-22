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

import org.datagear.management.domain.AiProviderEntity;

/**
 * {@linkplain AiProviderEntity}业务服务接口。
 *
 * @author datagear@163.com
 *
 */
public interface AiProviderService extends EntityService<String, AiProviderEntity>
{
	/**
	 * 获取所有已启用的模型配置。
	 *
	 * @return
	 */
	List<AiProviderEntity> getEnabledProviders();

	/**
	 * 获取指定ID的已启用模型配置，未启用或不存在时返回{@code null}。
	 *
	 * @param id
	 * @return
	 */
	AiProviderEntity getEnabledProvider(String id);
}
