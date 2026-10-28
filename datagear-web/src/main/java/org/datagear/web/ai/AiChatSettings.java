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

/**
 * AI分析工作台配置。
 *
 * @author datagear@163.com
 *
 */
public class AiChatSettings
{
	/** 单次查询返回行数上限 */
	private int maxRows = 1000;

	/** SQL执行超时秒数 */
	private int execTimeoutSeconds = 30;

	/** 单会话最大轮次 */
	private int maxTurns = 20;

	/** 单用户并发执行数 */
	private int maxConcurrent = 1;

	/** 分析任务排队上限，超出直接拒绝 */
	private int queueCapacity = 100;

	/** 发送给模型的结果样本行数 */
	private int sampleRows = 20;

	/** 单个结果值的最大发送长度 */
	private int maxValueLength = 500;

	public AiChatSettings()
	{
		super();
	}

	public int getMaxRows()
	{
		return maxRows;
	}

	public void setMaxRows(int maxRows)
	{
		this.maxRows = maxRows;
	}

	public int getExecTimeoutSeconds()
	{
		return execTimeoutSeconds;
	}

	public void setExecTimeoutSeconds(int execTimeoutSeconds)
	{
		this.execTimeoutSeconds = execTimeoutSeconds;
	}

	public int getMaxTurns()
	{
		return maxTurns;
	}

	public void setMaxTurns(int maxTurns)
	{
		this.maxTurns = maxTurns;
	}

	public int getMaxConcurrent()
	{
		return maxConcurrent;
	}

	public void setMaxConcurrent(int maxConcurrent)
	{
		this.maxConcurrent = maxConcurrent;
	}

	public int getQueueCapacity()
	{
		return queueCapacity;
	}

	public void setQueueCapacity(int queueCapacity)
	{
		this.queueCapacity = queueCapacity;
	}

	public int getSampleRows()
	{
		return sampleRows;
	}

	public void setSampleRows(int sampleRows)
	{
		this.sampleRows = sampleRows;
	}

	public int getMaxValueLength()
	{
		return maxValueLength;
	}

	public void setMaxValueLength(int maxValueLength)
	{
		this.maxValueLength = maxValueLength;
	}
}
