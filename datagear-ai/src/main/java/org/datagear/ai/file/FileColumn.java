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

package org.datagear.ai.file;

import java.io.Serializable;

/**
 * 文件列定义。
 *
 * @author datagear@163.com
 *
 */
public class FileColumn implements Serializable
{
	private static final long serialVersionUID = 1L;

	public static final String TYPE_INT = "INT";

	public static final String TYPE_BIGINT = "BIGINT";

	public static final String TYPE_DECIMAL = "DECIMAL";

	public static final String TYPE_DATE = "DATE";

	public static final String TYPE_TIMESTAMP = "TIMESTAMP";

	public static final String TYPE_VARCHAR = "VARCHAR";

	/** 列名 */
	private String name;

	/** 类型，见{@linkplain #TYPE_INT}等常量 */
	private String type = TYPE_VARCHAR;

	/** VARCHAR长度 */
	private int length = 255;

	/** DECIMAL小数位 */
	private int decimalDigits = 2;

	/** 是否允许空值 */
	private boolean nullable = true;

	public FileColumn()
	{
		super();
	}

	public FileColumn(String name, String type)
	{
		super();
		this.name = name;
		this.type = type;
	}

	public String getName()
	{
		return name;
	}

	public void setName(String name)
	{
		this.name = name;
	}

	public String getType()
	{
		return type;
	}

	public void setType(String type)
	{
		this.type = type;
	}

	public int getLength()
	{
		return length;
	}

	public void setLength(int length)
	{
		this.length = length;
	}

	public int getDecimalDigits()
	{
		return decimalDigits;
	}

	public void setDecimalDigits(int decimalDigits)
	{
		this.decimalDigits = decimalDigits;
	}

	public boolean isNullable()
	{
		return nullable;
	}

	public void setNullable(boolean nullable)
	{
		this.nullable = nullable;
	}
}
