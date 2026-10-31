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

import java.nio.file.Files;
import java.nio.file.Path;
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
 * {@linkplain DtbsSourceAiSqlExecutor}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class DtbsSourceAiSqlExecutorTest
{
	private static Path tempDirectory;

	private static String databaseUrl;

	private static final String SCHEMA_ID = "test-schema";

	@BeforeClass
	public static void setUpClass() throws Exception
	{
		Class.forName("org.apache.derby.jdbc.EmbeddedDriver");

		tempDirectory = Files.createTempDirectory("dg-ai-sql-executor");
		databaseUrl = "jdbc:derby:" + tempDirectory.resolve("testdb").toString() + ";create=true";

		try (Connection cn = DriverManager.getConnection(databaseUrl, "dg", "dg");
				Statement st = cn.createStatement())
		{
			st.execute("CREATE TABLE T_ORDERS (ID INTEGER NOT NULL PRIMARY KEY, NAME VARCHAR(50))");
			st.execute("INSERT INTO T_ORDERS (ID, NAME) VALUES (1, 'a')");
			st.execute("INSERT INTO T_ORDERS (ID, NAME) VALUES (2, 'b')");
			st.execute("INSERT INTO T_ORDERS (ID, NAME) VALUES (3, 'c')");
		}
	}

	@AfterClass
	public static void tearDownClass() throws Exception
	{
		try
		{
			DriverManager.getConnection("jdbc:derby:;shutdown=true");
		}
		catch (Exception e)
		{
			// Derby关闭数据库时总会抛出异常，忽略
		}
	}

	@Test
	public void testSelect() throws Exception
	{
		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"SELECT ID, NAME FROM T_ORDERS ORDER BY ID", 100, 30);

		assertTrue(result.getError(), result.isSuccess());
		assertEquals(2, result.getColumns().size());
		assertEquals("ID", result.getColumns().get(0));
		assertEquals("NAME", result.getColumns().get(1));
		assertEquals(3, result.getRowCount());
		assertFalse(result.isTruncated());
		assertEquals("1", result.getRows().get(0).get(0));
		assertEquals("a", result.getRows().get(0).get(1));
	}

	@Test
	public void testTruncated() throws Exception
	{
		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"SELECT ID FROM T_ORDERS ORDER BY ID", 2, 30);

		assertTrue(result.getError(), result.isSuccess());
		assertTrue(result.isTruncated());
		assertEquals(2, result.getRowCount());
	}

	@Test
	public void testRejectWriteSql() throws Exception
	{
		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"DELETE FROM T_ORDERS", 100, 30);

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("只读校验"));
	}

	@Test
	public void testRejectSystemDatabase() throws Exception
	{
		DtbsSourceAiSqlExecutor executor = buildExecutor();
		executor.setSystemDatabaseUrl(databaseUrl);

		SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
				"SELECT ID FROM T_ORDERS", 100, 30);

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("系统库"));
	}

	@Test
	public void testRejectConcurrentExecution() throws Exception
	{
		DtbsSourceAiSqlExecutor executor = buildExecutor();
		executor.getExecutionGuard().tryAcquire("user-1");

		try
		{
			SqlExecutionResult result = executor.execute("user-1", SCHEMA_ID,
					"SELECT ID FROM T_ORDERS", 100, 30);

			assertFalse(result.isSuccess());
			assertTrue(result.getError().contains("正在执行"));
		}
		finally
		{
			executor.getExecutionGuard().release("user-1");
		}
	}

	@Test
	public void testRejectMissingDataSource() throws Exception
	{
		DtbsSourceAiSqlExecutor executor = buildExecutor();

		SqlExecutionResult result = executor.execute("user-1", "not-exists",
				"SELECT ID FROM T_ORDERS", 100, 30);

		assertFalse(result.isSuccess());
		assertTrue(result.getError().contains("数据源不存在"));
	}

	protected DtbsSourceAiSqlExecutor buildExecutor()
	{
		DtbsSource dtbsSource = new DtbsSource(SCHEMA_ID, "test", databaseUrl, "dg", "dg");
		dtbsSource.setDataPermission(DtbsSource.PERMISSION_TABLE_DATA_READ);

		SqlValidator allowAll = new SqlValidator()
		{
			@Override
			public SqlValidation validate(String sql, DatabaseProfile profile)
			{
				return new SqlValidation(true);
			}
		};

		DtbsSourceAiSqlExecutor executor = new DtbsSourceAiSqlExecutor(null, new TestConnectionSource(),
				new DtbsSourceSqlPermissionValidator(allowAll, allowAll, allowAll), null)
		{
			@Override
			protected DtbsSource getDtbsSource(String userId, String schemaId)
			{
				return (SCHEMA_ID.equals(schemaId) ? dtbsSource : null);
			}
		};

		return executor;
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
