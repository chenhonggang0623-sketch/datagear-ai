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

/**
 * AI每日token用量实体。
 *
 * @author datagear@163.com
 *
 */
public class AiTokenUsageEntity extends AbstractStringIdEntity
{
	private static final long serialVersionUID = 1L;

	/** 用户ID */
	private String userId;

	/** 日期，格式yyyy-MM-dd */
	private String usageDate;

	/** 已用token数 */
	private long tokens = 0;

	public AiTokenUsageEntity()
	{
		super();
	}

	public AiTokenUsageEntity(String id)
	{
		super(id);
	}

	public String getUserId()
	{
		return userId;
	}

	public void setUserId(String userId)
	{
		this.userId = userId;
	}

	public String getUsageDate()
	{
		return usageDate;
	}

	public void setUsageDate(String usageDate)
	{
		this.usageDate = usageDate;
	}

	public long getTokens()
	{
		return tokens;
	}

	public void setTokens(long tokens)
	{
		this.tokens = tokens;
	}
}
