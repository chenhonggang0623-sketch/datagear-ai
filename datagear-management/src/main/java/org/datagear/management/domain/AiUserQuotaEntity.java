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
 * AI用户token配额实体。
 * <p>
 * 主键为用户ID；无记录时使用模型配置的默认配额。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiUserQuotaEntity extends AbstractStringIdEntity
{
	private static final long serialVersionUID = 1L;

	/** 每日token配额，0表示不限制 */
	private int dailyTokenQuota = 0;

	/** 更新时间 */
	private Date updateTime = null;

	public AiUserQuotaEntity()
	{
		super();
	}

	public AiUserQuotaEntity(String id)
	{
		super(id);
	}

	public int getDailyTokenQuota()
	{
		return dailyTokenQuota;
	}

	public void setDailyTokenQuota(int dailyTokenQuota)
	{
		this.dailyTokenQuota = dailyTokenQuota;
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
