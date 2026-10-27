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

package org.datagear.web.controller;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

import org.datagear.ai.AiException;
import org.datagear.ai.chat.ChatAnalysisListener;
import org.datagear.ai.chat.ChatAnalysisRequest;
import org.datagear.ai.chat.ChatAnalysisResult;
import org.datagear.ai.chat.ChatAnalysisService;
import org.datagear.ai.dashboard.ChartPluginProvider;
import org.datagear.ai.dashboard.DashboardPlan;
import org.datagear.ai.dashboard.DashboardGenerationResult;
import org.datagear.ai.dashboard.DashboardGenerationService;
import org.datagear.ai.dashboard.DashboardHtmlBuilder;
import org.datagear.ai.file.FileColumn;
import org.datagear.ai.file.FileTable;
import org.datagear.ai.file.TableDraftService;
import org.datagear.ai.schema.AutoTableSelector;
import org.datagear.ai.schema.SchemaContextBuilder;
import org.datagear.ai.schema.SchemaProvider;
import org.datagear.ai.schema.SemanticEntry;
import org.datagear.ai.sql.AiSqlExecutor;
import org.datagear.ai.sql.SqlExecutionResult;
import org.datagear.ai.sql.SqlGenerationResult;
import org.datagear.ai.sql.SqlGenerationService;
import org.datagear.analysis.support.JsonSupport;
import org.datagear.management.domain.AiChatMessageEntity;
import org.datagear.management.domain.AiChatSessionEntity;
import org.datagear.management.domain.AiGenRecordEntity;
import org.datagear.management.domain.AiNotificationEntity;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.management.domain.AiReportTaskEntity;
import org.datagear.management.domain.AiReportTaskHistoryEntity;
import org.datagear.management.domain.AiSemanticEntity;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.domain.User;
import org.datagear.management.service.AiChatMessageService;
import org.datagear.management.service.AiChatSessionService;
import org.datagear.management.service.AiGenRecordService;
import org.datagear.management.service.AiNotificationService;
import org.datagear.management.service.AiProviderService;
import org.datagear.management.service.AiReportTaskHistoryService;
import org.datagear.management.service.AiReportTaskService;
import org.datagear.management.service.AiResultEgressService;
import org.datagear.management.service.AiSemanticService;
import org.datagear.management.service.AiTokenUsageService;
import org.datagear.management.service.AiUserQuotaService;
import org.datagear.management.service.PermissionDeniedException;
import org.datagear.management.util.PagingQuery;
import org.datagear.web.ai.AiChatReportSaveService;
import org.datagear.web.ai.AiChatSettings;
import org.datagear.web.ai.AiCleanupService;
import org.datagear.web.ai.AiReportTaskScheduler;
import org.datagear.web.ai.AiUsageReport;
import org.datagear.web.ai.AiUsageService;
import org.datagear.web.ai.AiDashboardSaveService;
import org.datagear.web.ai.FileModelingService;
import org.datagear.meta.Column;
import org.datagear.meta.PrimaryKey;
import org.datagear.meta.SimpleTable;
import org.datagear.meta.Table;
import org.datagear.util.IDUtil;
import org.datagear.util.StringUtil;
import org.datagear.util.query.PagingData;
import org.quartz.CronExpression;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI功能控制器。
 *
 * @author datagear@163.com
 *
 */
@Controller
@RequestMapping("/ai")
public class AiController extends AbstractDtbsSourceConnController
{
	@Autowired
	private AiProviderService aiProviderService;

	@Autowired
	private AiGenRecordService aiGenRecordService;

	@Autowired
	private AiSemanticService aiSemanticService;

	@Autowired
	private AiChatSessionService aiChatSessionService;

	@Autowired
	private AiChatMessageService aiChatMessageService;

	@Autowired
	private AiSqlExecutor aiSqlExecutor;

	@Autowired
	private AiChatSettings aiChatSettings;

	@Autowired
	private AiChatReportSaveService aiChatReportSaveService;

	@Autowired
	private AiReportTaskService aiReportTaskService;

	@Autowired
	private AiReportTaskHistoryService aiReportTaskHistoryService;

	@Autowired
	private AiNotificationService aiNotificationService;

	@Autowired
	private AiReportTaskScheduler aiReportTaskScheduler;

	@Autowired
	private AiUsageService aiUsageService;

	@Autowired
	private AiCleanupService aiCleanupService;

	@Autowired
	private ChatAnalysisService chatAnalysisService;

	@Autowired
	private AiResultEgressService aiResultEgressService;

	@Autowired
	private AiTokenUsageService aiTokenUsageService;

	@Autowired
	private AiUserQuotaService aiUserQuotaService;

	@Autowired
	private ExecutorService aiChatExecutor;

	@Autowired
	private SqlGenerationService sqlGenerationService;

	@Autowired
	private SchemaProvider schemaProvider;

	@Autowired
	private DashboardGenerationService dashboardGenerationService;

	@Autowired
	private ChartPluginProvider chartPluginProvider;

	@Autowired
	private AiDashboardSaveService dashboardSaveService;

	@Autowired
	private FileModelingService fileModelingService;

	@Autowired
	private TableDraftService tableDraftService;

	@Autowired
	private AutoTableSelector autoTableSelector;

	private DashboardHtmlBuilder dashboardHtmlBuilder = new DashboardHtmlBuilder();

	private SchemaContextBuilder schemaContextBuilder = new SchemaContextBuilder();

	public AiController()
	{
		super();
	}

	public AiProviderService getAiProviderService()
	{
		return aiProviderService;
	}

	public void setAiProviderService(AiProviderService aiProviderService)
	{
		this.aiProviderService = aiProviderService;
	}

	public AiGenRecordService getAiGenRecordService()
	{
		return aiGenRecordService;
	}

	public void setAiGenRecordService(AiGenRecordService aiGenRecordService)
	{
		this.aiGenRecordService = aiGenRecordService;
	}

	public AiSemanticService getAiSemanticService()
	{
		return aiSemanticService;
	}

	public void setAiSemanticService(AiSemanticService aiSemanticService)
	{
		this.aiSemanticService = aiSemanticService;
	}

	public AiChatSessionService getAiChatSessionService()
	{
		return aiChatSessionService;
	}

	public void setAiChatSessionService(AiChatSessionService aiChatSessionService)
	{
		this.aiChatSessionService = aiChatSessionService;
	}

	public AiChatMessageService getAiChatMessageService()
	{
		return aiChatMessageService;
	}

	public void setAiChatMessageService(AiChatMessageService aiChatMessageService)
	{
		this.aiChatMessageService = aiChatMessageService;
	}

	public AiSqlExecutor getAiSqlExecutor()
	{
		return aiSqlExecutor;
	}

	public void setAiSqlExecutor(AiSqlExecutor aiSqlExecutor)
	{
		this.aiSqlExecutor = aiSqlExecutor;
	}

	public AiChatSettings getAiChatSettings()
	{
		return aiChatSettings;
	}

	public void setAiChatSettings(AiChatSettings aiChatSettings)
	{
		this.aiChatSettings = aiChatSettings;
	}

	public AiChatReportSaveService getAiChatReportSaveService()
	{
		return aiChatReportSaveService;
	}

	public void setAiChatReportSaveService(AiChatReportSaveService aiChatReportSaveService)
	{
		this.aiChatReportSaveService = aiChatReportSaveService;
	}

	public AiReportTaskService getAiReportTaskService()
	{
		return aiReportTaskService;
	}

	public void setAiReportTaskService(AiReportTaskService aiReportTaskService)
	{
		this.aiReportTaskService = aiReportTaskService;
	}

	public AiReportTaskHistoryService getAiReportTaskHistoryService()
	{
		return aiReportTaskHistoryService;
	}

