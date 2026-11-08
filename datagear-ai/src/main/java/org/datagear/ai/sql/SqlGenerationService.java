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

package org.datagear.ai.sql;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiClientRetry;
import org.datagear.ai.AiRequest;
import org.datagear.ai.AiRequestException;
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
import org.datagear.ai.schema.TableSelectionResult;
import org.datagear.ai.schema.TextKeywords;
import org.datagear.management.domain.AiGenRecordEntity;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.management.service.AiGenRecordService;
import org.datagear.management.service.AiResultEgressService;
import org.datagear.meta.SimpleTable;
import org.datagear.meta.Table;
import org.datagear.util.IDUtil;
import org.datagear.util.StringUtil;
import org.datagear.util.sqlvalidator.DatabaseProfile;
import org.datagear.util.sqlvalidator.SqlValidation;

/**
 * 报表SQL生成服务。
 * <p>
 * 流程：组装表结构与提示词 → 调用模型 → 只读校验 → 校验失败回灌重试一次 → 记录生成结果。
 * </p>
 * <p>
 * 生成与执行分离，本服务不执行任何SQL。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class SqlGenerationService
{
	/** 最大尝试次数（首次 + 校验失败重试一次） */
	public static final int MAX_ATTEMPTS = 2;

	/** 需求描述最大长度 */
	public static final int MAX_REQUIREMENT_LENGTH = 2000;

	/** 历史消息最大条数 */
	public static final int MAX_HISTORY_MESSAGES = 20;

	/** 原文保留的历史消息条数 */
	public static final int HISTORY_RAW_MESSAGES = 6;

	/** 历史消息单条最大长度 */
	public static final int HISTORY_MESSAGE_MAX_LENGTH = 1000;

	/** 历史块总长度上限 */
	public static final int HISTORY_TOTAL_MAX_LENGTH = 6000;

	/** 更早历史中用户需求保留的最大长度 */
	public static final int EARLIER_REQUIREMENT_MAX_LENGTH = 200;

	protected static final String HISTORY_BLOCK_HEADER = "## 历史对话";

	protected static final String EARLIER_HISTORY_HEADER = "## 更早对话";

	protected static final String SQL_FENCE = "```";

	protected static final String RETRY_HINT = "\n\n上一次生成的SQL未通过校验，原因：${reason}。\n请检查字段名和表名的大小写与引号是否与表结构完全一致，修正后重新输出SQL，只输出一条SELECT或WITH语句，不要输出解释。";

	private AiClient aiClient;

	private PromptResources promptResources = new PromptResources();

	private SchemaProvider schemaProvider;

	private SchemaContextBuilder schemaContextBuilder = new SchemaContextBuilder();

	private StatisticsProvider statisticsProvider;

	private SemanticProvider semanticProvider;

	private ExampleSelector exampleSelector = new ExampleSelector();

	private AutoTableSelector tableSelector = new AutoTableSelector();

	private ReadOnlySelectSqlValidator sqlValidator = new ReadOnlySelectSqlValidator();

	private SqlPrecompileChecker precompileChecker;

	private RequirementShapeChecker shapeChecker = new RequirementShapeChecker();

	private AiGenRecordService genRecordService;

	private AiResultEgressService resultEgressService;

	private SlidingWindowRateLimiter rateLimiter = new SlidingWindowRateLimiter();

	public SqlGenerationService()
	{
		super();
	}

	public SqlGenerationService(AiClient aiClient, SchemaProvider schemaProvider, AiGenRecordService genRecordService)
	{
		super();
		this.aiClient = aiClient;
		this.schemaProvider = schemaProvider;
		this.genRecordService = genRecordService;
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

	public SchemaContextBuilder getSchemaContextBuilder()
	{
		return schemaContextBuilder;
	}

	public void setSchemaContextBuilder(SchemaContextBuilder schemaContextBuilder)
	{
		this.schemaContextBuilder = schemaContextBuilder;
	}

	public ReadOnlySelectSqlValidator getSqlValidator()
	{
		return sqlValidator;
	}

	public void setSqlValidator(ReadOnlySelectSqlValidator sqlValidator)
	{
		this.sqlValidator = sqlValidator;
	}

	public SqlPrecompileChecker getPrecompileChecker()
	{
		return precompileChecker;
	}

	public void setPrecompileChecker(SqlPrecompileChecker precompileChecker)
	{
		this.precompileChecker = precompileChecker;
	}

	public AiGenRecordService getGenRecordService()
	{
		return genRecordService;
	}
	public void setGenRecordService(AiGenRecordService genRecordService)
	{
		this.genRecordService = genRecordService;
	}

	public AiResultEgressService getResultEgressService()
	{
		return resultEgressService;
	}

	public void setResultEgressService(AiResultEgressService resultEgressService)
	{
		this.resultEgressService = resultEgressService;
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
	 * 生成报表SQL。
	 *
	 * @param provider
	 *            已启用的模型配置，不能为{@code null}
	 * @param userId
	 *            操作用户ID
	 * @param schemaId
	 *            数据源ID
	 * @param tableNames
	 *            参与生成的表名，不能为空
	 * @param requirement
	 *            用户需求描述
	 * @return
	 */
	public SqlGenerationResult generate(AiProviderEntity provider, String userId, String schemaId,
			List<String> tableNames, String requirement)
	{
		return generate(provider, userId, schemaId, tableNames, requirement, new ArrayList<SqlHistoryMessage>(), true);
	}

	/**
	 * 生成报表SQL。
	 *
	 * @param provider
	 *            模型配置
	 * @param userId
	 *            用户ID
	 * @param schemaId
	 *            数据源ID
	 * @param tableNames
	 *            参与生成的表，为空时自动选择
	 * @param requirement
	 *            需求描述
	 * @param history
	 *            历史对话，为空时按首轮生成
	 * @return
	 */
	public SqlGenerationResult generate(AiProviderEntity provider, String userId, String schemaId,
			List<String> tableNames, String requirement, List<SqlHistoryMessage> history)
	{
		return generate(provider, userId, schemaId, tableNames, requirement, history, true);
	}

	public SqlGenerationResult generate(AiProviderEntity provider, String userId, String schemaId,
			List<String> tableNames, String requirement, boolean rateLimit)
	{
		return generate(provider, userId, schemaId, tableNames, requirement, new ArrayList<SqlHistoryMessage>(),
				rateLimit);
	}

	/**
	 * 生成报表SQL。
	 *
	 * @param provider
	 *            模型配置
	 * @param userId
	 *            用户ID
	 * @param schemaId
	 *            数据源ID
	 * @param tableNames
	 *            参与生成的表，为空时自动选择
	 * @param requirement
	 *            需求描述
	 * @param history
	 *            历史对话，为空时按首轮生成
	 * @param rateLimit
	 *            是否应用用户调用频次限制，评测等批量任务应传{@code false}
	 * @return
	 */
	public SqlGenerationResult generate(AiProviderEntity provider, String userId, String schemaId,
			List<String> tableNames, String requirement, List<SqlHistoryMessage> history, boolean rateLimit)
	{
		if (provider == null)
			return new SqlGenerationResult("未配置可用的AI模型");

		if (StringUtil.isEmpty(schemaId))
			return new SqlGenerationResult("数据源不能为空");

		if (tableNames == null)
			tableNames = new ArrayList<String>();

		if (StringUtil.isEmpty(requirement))
			return new SqlGenerationResult("需求描述不能为空");

		if (requirement.length() > MAX_REQUIREMENT_LENGTH)
			return new SqlGenerationResult("需求描述不能超过" + MAX_REQUIREMENT_LENGTH + "个字符");

		if (history == null)
			history = new ArrayList<SqlHistoryMessage>();

		if (history.size() > MAX_HISTORY_MESSAGES)
			return new SqlGenerationResult("历史对话过长");

		if (rateLimit && !StringUtil.isEmpty(userId) && !this.rateLimiter.tryAcquire(userId))
			return new SqlGenerationResult("调用过于频繁，请稍后再试");

		List<SemanticEntry> semantics = loadSemantics(schemaId);

		TableSelectionResult selection;

		if (tableNames.isEmpty())
		{
			selection = autoSelectTablesWithTrace(provider, schemaId, requirement, semantics);
			tableNames = selection.getSelectedTables();

			if (tableNames.isEmpty())
				return new SqlGenerationResult("未能在数据源中找到与需求相关的表，请补充需求描述");
		}
		else
			selection = new TableSelectionResult(tableNames, tableNames);

		long startTime = System.currentTimeMillis();

		List<Table> tables = new ArrayList<Table>(tableNames.size());

		for (String tableName : tableNames)
		{
			Table table = this.schemaProvider.getTable(schemaId, tableName);

			if (table == null)
				return new SqlGenerationResult("表[" + tableName + "]不存在或无权访问");

			tables.add(table);
		}

		String dialectName = this.schemaContextBuilder.normalizeDialect(this.schemaProvider.getDialect(schemaId));

		String schemaContext = this.schemaContextBuilder.build(tables, buildStatistics(provider, schemaId, tables),
				semantics, TextKeywords.extract(requirement));

		String systemPrompt = buildSystemPrompt(dialectName);

		String historyBlock = buildHistoryBlock(history);

		String baseUserPrompt = buildUserPrompt(schemaContext, requirement,
				buildExampleBlock(requirement, semantics), historyBlock);

		AiRequest request = new AiRequest(provider.getBaseUrl(), provider.getApiKey(), provider.getModel(),
				systemPrompt, baseUserPrompt);
		request.setTimeoutSeconds(provider.getTimeout());
		request.setMaxTokens(provider.getMaxTokens());

		String lastError = null;
		String lastOutput = null;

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
				return saveFailure(provider, userId, schemaId, requirement, schemaContext, dialectName, null,
						e.getMessage(), selection, startTime);
			}

			lastOutput = output;

			String sql = extractSql(output);

			SqlValidation validation = this.sqlValidator.validate(sql, buildProfile(dialectName));

			if (!validation.isValid())
			{
				lastError = validation.getInvalidMessage();
				continue;
			}

			String shapeError = this.shapeChecker.check(requirement, sql);

			// 形态问题只用于触发一次重写，最后一次仍不满足则接受，避免误判导致整体失败
			if (shapeError != null && attempt < MAX_ATTEMPTS - 1)
			{
				lastError = shapeError;
				continue;
			}

			String precompileError = (this.precompileChecker == null ? null : this.precompileChecker.check(schemaId, sql));

			if (precompileError == null)
			{
				SqlGenerationResult success = saveSuccess(provider, userId, schemaId, requirement, schemaContext,
						dialectName, sql, startTime);
				success.setCandidateTables(selection.getCandidateTables());
				success.setSelectedTables(selection.getSelectedTables());

				return success;
			}

			lastError = precompileError;
		}

		return saveFailure(provider, userId, schemaId, requirement, schemaContext, dialectName, lastOutput, lastError,
				selection, startTime);
	}

	/**
	 * 未指定表时，由模型根据需求自动选择。
	 *
	 * @param provider
	 * @param schemaId
	 * @param requirement
	 * @return
	 */
	protected List<String> autoSelectTables(AiProviderEntity provider, String schemaId, String requirement,
			List<SemanticEntry> semantics)
	{
		return autoSelectTablesWithTrace(provider, schemaId, requirement, semantics).getSelectedTables();
	}

	protected TableSelectionResult autoSelectTablesWithTrace(AiProviderEntity provider, String schemaId,
			String requirement, List<SemanticEntry> semantics)
	{
		List<SimpleTable> tables;

		try
		{
			tables = this.schemaProvider.getTables(schemaId);
		}
		catch (Exception e)
		{
			return new TableSelectionResult();
		}

		if (tables == null || tables.isEmpty())
			return new TableSelectionResult();

		this.tableSelector.setAiClient(this.aiClient);
		this.tableSelector.setPromptResources(this.promptResources);

		return this.tableSelector.selectWithTrace(provider, tables, requirement, semantics,
				SchemaProviderTexts.provider(this.schemaProvider, schemaId), schemaId);
	}

	/**
	 * 读取数据源语义层，失败时返回空列表，不影响生成流程。
	 *
	 * @param schemaId
	 * @return
	 */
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
			return new ArrayList<SemanticEntry>();
		}
	}

	/**
	 * 构建参考示例块。
	 *
	 * @param requirement
	 * @param semantics
	 * @return 无匹配示例时返回空字符串
	 */
	protected String buildExampleBlock(String requirement, List<SemanticEntry> semantics)
	{
		List<SemanticEntry> examples = this.exampleSelector.select(requirement, semantics);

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

	public AutoTableSelector getTableSelector()
	{
		return tableSelector;
	}

	public void setTableSelector(AutoTableSelector tableSelector)
	{
		this.tableSelector = tableSelector;
	}

	/**
	 * 构建列统计信息，仅在开启「发送字段统计信息」时执行。
	 *
	 * @param provider
	 * @param schemaId
	 * @param tables
	 * @return 未启用时返回{@code null}
	 */
	protected Map<String, List<ColumnStatistics>> buildStatistics(AiProviderEntity provider, String schemaId,
			List<Table> tables)
	{
		// 列统计含真实取值样本，与结果行同属外发敏感数据，必须共用同一外发白名单开关
		if (!provider.isSampleStats() || this.statisticsProvider == null)
			return null;

		if (this.resultEgressService != null && !this.resultEgressService.isEnabled(schemaId))
			return null;

		Map<String, List<ColumnStatistics>> statistics = new HashMap<String, List<ColumnStatistics>>();

		for (Table table : tables)
		{
			try
			{
				statistics.put(table.getName(), this.statisticsProvider.getStatistics(schemaId, table.getName()));
			}
			catch (Exception e)
			{
				// 统计失败不影响生成流程
			}
		}

		return statistics;
	}

	protected String buildSystemPrompt(String dialectName)
	{
		StringBuilder sb = new StringBuilder();

		sb.append(this.promptResources.getSqlSystem());
		sb.append("\n\n");
		sb.append(this.promptResources.getSqlDialect(dialectName));
		sb.append("\n\n");
		sb.append(this.promptResources.getSqlExamples());

		return sb.toString();
	}

	protected String buildUserPrompt(String schemaContext, String requirement)
	{
		return buildUserPrompt(schemaContext, requirement, "");
	}

	protected String buildUserPrompt(String schemaContext, String requirement, String exampleBlock)
	{
		return buildUserPrompt(schemaContext, requirement, exampleBlock, "");
	}

	protected String buildUserPrompt(String schemaContext, String requirement, String exampleBlock,
			String historyBlock)
	{
		String schemaBlock = this.promptResources
				.format(this.promptResources.getSqlSchemaBlock(), java.util.Collections.singletonMap("schema",
						schemaContext));

		StringBuilder sb = new StringBuilder();
		sb.append(schemaBlock);

		if (!StringUtil.isEmpty(exampleBlock))
			sb.append("\n\n").append(exampleBlock);

		if (!StringUtil.isEmpty(historyBlock))
			sb.append("\n\n").append(historyBlock);

		sb.append("\n\n需求：").append(requirement);

		return sb.toString();
	}

	/**
	 * 构建历史对话块。
	 * <p>
	 * 最近 {@linkplain #HISTORY_RAW_MESSAGES} 条保留原文，更早的用户需求截断后保留，SQL丢弃；
	 * 总长度受 {@linkplain #HISTORY_TOTAL_MAX_LENGTH} 限制。
	 * </p>
	 *
	 * @param history
	 * @return 无有效消息时返回空字符串
	 */
	protected String buildHistoryBlock(List<SqlHistoryMessage> history)
	{
		if (history == null || history.isEmpty())
			return "";

		List<SqlHistoryMessage> messages = new ArrayList<SqlHistoryMessage>();

		for (SqlHistoryMessage message : history)
		{
			if (message == null)
				continue;

			String role = (message.getRole() == null ? "" : message.getRole().trim());

			if (!SqlHistoryMessage.ROLE_USER.equals(role) && !SqlHistoryMessage.ROLE_ASSISTANT.equals(role))
				continue;

			if (StringUtil.isEmpty(message.getContent()) && StringUtil.isEmpty(message.getSql()))
				continue;

			messages.add(message);
		}

		if (messages.isEmpty())
			return "";

		int rawStart = Math.max(0, messages.size() - HISTORY_RAW_MESSAGES);

		StringBuilder sb = new StringBuilder();
		StringBuilder earlier = new StringBuilder();

		for (int i = 0; i < rawStart; i++)
		{
			SqlHistoryMessage message = messages.get(i);

			if (!SqlHistoryMessage.ROLE_USER.equals(message.getRole().trim())
					|| StringUtil.isEmpty(message.getContent()))
				continue;

			earlier.append("用户：").append(truncateHistory(message.getContent(), EARLIER_REQUIREMENT_MAX_LENGTH))
					.append("\n");
		}

		if (earlier.length() > 0)
			sb.append(EARLIER_HISTORY_HEADER).append("\n").append(earlier).append("\n");

		List<String> recentLines = new ArrayList<String>();
		int remaining = HISTORY_TOTAL_MAX_LENGTH - sb.length() - HISTORY_BLOCK_HEADER.length() - 1;

		for (int i = messages.size() - 1; i >= rawStart; i--)
		{
			String line = buildHistoryLine(messages.get(i));

			if (line == null)
				continue;

			if (line.length() + 1 > remaining)
				break;

			recentLines.add(line);
			remaining -= (line.length() + 1);
		}

		if (recentLines.isEmpty() && earlier.length() == 0)
			return "";

		sb.append(HISTORY_BLOCK_HEADER).append("\n");

		for (int i = recentLines.size() - 1; i >= 0; i--)
			sb.append(recentLines.get(i)).append("\n");

		return sb.toString().trim();
	}

	protected String buildHistoryLine(SqlHistoryMessage message)
	{
		boolean user = SqlHistoryMessage.ROLE_USER.equals(message.getRole().trim());

		if (user)
		{
			return (StringUtil.isEmpty(message.getContent()) ? null
					: "用户：" + truncateHistory(message.getContent(), HISTORY_MESSAGE_MAX_LENGTH));
		}

		StringBuilder sb = new StringBuilder();

		if (!StringUtil.isEmpty(message.getSql()))
			sb.append("SQL：").append(truncateHistory(message.getSql(), HISTORY_MESSAGE_MAX_LENGTH));

		if (!StringUtil.isEmpty(message.getContent()))
		{
			if (sb.length() > 0)
				sb.append("\n");

			sb.append(StringUtil.isEmpty(message.getSql()) ? "说明：" : "失败原因：")
					.append(truncateHistory(message.getContent(), HISTORY_MESSAGE_MAX_LENGTH));
		}

		return (sb.length() == 0 ? null : sb.toString());
	}

	protected String truncateHistory(String text, int maxLength)
	{
		if (text == null || text.length() <= maxLength)
			return text;

		return text.substring(0, maxLength);
	}

	protected String retryHint(String lastError)
	{
		return RETRY_HINT.replace("${reason}", (lastError == null ? "" : lastError));
	}

	protected DatabaseProfile buildProfile(String dialectName)
	{
		return new DatabaseProfile(dialectName, null, null);
	}

	/**
	 * 提取模型输出中的SQL文本。
	 * <p>
	 * 兼容模型返回 Markdown 代码块的情况。
	 * </p>
	 *
	 * @param output
	 * @return
	 */
	protected String extractSql(String output)
	{
		if (output == null)
			return "";

		String sql = output.trim();

		int fenceStart = sql.indexOf(SQL_FENCE);

		if (fenceStart > -1)
		{
			int contentStart = sql.indexOf('\n', fenceStart + SQL_FENCE.length());

			if (contentStart > -1)
			{
				int fenceEnd = sql.indexOf(SQL_FENCE, contentStart + 1);

				if (fenceEnd > -1)
					sql = sql.substring(contentStart + 1, fenceEnd).trim();
			}
		}

		return sql.trim();
	}

	protected SqlGenerationResult saveSuccess(AiProviderEntity provider, String userId, String schemaId,
			String requirement, String schemaContext, String dialectName, String sql, long startTime)
	{
		AiGenRecordEntity record = buildRecord(provider, userId, schemaId, requirement, schemaContext, dialectName,
				sql, null, startTime);
		this.genRecordService.add(record);

		return new SqlGenerationResult(sql, record.getId());
	}

	protected SqlGenerationResult saveFailure(AiProviderEntity provider, String userId, String schemaId,
			String requirement, String schemaContext, String dialectName, String output, String error,
			TableSelectionResult selection, long startTime)
	{
		AiGenRecordEntity record = buildRecord(provider, userId, schemaId, requirement, schemaContext, dialectName,
				output, error, startTime);
		this.genRecordService.add(record);

		SqlGenerationResult result = new SqlGenerationResult(error == null ? "SQL生成失败" : error);
		result.setRecordId(record.getId());
		result.setFailedSql(StringUtil.isEmpty(output) ? null : extractSql(output));
		result.setCandidateTables(selection.getCandidateTables());
		result.setSelectedTables(selection.getSelectedTables());

		return result;
	}

	protected AiGenRecordEntity buildRecord(AiProviderEntity provider, String userId, String schemaId,
			String requirement, String schemaContext, String dialectName, String result, String error, long startTime)
	{
		AiGenRecordEntity record = new AiGenRecordEntity(IDUtil.uuid());
		record.setType(AiGenRecordEntity.TYPE_SQL);
		record.setProviderId(provider == null ? null : provider.getId());
		record.setSchemaId(schemaId);
		record.setUserId(userId);
		record.setPrompt(requirement);
		record.setTableContext(schemaContext);
		record.setDialect(dialectName);
		record.setResult(result);
		record.setError(error);
		record.setAdopted(false);
		record.setCostMs(System.currentTimeMillis() - startTime);
		record.setCreateTime(new Date());

		return record;
	}
}
