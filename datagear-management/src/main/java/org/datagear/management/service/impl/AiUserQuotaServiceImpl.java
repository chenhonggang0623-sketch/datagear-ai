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

import org.apache.ibatis.session.SqlSessionFactory;
import org.datagear.management.domain.AiUserQuotaEntity;
import org.datagear.management.service.AiUserQuotaService;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * {@linkplain AiUserQuotaService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiUserQuotaServiceImpl extends AbstractMybatisEntityService<String, AiUserQuotaEntity>
		implements AiUserQuotaService
{
	protected static final String SQL_NAMESPACE = AiUserQuotaEntity.class.getName();

	public AiUserQuotaServiceImpl()
	{
		super();
	}

	public AiUserQuotaServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiUserQuotaServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public int getDailyTokenQuota(String userId, int defaultQuota)
	{
		AiUserQuotaEntity entity = getById(userId);

		return (entity == null ? defaultQuota : entity.getDailyTokenQuota());
	}

	@Override
	public void setDailyTokenQuota(String userId, int dailyTokenQuota)
	{
		AiUserQuotaEntity entity = getById(userId);

		if (entity == null)
		{
			entity = new AiUserQuotaEntity(userId);
			entity.setDailyTokenQuota(dailyTokenQuota);
			entity.setUpdateTime(new Date());

			add(entity);
			cacheEvict(userId);
		}
		else
		{
			entity.setDailyTokenQuota(dailyTokenQuota);
			entity.setUpdateTime(new Date());

			update(entity);
		}
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
