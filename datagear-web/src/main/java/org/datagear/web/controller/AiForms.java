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

import java.util.List;

import org.datagear.ai.dashboard.DashboardPlan;
import org.datagear.ai.file.FileColumn;
import org.datagear.ai.schema.SemanticEntry;
import org.datagear.ai.sql.SqlHistoryMessage;

/**
 * AI功能表单类。
 * <p>
 * 集中存放AI相关接口的请求表单，避免控制器文件过大。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public final class AiForms
{
	private AiForms()
	{
		super();
	}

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

	/** 关联的AI生成记录ID，为空时不标记采纳 */
	private String recordId;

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

	public String getRecordId()
	{
		return recordId;
	}

	public void setRecordId(String recordId)
	{
		this.recordId = recordId;
	}
}

/**
 * 分析会话内手工运行SQL的表单。
 */
public static class AiChatRunSqlForm
{
	/** 会话ID */
	private String sessionId;

	/** 待运行的只读SQL */
	private String sql;

	public String getSessionId()
	{
		return sessionId;
	}

	public void setSessionId(String sessionId)
	{
		this.sessionId = sessionId;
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

public static class AiChatSaveDataSetForm
{	/** 数据源ID */
	private String dtbsSourceId;

	/** SQL */
	private String sql;

	/** 数据集名称 */
	private String name;

	/** 关联的AI生成记录ID，为空时不标记采纳 */
	private String recordId;

	public AiChatSaveDataSetForm()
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

	/** 历史对话 */
	private List<SqlHistoryMessage> history;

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

	public List<SqlHistoryMessage> getHistory()
	{
		return history;
	}

	public void setHistory(List<SqlHistoryMessage> history)
	{
		this.history = history;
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

	/** 关联的AI生成记录ID，为空时不标记采纳 */
	private String recordId;

	public AiDashboardSaveForm()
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
