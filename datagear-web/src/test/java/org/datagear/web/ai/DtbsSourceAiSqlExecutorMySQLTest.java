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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import org.datagear.ai.sql.SqlExecutionResult;
import org.datagear.connection.ConnectionOption;
import org.datagear.connection.ConnectionSource;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.util.DtbsSourceSqlPermissionValidator;
import org.datagear.util.sqlvalidator.DatabaseProfile;
import org.datagear.util.sqlvalidator.SqlValidation;
import org.datagear.util.sqlvalidator.SqlValidator;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * 基于MySQL的{@linkplain DtbsSourceAiSqlExecutor}单元测试。
 * <p>
 * 需要可访问的MySQL实例，连接地址可通过系统属性{@code dg.test.mysqlUrl}、
 * 环境变量{@code DG_TEST_MYSQL_URL}覆盖，默认{@code jdbc:mysql://127.0.0.1:3306/dg_ai_exec_test}，
 * 账号{@code root/root}。实例不可用时测试自动跳过。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class DtbsSourceAiSqlExecutorMySQLTest
{
	private static final String SCHEMA_ID = "mysql-schema";

	private static final String TABLE = "T_AI_ORDERS_MYSQL";

	private static String databaseUrl;

	private static boolean available = false;

	@BeforeClass
	public static void setUpClass() throws Exception
	{
		databaseUrl = resolveUrl();

		try
		{
			Class.forName("com.mysql.cj.jdbc.Driver");

			try (Connection cn = DriverManager.getConnection(databaseUrl, "root", "root");
					Statement st = cn.createStatement())
			{
				st.execute("DROP TABLE IF EXISTS " + TABLE);
				st.execute("CREATE TABLE " + TABLE + " (ID INTEGER NOT NULL PRIMARY KEY, NAME VARCHAR(50))");
				st.execute("INSERT INTO " + TABLE + " (ID, NAME) VALUES (1, 'a'), (2, 'b'), (3, 'c')");
			}

			available = true;
		}
		catch (Exception e)
		{
			System.out.println("[skip] MySQL不可用，跳过测试：" + e.getMessage());
		}
	}

	@AfterClass
	public static void tearDownClass()
	{
		if (!available)
			return;

		try (Connection cn = DriverManager.getConnection(databaseUrl, "root", "root");
				Statement st = cn.createStatement())
		{
			st.execute("DROP TABLE IF EXISTS " + TABLE);
		}
		catch (Exception e)
		{
			// 清理失败不影响测试结论
		}
	}

	@Test
	public void testSelect() throws Exception
	{
		assumeAvailable();

		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"SELECT ID, NAME FROM " + TABLE + " ORDER BY ID", 100, 30);

		assertTrue(result.getError(), result.isSuccess());
		assertEquals(2, result.getColumns().size());
		assertEquals("ID", result.getColumns().get(0));
		assertEquals(3, result.getRowCount());
		assertEquals("a", result.getRows().get(0).get(1));
	}

	@Test
	public void testSelectWithCte() throws Exception
	{
		assumeAvailable();

		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"WITH X AS (SELECT ID, NAME FROM " + TABLE + ") SELECT ID, NAME FROM X ORDER BY ID", 100, 30);

		assertTrue(result.getError(), result.isSuccess());
		assertEquals(3, result.getRowCount());
	}

	@Test
	public void testTruncated() throws Exception
	{
		assumeAvailable();

		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"SELECT ID FROM " + TABLE + " ORDER BY ID", 2, 30);

		assertTrue(result.getError(), result.isSuccess());
		assertTrue(result.isTruncated());
		assertEquals(2, result.getRowCount());
	}

	@Test
	public void testRejectWriteSql() throws Exception
	{
		assumeAvailable();

		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID, "DELETE FROM " + TABLE, 100, 30);

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("只读校验"));
	}

	@Test
	public void testRejectSystemDatabase() throws Exception
	{
		assumeAvailable();

		DtbsSourceAiSqlExecutor executor = buildExecutor();
		executor.setSystemDatabaseUrl(databaseUrl);

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"SELECT ID FROM " + TABLE, 100, 30);

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("系统库"));
	}

	protected void assumeAvailable()
	{
		org.junit.Assume.assumeTrue("MySQL不可用", available);
	}

	protected DtbsSourceAiSqlExecutor buildExecutor()
	{
		DtbsSource dtbsSource = new DtbsSource(SCHEMA_ID, "test-mysql", databaseUrl, "root", "root");
		dtbsSource.setDataPermission(DtbsSource.PERMISSION_TABLE_DATA_READ);

		SqlValidator allowAll = new SqlValidator()
		{
			@Override
			public SqlValidation validate(String sql, DatabaseProfile profile)
			{
				return new SqlValidation(true);
			}
		};

		return new DtbsSourceAiSqlExecutor(null, new TestConnectionSource(),
				new DtbsSourceSqlPermissionValidator(allowAll, allowAll, allowAll), null)
		{
			@Override
			protected DtbsSource getDtbsSource(String userId, String schemaId)
			{
				return (SCHEMA_ID.equals(schemaId) ? dtbsSource : null);
			}
		};
	}

	protected static String resolveUrl()
	{
		String url = System.getProperty("dg.test.mysqlUrl");

		if (url == null || url.isEmpty())
			url = System.getenv("DG_TEST_MYSQL_URL");

		if (url == null || url.isEmpty())
			url = "jdbc:mysql://127.0.0.1:3306/dg_ai_exec_test";

		if (!url.contains("?"))
			url = url + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai";

		return url;
	}

	private static class TestConnectionSource implements ConnectionSource
	{
		@Override
		public Connection getConnection(org.datagear.connection.DriverEntity driverEntity,
				ConnectionOption connectionOption) throws org.datagear.connection.ConnectionSourceException
		{
			return getConnection(connectionOption);
		}

		@Override
		public Connection getConnection(ConnectionOption connectionOption)
		{
			try
			{
				return DriverManager.getConnection(connectionOption.getUrl(), connectionOption.getUser(),
						connectionOption.getPassword());
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}
	}
}