	public void setAiReportTaskHistoryService(AiReportTaskHistoryService aiReportTaskHistoryService)
	{
		this.aiReportTaskHistoryService = aiReportTaskHistoryService;
	}

	public AiNotificationService getAiNotificationService()
	{
		return aiNotificationService;
	}

	public void setAiNotificationService(AiNotificationService aiNotificationService)
	{
		this.aiNotificationService = aiNotificationService;
	}

	public AiReportTaskScheduler getAiReportTaskScheduler()
	{
		return aiReportTaskScheduler;
	}

	public void setAiReportTaskScheduler(AiReportTaskScheduler aiReportTaskScheduler)
	{
		this.aiReportTaskScheduler = aiReportTaskScheduler;
	}

	public AiUsageService getAiUsageService()
	{
		return aiUsageService;
	}

	public void setAiUsageService(AiUsageService aiUsageService)
	{
		this.aiUsageService = aiUsageService;
	}

	public AiCleanupService getAiCleanupService()
	{
		return aiCleanupService;
	}

	public void setAiCleanupService(AiCleanupService aiCleanupService)
	{
		this.aiCleanupService = aiCleanupService;
	}

	public ChatAnalysisService getChatAnalysisService()
	{
		return chatAnalysisService;
	}

	public void setChatAnalysisService(ChatAnalysisService chatAnalysisService)
	{
		this.chatAnalysisService = chatAnalysisService;
	}

	public AiResultEgressService getAiResultEgressService()
	{
		return aiResultEgressService;
	}

	public void setAiResultEgressService(AiResultEgressService aiResultEgressService)
	{
		this.aiResultEgressService = aiResultEgressService;
	}

	public AiTokenUsageService getAiTokenUsageService()
	{
		return aiTokenUsageService;
	}

	public void setAiTokenUsageService(AiTokenUsageService aiTokenUsageService)
	{
		this.aiTokenUsageService = aiTokenUsageService;
	}

	public AiUserQuotaService getAiUserQuotaService()
	{
		return aiUserQuotaService;
	}

	public void setAiUserQuotaService(AiUserQuotaService aiUserQuotaService)
	{
		this.aiUserQuotaService = aiUserQuotaService;
	}

	public ExecutorService getAiChatExecutor()
	{
		return aiChatExecutor;
	}

	public void setAiChatExecutor(ExecutorService aiChatExecutor)
	{
		this.aiChatExecutor = aiChatExecutor;
	}

	public SqlGenerationService getSqlGenerationService()
	{
		return sqlGenerationService;
	}

	public void setSqlGenerationService(SqlGenerationService sqlGenerationService)
	{
		this.sqlGenerationService = sqlGenerationService;
	}

	public SchemaProvider getSchemaProvider()
	{
		return schemaProvider;
	}

	public void setSchemaProvider(SchemaProvider schemaProvider)
	{
		this.schemaProvider = schemaProvider;
	}

	/*-------------------------------------------------------------------*/
	/* 表结构查询 */
	/*-------------------------------------------------------------------*/

