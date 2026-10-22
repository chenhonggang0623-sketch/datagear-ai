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
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import org.datagear.ai.AiException;
import org.datagear.ai.schema.ColumnStatistics;
import org.datagear.ai.schema.SchemaProvider;
import org.datagear.ai.schema.StatisticsProvider;
import org.datagear.connection.ConnectionSource;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.service.DtbsSourceService;
import org.datagear.management.util.DtbsSourceConnectionSupport;
import org.datagear.meta.Database;
import org.datagear.meta.SimpleTable;
import org.datagear.meta.Table;
import org.datagear.meta.resolver.DBMetaResolver;
import org.datagear.meta.resolver.TableNotFoundException;
import org.datagear.web.util.DtbsSourceTableCache;

/**
 * 基于平台数据源的表元数据提供者。
 * <p>
 * 复用{@linkplain DBMetaResolver}解析表结构，复用{@linkplain DtbsSourceTableCache}缓存表详情。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class DtbsSourceSchemaProvider implements SchemaProvider, StatisticsProvider
{
	private DtbsSourceService dtbsSourceService;

	private ConnectionSource connectionSource;

	private DtbsSourceConnectionSupport connectionSupport = new DtbsSourceConnectionSupport();

	private DBMetaResolver dbMetaResolver;

	private DtbsSourceTableCache tableCache;

	public DtbsSourceSchemaProvider()
	{
		super();
	}

	public DtbsSourceSchemaProvider(DtbsSourceService dtbsSourceService, ConnectionSource connectionSource,
			DBMetaResolver dbMetaResolver, DtbsSourceTableCache tableCache)
	{
		super();
		this.dtbsSourceService = dtbsSourceService;
		this.connectionSource = connectionSource;
		this.dbMetaResolver = dbMetaResolver;
		this.tableCache = tableCache;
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

	public DBMetaResolver getDbMetaResolver()
	{
		return dbMetaResolver;
	}

	public void setDbMetaResolver(DBMetaResolver dbMetaResolver)
	{
		this.dbMetaResolver = dbMetaResolver;
	}

	public DtbsSourceTableCache getTableCache()
	{
		return tableCache;
	}

	public void setTableCache(DtbsSourceTableCache tableCache)
	{
		this.tableCache = tableCache;
	}

	@Override
	public List<SimpleTable> getTables(String schemaId)
	{
		Connection cn = openConnection(schemaId);

		try
		{
			return this.dbMetaResolver.getDataTables(cn);
		}
		catch (Exception e)
		{
			throw new AiException("读取数据源表列表失败：" + e.getMessage(), e);
		}
		finally
		{
			close(cn);
		}
	}

	@Override
	public Table getTable(String schemaId, String tableName)
	{
		if (this.tableCache != null)
		{
			Table cached = this.tableCache.get(schemaId, tableName);

			if (cached != null)
				return cached;
		}

		Connection cn = openConnection(schemaId);

		try
		{
			Table table = this.dbMetaResolver.getTable(cn, tableName);

			if (table != null && this.tableCache != null)
				this.tableCache.put(schemaId, table);

			return table;
		}
		catch (TableNotFoundException e)
		{
			return null;
		}
		catch (Exception e)
		{
			throw new AiException("读取表[" + tableName + "]结构失败：" + e.getMessage(), e);
		}
		finally
		{
			close(cn);
		}
	}

	@Override
	public String getDialect(String schemaId)
	{
		Connection cn = openConnection(schemaId);

		try
		{
			Database database = this.dbMetaResolver.getDatabase(cn);

			return (database == null ? null : database.getProductName());
		}
		catch (Exception e)
		{
			return null;
		}
		finally
		{
			close(cn);
		}
	}

	/*-------------------------------------------------------------------*/
	/* 列统计信息 */
	/*-------------------------------------------------------------------*/

	@Override
	public List<ColumnStatistics> getStatistics(String schemaId, String tableName)
	{
		List<ColumnStatistics> re = new ArrayList<ColumnStatistics>();

		Table table = getTable(schemaId, tableName);

		if (table == null || table.getColumns() == null)
			return re;

		String quote = identifierQuote(schemaId);

		List<org.datagear.meta.Column> statColumns = new ArrayList<org.datagear.meta.Column>();
		StringBuilder sql = new StringBuilder("SELECT COUNT(*)");

		for (org.datagear.meta.Column column : table.getColumns())
		{
			int type = column.getType();

			boolean numeric = isNumeric(type);
			boolean character = isCharacter(type);

			if (!numeric && !character)
				continue;

			String col = quote(column.getName(), quote);

			sql.append(", SUM(CASE WHEN ").append(col).append(" IS NULL THEN 1 ELSE 0 END)");

			if (numeric)
				sql.append(", MIN(").append(col).append("), MAX(").append(col).append(")");
			else
				sql.append(", COUNT(DISTINCT ").append(col).append(")");

			statColumns.add(column);
		}

		if (statColumns.isEmpty())
			return re;

		sql.append(" FROM ").append(quote(tableName, quote));

		Connection cn = openConnection(schemaId);
		Statement st = null;
		ResultSet rs = null;

		try
		{
			st = cn.createStatement();
			rs = st.executeQuery(sql.toString());

			if (!rs.next())
				return re;

			long rowCount = rs.getLong(1);
			int index = 2;

			for (org.datagear.meta.Column column : statColumns)
			{
				ColumnStatistics stat = new ColumnStatistics(column.getName());
				stat.setRowCount(rowCount);

				long nullCount = rs.getLong(index++);
				stat.setNonNullCount(Math.max(0, rowCount - nullCount));

				if (isNumeric(column.getType()))
				{
					Object min = rs.getObject(index++);
					Object max = rs.getObject(index++);

					stat.setMinValue(min == null ? null : String.valueOf(min));
					stat.setMaxValue(max == null ? null : String.valueOf(max));
				}
				else
				{
					stat.setDistinctCount(rs.getLong(index++));
				}

				re.add(stat);
			}
		}
		catch (Exception e)
		{
			// 统计失败不影响生成流程
			return new ArrayList<ColumnStatistics>();
		}
		finally
		{
			if (rs != null)
			{
				try
				{
					rs.close();
				}
				catch (SQLException e)
				{
					// 忽略
				}
			}

			if (st != null)
			{
				try
				{
					st.close();
				}
				catch (SQLException e)
				{
					// 忽略
				}
			}

			close(cn);
		}

		return re;
	}

	protected boolean isNumeric(int type)
	{
		return (type == Types.TINYINT || type == Types.SMALLINT || type == Types.INTEGER || type == Types.BIGINT
				|| type == Types.FLOAT || type == Types.REAL || type == Types.DOUBLE || type == Types.NUMERIC
				|| type == Types.DECIMAL);
	}

	protected boolean isCharacter(int type)
	{
		return (type == Types.CHAR || type == Types.VARCHAR || type == Types.LONGVARCHAR || type == Types.NCHAR
				|| type == Types.NVARCHAR || type == Types.LONGNVARCHAR);
	}

	protected String identifierQuote(String schemaId)
	{
		DtbsSource dtbsSource = this.dtbsSourceService.getById(schemaId);
		String url = (dtbsSource == null || dtbsSource.getUrl() == null ? "" : dtbsSource.getUrl().toLowerCase());

		if (url.startsWith("jdbc:mysql") || url.startsWith("jdbc:mariadb"))
			return "`";

		if (url.startsWith("jdbc:sqlserver"))
			return "]";

		return "\"";
	}

	protected String quote(String name, String quote)
	{
		if ("]".equals(quote))
			return "[" + name.replace("]", "]]") + "]";

		return quote + name.replace(quote, quote + quote) + quote;
	}

	protected Connection openConnection(String schemaId)
	{
		DtbsSource dtbsSource = this.dtbsSourceService.getById(schemaId);

		if (dtbsSource == null)
			throw new AiException("数据源不存在：" + schemaId);

		try
		{
			return this.connectionSupport.getDtbsSourceConnection(this.connectionSource, dtbsSource);
		}
		catch (Exception e)
		{
			throw new AiException("连接数据源失败：" + e.getMessage(), e);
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
			// 忽略关闭异常
		}
	}
}
