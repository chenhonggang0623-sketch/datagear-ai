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
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * 基于PostgreSQL的{@linkplain DtbsSourceAiSqlExecutor}单元测试。
 * <p>
 * 需要可访问的PostgreSQL实例及已存在的{@code dg_ai_exec_test}库。
 * 连接地址、账号可通过系统属性{@code dg.test.pgUrl}/{@code dg.test.pgUser}/{@code dg.test.pgPassword}
 * 或环境变量{@code DG_TEST_PG_URL}/{@code DG_TEST_PG_USER}/{@code DG_TEST_PG_PASSWORD}覆盖，
 * 默认{@code jdbc:postgresql://127.0.0.1:5433/dg_ai_exec_test}、{@code postgres/postgres}。
 * 实例不可用时测试自动跳过。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class DtbsSourceAiSqlExecutorPostgreSQLTest
{
	private static final String SCHEMA_ID = "pg-schema";

	private static final String TABLE = "t_ai_orders_pg";

	private static String databaseUrl;

	private static String user;

	private static String password;

	private static boolean available = false;

	@BeforeClass
	public static void setUpClass() throws Exception
	{
		databaseUrl = resolveValue("dg.test.pgUrl", "DG_TEST_PG_URL",
				"jdbc:postgresql://localhost:5433/dg_ai_exec_test");
		user = resolveValue("dg.test.pgUser", "DG_TEST_PG_USER", "postgres");
		password = resolveValue("dg.test.pgPassword", "DG_TEST_PG_PASSWORD", "postgres");

		try
		{
			Class.forName("org.postgresql.Driver");

			try (Connection cn = DriverManager.getConnection(databaseUrl, user, password);
					Statement st = cn.createStatement())
			{
				st.execute("DROP TABLE IF EXISTS " + TABLE);
				st.execute("CREATE TABLE " + TABLE + " (id INTEGER NOT NULL PRIMARY KEY, name VARCHAR(50))");
				st.execute("INSERT INTO " + TABLE + " (id, name) VALUES (1, 'a'), (2, 'b'), (3, 'c')");
			}

			available = true;
		}
		catch (Exception e)
		{
			System.out.println("[skip] PostgreSQL不可用，跳过测试：" + e.getMessage());
		}
	}

	@AfterClass
	public static void tearDownClass()
	{
		if (!available)
			return;

		try (Connection cn = DriverManager.getConnection(databaseUrl, user, password);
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
		Assume.assumeTrue("PostgreSQL不可用", available);

		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"SELECT id, name FROM " + TABLE + " ORDER BY id", 100, 30);

		assertTrue(result.getError(), result.isSuccess());
		assertEquals(2, result.getColumns().size());
		assertEquals("id", result.getColumns().get(0));
		assertEquals(3, result.getRowCount());
		assertEquals("a", result.getRows().get(0).get(1));
	}

	@Test
	public void testTruncated() throws Exception
	{
		Assume.assumeTrue("PostgreSQL不可用", available);

		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"SELECT id FROM " + TABLE + " ORDER BY id", 2, 30);

		assertTrue(result.getError(), result.isSuccess());
		assertTrue(result.isTruncated());
		assertEquals(2, result.getRowCount());
	}

	@Test
	public void testRejectWriteSql() throws Exception
	{
		Assume.assumeTrue("PostgreSQL不可用", available);

		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID, "DELETE FROM " + TABLE, 100, 30);

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("只读校验"));
	}

	@Test
	public void testRejectSystemDatabase() throws Exception
	{
		Assume.assumeTrue("PostgreSQL不可用", available);

		DtbsSourceAiSqlExecutor executor = buildExecutor();
		executor.setSystemDatabaseUrl(databaseUrl);

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"SELECT id FROM " + TABLE, 100, 30);

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("系统库"));
	}

	protected DtbsSourceAiSqlExecutor buildExecutor()
	{
		DtbsSource dtbsSource = new DtbsSource(SCHEMA_ID, "test-pg", databaseUrl, user, password);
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

	protected static String resolveValue(String systemProperty, String environmentName, String defaultValue)
	{
		String value = System.getProperty(systemProperty);

		if (value == null || value.isEmpty())
			value = System.getenv(environmentName);

		if (value == null || value.isEmpty())
			value = defaultValue;

		return value;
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
