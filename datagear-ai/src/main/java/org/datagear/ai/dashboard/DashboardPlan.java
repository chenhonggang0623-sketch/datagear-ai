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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 看板生成计划。
 *
 * @author datagear@163.com
 *
 */
public class DashboardPlan implements Serializable
{
	private static final long serialVersionUID = 1L;

	/** 看板标题 */
	private String title = "";

	/** 网格列数 */
	private int gridColumns = 12;

	/** 图表列表 */
	private List<PlannedChart> charts = new ArrayList<PlannedChart>();

	public DashboardPlan()
	{
		super();
	}

	public String getTitle()
	{
		return title;
	}

	public void setTitle(String title)
	{
		this.title = title;
	}

	public int getGridColumns()
	{
		return gridColumns;
	}

	public void setGridColumns(int gridColumns)
	{
		this.gridColumns = gridColumns;
	}

	public List<PlannedChart> getCharts()
	{
		return charts;
	}

	public void setCharts(List<PlannedChart> charts)
	{
		this.charts = (charts == null ? new ArrayList<PlannedChart>() : charts);
	}

	/**
	 * 计划中的单个图表。
	 */
	public static class PlannedChart implements Serializable
	{
		private static final long serialVersionUID = 1L;

		/** 图表标题 */
		private String title = "";

		/** 图表插件ID */
		private String pluginId = "";

		/** 绑定的数据集字段名 */
		private List<String> fields = new ArrayList<String>();

		/** 图表配置值 */
		private Map<String, String> config = new LinkedHashMap<String, String>();

		/** 起始行，从0开始 */
		private int row = 0;

		/** 起始列，从0开始 */
		private int col = 0;

		/** 跨行数 */
		private int rowSpan = 1;

		/** 跨列数 */
		private int colSpan = 12;

		/** 图表部件ID，保存时由服务端回填；生成阶段为{@code null} */
		private String widgetId = null;

		public PlannedChart()
		{
			super();
		}

		public String getTitle()
		{
			return title;
		}

		public void setTitle(String title)
		{
			this.title = title;
		}

		public String getPluginId()
		{
			return pluginId;
		}

		public void setPluginId(String pluginId)
		{
			this.pluginId = pluginId;
		}

		public List<String> getFields()
		{
			return fields;
		}

		public void setFields(List<String> fields)
		{
			this.fields = (fields == null ? new ArrayList<String>() : fields);
		}

		public Map<String, String> getConfig()
		{
			return config;
		}

		public void setConfig(Map<String, String> config)
		{
			this.config = (config == null ? new LinkedHashMap<String, String>() : config);
		}

		public int getRow()
		{
			return row;
		}

		public void setRow(int row)
		{
			this.row = row;
		}

		public int getCol()
		{
			return col;
		}

		public void setCol(int col)
		{
			this.col = col;
		}

		public int getRowSpan()
		{
			return rowSpan;
		}

		public void setRowSpan(int rowSpan)
		{
			this.rowSpan = rowSpan;
		}

		public String getWidgetId()
		{
			return widgetId;
		}

		public void setWidgetId(String widgetId)
		{
			this.widgetId = widgetId;
		}

		public int getColSpan()
		{
			return colSpan;
		}

		public void setColSpan(int colSpan)
		{
			this.colSpan = colSpan;
		}
	}
}
