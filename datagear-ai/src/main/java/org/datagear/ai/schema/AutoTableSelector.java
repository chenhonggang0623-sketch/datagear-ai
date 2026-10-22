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

package org.datagear.ai.schema;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiClientRetry;
import org.datagear.ai.AiException;
import org.datagear.ai.AiRequest;
import org.datagear.ai.AiRequestException;
import org.datagear.ai.prompt.PromptResources;
import org.datagear.analysis.support.JsonSupport;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.meta.SimpleTable;
import org.datagear.util.StringUtil;

/**
 * 自动表选择器。
 * <p>
 * 用户只输入需求时，由模型从数据源表清单中挑选相关表：
 * </p>
 * <ul>
 * <li>表数量不超过{@linkplain #AUTO_ALL_MAX_TABLES}时，直接使用全部表；</li>
 * <li>否则把表名与注释交给模型选择，模型输出非法时按需求关键词本地兜底。</li>
 * </ul>
 *
 * @author datagear@163.com
 *
 */
public class AutoTableSelector
{
	/** 候选表不超过此数量时直接全部使用 */
	public static final int AUTO_ALL_MAX_TABLES = 20;

	/** 交给模型选择的候选表上限 */
	public static final int MAX_CANDIDATES = 100;

	/** 本地关键词兜底时选中的表数量上限 */
	public static final int FALLBACK_TABLE_COUNT = 5;

	/** 模型最多可选择的表数量 */
	public static final int MAX_SELECTED_TABLES = 8;

	/** 提示词资源：表选择 */
	public static final String PROMPT_TABLE_SELECT = "sql-table-select.md";

	protected static final String JSON_FENCE = "```";

	private AiClient aiClient;

	private PromptResources promptResources = new PromptResources();

	public AutoTableSelector()
	{
		super();
	}

	public AutoTableSelector(AiClient aiClient)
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
	 * 选择相关表。
	 *
	 * @param provider
	 *            模型配置
	 * @param tables
	 *            数据源全部表
	 * @param requirement
	 *            用户需求
	 * @return 选中的表名，可能为空列表
	 */
	public List<String> select(AiProviderEntity provider, List<SimpleTable> tables, String requirement)
	{
		return select(provider, tables, requirement, null);
	}

	/**
	 * 选择相关表，可结合语义层。
	 *
	 * @param provider
	 *            模型配置
	 * @param tables
	 *            数据源全部表
	 * @param requirement
	 *            用户需求
	 * @param semantics
	 *            语义条目，为{@code null}时不使用
	 * @return 选中的表名，可能为空列表
	 */
	public List<String> select(AiProviderEntity provider, List<SimpleTable> tables, String requirement,
			List<SemanticEntry> semantics)
	{
		List<String> names = new ArrayList<String>(tables.size());

		for (SimpleTable table : tables)
			names.add(table.getName());

		if (names.size() <= AUTO_ALL_MAX_TABLES)
			return names;

		Map<String, String> semanticTexts = buildSemanticTexts(semantics);

		List<SimpleTable> candidates = narrowCandidates(tables, requirement, semanticTexts);

		List<String> selected = selectByModel(provider, candidates, requirement, semanticTexts);

		if (!selected.isEmpty())
			return selected;

		return fallbackByKeyword(candidates, requirement, semanticTexts);
	}

	/**
	 * 按表名组装语义文本，用于关键词匹配与提示词展示。
	 *
	 * @param semantics
	 * @return
	 */
	protected Map<String, String> buildSemanticTexts(List<SemanticEntry> semantics)
	{
		Map<String, String> re = new HashMap<String, String>();

		if (semantics == null)
			return re;

		for (SemanticEntry entry : semantics)
		{
			if (StringUtil.isEmpty(entry.getTableName()))
				continue;

			if (SemanticEntry.TYPE_EXAMPLE.equals(entry.getType()))
				continue;

			StringBuilder sb = new StringBuilder();

			if (!StringUtil.isEmpty(entry.getName()))
				sb.append(" ").append(entry.getName());

			if (!StringUtil.isEmpty(entry.getSynonyms()))
				sb.append(" ").append(entry.getSynonyms());

			if (!StringUtil.isEmpty(entry.getDefinition()))
				sb.append(" ").append(entry.getDefinition());

			if (sb.length() == 0)
				continue;

			String old = re.get(entry.getTableName());
			re.put(entry.getTableName(), (old == null ? "" : old) + sb);
		}

		return re;
	}

	/**
	 * 预筛候选表，避免清单过大。
	 *
	 * @param tables
	 * @param requirement
	 * @param semanticTexts
	 * @return
	 */
	protected List<SimpleTable> narrowCandidates(List<SimpleTable> tables, String requirement,
			Map<String, String> semanticTexts)
	{
		if (tables.size() <= MAX_CANDIDATES)
			return tables;

		List<String> tokens = TextKeywords.extract(requirement);
		List<SimpleTable> matched = matchByTokens(tables, tokens, semanticTexts);

		if (matched.size() >= FALLBACK_TABLE_COUNT)
			return matched.subList(0, Math.min(matched.size(), MAX_CANDIDATES));

		return tables.subList(0, MAX_CANDIDATES);
	}

