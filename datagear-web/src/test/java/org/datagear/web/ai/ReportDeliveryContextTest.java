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
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

/**
 * {@linkplain ReportDeliveryContext}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class ReportDeliveryContextTest
{
	@Test
	public void testParseRecipients()
	{
		assertEquals(Arrays.asList("a", "b", "c"), ReportDeliveryContext.parseRecipients(" a, b ,c "));
		assertEquals(Arrays.asList("a"), ReportDeliveryContext.parseRecipients("a,a"));
		assertTrue(ReportDeliveryContext.parseRecipients(null).isEmpty());
		assertTrue(ReportDeliveryContext.parseRecipients(" , ").isEmpty());
	}
}
