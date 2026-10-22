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

import java.util.List;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiClientRetry;
import org.datagear.ai.AiRequest;
import org.datagear.ai.AiRequestException;
import org.datagear.ai.prompt.PromptResources;
import org.datagear.ai.sql.SlidingWindowRateLimiter;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.util.StringUtil;

/**
 * 看板生成服务。
 * <p>
 * 流程：组装提示词 → 调用模型 → 解析JSON → 校验计划 → 失败回灌重试一次 → 仍失败则降级。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class DashboardGenerationService
{
	/** 最大尝试次数（首次 + 校验失败重试一次） */
	public static final int MAX_ATTEMPTS = 2;

	/** 需求描述最大长度 */
	public static final int MAX_REQUIREMENT_LENGTH = 2000;

	/** 提示词资源：看板系统提示 */
	public static final String PROMPT_DASHBOARD_SYSTEM = "dashboard-system.md";

	protected static final String RETRY_HINT = "\n\n上一次输出未通过校验，原因：\n${reason}\n请修正后重新输出JSON，只输出JSON对象，不要输出解释。";

	private AiClient aiClient;

	private PromptResources promptResources = new PromptResources();

	private DashboardPlanParser planParser = new DashboardPlanParser();

	private DashboardPlanValidator planValidator = new DashboardPlanValidator();

	private SlidingWindowRateLimiter rateLimiter = new SlidingWindowRateLimiter();

	public DashboardGenerationService()
	{
		super();
	}

	public DashboardGenerationService(AiClient aiClient)
	{
		super();
		this.aiClient = aiClient;
	}

	public AiClient getAiClient()
	{
		return aiClient;
	}

	public void setAiClient(AiClient aiClient)
	{
		this.aiClient = aiClient;
	}

	public PromptResources getPromptResources()
	{
		return promptResources;
	}

	public void setPromptResources(PromptResources promptResources)
	{
		this.promptResources = promptResources;
	}

	public DashboardPlanParser getPlanParser()
	{
		return planParser;
	}

	public void setPlanParser(DashboardPlanParser planParser)
	{
		this.planParser = planParser;
	}

	public DashboardPlanValidator getPlanValidator()
	{
		return planValidator;
	}

	public void setPlanValidator(DashboardPlanValidator planValidator)
	{
		this.planValidator = planValidator;
	}

	public SlidingWindowRateLimiter getRateLimiter()
	{
		return rateLimiter;
	}

	public void setRateLimiter(SlidingWindowRateLimiter rateLimiter)
	{
		this.rateLimiter = rateLimiter;
	}

	/**
	 * 生成看板计划。
	 *
	 * @param provider
	 *            已启用的模型配置
	 * @param userId
	 *            操作用户ID
	 * @param requirement
	 *            需求描述
	 * @param schemaContext
	 *            表结构上下文
	 * @param dataSetFields
	 *            数据集可用字段名
	 * @param chartPlugins
	 *            候选图表插件
	 * @return
	 */
	public DashboardGenerationResult generate(AiProviderEntity provider, String userId, String requirement,
			String schemaContext, List<String> dataSetFields, List<ChartPluginInfo> chartPlugins)
	{
		if (provider == null)
			return new DashboardGenerationResult("未配置可用的AI模型", false);

		if (StringUtil.isEmpty(requirement))
			return new DashboardGenerationResult("需求描述不能为空", false);

		if (requirement.length() > MAX_REQUIREMENT_LENGTH)
			return new DashboardGenerationResult("需求描述不能超过" + MAX_REQUIREMENT_LENGTH + "个字符", false);

		if (dataSetFields == null || dataSetFields.isEmpty())
			return new DashboardGenerationResult("数据集字段不能为空", false);

		if (chartPlugins == null || chartPlugins.isEmpty())
			return new DashboardGenerationResult("没有可用的图表类型", false);

		if (!StringUtil.isEmpty(userId) && !this.rateLimiter.tryAcquire(userId))
			return new DashboardGenerationResult("调用过于频繁，请稍后再试", false);

		String systemPrompt = this.promptResources.get(PROMPT_DASHBOARD_SYSTEM);

		String baseUserPrompt = buildUserPrompt(requirement, schemaContext, dataSetFields, chartPlugins);

		AiRequest request = new AiRequest(provider.getBaseUrl(), provider.getApiKey(), provider.getModel(),
				systemPrompt, baseUserPrompt);
		request.setTimeoutSeconds(provider.getTimeout());
		request.setMaxTokens(provider.getMaxTokens());

		String lastError = null;

		for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++)
		{
			request.setUserPrompt(attempt == 0 ? baseUserPrompt : baseUserPrompt + retryHint(lastError));

			String output;

			try
			{
				output = AiClientRetry.complete(this.aiClient, request);
			}
			catch (AiRequestException e)
			{
				return new DashboardGenerationResult(e.getMessage(), true);
			}

			try
			{
				DashboardPlan plan = this.planParser.parse(output);
				List<String> errors = this.planValidator.validate(plan, chartPlugins, dataSetFields);

				if (errors.isEmpty())
					return new DashboardGenerationResult(plan);

				lastError = joinErrors(errors);
			}
			catch (org.datagear.ai.AiException e)
			{
				lastError = e.getMessage();
			}
		}

		return new DashboardGenerationResult("看板生成失败，已保留SQL数据集：" + lastError, true);
	}

	protected String buildUserPrompt(String requirement, String schemaContext, List<String> dataSetFields,
			List<ChartPluginInfo> chartPlugins)
	{
		StringBuilder sb = new StringBuilder();

		sb.append("候选图表类型：\n");

		for (ChartPluginInfo plugin : chartPlugins)
			sb.append("- ").append(plugin.getId()).append("：").append(plugin.getLabel()).append("\n");

		sb.append("\n数据集字段：").append(String.join(", ", dataSetFields)).append("\n");

		if (!StringUtil.isEmpty(schemaContext))
			sb.append("\n表结构：\n").append(schemaContext).append("\n");

		sb.append("\n需求：").append(requirement);

		return sb.toString();
	}

	protected String retryHint(String lastError)
	{
		return RETRY_HINT.replace("${reason}", (lastError == null ? "" : lastError));
	}

	protected String joinErrors(List<String> errors)
	{
		StringBuilder sb = new StringBuilder();

		for (int i = 0; i < errors.size(); i++)
		{
			if (i > 0)
				sb.append("；");

			sb.append(errors.get(i));
		}

		return sb.toString();
	}
}