	protected List<String> selectByModel(AiProviderEntity provider, List<SimpleTable> candidates, String requirement,
			Map<String, String> semanticTexts)
	{
		if (this.aiClient == null || provider == null || candidates.isEmpty())
			return new ArrayList<String>();

		StringBuilder tableList = new StringBuilder();

		for (SimpleTable table : candidates)
		{
			tableList.append("- ").append(table.getName());

			if (!StringUtil.isEmpty(table.getComment()))
				tableList.append("（").append(table.getComment()).append("）");

			String semanticText = (semanticTexts == null ? null : semanticTexts.get(table.getName()));

			if (!StringUtil.isEmpty(semanticText))
				tableList.append(" [").append(semanticText.trim()).append("]");

			tableList.append("\n");
		}

		String userPrompt = "候选表：\n" + tableList + "\n需求：" + requirement;

		AiRequest request = new AiRequest(provider.getBaseUrl(), provider.getApiKey(), provider.getModel(),
				this.promptResources.get(PROMPT_TABLE_SELECT), userPrompt);
		request.setTimeoutSeconds(provider.getTimeout());
		request.setMaxTokens(Math.min(provider.getMaxTokens(), 512));

		String output;

		try
		{
			output = AiClientRetry.complete(this.aiClient, request);
		}
		catch (AiRequestException e)
		{
			return new ArrayList<String>();
		}

		return parseSelected(output, candidates);
	}

	@SuppressWarnings("unchecked")
	protected List<String> parseSelected(String output, List<SimpleTable> candidates)
	{
		String json = stripFence(output);

		Map<String, Object> parsed;

		try
		{
			parsed = JsonSupport.parse(json, Map.class);
		}
		catch (IOException e)
		{
			return new ArrayList<String>();
		}

		if (parsed == null)
			return new ArrayList<String>();

		Object tablesObj = parsed.get("tables");

		if (!(tablesObj instanceof List))
			return new ArrayList<String>();

		Set<String> allowed = new LinkedHashSet<String>();

		for (SimpleTable table : candidates)
			allowed.add(table.getName());

		Set<String> selected = new LinkedHashSet<String>();

		for (Object item : (List<Object>) tablesObj)
		{
			if (item == null)
				continue;

			String name = String.valueOf(item).trim();

			if (allowed.contains(name))
				selected.add(name);

			if (selected.size() >= MAX_SELECTED_TABLES)
				break;
		}

		return new ArrayList<String>(selected);
	}

	protected String stripFence(String output)
	{
		if (output == null)
			throw new AiException("表选择结果为空");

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

		return json;
	}

	/**
	 * 模型选择失败时，按需求关键词本地挑选。
	 *
	 * @param tables
	 * @param requirement
	 * @return
	 */
	protected List<String> fallbackByKeyword(List<SimpleTable> tables, String requirement,
			Map<String, String> semanticTexts)
	{
		List<String> tokens = TextKeywords.extract(requirement);
		List<SimpleTable> matched = matchByTokens(tables, tokens, semanticTexts);

		int count = Math.min(Math.max(matched.size(), 1), FALLBACK_TABLE_COUNT);
		List<String> re = new ArrayList<String>();

		for (int i = 0; i < count && i < matched.size(); i++)
			re.add(matched.get(i).getName());

		return re;
	}

	protected List<SimpleTable> matchByTokens(List<SimpleTable> tables, List<String> tokens,
			Map<String, String> semanticTexts)
	{
		List<ScoredTable> scored = new ArrayList<ScoredTable>();

		if (tokens.isEmpty())
			return new ArrayList<SimpleTable>();

		for (SimpleTable table : tables)
		{
			StringBuilder text = new StringBuilder();
			text.append(table.getName());

			if (table.getComment() != null)
				text.append(" ").append(table.getComment());

			if (semanticTexts != null && semanticTexts.get(table.getName()) != null)
				text.append(" ").append(semanticTexts.get(table.getName()));

			int score = TextKeywords.score(tokens, text.toString());

			if (score > 0)
				scored.add(new ScoredTable(table, score));
		}

		Collections.sort(scored, new Comparator<ScoredTable>()
		{
			@Override
			public int compare(ScoredTable a, ScoredTable b)
			{
				return b.score - a.score;
			}
		});

		List<SimpleTable> re = new ArrayList<SimpleTable>(scored.size());

		for (ScoredTable st : scored)
			re.add(st.table);

		return re;
	}

	protected static class ScoredTable
	{
		final SimpleTable table;

		final int score;

		ScoredTable(SimpleTable table, int score)
		{
			this.table = table;
			this.score = score;
		}
	}
}
