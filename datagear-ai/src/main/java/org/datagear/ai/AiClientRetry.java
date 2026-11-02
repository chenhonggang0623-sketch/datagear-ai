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

import java.util.function.LongConsumer;

/**
 * 模型请求重试工具。
 * <p>
 * 公网模型接口偶发TLS握手失败、读取超时，同一请求重发通常即可成功；
 * 免费额度接口还会返回429，需要按服务端建议或指数退避等待。
 * 生成内容不合格的重试由各服务自行处理。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public final class AiClientRetry
{
	/** 网络异常最大尝试次数（首次 + 重试一次） */
	public static final int MAX_ATTEMPTS = 2;

	/** 网络异常重试间隔毫秒数 */
	public static final long RETRY_DELAY_MS = 1000L;

	/** 限流最大尝试次数（首次 + 重试三次） */
	public static final int MAX_RATE_LIMIT_ATTEMPTS = 4;

	/** 限流首次退避毫秒数 */
	public static final long RATE_LIMIT_BASE_DELAY_MS = 5000L;

	/** 限流最大退避毫秒数 */
	public static final long RATE_LIMIT_MAX_DELAY_MS = 60000L;

	private AiClientRetry()
	{
		super();
	}

	/**
	 * 提交模型请求，网络异常或限流时重试。
	 *
	 * @param client
	 * @param request
	 * @return
	 * @throws AiRequestException
	 *             重试后仍失败
	 */
	public static String complete(AiClient client, AiRequest request) throws AiRequestException
	{
		return complete(client, request, AiClientRetry::sleep);
	}

	/**
	 * 提交模型请求，网络异常或限流时重试，可指定等待实现。
	 *
	 * @param client
	 * @param request
	 * @param sleeper
	 *            等待毫秒数
	 * @return
	 * @throws AiRequestException
	 *             重试后仍失败
	 */
	public static String complete(AiClient client, AiRequest request, LongConsumer sleeper)
			throws AiRequestException
	{
		AiRequestException last = null;

		for (int attempt = 0; attempt < MAX_RATE_LIMIT_ATTEMPTS; attempt++)
		{
			try
			{
				return client.complete(request);
			}
			catch (AiRequestException e)
			{
				last = e;

				if (!isRetryable(e))
					throw e;

				if (e.isRateLimited())
				{
					if (attempt + 1 >= MAX_RATE_LIMIT_ATTEMPTS)
						break;

					sleeper.accept(rateLimitDelay(e, attempt));
				}
				else
				{
					if (attempt + 1 >= MAX_ATTEMPTS)
						break;

					sleeper.accept(RETRY_DELAY_MS);
				}
			}
		}

		throw last;
	}

	/**
	 * 是否可重试。
	 *
	 * @param e
	 * @return 限流或服务端5xx时返回{@code true}
	 */
	protected static boolean isRetryable(AiRequestException e)
	{
		int status = e.getStatusCode();

		if (status == AiRequestException.UNKNOWN_STATUS)
			return true;

		return status == 429 || status >= 500;
	}

	protected static long rateLimitDelay(AiRequestException e, int attempt)
	{
		if (e.getRetryAfterMs() > 0)
			return e.getRetryAfterMs();

		long delay = RATE_LIMIT_BASE_DELAY_MS << attempt;

		return Math.min(delay, RATE_LIMIT_MAX_DELAY_MS);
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
