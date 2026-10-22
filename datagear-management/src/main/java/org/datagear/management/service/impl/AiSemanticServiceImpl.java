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
import org.datagear.management.domain.AiSemanticEntity;
import org.datagear.management.service.AiSemanticService;
import org.datagear.management.util.Query;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * {@linkplain AiSemanticService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiSemanticServiceImpl extends AbstractMybatisEntityService<String, AiSemanticEntity>
		implements AiSemanticService
{
	protected static final String SQL_NAMESPACE = AiSemanticEntity.class.getName();

	public AiSemanticServiceImpl()
	{
		super();
	}

	public AiSemanticServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiSemanticServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public List<AiSemanticEntity> getBySchemaId(String schemaId)
	{
		return getBySchemaId(schemaId, null);
	}

	@Override
	public List<AiSemanticEntity> getBySchemaId(String schemaId, String type)
	{
		Map<String, Object> params = buildParamMap();
		params.put("schemaId", schemaId);
		params.put("type", type);

		return query("query", new Query(), params, true);
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
