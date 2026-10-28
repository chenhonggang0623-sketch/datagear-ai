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
import org.datagear.management.domain.Entity;
import org.datagear.management.util.PagingQuery;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.datagear.util.query.PagingData;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * AI实体业务服务基类。
 * <p>
 * 统一AI实体服务的构造方式，并提供按用户字段过滤的分页查询，避免各服务重复编写同样的参数拼装逻辑。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public abstract class AbstractAiEntityService<T extends Entity<String>> extends AbstractMybatisEntityService<String, T>
{
	public AbstractAiEntityService()
	{
		super();
	}

	public AbstractAiEntityService(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AbstractAiEntityService(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	/**
	 * 按用户字段过滤分页查询。
	 *
	 * @param userParamName
	 *            用户参数名，需与Mapper查询条件中的参数名一致
	 * @param userId
	 * @param pagingQuery
	 * @return
	 */
	protected PagingData<T> pagingQueryByUser(String userParamName, String userId, PagingQuery pagingQuery)
	{
		Map<String, Object> params = buildParamMap();

		if (userId != null)
			params.put(userParamName, userId);

		return pagingQuery(pagingQuery, params, false);
	}
}
