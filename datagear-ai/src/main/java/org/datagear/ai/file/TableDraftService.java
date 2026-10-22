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

package org.datagear.ai.file;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiClientRetry;
import org.datagear.ai.AiException;
import org.datagear.ai.AiRequest;
import org.datagear.ai.AiRequestException;
import org.datagear.ai.prompt.PromptResources;
import org.datagear.ai.schema.SemanticEntry;
import org.datagear.analysis.support.JsonSupport;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.util.StringUtil;

/**
 * 文件建模草稿服务。
 * <p>
 * 只根据列名与类型生成业务名称、同义词和口径说明，不发送任何数据行。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class TableDraftService
{
	/** 提示词资源 */
	public static final String PROMPT_FILE_MODELING = "file-modeling-system.md";

	/** 生成内容最大token数 */
	public static final int MAX_OUTPUT_TOKENS = 2048;

	private AiClient aiClient;

	private PromptResources promptResources = new PromptResources();

	public TableDraftService()
	{
		super();
	}

	public TableDraftService(AiClient aiClient)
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

	/**
	 * 生成语义草稿。
	 *
	 * @param provider
	 * @param table
	 * @return 表与列的语义条目，至少包含表条目
	 */
	public List<SemanticEntry> draft(AiProviderEntity provider, FileTable table)
	{
		if (provider == null)
			throw new AiException("未配置可用的AI模型");

		if (table == null || table.getColumns() == null || table.getColumns().isEmpty())
			throw new AiException("列不能为空");

		AiRequest request = new AiRequest(provider.getBaseUrl(), provider.getApiKey(), provider.getModel(),
				this.promptResources.get(PROMPT_FILE_MODELING), buildUserPrompt(table));
		request.setTimeoutSeconds(provider.getTimeout());
		request.setMaxTokens(Math.min(provider.getMaxTokens(), MAX_OUTPUT_TOKENS));

		String output;

		try
		{
			output = AiClientRetry.complete(this.aiClient, request);
		}
		catch (AiRequestException e)
		{
			throw new AiException(e.getMessage(), e);
		}

		return parse(output, table);
	}

	protected String buildUserPrompt(FileTable table)
	{
		StringBuilder sb = new StringBuilder();

		sb.append("表名：").append(table.getTableName()).append("\n");
		sb.append("列：\n");

		for (FileColumn column : table.getColumns())
			sb.append("- ").append(column.getName()).append(" ").append(column.getType()).append("\n");

		return sb.toString();
	}

	@SuppressWarnings("unchecked")
	protected List<SemanticEntry> parse(String output, FileTable table)
	{
		String json = stripFence(output);

		Map<String, Object> parsed;

		try
		{
			parsed = JsonSupport.parse(json, Map.class);
		}
		catch (IOException e)
		{
			throw new AiException("模型输出不是合法JSON");
		}

		if (parsed == null)
			throw new AiException("模型输出为空");

		List<SemanticEntry> re = new ArrayList<SemanticEntry>();

		SemanticEntry tableEntry = new SemanticEntry();
		tableEntry.setType(SemanticEntry.TYPE_TABLE);
		tableEntry.setTableName(table.getTableName());
		tableEntry.setName(asString(parsed.get("tableName")));
		tableEntry.setDefinition(asString(parsed.get("tableComment")));
		re.add(tableEntry);

		Object columnsObj = parsed.get("columns");

		if (columnsObj instanceof List)
		{
			Map<String, FileColumn> columnMap = new java.util.HashMap<String, FileColumn>();

			for (FileColumn column : table.getColumns())
				columnMap.put(column.getName(), column);

			for (Object item : (List<Object>) columnsObj)
			{
				if (!(item instanceof Map))
					continue;

				Map<String, Object> itemMap = (Map<String, Object>) item;
				String name = asString(itemMap.get("name"));

				if (StringUtil.isEmpty(name) || !columnMap.containsKey(name))
					continue;

				SemanticEntry entry = new SemanticEntry();
				entry.setType(SemanticEntry.TYPE_COLUMN);
				entry.setTableName(table.getTableName());
				entry.setColumnName(name);
				entry.setName(asString(itemMap.get("businessName")));
				entry.setSynonyms(asString(itemMap.get("synonyms")));
				entry.setDefinition(asString(itemMap.get("definition")));
				re.add(entry);
			}
		}

		return re;
	}

	protected String asString(Object value)
	{
		return (value == null ? null : String.valueOf(value));
	}

	protected String stripFence(String output)
	{
		if (output == null)
			throw new AiException("模型输出为空");

		String json = output.trim();
		int fenceStart = json.indexOf("```");

		if (fenceStart > -1)
		{
			int contentStart = json.indexOf('\n', fenceStart + 3);

			if (contentStart > -1)
			{
				int fenceEnd = json.indexOf("```", contentStart);

				if (fenceEnd > -1)
					json = json.substring(contentStart + 1, fenceEnd).trim();
			}
		}

		int start = json.indexOf('{');
		int end = json.lastIndexOf('}');

		if (start > -1 && end > start)
			json = json.substring(start, end + 1);

		return json;
	}
}
