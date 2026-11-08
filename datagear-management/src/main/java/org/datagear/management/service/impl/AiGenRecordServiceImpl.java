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

package org.datagear.management.service.impl;

import java.util.Map;

import org.apache.ibatis.session.SqlSessionFactory;
import org.datagear.management.domain.AiGenRecordEntity;
import org.datagear.management.service.AiGenRecordService;
import org.datagear.management.util.PagingQuery;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.datagear.util.query.PagingData;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * {@linkplain AiGenRecordService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiGenRecordServiceImpl extends AbstractAiEntityService<AiGenRecordEntity>
		implements AiGenRecordService
{
	protected static final String SQL_NAMESPACE = AiGenRecordEntity.class.getName();

	public AiGenRecordServiceImpl()
	{
		super();
	}

	public AiGenRecordServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiGenRecordServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public PagingData<AiGenRecordEntity> pagingQueryByUser(String userId, String type, PagingQuery pagingQuery)
	{
		Map<String, Object> params = buildParamMap();

		if (userId != null)
			params.put("userId", userId);

		if (type != null)
			params.put("type", type);

		return pagingQuery(pagingQuery, params, false);
	}

	@Override
	public boolean updateAdopted(String id, boolean adopted)
	{
		AiGenRecordEntity entity = getById(id);

		if (entity == null)
			return false;

		entity.setAdopted(adopted);

		return update(entity);
	}

	@Override
	public boolean updateCorrected(String id, boolean corrected)
	{
		AiGenRecordEntity entity = getById(id);

		if (entity == null)
			return false;

		entity.setCorrected(corrected);

		return update(entity);
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
