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
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

import org.datagear.ai.sql.SqlPrecompileChecker;
import org.datagear.connection.ConnectionSource;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.service.DtbsSourceService;
import org.datagear.management.util.DtbsSourceConnectionSupport;

/**
 * 基于平台数据源的SQL预编译检查器。
 * <p>
 * 交给数据库预编译一次，不执行查询、不返回数据。
 * MySQL驱动默认使用客户端预编译，无法暴露字段错误，因此改用服务端{@code PREPARE}语句。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class DtbsSourceSqlPrecompileChecker implements SqlPrecompileChecker
{
	/** 错误信息最大长度 */
	public static final int MAX_ERROR_LENGTH = 300;

	private DtbsSourceService dtbsSourceService;

	private ConnectionSource connectionSource;

	private DtbsSourceConnectionSupport connectionSupport = new DtbsSourceConnectionSupport();

	public DtbsSourceSqlPrecompileChecker()
	{
		super();
	}

	public DtbsSourceSqlPrecompileChecker(DtbsSourceService dtbsSourceService, ConnectionSource connectionSource)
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

			if (isMySql(cn))
				return checkByServerPrepare(cn, sql);

			return checkByPreparedStatement(cn, sql);
		}
		catch (Exception e)
		{
			return truncate("SQL预编译失败：" + e.getMessage());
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

	protected boolean isMySql(Connection cn)
	{
		try
		{
			String productName = cn.getMetaData().getDatabaseProductName();

			if (productName == null)
				return false;

			String lower = productName.toLowerCase(Locale.ROOT);

			return (lower.contains("mysql") || lower.contains("mariadb"));
		}
		catch (SQLException e)
		{
			return false;
		}
	}

	/**
	 * 使用JDBC预编译。对PostgreSQL、Oracle、SQL Server等会由服务端解析并校验字段。
	 *
	 * @param cn
	 * @param sql
	 * @return
	 */
	protected String checkByPreparedStatement(Connection cn, String sql)
	{
		try (PreparedStatement ps = cn.prepareStatement(sql))
		{
			// PostgreSQL驱动延迟到执行时才解析SQL，请求参数元数据以触达服务端解析
			if (isPostgreSql(cn))
				ps.getParameterMetaData();

			return null;
		}
		catch (SQLException e)
		{
			return truncate("SQL预编译失败：" + e.getMessage());
		}
	}

	protected boolean isPostgreSql(Connection cn)
	{
		try
		{
			String productName = cn.getMetaData().getDatabaseProductName();

			if (productName == null)
				return false;

			return productName.toLowerCase(Locale.ROOT).contains("postgresql");
		}
		catch (SQLException e)
		{
			return false;
		}
	}

	/**
	 * 使用MySQL服务端PREPARE校验，不执行查询。
	 *
	 * @param cn
	 * @param sql
	 * @return
	 */
	protected String checkByServerPrepare(Connection cn, String sql)
	{
		String name = "dg_ai_check_" + System.nanoTime();
		String literal = sql.replace("\\", "\\\\").replace("'", "''");
		boolean readOnly = false;

		try
		{
			// Connector/J在只读连接上拒绝PREPARE，临时关闭只读；预编译本身不执行查询
			readOnly = cn.isReadOnly();

			if (readOnly)
				cn.setReadOnly(false);

			try (Statement st = cn.createStatement())
			{
				st.execute("PREPARE " + name + " FROM '" + literal + "'");

				return null;
			}
		}
		catch (SQLException e)
		{
			return truncate("SQL预编译失败：" + e.getMessage());
		}
		finally
		{
			if (readOnly)
			{
				try
				{
					cn.setReadOnly(true);
				}
				catch (SQLException ignore)
				{
					// 连接已关闭时忽略
				}
			}

			try (Statement st = cn.createStatement())
			{
				st.execute("DEALLOCATE PREPARE " + name);
			}
			catch (Exception ignore)
			{
				// 未成功预编译时无需释放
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
