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
import org.datagear.management.domain.AiResultEgressEntity;
import org.datagear.management.service.AiResultEgressService;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * {@linkplain AiResultEgressService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiResultEgressServiceImpl extends AbstractMybatisEntityService<String, AiResultEgressEntity>
		implements AiResultEgressService
{
	protected static final String SQL_NAMESPACE = AiResultEgressEntity.class.getName();

	public AiResultEgressServiceImpl()
	{
		super();
	}

	public AiResultEgressServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiResultEgressServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public boolean isEnabled(String schemaId)
	{
		AiResultEgressEntity entity = getById(schemaId);

		return (entity != null && entity.isEnabled());
	}

	@Override
	public boolean setEnabled(String schemaId, boolean enabled)
	{
		AiResultEgressEntity entity = getById(schemaId);

		if (entity == null)
		{
			entity = new AiResultEgressEntity(schemaId);
			entity.setEnabled(enabled);
			entity.setUpdateTime(new Date());

			add(entity);
			cacheEvict(schemaId);

			return true;
		}

		entity.setEnabled(enabled);
		entity.setUpdateTime(new Date());

		return update(entity);
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
