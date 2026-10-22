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
 * 模型请求重试工具。
 * <p>
 * 公网模型接口偶发TLS握手失败、读取超时，同一请求重发通常即可成功。
 * 此处仅针对网络异常重试，生成内容不合格的重试由各服务自行处理。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public final class AiClientRetry
{
	/** 最大尝试次数（首次 + 重试一次） */
	public static final int MAX_ATTEMPTS = 2;

	/** 重试间隔毫秒数 */
	public static final long RETRY_DELAY_MS = 1000L;

	private AiClientRetry()
	{
		super();
	}

	/**
	 * 提交模型请求，网络异常时重试。
	 *
	 * @param client
	 * @param request
	 * @return
	 * @throws AiRequestException
	 *             重试后仍失败
	 */
	public static String complete(AiClient client, AiRequest request) throws AiRequestException
	{
		AiRequestException last = null;

		for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++)
		{
			try
			{
				return client.complete(request);
			}
			catch (AiRequestException e)
			{
				last = e;

				if (attempt + 1 < MAX_ATTEMPTS)
					sleep(RETRY_DELAY_MS);
			}
		}

		throw last;
	}

	protected static void sleep(long milliseconds)
	{
		try
		{
			Thread.sleep(milliseconds);
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
		}
	}
}
