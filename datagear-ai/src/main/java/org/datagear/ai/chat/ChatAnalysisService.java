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

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiRequest;
import org.datagear.ai.AiRequestException;
import org.datagear.ai.AiResponse;
import org.datagear.ai.dashboard.ChartPluginInfo;
import org.datagear.ai.prompt.PromptResources;
import org.datagear.ai.schema.AutoTableSelector;
import org.datagear.ai.schema.ColumnStatistics;
import org.datagear.ai.schema.ExampleSelector;
import org.datagear.ai.schema.SchemaContextBuilder;
import org.datagear.ai.schema.SchemaProvider;
import org.datagear.ai.schema.SchemaProviderTexts;
import org.datagear.ai.schema.SemanticEntry;
import org.datagear.ai.schema.SemanticProvider;
import org.datagear.ai.schema.StatisticsProvider;
import org.datagear.ai.schema.TextKeywords;
import org.datagear.ai.sql.AiSqlExecutor;
import org.datagear.ai.sql.ReadOnlySelectSqlValidator;
import org.datagear.ai.sql.SqlExecutionResult;
import org.datagear.ai.sql.RequirementShapeChecker;
import org.datagear.ai.sql.SqlPrecompileChecker;
import org.datagear.analysis.support.JsonSupport;
import org.datagear.management.domain.AiChatMessageEntity;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.meta.SimpleTable;
import org.datagear.meta.Table;
import org.datagear.util.StringUtil;
import org.datagear.util.sqlvalidator.SqlValidation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 分析工作台服务。
 * <p>
 * 单轮流程：组装上下文 → 第一次调用输出JSON（回答、SQL、图表建议） → 执行只读SQL →
 * 第二次调用携带结果流式输出结论。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class ChatAnalysisService
{
	private static final Logger LOGGER = LoggerFactory.getLogger(ChatAnalysisService.class);

	/** 最近对话保留的原始消息数 */
	public static final int HISTORY_RAW_MESSAGES = 6;

	/** 历史单条消息最大长度 */
	public static final int HISTORY_MESSAGE_MAX_LENGTH = 500;

	/** 问题最大长度 */
	public static final int MAX_QUESTION_LENGTH = 2000;

	/** 摘要提示词资源 */
	public static final String PROMPT_HISTORY_SUMMARY = "chat-history-summary.md";

	/** 系统提示词资源 */
	public static final String PROMPT_CHAT_SYSTEM = "chat-system.md";

	/** 结果提示词资源 */
	public static final String PROMPT_CHAT_RESULT = "chat-result-block.md";

	protected static final String JSON_FENCE = "```";

	protected static final String RESULT_DATA_TAG = "result-data";

	private AiClient aiClient;

	private PromptResources promptResources = new PromptResources();

	private SchemaProvider schemaProvider;

	private SchemaContextBuilder schemaContextBuilder = new SchemaContextBuilder();

	private StatisticsProvider statisticsProvider;

	private SemanticProvider semanticProvider;

	private ExampleSelector exampleSelector = new ExampleSelector();

	private AutoTableSelector tableSelector = new AutoTableSelector();

	private AiSqlExecutor sqlExecutor;

	private SqlPrecompileChecker sqlPrecompileChecker;

	private RequirementShapeChecker shapeChecker = new RequirementShapeChecker();

	private ReadOnlySelectSqlValidator readOnlySqlValidator = new ReadOnlySelectSqlValidator();

	/** 生成SQL未通过校验时的重试次数 */
	public static final int SQL_RETRY_TIMES = 1;

	public ChatAnalysisService()
	{
		super();
	}

	public ChatAnalysisService(AiClient aiClient, SchemaProvider schemaProvider, AiSqlExecutor sqlExecutor)
	{
		super();
		this.aiClient = aiClient;
		this.schemaProvider = schemaProvider;
		this.sqlExecutor = sqlExecutor;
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

	public SchemaProvider getSchemaProvider()
	{
		return schemaProvider;
	}

	public void setSchemaProvider(SchemaProvider schemaProvider)
	{
		this.schemaProvider = schemaProvider;
	}

	public SchemaContextBuilder getSchemaContextBuilder()
	{
		return schemaContextBuilder;
	}

	public void setSchemaContextBuilder(SchemaContextBuilder schemaContextBuilder)
	{
		this.schemaContextBuilder = schemaContextBuilder;
	}

	public StatisticsProvider getStatisticsProvider()
	{
		return statisticsProvider;
	}

	public void setStatisticsProvider(StatisticsProvider statisticsProvider)
	{
		this.statisticsProvider = statisticsProvider;
	}

	public SemanticProvider getSemanticProvider()
	{
		return semanticProvider;
	}

	public void setSemanticProvider(SemanticProvider semanticProvider)
	{
		this.semanticProvider = semanticProvider;
	}

	public ExampleSelector getExampleSelector()
	{
		return exampleSelector;
	}

	public void setExampleSelector(ExampleSelector exampleSelector)
	{
		this.exampleSelector = exampleSelector;
	}

	public AutoTableSelector getTableSelector()
	{
		return tableSelector;
	}

	public void setTableSelector(AutoTableSelector tableSelector)
	{
		this.tableSelector = tableSelector;
	}

	public AiSqlExecutor getSqlExecutor()
	{
		return sqlExecutor;
	}

	public void setSqlExecutor(AiSqlExecutor sqlExecutor)
	{
		this.sqlExecutor = sqlExecutor;
	}

	public SqlPrecompileChecker getSqlPrecompileChecker()
	{
		return sqlPrecompileChecker;
	}

	public void setSqlPrecompileChecker(SqlPrecompileChecker sqlPrecompileChecker)
	{
		this.sqlPrecompileChecker = sqlPrecompileChecker;
	}

	public RequirementShapeChecker getShapeChecker()
	{
		return shapeChecker;
	}

	public void setShapeChecker(RequirementShapeChecker shapeChecker)
	{
		this.shapeChecker = shapeChecker;
	}

	public ReadOnlySelectSqlValidator getReadOnlySqlValidator()
	{
		return readOnlySqlValidator;
	}

	public void setReadOnlySqlValidator(ReadOnlySelectSqlValidator readOnlySqlValidator)
	{
		this.readOnlySqlValidator = readOnlySqlValidator;
	}

	/**
	 * 执行一轮分析。
	 *
	 * @param request
	 * @param listener
	 * @return
	 */
	public ChatAnalysisResult analyze(ChatAnalysisRequest request, ChatAnalysisListener listener)
	{
		long startTime = System.currentTimeMillis();

		final ChatAnalysisListener actualListener = (listener == null ? ChatAnalysisListener.NONE : listener);

		AiProviderEntity provider = request.getProvider();

		String invalid = validateRequest(provider, request);

		if (invalid != null)
			return ChatAnalysisResult.failure(invalid, 0);

		int[] tokens = new int[] { 0, 0 };

		List<SemanticEntry> semantics = loadSemantics(request.getSchemaId());

		List<String> tableNames = selectTables(request, semantics);

		if (tableNames.isEmpty())
			return failure("未能在数据源中找到与问题相关的表，请补充描述", startTime, tokens);

		List<Table> tables = new ArrayList<Table>(tableNames.size());
		String tableError = loadTables(request.getSchemaId(), tableNames, tables);

		if (tableError != null)
			return failure(tableError, startTime, tokens);

		String dialectName = this.schemaContextBuilder
				.normalizeDialect(this.schemaProvider.getDialect(request.getSchemaId()));

		String schemaContext = this.schemaContextBuilder.build(tables, buildStatistics(provider, request, tables),
				semantics, TextKeywords.extract(request.getQuestion()));

		String historyBlock = buildHistoryBlock(request, tokens);

		AiResponse firstResponse;

		try
		{
			firstResponse = requestPlan(request, dialectName, schemaContext, historyBlock, semantics, null);
		}
		catch (AiRequestException e)
		{
			return failure("模型调用失败：" + e.getMessage(), startTime, tokens);
		}

		addTokens(tokens, firstResponse);

		ChatPlan plan = parsePlan(firstResponse.getContent());

		if (plan == null)
			return failure("模型输出格式无法解析", startTime, tokens);

		if (StringUtil.isEmpty(plan.getSql()))
		{
			if (StringUtil.isEmpty(plan.getAnswer()))
				return failure("模型没有返回回答", startTime, tokens);

			actualListener.onAnswerDelta(plan.getAnswer());
			return success(plan.getAnswer(), null, null, null, startTime, tokens);
		}

		if (this.sqlExecutor == null)
			return failure("SQL执行器未配置", startTime, tokens);

		String sql = plan.getSql().trim();

		String sqlError = checkGeneratedSql(request, sql);
		String retryHint = (sqlError != null ? sqlError : this.shapeChecker.check(request.getQuestion(), sql));

		for (int retry = 0; retry < SQL_RETRY_TIMES && retryHint != null; retry++)
		{
			AiResponse retryResponse;

			try
			{
				retryResponse = requestPlan(request, dialectName, schemaContext, historyBlock, semantics, retryHint);
			}
			catch (AiRequestException e)
			{
				return failure("模型调用失败：" + e.getMessage(), startTime, tokens);
			}

			addTokens(tokens, retryResponse);

			ChatPlan retryPlan = parsePlan(retryResponse.getContent());

			if (retryPlan == null || StringUtil.isEmpty(retryPlan.getSql()))
				break;

			plan = retryPlan;
			sql = plan.getSql().trim();
			sqlError = checkGeneratedSql(request, sql);
			retryHint = sqlError;
		}

		if (sqlError != null)
			return failure("SQL未通过校验：" + sqlError, startTime, tokens);

		actualListener.onSql(sql);

		SqlExecutionResult execution = this.sqlExecutor.execute(request.getUserId(), request.getSchemaId(), sql,
				request.getMaxRows(), request.getTimeoutSeconds());

		if (!execution.isSuccess())
			return failure(execution.getError(), startTime, tokens);

		actualListener.onResult(execution);

		ChatPlan.ChatChartSuggestion chart = validateChart(plan.getChart(), execution, request.getChartPlugins());

		String answer;

		try
		{
			answer = streamAnswer(request, sql, execution, historyBlock, actualListener, tokens);
		}
		catch (AiRequestException e)
		{
			return failure("生成分析结论失败：" + e.getMessage(), startTime, tokens);
		}

		if (StringUtil.isEmpty(answer))
			return failure("模型没有返回分析结论", startTime, tokens);

		return success(answer, sql, execution, chart, startTime, tokens);
	}

	/**
	 * 校验分析请求，返回错误信息，通过时返回{@code null}。
	 *
	 * @param provider
	 * @param request
	 * @return
	 */
	protected String validateRequest(AiProviderEntity provider, ChatAnalysisRequest request)
	{
		if (provider == null)
			return "未配置可用的AI模型";

		if (StringUtil.isEmpty(request.getSchemaId()))
			return "数据源不能为空";

		if (StringUtil.isEmpty(request.getQuestion()))
			return "问题不能为空";

		if (request.getQuestion().length() > MAX_QUESTION_LENGTH)
			return "问题不能超过" + MAX_QUESTION_LENGTH + "个字符";

		if (request.getHistory().size() >= request.getMaxTurns() * 2)
			return "会话轮次已达上限，请新建会话";

		return null;
	}

	/**
	 * 加载选中的表元数据，返回错误信息，通过时返回{@code null}。
	 *
	 * @param schemaId
	 * @param tableNames
	 * @param tables
	 * @return
	 */
	protected String loadTables(String schemaId, List<String> tableNames, List<Table> tables)
	{
		for (String tableName : tableNames)
		{
			Table table = this.schemaProvider.getTable(schemaId, tableName);

			if (table == null)
				return "表[" + tableName + "]不存在或无权访问";

			tables.add(table);
		}

		return null;
	}

	/**
	 * 调用模型生成结论并流式回调。
	 *
	 * @param request
	 * @param sql
	 * @param execution
	 * @param historyBlock
	 * @param listener
	 * @param tokens
	 * @return
	 * @throws AiRequestException
	 */
	protected String streamAnswer(ChatAnalysisRequest request, String sql, SqlExecutionResult execution,
			String historyBlock, ChatAnalysisListener listener, int[] tokens) throws AiRequestException
	{
		StringBuilder answerBuilder = new StringBuilder();

		AiResponse secondResponse = this.aiClient.streamComplete(
				buildResultRequest(request, sql, execution, historyBlock), delta ->
				{
					answerBuilder.append(delta);
					listener.onAnswerDelta(delta);
				});

		addTokens(tokens, secondResponse);

		String answer = answerBuilder.toString();

		if (StringUtil.isEmpty(answer))
			answer = secondResponse.getContent();

		return answer;
	}

	protected List<String> selectTables(ChatAnalysisRequest request, List<SemanticEntry> semantics)
	{
		List<SimpleTable> tables;

		try
		{
			tables = this.schemaProvider.getTables(request.getSchemaId());
		}
		catch (Exception e)
		{
			LOGGER.warn("加载数据源表列表失败，schemaId=" + request.getSchemaId(), e);

			return new ArrayList<String>();
		}

		if (tables == null || tables.isEmpty())
			return new ArrayList<String>();

		this.tableSelector.setAiClient(this.aiClient);
		this.tableSelector.setPromptResources(this.promptResources);

		return this.tableSelector.select(request.getProvider(), tables, request.getQuestion(), semantics,
				SchemaProviderTexts.provider(this.schemaProvider, request.getSchemaId()), request.getSchemaId());
	}

	protected List<SemanticEntry> loadSemantics(String schemaId)
	{
		if (this.semanticProvider == null)
			return new ArrayList<SemanticEntry>();

		try
		{
			List<SemanticEntry> semantics = this.semanticProvider.getSemantics(schemaId);

			return (semantics == null ? new ArrayList<SemanticEntry>() : semantics);
		}
		catch (Exception e)
		{
			LOGGER.warn("加载语义层失败，schemaId=" + schemaId, e);

			return new ArrayList<SemanticEntry>();
		}
	}

	protected Map<String, List<ColumnStatistics>> buildStatistics(AiProviderEntity provider,
			ChatAnalysisRequest request, List<Table> tables)
	{
		// 列统计包含真实数据取值（min/max/去重数），与结果行同属外发敏感数据，必须共用同一白名单开关
		if (!request.isAllowResultRows() || !provider.isSampleStats() || this.statisticsProvider == null)
			return null;

		Map<String, List<ColumnStatistics>> statistics = new LinkedHashMap<String, List<ColumnStatistics>>();

		for (Table table : tables)
		{
			try
			{
				statistics.put(table.getName(),
						this.statisticsProvider.getStatistics(request.getSchemaId(), table.getName()));
			}
			catch (Exception e)
			{
				LOGGER.warn("加载列统计失败，schemaId=" + request.getSchemaId() + ", table=" + table.getName(), e);
			}
		}

		return statistics;
	}

	protected AiResponse requestPlan(ChatAnalysisRequest request, String dialectName, String schemaContext,
			String historyBlock, List<SemanticEntry> semantics, String retryHint) throws AiRequestException
	{
		AiRequest aiRequest = buildPlanRequest(request, dialectName, schemaContext, historyBlock, semantics);

		if (!StringUtil.isEmpty(retryHint))
		{
			aiRequest.setUserPrompt(aiRequest.getUserPrompt() + "\n\n上一次生成的SQL未通过校验：" + retryHint
					+ "\n请仅修正该问题并重新输出完整JSON，不要附加解释。");
		}

		return this.aiClient.completeWithUsage(aiRequest);
	}

	/**
	 * 检查模型生成的SQL。
	 * <p>
	 * 先做只读白名单校验，再做数据库预编译，提前发现字段不存在、表不存在等语义错误。
	 * </p>
	 *
	 * @param schemaId
	 * @param sql
	 * @return 通过返回{@code null}，否则返回错误信息
	 */
	protected String checkGeneratedSql(ChatAnalysisRequest request, String sql)
	{
		SqlValidation validation = this.readOnlySqlValidator.validate(sql, null);

		if (!validation.isValid())
			return validation.getInvalidMessage();

		if (this.sqlPrecompileChecker == null)
			return null;

		return this.sqlPrecompileChecker.check(request.getSchemaId(), sql);
	}

	protected AiRequest buildPlanRequest(ChatAnalysisRequest request, String dialectName, String schemaContext,
			String historyBlock, List<SemanticEntry> semantics)
	{
		AiProviderEntity provider = request.getProvider();

		StringBuilder system = new StringBuilder();
		system.append(this.promptResources.get(PROMPT_CHAT_SYSTEM));
		system.append("\n\n");
		system.append(this.promptResources.getSqlDialect(dialectName));

		String schemaBlock = this.promptResources.format(this.promptResources.getSqlSchemaBlock(),
				java.util.Collections.singletonMap("schema", schemaContext));

		StringBuilder user = new StringBuilder();
		user.append(schemaBlock);

		String exampleBlock = buildExampleBlock(request.getQuestion(), semantics);

		if (!StringUtil.isEmpty(exampleBlock))
			user.append("\n\n").append(exampleBlock);

		if (!StringUtil.isEmpty(historyBlock))
			user.append("\n\n").append(historyBlock);

		appendChartPlugins(user, request.getChartPlugins());

		user.append("\n\n用户问题：").append(request.getQuestion());

		AiRequest aiRequest = new AiRequest(provider.getBaseUrl(), provider.getApiKey(), provider.getModel(),
				system.toString(), user.toString());
		aiRequest.setTimeoutSeconds(provider.getTimeout());
		aiRequest.setMaxTokens(provider.getMaxTokens());

		return aiRequest;
	}

	protected AiRequest buildResultRequest(ChatAnalysisRequest request, String sql, SqlExecutionResult execution,
			String historyBlock)
	{
		AiProviderEntity provider = request.getProvider();

		String system = this.promptResources.get(PROMPT_CHAT_SYSTEM) + "\n\n"
				+ this.promptResources.getSqlDialect("generic");

		Map<String, String> values = new LinkedHashMap<String, String>();
		values.put("question", request.getQuestion());
		values.put("sql", sql);
		values.put("columns", buildColumnsText(execution));
		values.put("rowCount", String.valueOf(execution.getRowCount()));
		values.put("truncated", String.valueOf(execution.isTruncated()));
		values.put("stats", buildStatisticsText(execution, request.getMaxValueLength()));
		values.put("rows", buildRowsBlock(request, execution));

		String user = this.promptResources.format(this.promptResources.get(PROMPT_CHAT_RESULT), values);

		if (!StringUtil.isEmpty(historyBlock))
			user = historyBlock + "\n\n" + user;

		AiRequest aiRequest = new AiRequest(provider.getBaseUrl(), provider.getApiKey(), provider.getModel(), system,
				user);
		aiRequest.setTimeoutSeconds(provider.getTimeout());
		aiRequest.setMaxTokens(provider.getMaxTokens());

		return aiRequest;
	}

	protected void appendChartPlugins(StringBuilder user, List<ChartPluginInfo> plugins)
	{
		if (plugins == null || plugins.isEmpty())
			return;

		user.append("\n\n## 可用图表类型\n");

		for (ChartPluginInfo plugin : plugins)
			user.append("- ").append(plugin.getId()).append("（").append(plugin.getLabel()).append("）\n");
	}

	protected String buildExampleBlock(String question, List<SemanticEntry> semantics)	{
		List<SemanticEntry> examples = this.exampleSelector.select(question, semantics);

		if (examples.isEmpty())
			return "";

		StringBuilder sb = new StringBuilder();
		sb.append("## 参考示例\n");

		for (SemanticEntry example : examples)
		{
			sb.append("问题：").append(example.getExampleQuestion()).append("\n");
			sb.append("SQL：\n").append(example.getExampleSql()).append("\n\n");
		}

		return sb.toString();
	}

	/**
	 * 构建历史对话块。最近若干条保留原文，更早的由模型摘要。
	 *
	 * @param request
	 * @param tokens
	 * @return
	 */
	protected String buildHistoryBlock(ChatAnalysisRequest request, int[] tokens)
	{
		List<AiChatMessageEntity> history = request.getHistory();

		if (history.isEmpty())
			return "";

		int size = history.size();
		int rawStart = Math.max(0, size - HISTORY_RAW_MESSAGES);

		StringBuilder sb = new StringBuilder();

		if (rawStart > 0)
		{
			sb.append("## 更早对话摘要\n");
			sb.append(summarizeHistory(request, history.subList(0, rawStart), tokens)).append("\n\n");
		}

		sb.append("## 最近对话\n");

		for (int i = rawStart; i < size; i++)
		{
			AiChatMessageEntity message = history.get(i);

			sb.append(roleLabel(message.getRole())).append("：")
					.append(truncate(message.getContent(), HISTORY_MESSAGE_MAX_LENGTH));

			if (!StringUtil.isEmpty(message.getSql()))
				sb.append("\nSQL：").append(truncate(message.getSql(), HISTORY_MESSAGE_MAX_LENGTH));

			sb.append("\n");
		}

		return sb.toString();
	}

	protected String summarizeHistory(ChatAnalysisRequest request, List<AiChatMessageEntity> messages, int[] tokens)
	{
		StringBuilder content = new StringBuilder();

		for (AiChatMessageEntity message : messages)
		{
			content.append(roleLabel(message.getRole())).append("：")
					.append(truncate(message.getContent(), HISTORY_MESSAGE_MAX_LENGTH));

			if (!StringUtil.isEmpty(message.getSql()))
				content.append("\nSQL：").append(truncate(message.getSql(), HISTORY_MESSAGE_MAX_LENGTH));

			content.append("\n");
		}

		AiProviderEntity provider = request.getProvider();

		AiRequest aiRequest = new AiRequest(provider.getBaseUrl(), provider.getApiKey(), provider.getModel(),
				this.promptResources.get(PROMPT_HISTORY_SUMMARY), content.toString());
		aiRequest.setTimeoutSeconds(provider.getTimeout());
		aiRequest.setMaxTokens(300);

		try
		{
			AiResponse response = this.aiClient.completeWithUsage(aiRequest);
			addTokens(tokens, response);

			if (!StringUtil.isEmpty(response.getContent()))
				return response.getContent().trim();
		}
		catch (AiRequestException e)
		{
			// 摘要失败时使用截断原文
		}

		return truncate(content.toString(), HISTORY_MESSAGE_MAX_LENGTH * 2);
	}

	protected String roleLabel(String role)
	{
		if (AiChatMessageEntity.ROLE_USER.equals(role))
			return "用户";

		if (AiChatMessageEntity.ROLE_ASSISTANT.equals(role))
			return "助手";

		return "系统";
	}

	/**
	 * 解析模型输出为计划。
	 *
	 * @param output
	 * @return 无法解析时返回{@code null}
	 */
	protected ChatPlan parsePlan(String output)
	{
		if (StringUtil.isEmpty(output))
			return null;

		String json = output.trim();
		int fenceStart = json.indexOf(JSON_FENCE);

		if (fenceStart > -1)
		{
			int contentStart = json.indexOf('\n', fenceStart + JSON_FENCE.length());

			if (contentStart > -1)
			{
				int fenceEnd = json.indexOf(JSON_FENCE, contentStart + 1);

				if (fenceEnd > -1)
					json = json.substring(contentStart + 1, fenceEnd).trim();
			}
		}

		int objectStart = json.indexOf('{');
		int objectEnd = json.lastIndexOf('}');

		if (objectStart > -1 && objectEnd > objectStart)
			json = json.substring(objectStart, objectEnd + 1);

		try
		{
			ChatPlan plan = JsonSupport.parse(json, ChatPlan.class);

			return plan;
		}
		catch (IOException e)
		{
			return null;
		}
	}

	protected ChatPlan.ChatChartSuggestion validateChart(ChatPlan.ChatChartSuggestion chart,
			SqlExecutionResult execution, List<ChartPluginInfo> plugins)
	{
		if (chart == null || StringUtil.isEmpty(chart.getPluginId()))
			return null;

		boolean pluginAllowed = false;

		if (plugins != null)
		{
			for (ChartPluginInfo plugin : plugins)
			{
				if (chart.getPluginId().equals(plugin.getId()))
				{
					pluginAllowed = true;
					break;
				}
			}
		}

		if (!pluginAllowed)
			return null;

		if (chart.getFields().isEmpty())
			return null;

		Set<String> columns = new HashSet<String>(execution.getColumns());

		for (String field : chart.getFields())
		{
			if (!columns.contains(field))
				return null;
		}

		return chart;
	}

	protected String buildColumnsText(SqlExecutionResult execution)
	{
		StringBuilder sb = new StringBuilder();

		for (int i = 0; i < execution.getColumns().size(); i++)
		{
			if (i > 0)
				sb.append(", ");

			sb.append(execution.getColumns().get(i));

			if (i < execution.getColumnTypeNames().size())
				sb.append("(").append(execution.getColumnTypeNames().get(i)).append(")");
		}

		return sb.toString();
	}

	/**
	 * 构建列统计文本。只包含聚合值，不含原始值。
	 *
	 * @param execution
	 * @param maxValueLength
	 * @return
	 */
	protected String buildStatisticsText(SqlExecutionResult execution, int maxValueLength)
	{
		List<String> columns = execution.getColumns();
		List<List<String>> rows = execution.getRows();

		if (columns.isEmpty())
			return "（无结果列）";

		StringBuilder sb = new StringBuilder();

		for (int c = 0; c < columns.size(); c++)
		{
			int nonNull = 0;
			Set<String> distinct = new LinkedHashSet<String>();
			BigDecimal min = null;
			BigDecimal max = null;
			boolean numeric = true;

			for (List<String> row : rows)
			{
				String value = (c < row.size() ? row.get(c) : null);

				if (value == null)
					continue;

				nonNull++;

				if (distinct.size() < 200)
					distinct.add(value);

				try
				{
					BigDecimal number = new BigDecimal(value.trim());

					if (min == null || number.compareTo(min) < 0)
						min = number;

					if (max == null || number.compareTo(max) > 0)
						max = number;
				}
				catch (NumberFormatException e)
				{
					numeric = false;
				}
			}

			sb.append("- ").append(columns.get(c)).append("：非空 ").append(nonNull).append("/").append(rows.size())
					.append("，去重 ").append(distinct.size());

			if (numeric && min != null)
				sb.append("，最小 ").append(min.toPlainString()).append("，最大 ").append(max.toPlainString());

			sb.append("\n");
		}

		return sb.toString();
	}

	protected String buildRowsBlock(ChatAnalysisRequest request, SqlExecutionResult execution)
	{
		if (!request.isAllowResultRows())
			return "（未开启结果行发送，仅提供列名与统计信息）";

		StringBuilder sb = new StringBuilder();
		sb.append("<").append(RESULT_DATA_TAG).append(">\n");

		List<String> columns = execution.getColumns();

		for (int i = 0; i < columns.size(); i++)
		{
			if (i > 0)
				sb.append(" | ");

			sb.append(columns.get(i));
		}

		sb.append("\n");

		int count = Math.min(request.getSampleRows(), execution.getRows().size());

		for (int r = 0; r < count; r++)
		{
			List<String> row = execution.getRows().get(r);

			for (int c = 0; c < columns.size(); c++)
			{
				if (c > 0)
					sb.append(" | ");

				String value = (c < row.size() ? row.get(c) : null);
				sb.append(sanitizeValue(value, request.getMaxValueLength()));
			}

			sb.append("\n");
		}

		sb.append("</").append(RESULT_DATA_TAG).append(">");

		return sb.toString();
	}

	protected String sanitizeValue(String value, int maxValueLength)
	{
		if (value == null)
			return "";

		String re = value.replace("</" + RESULT_DATA_TAG + ">", "[/" + RESULT_DATA_TAG + "]")
				.replace("\r", " ").replace("\n", " ");

		if (maxValueLength > 0 && re.length() > maxValueLength)
			re = re.substring(0, maxValueLength) + "...";

		return re;
	}

	protected String truncate(String text, int maxLength)
	{
		if (text == null)
			return "";

		if (text.length() <= maxLength)
			return text;

		return text.substring(0, maxLength) + "...";
	}

	protected void addTokens(int[] tokens, AiResponse response)
	{
		if (response == null)
			return;

		if (response.getPromptTokens() > 0)
			tokens[0] += response.getPromptTokens();

		if (response.getCompletionTokens() > 0)
			tokens[1] += response.getCompletionTokens();
	}

	protected ChatAnalysisResult success(String answer, String sql, SqlExecutionResult execution,
			ChatPlan.ChatChartSuggestion chart, long startTime, int[] tokens)
	{
		ChatAnalysisResult result = new ChatAnalysisResult();
		result.setSuccess(true);
		result.setAnswer(answer);
		result.setSql(sql);
		result.setExecution(execution);
		result.setChart(chart);
		result.setPromptTokens(tokens[0] == 0 ? -1 : tokens[0]);
		result.setCompletionTokens(tokens[1] == 0 ? -1 : tokens[1]);
		result.setCostMs(System.currentTimeMillis() - startTime);

		return result;
	}

	protected ChatAnalysisResult failure(String error, long startTime, int[] tokens)
	{
		ChatAnalysisResult result = ChatAnalysisResult.failure(error, System.currentTimeMillis() - startTime);
		result.setPromptTokens(tokens[0] == 0 ? -1 : tokens[0]);
		result.setCompletionTokens(tokens[1] == 0 ? -1 : tokens[1]);

		return result;
	}
}
