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
import org.datagear.management.domain.AiReportTaskHistoryEntity;
import org.datagear.management.service.AiReportTaskHistoryService;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.mybatis.spring.SqlSessionTemplate;

/**
 * {@linkplain AiReportTaskHistoryService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiReportTaskHistoryServiceImpl
		extends AbstractMybatisEntityService<String, AiReportTaskHistoryEntity>
		implements AiReportTaskHistoryService
{
	protected static final String SQL_NAMESPACE = AiReportTaskHistoryEntity.class.getName();

	public AiReportTaskHistoryServiceImpl()
	{
		super();
	}

	public AiReportTaskHistoryServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiReportTaskHistoryServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public List<AiReportTaskHistoryEntity> getByTask(String taskId)
	{
		Map<String, Object> params = buildParamMap();
		params.put("taskId", taskId);

		return query("queryByTask", params);
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}
}
