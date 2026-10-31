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

package org.datagear.ai.schema;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 列统计信息。
 * <p>
 * 默认只包含聚合信息；低基数列（如状态、渠道）可附带少量去重取值，
 * 用于让模型使用正确的枚举值。取值与结果行同属外发敏感数据，
 * 只在数据外发开关打开时收集。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class ColumnStatistics implements Serializable
{
	private static final long serialVersionUID = 1L;

	/** 列名 */
	private String columnName;

	/** 总行数 */
	private long rowCount = 0;

	/** 非空行数 */
	private long nonNullCount = 0;

	/** 最小值（数值/日期） */
	private String minValue;

	/** 最大值（数值/日期） */
	private String maxValue;

	/** 去重值数量（字符/枚举） */
	private long distinctCount = -1;

	/** 最小长度（字符） */
	private int minLength = -1;

	/** 最大长度（字符） */
	private int maxLength = -1;

	/** 低基数列的去重取值样本 */
	private List<String> sampleValues = new ArrayList<String>();

	public ColumnStatistics()
	{
		super();
	}

	public ColumnStatistics(String columnName)
	{
		super();
		this.columnName = columnName;
	}

	public String getColumnName()
	{
		return columnName;
	}

	public void setColumnName(String columnName)
	{
		this.columnName = columnName;
	}

	public long getRowCount()
	{
		return rowCount;
	}

	public void setRowCount(long rowCount)
	{
		this.rowCount = rowCount;
	}

	public long getNonNullCount()
	{
		return nonNullCount;
	}

	public void setNonNullCount(long nonNullCount)
	{
		this.nonNullCount = nonNullCount;
	}

	public String getMinValue()
	{
		return minValue;
	}

	public void setMinValue(String minValue)
	{
		this.minValue = minValue;
	}

	public String getMaxValue()
	{
		return maxValue;
	}

	public void setMaxValue(String maxValue)
	{
		this.maxValue = maxValue;
	}

	public long getDistinctCount()
	{
		return distinctCount;
	}

	public void setDistinctCount(long distinctCount)
	{
		this.distinctCount = distinctCount;
	}

	public int getMinLength()
	{
		return minLength;
	}

	public void setMinLength(int minLength)
	{
		this.minLength = minLength;
	}

	public int getMaxLength()
	{
		return maxLength;
	}

	public void setMaxLength(int maxLength)
	{
		this.maxLength = maxLength;
	}

	public List<String> getSampleValues()
	{
		return sampleValues;
	}

	public void setSampleValues(List<String> sampleValues)
	{
		this.sampleValues = sampleValues;
	}

	public void addSampleValue(String sampleValue)
	{
		if (this.sampleValues == null)
			this.sampleValues = new ArrayList<String>();

		this.sampleValues.add(sampleValue);
	}
}
