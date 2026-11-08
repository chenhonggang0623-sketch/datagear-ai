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

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * {@linkplain RequirementShapeChecker}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class RequirementShapeCheckerTest
{
	@Test
	public void testGroupingRequiredButMissing()
	{
		RequirementShapeChecker checker = new RequirementShapeChecker();

		assertNotNull(checker.check("各门店的支付金额", "SELECT SUM(PAY_AMT) FROM T_PAY_REC"));
		assertNotNull(checker.check("每个客户等级有多少笔订单", "SELECT COUNT(*) FROM T_ORD_MAIN"));
	}

	@Test
	public void testGroupingPresent()
	{
		RequirementShapeChecker checker = new RequirementShapeChecker();

		assertNull(checker.check("各门店的支付金额",
				"SELECT STORE_ID, SUM(PAY_AMT) FROM T_PAY_REC GROUP BY STORE_ID"));
	}

	@Test
	public void testWindowFunctionSatisfiesGrouping()
	{
		RequirementShapeChecker checker = new RequirementShapeChecker();

		assertNull(checker.check("每个等级金额最高的客户",
				"SELECT CUST_LVL, CUST_NM FROM (SELECT CUST_LVL, CUST_NM, RANK() OVER (PARTITION BY CUST_LVL) rk FROM t) x"));
	}

	@Test
	public void testNoGroupingRequirement()
	{
		RequirementShapeChecker checker = new RequirementShapeChecker();

		assertNull(checker.check("订单总金额是多少", "SELECT SUM(ORD_AMT) FROM T_ORD_MAIN"));
		assertNull(checker.check(null, "SELECT 1"));
		assertNull(checker.check("各门店支付金额", null));
	}
}
