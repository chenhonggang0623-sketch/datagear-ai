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
import java.util.ArrayList;
import java.util.List;

/**
 * 文件建表草稿。
 *
 * @author datagear@163.com
 *
 */
public class FileTable implements Serializable
{
	private static final long serialVersionUID = 1L;

	/** 表名 */
	private String tableName;

	/** 表业务名称 */
	private String tableNameLabel;

	/** 表说明 */
	private String tableComment;

	/** 列 */
	private List<FileColumn> columns = new ArrayList<FileColumn>();

	public FileTable()
	{
		super();
	}

	public String getTableName()
	{
		return tableName;
	}

	public void setTableName(String tableName)
	{
		this.tableName = tableName;
	}

	public String getTableNameLabel()
	{
		return tableNameLabel;
	}

	public void setTableNameLabel(String tableNameLabel)
	{
		this.tableNameLabel = tableNameLabel;
	}

	public String getTableComment()
	{
		return tableComment;
	}

	public void setTableComment(String tableComment)
	{
		this.tableComment = tableComment;
	}

	public List<FileColumn> getColumns()
	{
		return columns;
	}

	public void setColumns(List<FileColumn> columns)
	{
		this.columns = columns;
	}
}
