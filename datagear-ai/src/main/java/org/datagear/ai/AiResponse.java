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

package org.datagear.ai;

/**
 * 大模型响应。
 *
 * @author datagear@163.com
 *
 */
public class AiResponse
{
	/** 输出文本 */
	private String content;

	/** 提示词token数，-1表示未知 */
	private int promptTokens = -1;

	/** 输出token数，-1表示未知 */
	private int completionTokens = -1;

	public AiResponse()
	{
		super();
	}

	public AiResponse(String content)
	{
		super();
		this.content = content;
	}

	public AiResponse(String content, int promptTokens, int completionTokens)
	{
		super();
		this.content = content;
		this.promptTokens = promptTokens;
		this.completionTokens = completionTokens;
	}

	public String getContent()
	{
		return content;
	}

	public void setContent(String content)
	{
		this.content = content;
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

	public int getTotalTokens()
	{
		if (this.promptTokens < 0 || this.completionTokens < 0)
			return -1;

		return this.promptTokens + this.completionTokens;
	}
}
