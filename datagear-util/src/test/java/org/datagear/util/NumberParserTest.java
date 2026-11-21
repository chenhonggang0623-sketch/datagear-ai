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

package org.datagear.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

/**
 * {@linkplain NumberParser}单元测试类。
 * 
 * @author datagear@163.com
 *
 */
public class NumberParserTest
{
	private NumberParser parser = new NumberParser();

	@Test
	public void parseNullTest()
	{
		assertNull(parser.parseByte(null));
		assertNull(parser.parseShort(null));
		assertNull(parser.parseInt(null));
		assertNull(parser.parseLong(null));
		assertNull(parser.parseBigInteger(null));
		assertNull(parser.parseFloat(null));
		assertNull(parser.parseDouble(null));
		assertNull(parser.parseBigDecimal(null));
	}

	@Test
	public void parseEmptyTest()
	{
		assertNull(parser.parseByte(""));
		assertNull(parser.parseShort(""));
		assertNull(parser.parseInt(""));
		assertNull(parser.parseLong(""));
		assertNull(parser.parseBigInteger(""));
		assertNull(parser.parseFloat(""));
		assertNull(parser.parseDouble(""));
		assertNull(parser.parseBigDecimal(""));
	}

	@Test
	public void parseIntTest()
	{
		assertEquals(Integer.valueOf(42), parser.parseInt("42"));
	}

	@Test
	public void parseLongTest()
	{
		assertEquals(Long.valueOf(Long.MAX_VALUE), parser.parseLong("9223372036854775807"));
	}

	@Test
	public void parseIntIfExactTest()
	{
		Number number = parser.parseIntIfExact("42");

		assertEquals(Integer.class, number.getClass());
		assertEquals(Integer.valueOf(42), number);
	}

	@Test
	public void parseLongIfExactTest()
	{
		Number number = parser.parseLongIfExact("2147483648");

		assertEquals(Long.class, number.getClass());
		assertEquals(Long.valueOf(2147483648L), number);
	}

	@Test
	public void parseInvalidTest()
	{
		assertThrows(NumberFormatException.class, () -> parser.parseByte("abc"));
		assertThrows(NumberFormatException.class, () -> parser.parseShort("abc"));
		assertThrows(NumberFormatException.class, () -> parser.parseInt("abc"));
		assertThrows(NumberFormatException.class, () -> parser.parseLong("abc"));
		assertThrows(NumberFormatException.class, () -> parser.parseBigInteger("abc"));
		assertThrows(NumberFormatException.class, () -> parser.parseFloat("abc"));
		assertThrows(NumberFormatException.class, () -> parser.parseDouble("abc"));
		assertThrows(NumberFormatException.class, () -> parser.parseBigDecimal("abc"));
		assertThrows(NumberFormatException.class, () -> parser.parseIntIfExact("abc"));
	}
}
