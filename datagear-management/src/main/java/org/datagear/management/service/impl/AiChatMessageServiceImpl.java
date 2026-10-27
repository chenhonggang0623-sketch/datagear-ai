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

import java.util.List;
import java.util.Map;

import org.apache.ibatis.session.SqlSessionFactory;
import org.datagear.management.domain.AiChatMessageEntity;
import org.datagear.management.service.AiChatMessageService;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * {@linkplain AiChatMessageService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiChatMessageServiceImpl extends AbstractMybatisEntityService<String, AiChatMessageEntity>
		implements AiChatMessageService
{
	protected static final String SQL_NAMESPACE = AiChatMessageEntity.class.getName();

	public AiChatMessageServiceImpl()
	{
		super();
	}

	public AiChatMessageServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiChatMessageServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public List<AiChatMessageEntity> getBySession(String sessionId)
	{
		Map<String, Object> params = buildParamMap();
		params.put("sessionId", sessionId);

		return query("queryBySession", params);
	}

	@Override
	public int deleteBySession(String sessionId)
	{
		Map<String, Object> params = buildParamMap();
		params.put("sessionId", sessionId);

		int count = deleteMybatis("deleteBySession", params);

		if (count > 0)
			cacheInvalidate();

		return count;
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
