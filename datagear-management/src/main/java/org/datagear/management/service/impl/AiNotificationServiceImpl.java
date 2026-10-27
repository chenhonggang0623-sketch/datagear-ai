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
import org.datagear.management.domain.AiNotificationEntity;
import org.datagear.management.service.AiNotificationService;
import org.datagear.management.util.PagingQuery;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.datagear.util.query.PagingData;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * {@linkplain AiNotificationService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiNotificationServiceImpl extends AbstractMybatisEntityService<String, AiNotificationEntity>
		implements AiNotificationService
{
	protected static final String SQL_NAMESPACE = AiNotificationEntity.class.getName();

	public AiNotificationServiceImpl()
	{
		super();
	}

	public AiNotificationServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiNotificationServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public PagingData<AiNotificationEntity> pagingQueryByUser(String userId, PagingQuery pagingQuery)
	{
		Map<String, Object> params = buildParamMap();
		params.put("userId", userId);

		return pagingQuery(pagingQuery, params, false);
	}

	@Override
	public int markRead(String userId, String[] ids)
	{
		if (ids == null || ids.length == 0)
			return 0;

		Map<String, Object> params = buildParamMap();
		params.put("userId", userId);
		params.put("ids", ids);

		int count = updateMybatis("markRead", params);

		if (count > 0)
			cacheInvalidate();

		return count;
	}

	@Override
	public long countUnread(String userId)
	{
		Map<String, Object> params = buildParamMap();
		params.put("userId", userId);

		Object value = selectOneMybatis("countUnread", params);

		return (value == null ? 0 : ((Number) value).longValue());
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
