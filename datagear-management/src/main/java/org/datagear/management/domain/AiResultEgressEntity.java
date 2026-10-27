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
 * AI结果行外发白名单实体。
 * <p>
 * 主键为数据源ID。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiResultEgressEntity extends AbstractStringIdEntity
{
	private static final long serialVersionUID = 1L;

	/** 是否允许向模型发送该数据源的查询结果行 */
	private boolean enabled = false;

	/** 更新时间 */
	private Date updateTime = null;

	public AiResultEgressEntity()
	{
		super();
	}

	public AiResultEgressEntity(String id)
	{
		super(id);
	}

	public boolean isEnabled()
	{
		return enabled;
	}

	public void setEnabled(boolean enabled)
	{
		this.enabled = enabled;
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
