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
 * 大模型请求异常。
 *
 * @author datagear@163.com
 *
 */
public class AiRequestException extends AiException
{
	private static final long serialVersionUID = 1L;

	/** 未知HTTP状态码 */
	public static final int UNKNOWN_STATUS = -1;

	/** 未知重试等待时间 */
	public static final long UNKNOWN_RETRY_AFTER_MS = -1L;

	/** HTTP状态码，未知时为{@linkplain #UNKNOWN_STATUS} */
	private int statusCode = UNKNOWN_STATUS;

	/** 服务端建议的重试等待毫秒数，未知时为{@linkplain #UNKNOWN_RETRY_AFTER_MS} */
	private long retryAfterMs = UNKNOWN_RETRY_AFTER_MS;

	public AiRequestException(String message)
	{
		super(message);
	}

	public AiRequestException(String message, Throwable cause)
	{
		super(message, cause);
	}

	public AiRequestException(String message, int statusCode, long retryAfterMs)
	{
		super(message);
		this.statusCode = statusCode;
		this.retryAfterMs = retryAfterMs;
	}

	public int getStatusCode()
	{
		return statusCode;
	}

	public void setStatusCode(int statusCode)
	{
		this.statusCode = statusCode;
	}

	public long getRetryAfterMs()
	{
		return retryAfterMs;
	}

	public void setRetryAfterMs(long retryAfterMs)
	{
		this.retryAfterMs = retryAfterMs;
	}

	/**
	 * 是否因调用频次受限。
	 *
	 * @return
	 */
	public boolean isRateLimited()
	{
		return this.statusCode == 429;
	}
}
