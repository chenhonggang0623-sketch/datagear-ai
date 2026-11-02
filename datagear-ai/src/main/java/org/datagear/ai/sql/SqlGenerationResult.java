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

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * SQL生成结果。
 *
 * @author datagear@163.com
 *
 */
public class SqlGenerationResult implements Serializable
{
	private static final long serialVersionUID = 1L;

	/** 是否成功 */
	private boolean success = false;

	/** 生成的SQL，失败时为{@code null} */
	private String sql = null;

	/** 生成记录ID，未记录时为{@code null} */
	private String recordId = null;

	/** 错误信息，成功时为{@code null} */
	private String error = null;

	/** 失败前最后一次模型输出的SQL，仅失败时有值 */
	private String failedSql = null;

	/** 送模型的候选表，仅用于评测诊断 */
	private List<String> candidateTables = new ArrayList<String>();

	/** 模型选中的表，仅用于评测诊断 */
	private List<String> selectedTables = new ArrayList<String>();

	public SqlGenerationResult()
	{
		super();
	}

	public SqlGenerationResult(String sql, String recordId)
	{
		super();
		this.success = true;
		this.sql = sql;
		this.recordId = recordId;
	}

	public SqlGenerationResult(String error)
	{
		super();
		this.error = error;
	}

	public boolean isSuccess()
	{
		return success;
	}

	public void setSuccess(boolean success)
	{
		this.success = success;
	}

	public String getSql()
	{
		return sql;
	}

	public void setSql(String sql)
	{
		this.sql = sql;
	}

	public String getRecordId()
	{
		return recordId;
	}

	public void setRecordId(String recordId)
	{
		this.recordId = recordId;
	}

	public String getError()
	{
		return error;
	}

	public void setError(String error)
	{
		this.error = error;
	}

	public String getFailedSql()
	{
		return failedSql;
	}

	public void setFailedSql(String failedSql)
	{
		this.failedSql = failedSql;
	}

	public List<String> getCandidateTables()
	{
		return candidateTables;
	}

	public void setCandidateTables(List<String> candidateTables)
	{
		this.candidateTables = candidateTables;
	}

	public List<String> getSelectedTables()
	{
		return selectedTables;
	}

	public void setSelectedTables(List<String> selectedTables)
	{
		this.selectedTables = selectedTables;
	}
}
