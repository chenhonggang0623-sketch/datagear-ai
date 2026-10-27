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

import java.util.ArrayList;
import java.util.List;

/**
 * 只读SQL执行结果。
 * <p>
 * 结果值统一转为字符串；二进制内容不返回原值。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class SqlExecutionResult
{
	/** 是否执行成功 */
	private boolean success = false;

	/** 失败原因 */
	private String error = null;

	/** 结果列名 */
	private List<String> columns = new ArrayList<String>();

	/** 结果列类型名，与{@linkplain #columns}一一对应 */
	private List<String> columnTypeNames = new ArrayList<String>();

	/** 结果行，每行长度与列数一致，{@code null}表示空值 */
	private List<List<String>> rows = new ArrayList<List<String>>();

	/** 是否因行数上限被截断 */
	private boolean truncated = false;

	/** 返回行数 */
	private int rowCount = 0;

	/** 执行耗时（毫秒） */
	private long costMs = 0;

	public SqlExecutionResult()
	{
		super();
	}

	public static SqlExecutionResult success(List<String> columns, List<String> columnTypeNames,
			List<List<String>> rows, boolean truncated, long costMs)
	{
		SqlExecutionResult result = new SqlExecutionResult();
		result.success = true;
		result.columns = columns;
		result.columnTypeNames = columnTypeNames;
		result.rows = rows;
		result.truncated = truncated;
		result.rowCount = rows.size();
		result.costMs = costMs;

		return result;
	}

	public static SqlExecutionResult failure(String error, long costMs)
	{
		SqlExecutionResult result = new SqlExecutionResult();
		result.success = false;
		result.error = error;
		result.costMs = costMs;

		return result;
	}

	public boolean isSuccess()
	{
		return success;
	}

	public void setSuccess(boolean success)
	{
		this.success = success;
	}

	public String getError()
	{
		return error;
	}

	public void setError(String error)
	{
		this.error = error;
	}

	public List<String> getColumns()
	{
		return columns;
	}

	public void setColumns(List<String> columns)
	{
		this.columns = columns;
	}

	public List<String> getColumnTypeNames()
	{
		return columnTypeNames;
	}

	public void setColumnTypeNames(List<String> columnTypeNames)
	{
		this.columnTypeNames = columnTypeNames;
	}

	public List<List<String>> getRows()
	{
		return rows;
	}

	public void setRows(List<List<String>> rows)
	{
		this.rows = rows;
	}

	public boolean isTruncated()
	{
		return truncated;
	}

	public void setTruncated(boolean truncated)
	{
		this.truncated = truncated;
	}

	public int getRowCount()
	{
		return rowCount;
	}

	public void setRowCount(int rowCount)
	{
		this.rowCount = rowCount;
	}

	public long getCostMs()
	{
		return costMs;
	}

	public void setCostMs(long costMs)
	{
		this.costMs = costMs;
	}
}