	@RequestMapping(value = "/schema/tables", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public List<Map<String, Object>> tables(@RequestParam("dtbsSourceId") String dtbsSourceId) throws Throwable
	{
		checkReadPermission(dtbsSourceId);

		List<SimpleTable> tables = this.schemaProvider.getTables(dtbsSourceId);
		List<Map<String, Object>> re = new ArrayList<Map<String, Object>>(tables.size());

		for (SimpleTable table : tables)
		{
			Map<String, Object> item = new LinkedHashMap<String, Object>();
			item.put("name", table.getName());
			item.put("comment", table.getComment());

			re.add(item);
		}

		return re;
	}

	@RequestMapping(value = "/schema/columns", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> columns(@RequestParam("dtbsSourceId") String dtbsSourceId,
			@RequestParam("table") String tableName) throws Throwable
	{
		checkReadPermission(dtbsSourceId);

		Table table = this.schemaProvider.getTable(dtbsSourceId, tableName);

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("name", tableName);
		re.put("comment", (table == null ? null : table.getComment()));

		List<Map<String, Object>> columns = new ArrayList<Map<String, Object>>();

		if (table != null && table.getColumns() != null)
		{
			List<String> primaryKeyColumns = primaryKeyColumns(table);

			for (Column column : table.getColumns())
			{
				Map<String, Object> item = new LinkedHashMap<String, Object>();
				item.put("name", column.getName());
				item.put("typeName", column.getTypeName());
				item.put("size", column.getSize());
				item.put("nullable", column.isNullable());
				item.put("comment", column.getComment());
				item.put("primaryKey", primaryKeyColumns.contains(column.getName()));

				columns.add(item);
			}
		}

		re.put("columns", columns);

		return re;
	}

	/*-------------------------------------------------------------------*/
	/* SQL生成 */
	/*-------------------------------------------------------------------*/

	@RequestMapping(value = "/sql/generate", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public SqlGenerationResult generateSql(@RequestBody AiSqlGenerateForm form) throws Throwable
	{
		checkReadPermission(form.getDtbsSourceId());

		AiProviderEntity provider = resolveProvider(form.getProviderId());

		User user = getCurrentUserNotAnonymous();

		return this.sqlGenerationService.generate(provider, user.getId(), form.getDtbsSourceId(), form.getTables(),
				form.getRequirement());
	}

	@RequestMapping(value = "/sql/adopt", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> adoptSql(@RequestBody AiSqlAdoptForm form) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();

		AiGenRecordEntity record = this.aiGenRecordService.getById(form.getRecordId());

		if (record == null || !user.getId().equals(record.getUserId()))
			throw new AiException("生成记录不存在");

		this.aiGenRecordService.updateAdopted(record.getId(), true);

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);

		return re;
	}

	@RequestMapping(value = "/gen/record/manage")
	public String genRecordManage()
	{
		return "/ai/ai_gen_record_table";
	}

	@RequestMapping(value = "/gen/record", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public PagingData<AiGenRecordEntity> genRecords(@RequestBody(required = false) PagingQuery pagingQuery)
			throws Throwable
	{
		User user = getCurrentUserNotAnonymous();

		return this.aiGenRecordService.pagingQueryByUser(user.getId(), AiGenRecordEntity.TYPE_SQL,
				(pagingQuery == null ? new PagingQuery() : pagingQuery));
	}

	/*-------------------------------------------------------------------*/
	/* 分析工作台 */
	/*-------------------------------------------------------------------*/

	@RequestMapping("/chat")
	public String chat()
	{
		return "/ai/ai_chat";
	}

	@RequestMapping(value = "/chat/saveDataSet", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> chatSaveDataSet(@RequestBody AiChatSaveDataSetForm form) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();
		DtbsSource dtbsSource = getDtbsSourceForUserNotNull(user, form.getDtbsSourceId());

		if (StringUtil.isEmpty(form.getSql()))
			throw new AiException("SQL不能为空");

		String name = (StringUtil.isEmpty(form.getName()) ? "AI-分析-" + System.currentTimeMillis()
				: form.getName().trim());

		org.datagear.management.domain.DataSetEntity dataSet = this.dashboardSaveService.createSqlDataSet(user,
				dtbsSource, form.getSql(), name);

		Map<String, Object> re = successId(dataSet.getId());
		re.put("name", dataSet.getName());

		return re;
	}

	@RequestMapping(value = "/chat/saveReport", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> chatSaveReport(@RequestBody AiChatReportForm form) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();
		DtbsSource dtbsSource = getDtbsSourceForUserNotNull(user, form.getDtbsSourceId());

		checkReadTableDataPermission(dtbsSource, user);

		AiChatReportSaveService.ReportSaveResult result = this.aiChatReportSaveService.save(user,
				form.getDtbsSourceId(), form.getTitle(), form.getAnswer(), form.getSql(), form.getColumns(),
				form.getRows(), form.isTruncated());

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", result.isSuccess());
		re.put("dashboardId", result.getDashboardId());
		re.put("error", result.getError());

		return re;
	}

	/*-------------------------------------------------------------------*/
	/* 分析会话 */
	/*-------------------------------------------------------------------*/

	@RequestMapping(value = "/chat/session/pagingQueryData", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public PagingData<AiChatSessionEntity> chatSessionPagingQueryData(
			@RequestBody(required = false) PagingQuery pagingQuery) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();

		return this.aiChatSessionService.pagingQueryByUser(user.getId(),
				(pagingQuery == null ? new PagingQuery() : pagingQuery));
	}

	@RequestMapping(value = "/chat/session/saveAdd", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> saveAddChatSession(@RequestBody AiChatSessionForm form) throws Throwable
	{
		if (StringUtil.isEmpty(form.getDtbsSourceId()))
			throw new AiException("数据源不能为空");

		checkReadPermission(form.getDtbsSourceId());

		User user = getCurrentUserNotAnonymous();

		AiChatSessionEntity session = new AiChatSessionEntity(IDUtil.uuid());
		session.setUserId(user.getId());
		session.setSchemaId(form.getDtbsSourceId());
		session.setTitle(normalizeChatTitle(form.getTitle()));
		session.setCreateTime(new Date());
		session.setUpdateTime(session.getCreateTime());

		this.aiChatSessionService.add(session);

		return successId(session.getId());
	}

	@RequestMapping(value = "/chat/session/saveEdit", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> saveEditChatSession(@RequestBody AiChatSessionForm form) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();
		AiChatSessionEntity session = getOwnedChatSession(user, form.getId());

		this.aiChatSessionService.updateTitle(session.getId(), normalizeChatTitle(form.getTitle()));

		return successId(session.getId());
	}

	@RequestMapping(value = "/chat/session/delete", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> deleteChatSession(@RequestBody AiChatSessionDeleteForm form) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();

		List<String> ids = (form.getIds() == null ? new ArrayList<String>() : form.getIds());

		for (String id : ids)
		{
			AiChatSessionEntity session = getOwnedChatSession(user, id);

			this.aiChatMessageService.deleteBySession(session.getId());
			this.aiChatSessionService.deleteById(session.getId());
		}

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);

		return re;
	}

	@RequestMapping(value = "/chat/session/messages", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public List<AiChatMessageEntity> chatSessionMessages(@RequestParam("sessionId") String sessionId)
			throws Throwable
	{
		User user = getCurrentUserNotAnonymous();
		AiChatSessionEntity session = getOwnedChatSession(user, sessionId);

		return this.aiChatMessageService.getBySession(session.getId());
	}

	/**
	 * 分析提问，SSE返回过程与结论。
	 *
	 * @param sessionId
	 * @param form
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value = "/chat/session/{sessionId}/ask", method = RequestMethod.POST)
	public SseEmitter chatAsk(@PathVariable("sessionId") String sessionId, @RequestBody AiChatAskForm form)
			throws Throwable
	{
		User user = getCurrentUserNotAnonymous();
		AiChatSessionEntity session = getOwnedChatSession(user, sessionId);

		checkReadPermission(session.getSchemaId());

		if (StringUtil.isEmpty(form.getQuestion()))
			throw new AiException("请输入问题");

		AiProviderEntity provider = resolveProvider(form.getProviderId());

		if (provider == null)
			throw new AiException("未配置可用的AI模型");

		final String today = currentUsageDate();
		int quota = this.aiUserQuotaService.getDailyTokenQuota(user.getId(), provider.getDailyTokenQuota());

		if (quota > 0 && this.aiTokenUsageService.getTokens(user.getId(), today) >= quota)
			throw new AiException("今日Token配额已用完，请联系管理员");

		List<AiChatMessageEntity> history = this.aiChatMessageService.getBySession(session.getId());

		AiChatMessageEntity userMessage = new AiChatMessageEntity(IDUtil.uuid());
		userMessage.setSessionId(session.getId());
		userMessage.setRole(AiChatMessageEntity.ROLE_USER);
		userMessage.setContent(form.getQuestion());
		userMessage.setCreateTime(new Date());

		this.aiChatMessageService.add(userMessage);

		final SseEmitter emitter = new SseEmitter(5 * 60 * 1000L);

		final AiProviderEntity finalProvider = provider;
		final List<AiChatMessageEntity> finalHistory = history;

		this.aiChatExecutor.execute(() -> runChatAsk(user, session, finalProvider, form.getQuestion(), finalHistory,
				today, emitter));

		return emitter;
	}

	protected void runChatAsk(User user, AiChatSessionEntity session, AiProviderEntity provider, String question,
			List<AiChatMessageEntity> history, String usageDate, SseEmitter emitter)
	{
		long startTime = System.currentTimeMillis();
		ChatAnalysisResult result;

		try
		{
			ChatAnalysisRequest request = new ChatAnalysisRequest();
			request.setProvider(provider);
			request.setUserId(user.getId());
			request.setSchemaId(session.getSchemaId());
			request.setQuestion(question);
			request.setHistory(history);
			request.setAllowResultRows(provider.isSendResultRows()
					&& this.aiResultEgressService.isEnabled(session.getSchemaId()));
			request.setMaxRows(this.aiChatSettings.getMaxRows());
			request.setTimeoutSeconds(this.aiChatSettings.getExecTimeoutSeconds());
			request.setSampleRows(this.aiChatSettings.getSampleRows());
			request.setMaxValueLength(this.aiChatSettings.getMaxValueLength());
			request.setMaxTurns(this.aiChatSettings.getMaxTurns());
			request.setChartPlugins(this.chartPluginProvider.getChartPlugins());

			ChatAnalysisListener listener = new ChatAnalysisListener()
			{
				@Override
				public void onSql(String sql)
				{
					Map<String, Object> data = new LinkedHashMap<String, Object>();
					data.put("sql", sql);

					sendEvent(emitter, "sql", data);
				}

				@Override
				public void onResult(SqlExecutionResult execution)
				{
					sendEvent(emitter, "result", executionData(execution));
				}

				@Override
				public void onAnswerDelta(String delta)
				{
					Map<String, Object> data = new LinkedHashMap<String, Object>();
					data.put("text", delta);

					sendEvent(emitter, "delta", data);
				}
			};

			result = this.chatAnalysisService.analyze(request, listener);
		}
		catch (Throwable t)
		{
			result = ChatAnalysisResult.failure("分析失败：" + t.getMessage(),
					System.currentTimeMillis() - startTime);
		}

		AiChatMessageEntity assistantMessage = new AiChatMessageEntity(IDUtil.uuid());
		assistantMessage.setSessionId(session.getId());
		assistantMessage.setRole(AiChatMessageEntity.ROLE_ASSISTANT);
		assistantMessage.setContent(result.getAnswer());
		assistantMessage.setSql(result.getSql());
		assistantMessage.setPromptTokens(result.getPromptTokens());
		assistantMessage.setCompletionTokens(result.getCompletionTokens());
		assistantMessage.setCostMs(result.getCostMs());
		assistantMessage.setError(result.getError());
		assistantMessage.setResultSummary(buildResultSummary(result.getExecution()));
		assistantMessage.setCreateTime(new Date());

		try
		{
			this.aiChatMessageService.add(assistantMessage);
		}
		catch (Throwable t)
		{
			// 消息落库失败不影响已有结果返回
		}

		long totalTokens = 0;

		if (result.getPromptTokens() > 0)
			totalTokens += result.getPromptTokens();

		if (result.getCompletionTokens() > 0)
			totalTokens += result.getCompletionTokens();

		if (totalTokens > 0)
		{
			try
			{
				this.aiTokenUsageService.addTokens(user.getId(), usageDate, totalTokens);
			}
			catch (Throwable t)
			{
			}
		}

		try
		{
			this.aiChatSessionService.touch(session.getId());
		}
		catch (Throwable t)
		{
		}

		Map<String, Object> done = new LinkedHashMap<String, Object>();
		done.put("success", result.isSuccess());
		done.put("messageId", assistantMessage.getId());
		done.put("costMs", result.getCostMs());
		done.put("promptTokens", result.getPromptTokens());
		done.put("completionTokens", result.getCompletionTokens());
		done.put("chart", result.getChart());

		if (result.isSuccess())
		{
			sendEvent(emitter, "done", done);
		}
		else
		{
			done.put("message", result.getError());

			sendEvent(emitter, "error", done);
		}

		emitter.complete();
	}

	protected Map<String, Object> executionData(SqlExecutionResult execution)
	{
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("columns", execution.getColumns());
		data.put("columnTypeNames", execution.getColumnTypeNames());
		data.put("rows", execution.getRows());
		data.put("rowCount", execution.getRowCount());
		data.put("truncated", execution.isTruncated());
		data.put("costMs", execution.getCostMs());

		return data;
	}

	protected String buildResultSummary(SqlExecutionResult execution)
	{
		if (execution == null)
			return null;

		Map<String, Object> summary = new LinkedHashMap<String, Object>();
		summary.put("columns", execution.getColumns());
		summary.put("columnTypeNames", execution.getColumnTypeNames());
		summary.put("rowCount", execution.getRowCount());
		summary.put("truncated", execution.isTruncated());
		summary.put("costMs", execution.getCostMs());

		try
		{
			return JsonSupport.generate(summary);
		}
		catch (IOException e)
		{
			return null;
		}
	}

	protected void sendEvent(SseEmitter emitter, String name, Map<String, Object> data)
	{
		try
		{
			emitter.send(SseEmitter.event().name(name).data(data));
		}
		catch (IOException e)
		{
			// 客户端断开，忽略
		}
	}

	protected String currentUsageDate()
	{
		return new SimpleDateFormat("yyyy-MM-dd").format(new Date());
	}

	/*-------------------------------------------------------------------*/
	/* 结果行外发白名单 */
	/*-------------------------------------------------------------------*/

	@RequestMapping(value = "/egress/get", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> egressGet(@RequestParam("dtbsSourceId") String dtbsSourceId) throws Throwable
	{
		checkReadPermission(dtbsSourceId);

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("enabled", this.aiResultEgressService.isEnabled(dtbsSourceId));

		return re;
	}

	@RequestMapping(value = "/egress/saveEdit", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> egressSaveEdit(@RequestBody AiEgressForm form) throws Throwable
	{
		checkReadPermission(form.getDtbsSourceId());

		this.aiResultEgressService.setEnabled(form.getDtbsSourceId(), form.isEnabled());

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);

		return re;
	}

	/*-------------------------------------------------------------------*/
	/* 用户token配额 */
	/*-------------------------------------------------------------------*/

	@RequestMapping(value = "/quota/get", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> quotaGet(@RequestParam("userId") String userId) throws Throwable
	{
		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("dailyTokenQuota", this.aiUserQuotaService.getDailyTokenQuota(userId, 0));

		return re;
	}

	@RequestMapping(value = "/quota/saveEdit", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> quotaSaveEdit(@RequestBody AiQuotaForm form) throws Throwable
	{
		if (StringUtil.isEmpty(form.getUserId()))
			throw new AiException("用户不能为空");

		this.aiUserQuotaService.setDailyTokenQuota(form.getUserId(), form.getDailyTokenQuota());

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);

		return re;
	}

	/*-------------------------------------------------------------------*/
	/* 定时报表任务 */
	/*-------------------------------------------------------------------*/

	@RequestMapping("/reportTask/manage")
	public String reportTaskManage()
	{
		return "/ai/ai_report_task_table";
	}

	@RequestMapping(value = "/reportTask/pagingQueryData", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public PagingData<AiReportTaskEntity> reportTaskPagingQueryData(
			@RequestBody(required = false) PagingQuery pagingQuery) throws Throwable
	{
		return this.aiReportTaskService.pagingQuery(pagingQuery == null ? new PagingQuery() : pagingQuery);
	}

	@RequestMapping(value = "/reportTask/saveAdd", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> reportTaskSaveAdd(@RequestBody AiReportTaskForm form) throws Throwable
	{
		AiReportTaskEntity task = new AiReportTaskEntity(IDUtil.uuid());
		applyReportTaskForm(task, form);
		task.setCreateUserId(getCurrentUserNotAnonymous().getId());
		task.setCreateTime(new Date());

		this.aiReportTaskService.add(task);

		try
		{
			this.aiReportTaskScheduler.schedule(task);
		}
		catch (Exception e)
		{
		}

		return successId(task.getId());
	}

	@RequestMapping(value = "/reportTask/saveEdit", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> reportTaskSaveEdit(@RequestBody AiReportTaskForm form) throws Throwable
	{
		AiReportTaskEntity task = this.aiReportTaskService.getById(form.getId());

		if (task == null)
			throw new AiException("任务不存在");

		applyReportTaskForm(task, form);

		this.aiReportTaskService.update(task);

		try
		{
			this.aiReportTaskScheduler.schedule(task);
		}
		catch (Exception e)
		{
		}

		return successId(task.getId());
	}

	@RequestMapping(value = "/reportTask/delete", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> reportTaskDelete(@RequestBody AiDeleteForm form) throws Throwable
	{
		List<String> ids = (form.getIds() == null ? new ArrayList<String>() : form.getIds());

		for (String id : ids)
		{
			this.aiReportTaskScheduler.unschedule(id);
			this.aiReportTaskService.deleteById(id);
		}

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);

		return re;
	}

	@RequestMapping(value = "/reportTask/setEnabled", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> reportTaskSetEnabled(@RequestBody AiReportTaskEnabledForm form) throws Throwable
	{
		AiReportTaskEntity task = this.aiReportTaskService.getById(form.getId());

		if (task == null)
			throw new AiException("任务不存在");

		this.aiReportTaskService.updateEnabled(task.getId(), form.isEnabled());

		try
		{
			this.aiReportTaskScheduler.schedule(this.aiReportTaskService.getById(task.getId()));
		}
		catch (Exception e)
		{
			this.aiReportTaskScheduler.unschedule(task.getId());
		}

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);

		return re;
	}

	@RequestMapping(value = "/reportTask/runNow", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> reportTaskRunNow(@RequestBody AiReportTaskEnabledForm form) throws Throwable
	{
		boolean success = this.aiReportTaskScheduler.runNow(form.getId());

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", success);

		return re;
	}

	@RequestMapping(value = "/reportTask/history", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public List<AiReportTaskHistoryEntity> reportTaskHistory(@RequestParam("taskId") String taskId)
			throws Throwable
	{
		return this.aiReportTaskHistoryService.getByTask(taskId);
	}

	protected void applyReportTaskForm(AiReportTaskEntity task, AiReportTaskForm form)
	{
		if (StringUtil.isEmpty(form.getName()))
			throw new AiException("任务名称不能为空");

		if (StringUtil.isEmpty(form.getCron()) || !CronExpression.isValidExpression(form.getCron()))
			throw new AiException("cron表达式无效");

		if (StringUtil.isEmpty(form.getDashboardId()))
			throw new AiException("目标看板不能为空");

		task.setName(form.getName().trim());
		task.setCron(form.getCron().trim());
		task.setDashboardId(form.getDashboardId());
		task.setRecipients(form.getRecipients());
		task.setEnabled(form.isEnabled());
	}

	/*-------------------------------------------------------------------*/
	/* 站内通知 */
	/*-------------------------------------------------------------------*/

	@RequestMapping("/notification/manage")
	public String notificationManage()
	{
		return "/ai/ai_notification_table";
	}

	@RequestMapping(value = "/notification/pagingQueryData", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public PagingData<AiNotificationEntity> notificationPagingQueryData(
			@RequestBody(required = false) PagingQuery pagingQuery) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();

		return this.aiNotificationService.pagingQueryByUser(user.getId(),
				pagingQuery == null ? new PagingQuery() : pagingQuery);
	}

	@RequestMapping(value = "/notification/markRead", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> notificationMarkRead(@RequestBody AiDeleteForm form) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();
		String[] ids = (form.getIds() == null ? new String[0] : form.getIds().toArray(new String[0]));

		this.aiNotificationService.markRead(user.getId(), ids);

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);

		return re;
	}

	@RequestMapping(value = "/notification/unreadCount", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> notificationUnreadCount() throws Throwable
	{
		User user = getCurrentUserNotAnonymous();

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("count", this.aiNotificationService.countUnread(user.getId()));

		return re;
	}

	/*-------------------------------------------------------------------*/
	/* 平台指标与清理 */
	/*-------------------------------------------------------------------*/

	@RequestMapping("/usage/manage")
	public String usageManage()
	{
		return "/ai/ai_usage";
	}

	@RequestMapping(value = "/usage/report", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public AiUsageReport usageReport(@RequestParam(value = "days", defaultValue = "7") int days)
			throws Throwable
	{
		return this.aiUsageService.report(days);
	}

	@RequestMapping(value = "/usage/tableStats", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public List<Map<String, Object>> usageTableStats() throws Throwable
	{
		return this.aiUsageService.tableCounts();
	}

	@RequestMapping(value = "/usage/cleanup", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> usageCleanup() throws Throwable
	{
		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);
		re.put("deleted", this.aiCleanupService.cleanup());

		return re;
	}

	protected AiChatSessionEntity getOwnedChatSession(User user, String id)
	{
		if (StringUtil.isEmpty(id))
			throw new AiException("会话不能为空");

		AiChatSessionEntity session = this.aiChatSessionService.getById(id);

		if (session == null || !user.getId().equals(session.getUserId()))
			throw new AiException("会话不存在");

		return session;
	}

	protected String normalizeChatTitle(String title)
	{
		if (StringUtil.isEmpty(title))
			return AiChatSessionEntity.DEFAULT_TITLE;

		String re = title.trim();

		if (re.length() > AiChatSessionEntity.MAX_TITLE_LENGTH)
			re = re.substring(0, AiChatSessionEntity.MAX_TITLE_LENGTH);

		return re;
	}

	/*-------------------------------------------------------------------*/
	/* 看板生成 */
	/*-------------------------------------------------------------------*/

	@RequestMapping(value = "/dashboard/add")
	public String dashboardAdd()
	{
		return "/ai/ai_dashboard_form";
	}

	@RequestMapping(value = "/dashboard/save", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> saveDashboard(@RequestBody AiDashboardSaveForm form) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();

		AiDashboardSaveService.DashboardSaveResult result = this.dashboardSaveService.save(user,
				form.getDtbsSourceId(), form.getSql(), form.getPlan());

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", result.isSuccess());
		re.put("dashboardId", result.getDashboardId());
		re.put("dataSetId", result.getDataSetId());
		re.put("error", result.getError());

		return re;
	}

	@RequestMapping(value = "/dashboard/generate", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> generateDashboard(@RequestBody AiDashboardGenerateForm form) throws Throwable
	{
		checkReadPermission(form.getDtbsSourceId());

		AiProviderEntity provider = resolveProvider(form.getProviderId());

		if (StringUtil.isEmpty(form.getSql()))
			throw new AiException("请先生成SQL");

		User user = getCurrentUserNotAnonymous();

		List<String> fields = this.dashboardSaveService.resolveFieldNames(user, form.getDtbsSourceId(),
				form.getSql());

		if (fields.isEmpty())
			throw new AiException("SQL没有查询结果字段");

		List<String> tableNames = form.getTables();

		if (tableNames == null || tableNames.isEmpty())
		{
			tableNames = this.autoTableSelector.select(provider,
					this.schemaProvider.getTables(form.getDtbsSourceId()), form.getRequirement());

			if (tableNames.isEmpty())
				throw new AiException("未能在数据源中找到与需求相关的表，请补充需求描述");
		}

		StringBuilder schemaContext = new StringBuilder();

		for (String tableName : tableNames)
		{
			Table table = this.schemaProvider.getTable(form.getDtbsSourceId(), tableName);

			if (table == null)
				throw new AiException("表[" + tableName + "]不存在或无权访问");

			schemaContext.append(this.schemaContextBuilder.build(java.util.Arrays.asList(table)));
		}

		DashboardGenerationResult result = this.dashboardGenerationService.generate(provider,
				user.getId(), form.getRequirement(), schemaContext.toString(), fields,
				this.chartPluginProvider.getChartPlugins());

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", result.isSuccess());
		re.put("degraded", result.isDegraded());
		re.put("error", result.getError());

		if (result.isSuccess())
		{
			re.put("plan", result.getPlan());
			re.put("previewHtml", this.dashboardHtmlBuilder.build(result.getPlan(), true));
		}

		return re;
	}

	/*-------------------------------------------------------------------*/
	/* 模型配置管理 */
	/*-------------------------------------------------------------------*/

	@RequestMapping(value = "/provider/manage")
	public String providerManage()
	{
		return "/ai/ai_provider_table";
	}

	@RequestMapping(value = "/provider/pagingQueryData", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public PagingData<AiProviderEntity> providerPagingQueryData(
			@RequestBody(required = false) PagingQuery pagingQuery) throws Throwable
	{
		PagingData<AiProviderEntity> pagingData = this.aiProviderService
				.pagingQuery(pagingQuery == null ? new PagingQuery() : pagingQuery);

		for (AiProviderEntity provider : pagingData.getItems())
			provider.setApiKey(maskApiKey(provider.getApiKey()));

		return pagingData;
	}

	@RequestMapping(value = "/provider/saveAdd", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> saveAddProvider(@RequestBody AiProviderForm form) throws Throwable
	{
		AiProviderEntity provider = new AiProviderEntity(IDUtil.uuid());
		applyForm(provider, form);
		provider.setCreateUserId(getCurrentUserNotAnonymous().getId());
		provider.setCreateTime(new Date());

		this.aiProviderService.add(provider);

		return successId(provider.getId());
	}

	@RequestMapping(value = "/provider/saveEdit", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> saveEditProvider(@RequestBody AiProviderForm form) throws Throwable
	{
		AiProviderEntity provider = this.aiProviderService.getById(form.getId());

		if (provider == null)
			throw new AiException("模型配置不存在");

		String oldApiKey = provider.getApiKey();

		applyForm(provider, form);

		// 密钥留空表示不修改
		if (StringUtil.isEmpty(provider.getApiKey()))
			provider.setApiKey(oldApiKey);

		this.aiProviderService.update(provider);

		return successId(provider.getId());
	}

	@RequestMapping(value = "/provider/delete", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> deleteProvider(@RequestBody String[] ids) throws Throwable
	{
		if (ids != null)
			this.aiProviderService.deleteByIds(ids);

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);

		return re;
	}

	/*-------------------------------------------------------------------*/
	/* 语义层管理 */
	/*-------------------------------------------------------------------*/

	@RequestMapping("/semantic/manage")
	public String semanticManage(@RequestParam("id") String dtbsSourceId, Model model) throws Throwable
	{
		checkReadPermission(dtbsSourceId);

		model.addAttribute("dtbsSourceId", dtbsSourceId);

		return "/ai/ai_semantic_table";
	}

	@RequestMapping(value = "/semantic/query", produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public List<AiSemanticEntity> semanticQuery(@RequestParam("dtbsSourceId") String dtbsSourceId) throws Throwable
	{
		checkReadPermission(dtbsSourceId);

		return this.aiSemanticService.getBySchemaId(dtbsSourceId);
	}

	@RequestMapping(value = "/semantic/saveAdd", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> semanticSaveAdd(@RequestBody AiSemanticForm form) throws Throwable
	{
		checkReadPermission(form.getSchemaId());
		checkSemanticForm(form);

		AiSemanticEntity entity = new AiSemanticEntity(IDUtil.uuid());
		applySemanticForm(entity, form);
		entity.setCreateUserId(getCurrentUserNotAnonymous().getId());
		entity.setCreateTime(new Date());

		this.aiSemanticService.add(entity);

		return successId(entity.getId());
	}

	@RequestMapping(value = "/semantic/saveEdit", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> semanticSaveEdit(@RequestBody AiSemanticForm form) throws Throwable
	{
		AiSemanticEntity entity = this.aiSemanticService.getById(form.getId());

		if (entity == null)
			throw new AiException("语义条目不存在");

		checkReadPermission(entity.getSchemaId());
		checkSemanticForm(form);

		applySemanticForm(entity, form);
		entity.setUpdateTime(new Date());

		this.aiSemanticService.update(entity);

		return successId(entity.getId());
	}

	@RequestMapping(value = "/semantic/delete", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> semanticDelete(@RequestBody String[] ids) throws Throwable
	{
		if (ids != null)
		{
			for (String id : ids)
			{
				AiSemanticEntity entity = this.aiSemanticService.getById(id);

				if (entity != null)
					checkReadPermission(entity.getSchemaId());
			}

			this.aiSemanticService.deleteByIds(ids);
		}

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);

		return re;
	}

	protected void checkSemanticForm(AiSemanticForm form)
	{
		if (StringUtil.isEmpty(form.getSchemaId()))
			throw new AiException("数据源不能为空");

		if (StringUtil.isEmpty(form.getType()))
			throw new AiException("语义类型不能为空");

		if (AiSemanticEntity.TYPE_TABLE.equals(form.getType())
				|| AiSemanticEntity.TYPE_COLUMN.equals(form.getType()))
		{
			if (StringUtil.isEmpty(form.getTableName()))
				throw new AiException("表名不能为空");
		}

		if (AiSemanticEntity.TYPE_COLUMN.equals(form.getType()) && StringUtil.isEmpty(form.getColumnName()))
			throw new AiException("字段名不能为空");

		if (AiSemanticEntity.TYPE_EXAMPLE.equals(form.getType())
				&& (StringUtil.isEmpty(form.getExampleQuestion()) || StringUtil.isEmpty(form.getExampleSql())))
			throw new AiException("示例问题和SQL不能为空");
	}

	protected void applySemanticForm(AiSemanticEntity entity, AiSemanticForm form)
	{
		entity.setSchemaId(form.getSchemaId());
		entity.setType(form.getType());
		entity.setTableName(form.getTableName());
		entity.setColumnName(form.getColumnName());
		entity.setName(form.getName());
		entity.setSynonyms(form.getSynonyms());
		entity.setDefinition(form.getDefinition());
		entity.setExampleQuestion(form.getExampleQuestion());
		entity.setExampleSql(form.getExampleSql());
	}

	/*-------------------------------------------------------------------*/
	/* 文件建模 */
	/*-------------------------------------------------------------------*/

	@RequestMapping("/file/add")
	public String fileAdd()
	{
		return "/ai/ai_file_form";
	}

	@RequestMapping(value = "/file/parse", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public FileTable fileParse(@RequestParam("file") MultipartFile file) throws Throwable
	{
		if (file == null || file.isEmpty())
			throw new AiException("请选择文件");

		FileModelingService.ParsedFile parsed = this.fileModelingService.parse(file.getOriginalFilename(),
				file.getInputStream());

		FileTable table = parsed.getTable();
		table.setTableName(this.fileModelingService.sanitizeName(stripFileExtension(file.getOriginalFilename()),
				"dg_file"));

		return table;
	}

	@RequestMapping(value = "/file/draft", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public List<SemanticEntry> fileDraft(@RequestBody AiFileDraftForm form) throws Throwable
	{
		checkReadPermission(form.getDtbsSourceId());

		AiProviderEntity provider = resolveProvider(form.getProviderId());

		FileTable table = new FileTable();
		table.setTableName(form.getTableName());
		table.setColumns(form.getColumns());

		return this.tableDraftService.draft(provider, table);
	}

	@RequestMapping(value = "/file/create", method = RequestMethod.POST, produces = CONTENT_TYPE_JSON)
	@ResponseBody
	public Map<String, Object> fileCreate(@RequestParam("file") MultipartFile file,
			@RequestParam("formData") String formData) throws Throwable
	{
		if (file == null || file.isEmpty())
			throw new AiException("请选择文件");

		AiFileCreateForm form = JsonSupport.parse(formData, AiFileCreateForm.class);

		User user = getCurrentUserNotAnonymous();
		DtbsSource dtbsSource = getDtbsSourceForUserNotNull(user, form.getDtbsSourceId());
		checkDeleteTableDataPermission(dtbsSource, user);

		FileTable table = new FileTable();
		table.setTableName(form.getTableName());
		table.setTableNameLabel(form.getTableNameLabel());
		table.setTableComment(form.getTableComment());
		table.setColumns(form.getColumns());

		FileModelingService.ParsedFile parsed = this.fileModelingService.parse(file.getOriginalFilename(),
				file.getInputStream());

		if (parsed.getTable().getColumns().size() != table.getColumns().size())
			throw new AiException("文件列数与建表列数不一致");

		String dialect = this.schemaContextBuilder
				.normalizeDialect(this.schemaProvider.getDialect(form.getDtbsSourceId()));
		String dataSetId = this.fileModelingService.createTableAndDataSet(user, form.getDtbsSourceId(), dialect,
				table, parsed.getRows(), form.getSemantics());

		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);
		re.put("dataSetId", dataSetId);

		return re;
	}

	protected String stripFileExtension(String fileName)
	{
		if (fileName == null)
			return null;

		int index = fileName.lastIndexOf('.');

		return (index > 0 ? fileName.substring(0, index) : fileName);
	}

	/*-------------------------------------------------------------------*/

	protected void checkReadPermission(String dtbsSourceId) throws Throwable
	{
		User user = getCurrentUserNotAnonymous();
		DtbsSource dtbsSource = getDtbsSourceForUserNotNull(user, dtbsSourceId);

		checkReadTableDataPermission(dtbsSource, user);
	}

	/**
	 * 获取当前用户，匿名用户直接拒绝。
	 *
	 * @return
	 */
	protected User getCurrentUserNotAnonymous()
	{
		User user = getCurrentUser();

		if (user.isAnonymous())
			throw new PermissionDeniedException("请先登录");

		return user;
	}

	protected AiProviderEntity resolveProvider(String providerId)
	{
		if (!StringUtil.isEmpty(providerId))
			return this.aiProviderService.getEnabledProvider(providerId);

		List<AiProviderEntity> providers = this.aiProviderService.getEnabledProviders();

		return (providers.isEmpty() ? null : providers.get(0));
	}

	protected List<String> primaryKeyColumns(Table table)
	{
		PrimaryKey primaryKey = table.getPrimaryKey();

		if (primaryKey == null || primaryKey.getColumnNames() == null)
			return new ArrayList<String>();

		return java.util.Arrays.asList(primaryKey.getColumnNames());
	}

	protected void applyForm(AiProviderEntity provider, AiProviderForm form)
	{
		provider.setName(form.getName());
		provider.setBaseUrl(form.getBaseUrl());
		provider.setModel(form.getModel());
		provider.setApiKey(form.getApiKey());

		if (form.getTimeout() > 0)
			provider.setTimeout(form.getTimeout());

		if (form.getMaxTokens() > 0)
			provider.setMaxTokens(form.getMaxTokens());

		provider.setEnabled(form.isEnabled());
		provider.setSampleStats(form.isSampleStats());
		provider.setSendResultRows(form.isSendResultRows());
		provider.setDailyTokenQuota(form.getDailyTokenQuota());
	}

	protected String maskApiKey(String apiKey)
	{
		if (StringUtil.isEmpty(apiKey))
			return null;

		if (apiKey.length() <= 8)
			return "****";

		return apiKey.substring(0, 4) + "****" + apiKey.substring(apiKey.length() - 4);
	}

	protected Map<String, Object> successId(String id)
	{
		Map<String, Object> re = new LinkedHashMap<String, Object>();
		re.put("success", true);
		re.put("id", id);

		return re;
	}

	/*-------------------------------------------------------------------*/
	/* 表单类 */
	/*-------------------------------------------------------------------*/

	public static class AiReportTaskForm
	{
		private String id;

		private String name;

		private String cron;

		private String dashboardId;

		private String recipients;

		private boolean enabled = true;

		public AiReportTaskForm()
		{
			super();
		}

		public String getId()
		{
			return id;
		}

		public void setId(String id)
		{
			this.id = id;
		}

		public String getName()
		{
			return name;
		}

		public void setName(String name)
		{
			this.name = name;
		}

		public String getCron()
		{
			return cron;
		}

		public void setCron(String cron)
		{
			this.cron = cron;
		}

		public String getDashboardId()
		{
			return dashboardId;
		}

		public void setDashboardId(String dashboardId)
		{
			this.dashboardId = dashboardId;
		}

		public String getRecipients()
		{
			return recipients;
		}

		public void setRecipients(String recipients)
		{
			this.recipients = recipients;
		}

		public boolean isEnabled()
		{
			return enabled;
		}

		public void setEnabled(boolean enabled)
		{
			this.enabled = enabled;
		}
	}

	public static class AiReportTaskEnabledForm
	{
		private String id;

		private boolean enabled = true;

		public AiReportTaskEnabledForm()
		{
			super();
		}

		public String getId()
		{
			return id;
		}

		public void setId(String id)
		{
			this.id = id;
		}

		public boolean isEnabled()
		{
			return enabled;
		}

		public void setEnabled(boolean enabled)
		{
			this.enabled = enabled;
		}
	}

	public static class AiDeleteForm
	{
		private List<String> ids;

		public AiDeleteForm()
		{
			super();
		}

		public List<String> getIds()
		{
			return ids;
		}

		public void setIds(List<String> ids)
		{
			this.ids = ids;
		}
	}

	public static class AiChatReportForm
	{
		/** 数据源ID */
		private String dtbsSourceId;

		/** 报表标题 */
		private String title;

		/** 分析结论 */
		private String answer;

		/** 查询SQL */
		private String sql;

		/** 结果列名 */
		private List<String> columns;

		/** 结果行 */
		private List<List<String>> rows;

		/** 结果是否被截断 */
		private boolean truncated = false;

		public AiChatReportForm()
		{
			super();
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public void setDtbsSourceId(String dtbsSourceId)
		{
			this.dtbsSourceId = dtbsSourceId;
		}

		public String getTitle()
		{
			return title;
		}

		public void setTitle(String title)
		{
			this.title = title;
		}

		public String getAnswer()
		{
			return answer;
		}

		public void setAnswer(String answer)
		{
			this.answer = answer;
		}

		public String getSql()
		{
			return sql;
		}

		public void setSql(String sql)
		{
			this.sql = sql;
		}

		public List<String> getColumns()
		{
			return columns;
		}

		public void setColumns(List<String> columns)
		{
			this.columns = columns;
		}

		public List<List<String>> getRows()
		{
			return rows;
		}

		public void setRows(List<List<String>> rows)
		{
			this.rows = rows;
		}

		public boolean isTruncated()
		{
			return truncated;
		}

		public void setTruncated(boolean truncated)
		{
			this.truncated = truncated;
		}
	}

	public static class AiChatSaveDataSetForm
	{
		/** 数据源ID */
		private String dtbsSourceId;

		/** SQL */
		private String sql;

		/** 数据集名称 */
		private String name;

		public AiChatSaveDataSetForm()
		{
			super();
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public void setDtbsSourceId(String dtbsSourceId)
		{
			this.dtbsSourceId = dtbsSourceId;
		}

		public String getSql()
		{
			return sql;
		}

		public void setSql(String sql)
		{
			this.sql = sql;
		}

		public String getName()
		{
			return name;
		}

		public void setName(String name)
		{
			this.name = name;
		}
	}

	public static class AiChatSessionForm
	{
		/** 会话ID，新增时为空 */
		private String id;

		/** 数据源ID，新增时必填 */
		private String dtbsSourceId;

		/** 会话标题 */
		private String title;

		public AiChatSessionForm()
		{
			super();
		}

		public String getId()
		{
			return id;
		}

		public void setId(String id)
		{
			this.id = id;
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public void setDtbsSourceId(String dtbsSourceId)
		{
			this.dtbsSourceId = dtbsSourceId;
		}

		public String getTitle()
		{
			return title;
		}

		public void setTitle(String title)
		{
			this.title = title;
		}
	}

	public static class AiChatSessionDeleteForm
	{
		private List<String> ids;

		public AiChatSessionDeleteForm()
		{
			super();
		}

		public List<String> getIds()
		{
			return ids;
		}

		public void setIds(List<String> ids)
		{
			this.ids = ids;
		}
	}

	public static class AiChatAskForm
	{
		/** 本轮问题 */
		private String question;

		/** 模型配置ID，为空时使用第一个已启用配置 */
		private String providerId;

		public AiChatAskForm()
		{
			super();
		}

		public String getQuestion()
		{
			return question;
		}

		public void setQuestion(String question)
		{
			this.question = question;
		}

		public String getProviderId()
		{
			return providerId;
		}

		public void setProviderId(String providerId)
		{
			this.providerId = providerId;
		}
	}

	public static class AiEgressForm
	{
		/** 数据源ID */
		private String dtbsSourceId;

		/** 是否允许发送结果行 */
		private boolean enabled = false;

		public AiEgressForm()
		{
			super();
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public void setDtbsSourceId(String dtbsSourceId)
		{
			this.dtbsSourceId = dtbsSourceId;
		}

		public boolean isEnabled()
		{
			return enabled;
		}

		public void setEnabled(boolean enabled)
		{
			this.enabled = enabled;
		}
	}

	public static class AiQuotaForm
	{
		/** 用户ID */
		private String userId;

		/** 每日token配额，0表示不限制 */
		private int dailyTokenQuota = 0;

		public AiQuotaForm()
		{
			super();
		}

		public String getUserId()
		{
			return userId;
		}

		public void setUserId(String userId)
		{
			this.userId = userId;
		}

		public int getDailyTokenQuota()
		{
			return dailyTokenQuota;
		}

		public void setDailyTokenQuota(int dailyTokenQuota)
		{
			this.dailyTokenQuota = dailyTokenQuota;
		}
	}

	public static class AiSqlGenerateForm
	{
		/** 数据源ID */
		private String dtbsSourceId;

		/** 模型配置ID，为空时使用第一个已启用配置 */
		private String providerId;

		/** 参与生成的表名 */
		private List<String> tables;

		/** 需求描述 */
		private String requirement;

		public AiSqlGenerateForm()
		{
			super();
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public void setDtbsSourceId(String dtbsSourceId)
		{
			this.dtbsSourceId = dtbsSourceId;
		}

		public String getProviderId()
		{
			return providerId;
		}

		public void setProviderId(String providerId)
		{
			this.providerId = providerId;
		}

		public List<String> getTables()
		{
			return tables;
		}

		public void setTables(List<String> tables)
		{
			this.tables = tables;
		}

		public String getRequirement()
		{
			return requirement;
		}

		public void setRequirement(String requirement)
		{
			this.requirement = requirement;
		}
	}

	public static class AiDashboardGenerateForm
	{
		private String dtbsSourceId;

		private String providerId;

		private List<String> tables;

		private String requirement;

		private String sql;

		public AiDashboardGenerateForm()
		{
			super();
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public void setDtbsSourceId(String dtbsSourceId)
		{
			this.dtbsSourceId = dtbsSourceId;
		}

		public String getProviderId()
		{
			return providerId;
		}

		public void setProviderId(String providerId)
		{
			this.providerId = providerId;
		}

		public List<String> getTables()
		{
			return tables;
		}

		public void setTables(List<String> tables)
		{
			this.tables = tables;
		}

		public String getRequirement()
		{
			return requirement;
		}

		public void setRequirement(String requirement)
		{
			this.requirement = requirement;
		}

		public String getSql()
		{
			return sql;
		}

		public void setSql(String sql)
		{
			this.sql = sql;
		}
	}

	public static class AiDashboardSaveForm
	{
		private String dtbsSourceId;

		private String sql;

		private DashboardPlan plan;

		public AiDashboardSaveForm()
		{
			super();
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public void setDtbsSourceId(String dtbsSourceId)
		{
			this.dtbsSourceId = dtbsSourceId;
		}

		public String getSql()
		{
			return sql;
		}

		public void setSql(String sql)
		{
			this.sql = sql;
		}

		public DashboardPlan getPlan()
		{
			return plan;
		}

		public void setPlan(DashboardPlan plan)
		{
			this.plan = plan;
		}
	}

	public static class AiSqlAdoptForm
	{
		/** 生成记录ID */
		private String recordId;

		public AiSqlAdoptForm()
		{
			super();
		}

		public String getRecordId()
		{
			return recordId;
		}

		public void setRecordId(String recordId)
		{
			this.recordId = recordId;
		}
	}

	public static class AiProviderForm
	{
		private String id;

		private String name;

		private String baseUrl;

		private String model;

		private String apiKey;

		private int timeout;

		private int maxTokens;

		private boolean enabled = true;

		private boolean sampleStats = false;

		private boolean sendResultRows = false;

		private int dailyTokenQuota = 0;

		public AiProviderForm()
		{
			super();
		}

		public String getId()
		{
			return id;
		}

		public void setId(String id)
		{
			this.id = id;
		}

		public String getName()
		{
			return name;
		}

		public void setName(String name)
		{
			this.name = name;
		}

		public String getBaseUrl()
		{
			return baseUrl;
		}

		public void setBaseUrl(String baseUrl)
		{
			this.baseUrl = baseUrl;
		}

		public String getModel()
		{
			return model;
		}

		public void setModel(String model)
		{
			this.model = model;
		}

		public String getApiKey()
		{
			return apiKey;
		}

		public void setApiKey(String apiKey)
		{
			this.apiKey = apiKey;
		}

		public int getTimeout()
		{
			return timeout;
		}

		public void setTimeout(int timeout)
		{
			this.timeout = timeout;
		}

		public int getMaxTokens()
		{
			return maxTokens;
		}

		public void setMaxTokens(int maxTokens)
		{
			this.maxTokens = maxTokens;
		}

		public boolean isEnabled()
		{
			return enabled;
		}

		public void setEnabled(boolean enabled)
		{
			this.enabled = enabled;
		}

		public boolean isSampleStats()
		{
			return sampleStats;
		}

		public void setSampleStats(boolean sampleStats)
		{
			this.sampleStats = sampleStats;
		}

		public boolean isSendResultRows()
		{
			return sendResultRows;
		}

		public void setSendResultRows(boolean sendResultRows)
		{
			this.sendResultRows = sendResultRows;
		}

		public int getDailyTokenQuota()
		{
			return dailyTokenQuota;
		}

		public void setDailyTokenQuota(int dailyTokenQuota)
		{
			this.dailyTokenQuota = dailyTokenQuota;
		}
	}

	public static class AiSemanticForm
	{
		private String id;

		private String schemaId;

		private String type;

		private String tableName;

		private String columnName;

		private String name;

		private String synonyms;

		private String definition;

		private String exampleQuestion;

		private String exampleSql;

		public AiSemanticForm()
		{
			super();
		}

		public String getId()
		{
			return id;
		}

		public void setId(String id)
		{
			this.id = id;
		}

		public String getSchemaId()
		{
			return schemaId;
		}

		public void setSchemaId(String schemaId)
		{
			this.schemaId = schemaId;
		}

		public String getType()
		{
			return type;
		}

		public void setType(String type)
		{
			this.type = type;
		}

		public String getTableName()
		{
			return tableName;
		}

		public void setTableName(String tableName)
		{
			this.tableName = tableName;
		}

		public String getColumnName()
		{
			return columnName;
		}

		public void setColumnName(String columnName)
		{
			this.columnName = columnName;
		}

		public String getName()
		{
			return name;
		}

		public void setName(String name)
		{
			this.name = name;
		}

		public String getSynonyms()
		{
			return synonyms;
		}

		public void setSynonyms(String synonyms)
		{
			this.synonyms = synonyms;
		}

		public String getDefinition()
		{
			return definition;
		}

		public void setDefinition(String definition)
		{
			this.definition = definition;
		}

		public String getExampleQuestion()
		{
			return exampleQuestion;
		}

		public void setExampleQuestion(String exampleQuestion)
		{
			this.exampleQuestion = exampleQuestion;
		}

		public String getExampleSql()
		{
			return exampleSql;
		}

		public void setExampleSql(String exampleSql)
		{
			this.exampleSql = exampleSql;
		}
	}

	public static class AiFileDraftForm
	{
		private String dtbsSourceId;

		private String providerId;

		private String tableName;

		private List<FileColumn> columns;

		public AiFileDraftForm()
		{
			super();
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public void setDtbsSourceId(String dtbsSourceId)
		{
			this.dtbsSourceId = dtbsSourceId;
		}

		public String getProviderId()
		{
			return providerId;
		}

		public void setProviderId(String providerId)
		{
			this.providerId = providerId;
		}

		public String getTableName()
		{
			return tableName;
		}

		public void setTableName(String tableName)
		{
			this.tableName = tableName;
		}

		public List<FileColumn> getColumns()
		{
			return columns;
		}

		public void setColumns(List<FileColumn> columns)
		{
			this.columns = columns;
		}
	}

	public static class AiFileCreateForm
	{
		private String dtbsSourceId;

		private String tableName;

		private String tableNameLabel;

		private String tableComment;

		private List<FileColumn> columns;

		private List<SemanticEntry> semantics;

		public AiFileCreateForm()
		{
			super();
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public void setDtbsSourceId(String dtbsSourceId)
		{
			this.dtbsSourceId = dtbsSourceId;
		}

		public String getTableName()
		{
			return tableName;
		}

		public void setTableName(String tableName)
		{
			this.tableName = tableName;
		}

		public String getTableNameLabel()
		{
			return tableNameLabel;
		}

		public void setTableNameLabel(String tableNameLabel)
		{
			this.tableNameLabel = tableNameLabel;
		}

		public String getTableComment()
		{
			return tableComment;
		}

		public void setTableComment(String tableComment)
		{
			this.tableComment = tableComment;
		}

		public List<FileColumn> getColumns()
		{
			return columns;
		}

		public void setColumns(List<FileColumn> columns)
		{
			this.columns = columns;
		}

		public List<SemanticEntry> getSemantics()
		{
			return semantics;
		}

		public void setSemantics(List<SemanticEntry> semantics)
		{
			this.semantics = semantics;
		}
	}
}
