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

/**
 * 语义条目。
 * <p>
 * 描述表、字段、业务术语或问题-SQL示例对，由Web层从持久化数据转换而来，避免AI模块依赖管理模块。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class SemanticEntry
{
	/** 表语义 */
	public static final String TYPE_TABLE = "TABLE";

	/** 字段语义 */
	public static final String TYPE_COLUMN = "COLUMN";

	/** 业务术语 */
	public static final String TYPE_TERM = "TERM";

	/** 问题-SQL示例 */
	public static final String TYPE_EXAMPLE = "EXAMPLE";

	/** 类型 */
	private String type;

	/** 表名 */
	private String tableName;

	/** 字段名 */
	private String columnName;

	/** 业务名称/术语名 */
	private String name;

	/** 同义词，逗号分隔 */
	private String synonyms;

	/** 业务含义、口径说明 */
	private String definition;

	/** 示例问题 */
	private String exampleQuestion;

	/** 示例SQL */
	private String exampleSql;

	public SemanticEntry()
	{
		super();
	}

	public String getType()
	{
		return type;
	}

	public void setType(String type)
	{
		this.type = type;
	}

	public String getTableName()
	{
		return tableName;
	}

	public void setTableName(String tableName)
	{
		this.tableName = tableName;
	}

	public String getColumnName()
	{
		return columnName;
	}

	public void setColumnName(String columnName)
	{
		this.columnName = columnName;
	}

	public String getName()
	{
		return name;
	}

	public void setName(String name)
	{
		this.name = name;
	}

	public String getSynonyms()
	{
		return synonyms;
	}

	public void setSynonyms(String synonyms)
	{
		this.synonyms = synonyms;
	}

	public String getDefinition()
	{
		return definition;
	}

	public void setDefinition(String definition)
	{
		this.definition = definition;
	}

	public String getExampleQuestion()
	{
		return exampleQuestion;
	}

	public void setExampleQuestion(String exampleQuestion)
	{
		this.exampleQuestion = exampleQuestion;
	}

	public String getExampleSql()
	{
		return exampleSql;
	}

	public void setExampleSql(String exampleSql)
	{
		this.exampleSql = exampleSql;
	}
}
