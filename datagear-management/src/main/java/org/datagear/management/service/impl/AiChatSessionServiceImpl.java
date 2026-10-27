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

import java.util.Date;
import java.util.Map;

import org.apache.ibatis.session.SqlSessionFactory;
import org.datagear.management.domain.AiChatSessionEntity;
import org.datagear.management.service.AiChatSessionService;
import org.datagear.management.util.PagingQuery;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.datagear.util.query.PagingData;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * {@linkplain AiChatSessionService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiChatSessionServiceImpl extends AbstractMybatisEntityService<String, AiChatSessionEntity>
		implements AiChatSessionService
{
	protected static final String SQL_NAMESPACE = AiChatSessionEntity.class.getName();

	public AiChatSessionServiceImpl()
	{
		super();
	}

	public AiChatSessionServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiChatSessionServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public PagingData<AiChatSessionEntity> pagingQueryByUser(String userId, PagingQuery pagingQuery)
	{
		Map<String, Object> params = buildParamMap();

		if (userId != null)
			params.put("userId", userId);

		return pagingQuery(pagingQuery, params, false);
	}

	@Override
	public boolean updateTitle(String id, String title)
	{
		AiChatSessionEntity entity = getById(id);

		if (entity == null)
			return false;

		entity.setTitle(title);
		entity.setUpdateTime(new Date());

		return update(entity);
	}

	@Override
	public boolean touch(String id)
	{
		AiChatSessionEntity entity = getById(id);

		if (entity == null)
			return false;

		entity.setUpdateTime(new Date());

		return update(entity);
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
