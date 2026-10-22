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

package org.datagear.ai.dashboard;

import java.io.Serializable;

/**
 * 图表插件候选信息。
 *
 * @author datagear@163.com
 *
 */
public class ChartPluginInfo implements Serializable
{
	private static final long serialVersionUID = 1L;

	/** 插件ID */
	private String id;

	/** 插件名称 */
	private String label;

	public ChartPluginInfo()
	{
		super();
	}

	public ChartPluginInfo(String id, String label)
	{
		super();
		this.id = id;
		this.label = label;
	}

	public String getId()
	{
		return id;
	}

	public void setId(String id)
	{
		this.id = id;
	}

	public String getLabel()
	{
		return label;
	}

	public void setLabel(String label)
	{
		this.label = label;
	}
}
