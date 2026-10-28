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
import org.datagear.management.domain.AiTokenUsageEntity;
import org.datagear.management.service.AiTokenUsageService;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.dao.DuplicateKeyException;

/**
 * {@linkplain AiTokenUsageService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiTokenUsageServiceImpl extends AbstractMybatisEntityService<String, AiTokenUsageEntity>
		implements AiTokenUsageService
{
	protected static final String SQL_NAMESPACE = AiTokenUsageEntity.class.getName();

	public AiTokenUsageServiceImpl()
	{
		super();
	}

	public AiTokenUsageServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiTokenUsageServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public long getTokens(String userId, String usageDate)
	{
		AiTokenUsageEntity entity = getById(buildId(userId, usageDate));

		return (entity == null ? 0 : entity.getTokens());
	}

	@Override
	public void addTokens(String userId, String usageDate, long tokens)
	{
		if (tokens <= 0)
			return;

		String id = buildId(userId, usageDate);

		Map<String, Object> params = buildParamMap();
		params.put("id", id);
		params.put("tokens", tokens);

		// 先做原子累加，避免并发场景下读-改-写丢失更新
		if (updateMybatis("addTokens", params) <= 0)
		{
			AiTokenUsageEntity entity = new AiTokenUsageEntity(id);
			entity.setUserId(userId);
			entity.setUsageDate(usageDate);
			entity.setTokens(tokens);

			try
			{
				add(entity);
			}
			catch (DuplicateKeyException e)
			{
				// 并发首次写入冲突，说明记录已由其他线程创建，改为累加
				updateMybatis("addTokens", params);
			}
		}

		cacheEvict(id);
	}

	protected String buildId(String userId, String usageDate)
	{
		return (userId == null ? "" : userId) + "-" + (usageDate == null ? "" : usageDate);
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
