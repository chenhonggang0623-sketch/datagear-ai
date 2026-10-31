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
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.datagear.ai.sql.AiSqlExecutionGuard;
import org.datagear.ai.sql.AiSqlExecutor;
import org.datagear.ai.sql.ReadOnlySelectSqlValidator;
import org.datagear.ai.sql.SqlExecutionResult;
import org.datagear.connection.ConnectionSource;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.domain.User;
import org.datagear.management.service.DtbsSourceService;
import org.datagear.management.service.PermissionDeniedException;
import org.datagear.management.util.DtbsSourceConnectionSupport;
import org.datagear.management.util.DtbsSourceSqlPermissionValidator;
import org.datagear.util.JdbcUtil;
import org.datagear.util.StringUtil;
import org.datagear.util.sqlvalidator.DatabaseProfile;
import org.datagear.util.sqlvalidator.SqlValidation;

/**
 * 基于平台数据源的只读SQL执行器。
 * <p>
 * 执行前依次校验只读白名单、数据源数据权限，并拒绝访问平台内置系统库。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class DtbsSourceAiSqlExecutor implements AiSqlExecutor
{
	/** 错误信息最大长度 */
	public static final int MAX_ERROR_LENGTH = 300;

	/** 二进制内容占位文本 */
	public static final String BINARY_VALUE = "[binary]";

	private DtbsSourceService dtbsSourceService;

	private ConnectionSource connectionSource;

	private DtbsSourceConnectionSupport connectionSupport = new DtbsSourceConnectionSupport();

	private DtbsSourceSqlPermissionValidator sqlPermissionValidator;

	private ReadOnlySelectSqlValidator readOnlySqlValidator = new ReadOnlySelectSqlValidator();

	private AiSqlExecutionGuard executionGuard = new AiSqlExecutionGuard();

	/** 平台内置系统库URL，用于拒绝分析系统库 */
	private String systemDatabaseUrl;

	public DtbsSourceAiSqlExecutor()
	{
		super();
	}

	public DtbsSourceAiSqlExecutor(DtbsSourceService dtbsSourceService, ConnectionSource connectionSource,
			DtbsSourceSqlPermissionValidator sqlPermissionValidator, String systemDatabaseUrl)
	{
		super();
		this.dtbsSourceService = dtbsSourceService;
		this.connectionSource = connectionSource;
		this.sqlPermissionValidator = sqlPermissionValidator;
		this.systemDatabaseUrl = systemDatabaseUrl;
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

	public DtbsSourceConnectionSupport getConnectionSupport()
	{
		return connectionSupport;
	}

	public void setConnectionSupport(DtbsSourceConnectionSupport connectionSupport)
	{
		this.connectionSupport = connectionSupport;
	}

	public DtbsSourceSqlPermissionValidator getSqlPermissionValidator()
	{
		return sqlPermissionValidator;
	}

	public void setSqlPermissionValidator(DtbsSourceSqlPermissionValidator sqlPermissionValidator)
	{
		this.sqlPermissionValidator = sqlPermissionValidator;
	}

	public ReadOnlySelectSqlValidator getReadOnlySqlValidator()
	{
		return readOnlySqlValidator;
	}

	public void setReadOnlySqlValidator(ReadOnlySelectSqlValidator readOnlySqlValidator)
	{
		this.readOnlySqlValidator = readOnlySqlValidator;
	}

	public AiSqlExecutionGuard getExecutionGuard()
	{
		return executionGuard;
	}

	public void setExecutionGuard(AiSqlExecutionGuard executionGuard)
	{
		this.executionGuard = executionGuard;
	}

	public String getSystemDatabaseUrl()
	{
		return systemDatabaseUrl;
	}

	public void setSystemDatabaseUrl(String systemDatabaseUrl)
	{
		this.systemDatabaseUrl = systemDatabaseUrl;
	}

	@Override
	public SqlExecutionResult execute(String userId, String schemaId, String sql, int maxRows, int timeoutSeconds)
	{
		if (StringUtil.isEmpty(userId))
			return SqlExecutionResult.failure("用户不能为空", 0);

		if (!this.executionGuard.tryAcquire(userId))
			return SqlExecutionResult.failure("已有分析请求正在执行，请稍候再试", 0);

		long startTime = System.currentTimeMillis();

		try
		{
			return doExecute(userId, schemaId, sql, maxRows, timeoutSeconds, startTime);
		}
		finally
		{
			this.executionGuard.release(userId);
		}
	}

	protected SqlExecutionResult doExecute(String userId, String schemaId, String sql, int maxRows, int timeoutSeconds,
			long startTime)
	{
		if (StringUtil.isEmpty(sql))
			return failure("SQL不能为空", startTime);

		DtbsSource dtbsSource = getDtbsSource(userId, schemaId);

		if (dtbsSource == null)
			return failure("数据源不存在", startTime);

		if (isSystemDatabase(dtbsSource))
			return failure("不允许访问平台内置系统库", startTime);

		Connection cn = null;
		Statement st = null;
		ResultSet rs = null;

		try
		{
			cn = this.connectionSupport.getDtbsSourceConnection(this.connectionSource, dtbsSource);
			JdbcUtil.setReadonlyIfSupports(cn, true);

			DatabaseProfile profile = DatabaseProfile.valueOf(cn);

			SqlValidation readOnlyValidation = this.readOnlySqlValidator.validate(sql, profile);

			if (!readOnlyValidation.isValid())
				return failure("SQL未通过只读校验：" + readOnlyValidation.getInvalidMessage(), startTime);

			if (this.sqlPermissionValidator != null)
			{
				SqlValidation permissionValidation = this.sqlPermissionValidator
						.validate(dtbsSource.getDataPermission(), sql, profile);

				if (!permissionValidation.isValid())
					return failure("SQL未通过数据权限校验：" + permissionValidation.getInvalidMessage(), startTime);
			}

			st = cn.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY);
			st.setQueryTimeout(timeoutSeconds > 0 ? timeoutSeconds : DEFAULT_TIMEOUT_SECONDS);
			st.setMaxRows(maxRows + 1);

			// 已通过只读白名单，必定是单条SELECT/WITH，使用executeQuery；
			// MySQL Connector/J 在只读连接上会错误拒绝Statement.execute()的WITH语句
			rs = st.executeQuery(sql);

			return readResult(rs, maxRows, startTime);
		}
		catch (Exception e)
		{
			return failure(truncate("SQL执行失败：" + e.getMessage()), startTime);
		}
		finally
		{
			close(rs);
			close(st);
			close(cn);
		}
	}

	/**
	 * 获取数据源。
	 *
	 * @param schemaId
	 * @return
	 */
	/**
	 * 按用户加载数据源。
	 * <p>
	 * 必须带用户加载，否则实体的{@code dataPermission}为未加载状态，数据权限校验会拒绝执行。
	 * </p>
	 */
	protected DtbsSource getDtbsSource(String userId, String schemaId)
	{
		try
		{
			return this.dtbsSourceService.getById(new User(userId), schemaId);
		}
		catch (PermissionDeniedException e)
		{
			return null;
		}
	}

	public SqlExecutionResult readResult(ResultSet rs, int maxRows, long startTime) throws SQLException
	{
		ResultSetMetaData meta = rs.getMetaData();
		int columnCount = meta.getColumnCount();

		List<String> columns = new ArrayList<String>(columnCount);
		List<String> columnTypeNames = new ArrayList<String>(columnCount);

		for (int i = 1; i <= columnCount; i++)
		{
			columns.add(meta.getColumnLabel(i));
			columnTypeNames.add(meta.getColumnTypeName(i));
		}

		List<List<String>> rows = new ArrayList<List<String>>();
		boolean truncated = false;

		while (rs.next())
		{
			if (rows.size() >= maxRows)
			{
				truncated = true;
				break;
			}

			List<String> row = new ArrayList<String>(columnCount);

			for (int i = 1; i <= columnCount; i++)
				row.add(readValue(rs, i));

			rows.add(row);
		}

		return SqlExecutionResult.success(columns, columnTypeNames, rows, truncated,
				System.currentTimeMillis() - startTime);
	}

	protected String readValue(ResultSet rs, int columnIndex) throws SQLException
	{
		Object value = rs.getObject(columnIndex);

		if (value == null)
			return null;

		if (value instanceof byte[])
			return BINARY_VALUE;

		return rs.getString(columnIndex);
	}

	/**
	 * 判断数据源是否指向平台内置系统库。
	 *
	 * @param dtbsSource
	 * @return
	 */
	protected boolean isSystemDatabase(DtbsSource dtbsSource)
	{
		if (StringUtil.isEmpty(this.systemDatabaseUrl))
			return false;

		return normalizeUrl(this.systemDatabaseUrl).equals(normalizeUrl(dtbsSource.getUrl()));
	}

	protected String normalizeUrl(String url)
	{
		if (url == null)
			return "";

		String normalized = url.trim().toLowerCase(Locale.ROOT);

		int index = normalized.indexOf(';');

		if (index > -1)
			normalized = normalized.substring(0, index);

		index = normalized.indexOf('?');

		if (index > -1)
			normalized = normalized.substring(0, index);

		return normalized;
	}

	protected SqlExecutionResult failure(String error, long startTime)
	{
		return SqlExecutionResult.failure(error, System.currentTimeMillis() - startTime);
	}

	protected String truncate(String message)
	{
		if (message == null)
			return null;

		return (message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message);
	}

	protected void close(ResultSet rs)
	{
		if (rs == null)
			return;

		try
		{
			rs.close();
		}
		catch (SQLException e)
		{
		}
	}

	protected void close(Statement st)
	{
		if (st == null)
			return;

		try
		{
			st.close();
		}
		catch (SQLException e)
		{
		}
	}

	protected void close(Connection cn)
	{
		if (cn == null)
			return;

		try
		{
			cn.close();
		}
		catch (SQLException e)
		{
		}
	}
}
