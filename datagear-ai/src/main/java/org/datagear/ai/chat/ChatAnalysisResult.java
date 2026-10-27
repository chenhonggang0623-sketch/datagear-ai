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

import org.datagear.ai.sql.SqlExecutionResult;

/**
 * 分析工作台单轮结果。
 *
 * @author datagear@163.com
 *
 */
public class ChatAnalysisResult
{
	/** 是否成功 */
	private boolean success = false;

	/** 失败原因 */
	private String error = null;

	/** 结论文本 */
	private String answer = "";

	/** 执行的SQL */
	private String sql = null;

	/** 图表建议，未通过校验时为null */
	private ChatPlan.ChatChartSuggestion chart = null;

	/** 查询执行结果，未执行时为null */
	private SqlExecutionResult execution = null;

	/** 提示词token数，-1表示未知 */
	private int promptTokens = -1;

	/** 输出token数，-1表示未知 */
	private int completionTokens = -1;

	/** 耗时（毫秒） */
	private long costMs = 0;

	public ChatAnalysisResult()
	{
		super();
	}

	public static ChatAnalysisResult failure(String error, long costMs)
	{
		ChatAnalysisResult result = new ChatAnalysisResult();
		result.error = error;
		result.costMs = costMs;

		return result;
	}

	public boolean isSuccess()
	{
		return success;
	}

	public void setSuccess(boolean success)
	{
		this.success = success;
	}

	public String getError()
	{
		return error;
	}

	public void setError(String error)
	{
		this.error = error;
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
		this.sql = sql;
	}

	public ChatPlan.ChatChartSuggestion getChart()
	{
		return chart;
	}

	public void setChart(ChatPlan.ChatChartSuggestion chart)
	{
		this.chart = chart;
	}

	public SqlExecutionResult getExecution()
	{
		return execution;
	}

	public void setExecution(SqlExecutionResult execution)
	{
		this.execution = execution;
	}

	public int getPromptTokens()
	{
		return promptTokens;
	}

	public void setPromptTokens(int promptTokens)
	{
		this.promptTokens = promptTokens;
	}

	public int getCompletionTokens()
	{
		return completionTokens;
	}

	public void setCompletionTokens(int completionTokens)
	{
		this.completionTokens = completionTokens;
	}

	public long getCostMs()
	{
		return costMs;
	}

	public void setCostMs(long costMs)
	{
		this.costMs = costMs;
	}
}
