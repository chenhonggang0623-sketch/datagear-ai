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

import org.datagear.management.domain.AiGenRecordEntity;
import org.datagear.management.util.PagingQuery;
import org.datagear.util.query.PagingData;

/**
 * {@linkplain AiGenRecordEntity}业务服务接口。
 *
 * @author datagear@163.com
 *
 */
public interface AiGenRecordService extends EntityService<String, AiGenRecordEntity>
{
	/**
	 * 分页查询指定用户的生成记录。
	 *
	 * @param userId
	 *            用户ID，为{@code null}时不限制
	 * @param type
	 *            生成类型，为{@code null}时不限制
	 * @param pagingQuery
	 * @return
	 */
	PagingData<AiGenRecordEntity> pagingQueryByUser(String userId, String type, PagingQuery pagingQuery);

	/**
	 * 标记记录是否已被采纳。
	 *
	 * @param id
	 * @param adopted
	 * @return
	 */
	boolean updateAdopted(String id, boolean adopted);

	/**
	 * 标记记录在保存时是否被用户修正过。
	 *
	 * @param id
	 * @param corrected
	 * @return
	 */
	boolean updateCorrected(String id, boolean corrected);
}
