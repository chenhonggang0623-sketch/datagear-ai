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
 * AI生成记录实体。
 *
 * @author datagear@163.com
 *
 */
public class AiGenRecordEntity extends AbstractStringIdEntity implements CreateTimeEntity
{
	private static final long serialVersionUID = 1L;

	/** 生成类型：报表SQL */
	public static final String TYPE_SQL = "SQL";

	/** 生成类型：看板 */
	public static final String TYPE_DASHBOARD = "DASHBOARD";

	/** 生成类型 */
	private String type;

	/** 使用的模型配置ID */
	private String providerId;

	/** 数据源ID */
	private String schemaId;

	/** 操作用户ID */
	private String userId;

	/** 用户需求描述 */
	private String prompt;

	/** 参与生成的表与字段上下文 */
	private String tableContext;

	/** 数据库方言 */
	private String dialect;

	/** 生成结果 */
	private String result;

	/** 是否被采纳 */
	private boolean adopted = false;

	/** 保存时是否由用户修正过SQL */
	private boolean corrected = false;

	/** 失败原因 */
	private String error;

	/** 耗时（毫秒） */
	private long costMs = 0;

	/** 创建时间 */
	private Date createTime = null;

	public AiGenRecordEntity()
	{
		super();
	}

	public AiGenRecordEntity(String id)
	{
		super(id);
	}

	public String getType()
	{
		return type;
	}

	public void setType(String type)
	{
		this.type = type;
	}

	public String getProviderId()
	{
		return providerId;
	}

	public void setProviderId(String providerId)
	{
		this.providerId = providerId;
	}

	public String getSchemaId()
	{
		return schemaId;
	}

	public void setSchemaId(String schemaId)
	{
		this.schemaId = schemaId;
	}

	public String getUserId()
	{
		return userId;
	}

	public void setUserId(String userId)
	{
		this.userId = userId;
	}

	public String getPrompt()
	{
		return prompt;
	}

	public void setPrompt(String prompt)
	{
		this.prompt = prompt;
	}

	public String getTableContext()
	{
		return tableContext;
	}

	public void setTableContext(String tableContext)
	{
		this.tableContext = tableContext;
	}

	public String getDialect()
	{
		return dialect;
	}

	public void setDialect(String dialect)
	{
		this.dialect = dialect;
	}

	public String getResult()
	{
		return result;
	}

	public void setResult(String result)
	{
		this.result = result;
	}

	public boolean isCorrected()
	{
		return corrected;
	}

	public void setCorrected(boolean corrected)
	{
		this.corrected = corrected;
	}

	public boolean isAdopted()
	{
		return adopted;
	}

	public void setAdopted(boolean adopted)
	{
		this.adopted = adopted;
	}

	public String getError()
	{
		return error;
	}

	public void setError(String error)
	{
		this.error = error;
	}

	public long getCostMs()
	{
		return costMs;
	}

	public void setCostMs(long costMs)
	{
		this.costMs = costMs;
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
}
