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

package org.datagear.web.ai;

import java.util.ArrayList;
import java.util.List;

import org.datagear.ai.dashboard.ChartPluginInfo;
import org.datagear.ai.dashboard.ChartPluginProvider;
import org.datagear.analysis.ChartPlugin;
import org.datagear.analysis.ChartPluginManager;
import org.datagear.analysis.support.html.HtmlChartPlugin;
import org.datagear.analysis.support.html.HtmlChartPluginUse;
import org.datagear.util.StringUtil;

/**
 * 基于平台图表插件管理器的候选图表提供者。
 * <p>
 * 仅返回v2图表插件，并排除仅提供依赖库的插件。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class DtbsChartPluginProvider implements ChartPluginProvider
{
	/** v2插件ID前缀 */
	public static final String API_V2_PLUGIN_ID_PREFIX = "org.datagear.v2.";

	private ChartPluginManager chartPluginManager;

	public DtbsChartPluginProvider()
	{
		super();
	}

	public DtbsChartPluginProvider(ChartPluginManager chartPluginManager)
	{
		super();
		this.chartPluginManager = chartPluginManager;
	}

	public ChartPluginManager getChartPluginManager()
	{
		return chartPluginManager;
	}

	public void setChartPluginManager(ChartPluginManager chartPluginManager)
	{
		this.chartPluginManager = chartPluginManager;
	}

	@Override
	public List<ChartPluginInfo> getChartPlugins()
	{
		List<ChartPlugin> plugins = this.chartPluginManager.getAll();
		List<ChartPluginInfo> re = new ArrayList<ChartPluginInfo>(plugins.size());

		for (ChartPlugin plugin : plugins)
		{
			String id = plugin.getId();

			if (StringUtil.isEmpty(id) || !id.startsWith(API_V2_PLUGIN_ID_PREFIX))
				continue;

			if (plugin instanceof HtmlChartPlugin
					&& HtmlChartPluginUse.LIB.equals(((HtmlChartPlugin) plugin).getUse()))
				continue;

			String label = (plugin.getNameLabel() == null ? id : plugin.getNameLabel().getValue());

			re.add(new ChartPluginInfo(id, label));
		}

		return re;
	}
}
