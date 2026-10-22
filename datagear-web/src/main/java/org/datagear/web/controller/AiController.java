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

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.datagear.ai.AiException;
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
import org.datagear.ai.sql.SqlGenerationResult;
import org.datagear.ai.sql.SqlGenerationService;
import org.datagear.analysis.support.JsonSupport;
import org.datagear.management.domain.AiGenRecordEntity;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.management.domain.AiSemanticEntity;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.domain.User;
import org.datagear.management.service.AiGenRecordService;
import org.datagear.management.service.AiProviderService;
import org.datagear.management.service.AiSemanticService;
import org.datagear.management.service.PermissionDeniedException;
import org.datagear.management.util.PagingQuery;
import org.datagear.web.ai.AiDashboardSaveService;
import org.datagear.web.ai.FileModelingService;
import org.datagear.meta.Column;
import org.datagear.meta.PrimaryKey;
import org.datagear.meta.SimpleTable;
import org.datagear.meta.Table;
import org.datagear.util.IDUtil;
import org.datagear.util.StringUtil;
import org.datagear.util.query.PagingData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.ResponseBody;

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
