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

import java.util.List;

/**
 * 图表插件候选提供者。
 * <p>
 * 实现位于Web层，只应返回可作为图表类型的插件（排除{@code use:"lib"}的依赖库插件）。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public interface ChartPluginProvider
{
	/**
	 * 获取候选图表插件。
	 *
	 * @return
	 */
	List<ChartPluginInfo> getChartPlugins();
}
