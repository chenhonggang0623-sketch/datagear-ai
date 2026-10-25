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

package org.datagear.util.sqlvalidator;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * {@linkplain SelectWildcardDetector}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class SelectWildcardDetectorTest
{
	private SelectWildcardDetector detector = new SelectWildcardDetector();

	@Test
	public void testSelectAll()
	{
		assertTrue(detector.detect("SELECT * FROM T"));
		assertTrue(detector.detect("select * from t"));
		assertTrue(detector.detect("SELECT DISTINCT * FROM T"));
		assertTrue(detector.detect("SELECT A, * FROM T"));
	}

	@Test
	public void testSelectQualifiedAll()
	{
		assertTrue(detector.detect("SELECT T.* FROM T"));
		assertTrue(detector.detect("SELECT A.NAME, T.* FROM T"));
		assertTrue(detector.detect("SELECT `T`.* FROM `T`"));
		assertTrue(detector.detect("SELECT \"T\".* FROM \"T\""));
	}

	@Test
	public void testSelectNotAll()
	{
		assertFalse(detector.detect("SELECT A, B FROM T"));
		assertFalse(detector.detect("SELECT A AS C FROM T"));
		assertFalse(detector.detect(null));
		assertFalse(detector.detect(""));
		assertFalse(detector.detect("UPDATE T SET A = 1"));
	}

	@Test
	public void testFunctionStarNotAll()
	{
		assertFalse(detector.detect("SELECT COUNT(*) FROM T"));
		assertFalse(detector.detect("SELECT COUNT(*) AS C FROM T GROUP BY A"));
		assertFalse(detector.detect("SELECT A, SUM(PRICE * QTY) FROM T GROUP BY A"));
	}

	@Test
	public void testMultiplyNotAll()
	{
		assertFalse(detector.detect("SELECT PRICE * QTY FROM T"));
		assertFalse(detector.detect("SELECT PRICE * QTY AS AMOUNT FROM T"));
	}

	@Test
	public void testStringAndCommentNotAll()
	{
		assertFalse(detector.detect("SELECT '*' AS S FROM T"));
		assertFalse(detector.detect("SELECT A FROM T -- SELECT * FROM T"));
		assertFalse(detector.detect("/* SELECT * FROM T */ SELECT A FROM T"));
	}

	@Test
	public void testSubSelect()
	{
		assertTrue(detector.detect("SELECT A FROM (SELECT * FROM T) X"));
		assertTrue(detector.detect("WITH C AS (SELECT * FROM T) SELECT A FROM C"));
		assertTrue(detector.detect("SELECT * FROM (SELECT 1) X"));
	}

	@Test
	public void testUnion()
	{
		assertFalse(detector.detect("SELECT A FROM T UNION SELECT B FROM X"));
		assertTrue(detector.detect("SELECT A FROM T UNION SELECT * FROM X"));
	}
}
