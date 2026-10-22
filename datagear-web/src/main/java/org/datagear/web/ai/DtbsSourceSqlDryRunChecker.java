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

package org.datagear.web.ai;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.datagear.ai.sql.SqlDryRunChecker;
import org.datagear.connection.ConnectionSource;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.service.DtbsSourceService;
import org.datagear.management.util.DtbsSourceConnectionSupport;

/**
 * 基于平台数据源的SQL试执行检查器。
 * <p>
 * 只读取一行数据，用于发现字段或表不存在等错误。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class DtbsSourceSqlDryRunChecker implements SqlDryRunChecker
{
	/** 错误信息最大长度 */
	public static final int MAX_ERROR_LENGTH = 300;

	private DtbsSourceService dtbsSourceService;

	private ConnectionSource connectionSource;

	private DtbsSourceConnectionSupport connectionSupport = new DtbsSourceConnectionSupport();

	public DtbsSourceSqlDryRunChecker()
	{
		super();
	}

	public DtbsSourceSqlDryRunChecker(DtbsSourceService dtbsSourceService, ConnectionSource connectionSource)
	{
		super();
		this.dtbsSourceService = dtbsSourceService;
		this.connectionSource = connectionSource;
	}

	public DtbsSourceService getDtbsSourceService()
	{
		return dtbsSourceService;
	}

	public void setDtbsSourceService(DtbsSourceService dtbsSourceService)
	{
		this.dtbsSourceService = dtbsSourceService;
	}

	public ConnectionSource getConnectionSource()
	{
		return connectionSource;
	}

	public void setConnectionSource(ConnectionSource connectionSource)
	{
		this.connectionSource = connectionSource;
	}

	@Override
	public String check(String schemaId, String sql)
	{
		DtbsSource dtbsSource = this.dtbsSourceService.getById(schemaId);

		if (dtbsSource == null)
			return "数据源不存在";

		Connection cn = null;

		try
		{
			cn = this.connectionSupport.getDtbsSourceConnection(this.connectionSource, dtbsSource);

			try (Statement st = cn.createStatement())
			{
				st.setMaxRows(1);

				try (ResultSet rs = st.executeQuery(sql))
				{
					rs.next();
				}
			}

			return null;
		}
		catch (SQLException e)
		{
			return truncate("SQL执行失败：" + e.getMessage());
		}
		catch (Exception e)
		{
			return truncate("SQL执行失败：" + e.getMessage());
		}
		finally
		{
			if (cn != null)
			{
				try
				{
					cn.close();
				}
				catch (Exception ignore)
				{
				}
			}
		}
	}

	protected String truncate(String message)
	{
		if (message == null)
			return null;

		return (message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message);
	}
}
