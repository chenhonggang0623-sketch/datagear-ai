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
import java.util.List;
import java.util.Map;

import org.apache.ibatis.session.SqlSessionFactory;
import org.datagear.management.domain.AiReportTaskEntity;
import org.datagear.management.service.AiReportTaskService;
import org.datagear.management.util.PagingQuery;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.datagear.util.query.PagingData;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * {@linkplain AiReportTaskService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiReportTaskServiceImpl extends AbstractAiEntityService<AiReportTaskEntity>
		implements AiReportTaskService
{
	protected static final String SQL_NAMESPACE = AiReportTaskEntity.class.getName();

	public AiReportTaskServiceImpl()
	{
		super();
	}

	public AiReportTaskServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiReportTaskServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public List<AiReportTaskEntity> getEnabledTasks()
	{
		Map<String, Object> params = buildParamMap();
		params.put("enabled", "true");

		return query("query", params);
	}

	@Override
	public PagingData<AiReportTaskEntity> pagingQueryByUser(String createUserId, PagingQuery pagingQuery)
	{
		return pagingQueryByUser("createUserId", createUserId, pagingQuery);
	}

	@Override
	public boolean tryClaim(String id, Date now, Date expireBefore)
	{
		Map<String, Object> params = buildParamMap();
		params.put("id", id);
		params.put("now", now);
		params.put("expireBefore", expireBefore);

		return updateMybatis("claim", params) > 0;
	}

	@Override
	public boolean releaseClaim(String id)
	{
		Map<String, Object> params = buildParamMap();
		params.put("id", id);

		return updateMybatis("releaseClaim", params) > 0;
	}

	@Override
	public boolean updateEnabled(String id, boolean enabled)
	{
		AiReportTaskEntity entity = getById(id);

		if (entity == null)
			return false;

		entity.setEnabled(enabled);

		return update(entity);
	}

	@Override
	public boolean updateLastResult(String id, Date lastRunTime, String lastResult)
	{
		AiReportTaskEntity entity = getById(id);

		if (entity == null)
			return false;

		entity.setLastRunTime(lastRunTime);
		entity.setLastResult(lastResult);

		return update(entity);
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
