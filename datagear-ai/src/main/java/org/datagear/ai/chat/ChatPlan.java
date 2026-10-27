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

package org.datagear.ai.chat;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分析工作台单轮模型输出。
 *
 * @author datagear@163.com
 *
 */
public class ChatPlan implements Serializable
{
	private static final long serialVersionUID = 1L;

	/** 直接回答，不需要查询时使用 */
	private String answer = "";

	/** 查询SQL，可为空 */
	private String sql = "";

	/** 图表建议，可为空 */
	private ChatChartSuggestion chart = null;

	public ChatPlan()
	{
		super();
	}

	public String getAnswer()
	{
		return answer;
	}

	public void setAnswer(String answer)
	{
		this.answer = (answer == null ? "" : answer);
	}

	public String getSql()
	{
		return sql;
	}

	public void setSql(String sql)
	{
		this.sql = (sql == null ? "" : sql);
	}

	public ChatChartSuggestion getChart()
	{
		return chart;
	}

	public void setChart(ChatChartSuggestion chart)
	{
		this.chart = chart;
	}

	/**
	 * 图表建议。
	 */
	public static class ChatChartSuggestion implements Serializable
	{
		private static final long serialVersionUID = 1L;

		/** 图表插件ID */
		private String pluginId = "";

		/** 图表标题 */
		private String title = "";

		/** 绑定的结果字段名 */
		private List<String> fields = new ArrayList<String>();

		/** 图表配置值 */
		private Map<String, String> config = new LinkedHashMap<String, String>();

		public ChatChartSuggestion()
		{
			super();
		}

		public String getPluginId()
		{
			return pluginId;
		}

		public void setPluginId(String pluginId)
		{
			this.pluginId = (pluginId == null ? "" : pluginId);
		}

		public String getTitle()
		{
			return title;
		}

		public void setTitle(String title)
		{
			this.title = (title == null ? "" : title);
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
	}
}
