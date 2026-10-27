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

import java.util.function.Consumer;

/**
 * 大模型客户端。
 *
 * @author datagear@163.com
 *
 */
public interface AiClient
{
	/**
	 * 提交请求并返回模型输出文本。
	 *
	 * @param request
	 * @return
	 * @throws AiRequestException
	 *             请求失败、超时或响应无法解析时抛出
	 */
	String complete(AiRequest request) throws AiRequestException;

	/**
	 * 提交请求并返回模型输出文本与token用量。
	 * <p>
	 * 默认实现不支持token统计，返回-1。
	 * </p>
	 *
	 * @param request
	 * @return
	 * @throws AiRequestException
	 */
	default AiResponse completeWithUsage(AiRequest request) throws AiRequestException
	{
		return new AiResponse(complete(request));
	}

	/**
	 * 流式提交请求，每收到一段文本回调一次，返回完整响应。
	 * <p>
	 * 默认实现不支持流式，整段回调一次。
	 * </p>
	 *
	 * @param request
	 * @param onContent
	 * @return
	 * @throws AiRequestException
	 */
	default AiResponse streamComplete(AiRequest request, Consumer<String> onContent) throws AiRequestException
	{
		AiResponse response = completeWithUsage(request);

		if (onContent != null && response.getContent() != null && !response.getContent().isEmpty())
			onContent.accept(response.getContent());

		return response;
	}
}
