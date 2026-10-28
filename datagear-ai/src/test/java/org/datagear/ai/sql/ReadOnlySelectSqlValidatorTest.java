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

package org.datagear.ai.sql;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.datagear.util.sqlvalidator.DatabaseProfile;
import org.datagear.util.sqlvalidator.SqlValidation;
import org.junit.Test;

/**
 * {@linkplain ReadOnlySelectSqlValidator}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class ReadOnlySelectSqlValidatorTest
{
	protected static final DatabaseProfile PROFILE = new DatabaseProfile("MySQL", "jdbc:mysql://localhost:3306/test",
			"`");

	protected final ReadOnlySelectSqlValidator validator = new ReadOnlySelectSqlValidator();

	@Test
	public void testSelect()
	{
		assertValid("SELECT id, name FROM t_order");
		assertValid("select count(*) from t_order where amount > 100");
		assertValid("SELECT `order`.id FROM `order`");
	}

	@Test
	public void testWith()
	{
		assertValid("WITH t AS (SELECT id FROM t_order) SELECT * FROM t");
	}

	@Test
	public void testTrailingSemicolon()
	{
		assertValid("SELECT id FROM t_order;");
		assertValid("SELECT id FROM t_order ;  ");
	}

	@Test
	public void testStringLiteralIgnored()
	{
		assertValid("SELECT 'a;b' AS v FROM t_order");
		assertValid("SELECT id FROM t_order WHERE remark = 'delete from t where 1=1'");
		assertValid("SELECT 'information_schema.tables' AS v FROM t_order");
	}

	@Test
	public void testColumnLikeKeyword()
	{
		assertValid("SELECT create_time, update_time, delete_flag FROM t_order");
	}

	@Test
	public void testMultipleStatements()
	{
		assertInvalid("SELECT id FROM t_order; SELECT name FROM t_order");
		assertInvalid("SELECT id FROM t_order; DROP TABLE t_order");
	}

	@Test
	public void testDmlAndDdl()
	{
		assertInvalid("INSERT INTO t_order(id) VALUES(1)");
		assertInvalid("UPDATE t_order SET name = 'x'");
		assertInvalid("DELETE FROM t_order");
		assertInvalid("DROP TABLE t_order");
		assertInvalid("ALTER TABLE t_order ADD COLUMN c INT");
		assertInvalid("CREATE TABLE t (id INT)");
		assertInvalid("TRUNCATE TABLE t_order");
	}

	@Test
	public void testProcedureCall()
	{
		assertInvalid("CALL do_something()");
		assertInvalid("EXEC do_something");
	}

	@Test
	public void testFunctionCallAllowed()
	{
		assertValid("SELECT do_something(id) FROM t_order");
		assertValid("SELECT COALESCE(name, 'x') FROM t_order");
	}

	@Test
	public void testSystemSchema()
	{
		assertInvalid("SELECT table_name FROM information_schema.tables");
		assertInvalid("SELECT * FROM mysql.user");
		assertInvalid("SELECT * FROM pg_catalog.pg_class");
		assertInvalid("SELECT * FROM sys.objects");
	}

	@Test
	public void testQuotedSystemSchema()
	{
		assertInvalid("SELECT * FROM \"information_schema\".\"tables\"");
		assertInvalid("SELECT * FROM `mysql`.`user`");
		assertInvalid("SELECT * FROM [sys].[objects]");
	}

	@Test
	public void testSelectIntoAndLocking()
	{
		assertInvalid("SELECT * INTO t_copy FROM t_order");
		assertInvalid("SELECT * FROM t_order FOR UPDATE");
		assertInvalid("SELECT * FROM t_order FOR SHARE");
		assertInvalid("SELECT * FROM t_order LOCK IN SHARE MODE");
	}

	@Test
	public void testDangerousFunction()
	{
		assertInvalid("SELECT pg_sleep(10)");
		assertInvalid("SELECT load_file('/etc/passwd')");
		assertInvalid("SELECT nextval('seq_order')");
		assertInvalid("SELECT pg_catalog.pg_read_file('/etc/passwd')");
	}

	@Test
	public void testEmpty()
	{
		SqlValidation validation = this.validator.validate("  ", PROFILE);
		assertFalse(validation.isValid());

		validation = this.validator.validate(null, PROFILE);
		assertFalse(validation.isValid());
	}

	@Test
	public void testCommentIgnored()
	{
		assertValid("SELECT id FROM t_order -- 只查询ID");
		assertValid("SELECT id /* 订单ID */ FROM t_order");
		assertValid("SELECT id FROM t_order # 注释");
	}

	protected void assertValid(String sql)
	{
		SqlValidation validation = this.validator.validate(sql, PROFILE);

		assertTrue("expected valid, but was invalid: " + validation.getInvalidMessage() + " for SQL: " + sql,
				validation.isValid());
	}

	protected void assertInvalid(String sql)
	{
		SqlValidation validation = this.validator.validate(sql, PROFILE);

		assertFalse("expected invalid, but was valid for SQL: " + sql, validation.isValid());
	}
}
