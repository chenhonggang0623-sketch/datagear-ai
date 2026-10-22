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

package org.datagear.management.domain;

import java.util.Date;

/**
 * AI语义层实体。
 * <p>
 * 用于描述数据源中的表、字段、业务术语，以及问题-SQL示例对，供模型生成时使用。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiSemanticEntity extends AbstractStringIdEntity implements CreateTimeEntity
{
	private static final long serialVersionUID = 1L;

	/** 表语义 */
	public static final String TYPE_TABLE = "TABLE";

	/** 字段语义 */
	public static final String TYPE_COLUMN = "COLUMN";

	/** 业务术语 */
	public static final String TYPE_TERM = "TERM";

	/** 问题-SQL示例 */
	public static final String TYPE_EXAMPLE = "EXAMPLE";

	/** 数据源ID */
	private String schemaId;

	/** 类型，见{@linkplain #TYPE_TABLE}等常量 */
	private String type;

	/** 表名，术语类型时可为空 */
	private String tableName;

	/** 字段名，仅字段语义使用 */
	private String columnName;

	/** 业务名称/术语名/示例问题 */
	private String name;

	/** 同义词，使用逗号分隔 */
	private String synonyms;

	/** 业务含义、口径说明 */
	private String definition;

	/** 示例问题，仅示例类型使用 */
	private String exampleQuestion;

	/** 示例SQL，仅示例类型使用 */
	private String exampleSql;

	/** 创建用户ID */
	private String createUserId;

	/** 创建时间 */
	private Date createTime = null;

	/** 更新时间 */
	private Date updateTime = null;

	public AiSemanticEntity()
	{
		super();
	}

	public AiSemanticEntity(String id)
	{
		super(id);
	}

	public String getSchemaId()
	{
		return schemaId;
	}

	public void setSchemaId(String schemaId)
	{
		this.schemaId = schemaId;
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

	public String getCreateUserId()
	{
		return createUserId;
	}

	public void setCreateUserId(String createUserId)
	{
		this.createUserId = createUserId;
	}

	@Override
	public Date getCreateTime()
	{
		return createTime;
	}

	@Override
	public void setCreateTime(Date createTime)
	{
		this.createTime = createTime;
	}

	public Date getUpdateTime()
	{
		return updateTime;
	}

	public void setUpdateTime(Date updateTime)
	{
		this.updateTime = updateTime;
	}
}
