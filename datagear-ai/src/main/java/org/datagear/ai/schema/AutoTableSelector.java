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
import java.util.Locale;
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

	/** 实际写入提示词的候选表上限，避免提示词过长 */
	public static final int MAX_PROMPT_CANDIDATES = 40;

	/** 列文本召回阶段最多加载元数据的表数量 */
	public static final int MAX_TEXT_RECALL_POOL = 300;

	/** 候选表附带命中列的条数 */
	public static final int MAX_COLUMN_HINTS = 3;

	/** 列匹配文本单表最大字符数 */
	public static final int MAX_TABLE_TEXT_LENGTH = 4000;

	/** 本地关键词兜底时选中的表数量上限 */
	public static final int FALLBACK_TABLE_COUNT = 5;

	/** 模型最多可选择的表数量 */
	public static final int MAX_SELECTED_TABLES = 8;

	/** 提示词资源：表选择 */
	public static final String PROMPT_TABLE_SELECT = "sql-table-select.md";

	protected static final String JSON_FENCE = "```";

	private AiClient aiClient;

	private PromptResources promptResources = new PromptResources();

	private TableTextProvider tableTextProvider;

	private TableTextIndex tableTextIndex;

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

	public TableTextProvider getTableTextProvider()
	{
		return tableTextProvider;
	}

	public void setTableTextProvider(TableTextProvider tableTextProvider)
	{
		this.tableTextProvider = tableTextProvider;
	}

	public TableTextIndex getTableTextIndex()
	{
		return tableTextIndex;
	}

	public void setTableTextIndex(TableTextIndex tableTextIndex)
	{
		this.tableTextIndex = tableTextIndex;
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
		return select(provider, tables, requirement, semantics, this.tableTextProvider);
	}

	/**
	 * 选择相关表，可使用表名、注释、语义层与列文本做召回。
	 *
	 * @param provider
	 *            模型配置
	 * @param tables
	 *            数据源全部表
	 * @param requirement
	 *            用户需求
	 * @param semantics
	 *            语义条目，为{@code null}时不使用
	 * @param textProvider
	 *            表文本提供者，为{@code null}时只用表名与注释
	 * @return 选中的表名，可能为空列表
	 */
	public List<String> select(AiProviderEntity provider, List<SimpleTable> tables, String requirement,
			List<SemanticEntry> semantics, TableTextProvider textProvider)
	{
		return select(provider, tables, requirement, semantics, textProvider, null);
	}

	/**
	 * 选择相关表，可使用全量列索引、表名、注释与语义层做召回。
	 *
	 * @param schemaId
	 *            数据源ID，用于全量索引；为{@code null}时不使用索引
	 */
	public List<String> select(AiProviderEntity provider, List<SimpleTable> tables, String requirement,
			List<SemanticEntry> semantics, TableTextProvider textProvider, String schemaId)
	{
		return selectWithTrace(provider, tables, requirement, semantics, textProvider, schemaId)
				.getSelectedTables();
	}

	/**
	 * 选择相关表，并返回候选与选中表，用于评测召回率。
	 *
	 * @return 不为{@code null}
	 */
	public TableSelectionResult selectWithTrace(AiProviderEntity provider, List<SimpleTable> tables,
			String requirement, List<SemanticEntry> semantics, TableTextProvider textProvider, String schemaId)
	{
		List<String> names = new ArrayList<String>(tables.size());

		for (SimpleTable table : tables)
			names.add(table.getName());

		if (names.size() <= AUTO_ALL_MAX_TABLES)
			return new TableSelectionResult(names, names);

		Map<String, String> semanticTexts = buildSemanticTexts(semantics);

		List<SimpleTable> candidates = narrowCandidates(tables, requirement, semanticTexts, textProvider, schemaId);

		Map<String, String> columnHints = buildColumnHints(candidates, requirement, schemaId);

		List<String> selected = selectByModel(provider, candidates, requirement, semanticTexts, columnHints);

		if (selected.isEmpty())
			selected = fallbackByKeyword(candidates, requirement, semanticTexts, textProvider);

		List<String> candidateNames = new ArrayList<String>(candidates.size());

		for (SimpleTable table : candidates)
			candidateNames.add(table.getName());

		return new TableSelectionResult(candidateNames, selected);
	}

	/**
	 * 为候选表挑选命中需求得分最高的列，附在候选清单里供模型判断。
	 */
	protected Map<String, String> buildColumnHints(List<SimpleTable> candidates, String requirement, String schemaId)
	{
		Map<String, String> re = new HashMap<String, String>();

		if (this.tableTextIndex == null || candidates.isEmpty() || StringUtil.isEmpty(schemaId))
			return re;

		Map<String, List<String>> columns = this.tableTextIndex.getTableColumns(schemaId);

		if (columns == null || columns.isEmpty())
			return re;

		List<String> tokens = TextKeywords.extract(requirement);

		for (SimpleTable table : candidates)
		{
			List<String> tableColumns = columns.get(table.getName());

			if (tableColumns == null || tableColumns.isEmpty())
				continue;

			List<ScoredText> scored = new ArrayList<ScoredText>();

			for (String column : tableColumns)
			{
				int score = TextKeywords.score(tokens, column);

				if (score > 0)
					scored.add(new ScoredText(column, score));
			}

			if (scored.isEmpty())
				continue;

			Collections.sort(scored, new Comparator<ScoredText>()
			{
				@Override
				public int compare(ScoredText a, ScoredText b)
				{
					return b.score - a.score;
				}
			});

			StringBuilder hint = new StringBuilder();

			for (int i = 0; i < scored.size() && i < MAX_COLUMN_HINTS; i++)
			{
				if (i > 0)
					hint.append(", ");

				hint.append(scored.get(i).text);
			}

			re.put(table.getName(), hint.toString());
		}

		return re;
	}

	protected static class ScoredText
	{
		final String text;

		final int score;

		ScoredText(String text, int score)
		{
			this.text = text;
			this.score = score;
		}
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
		return narrowCandidates(tables, requirement, semanticTexts, null);
	}

	/**
	 * 预筛候选表，避免清单过大。
	 * <p>
	 * 按关键词得分排序后截断，命中表始终排在前列；表数量很大时可结合列文本提升召回，
	 * 列文本只对已排序的候选表加载。
	 * </p>
	 *
	 * @param tables
	 * @param requirement
	 * @param semanticTexts
	 * @param textProvider
	 *            列文本提供者，为{@code null}时不使用
	 * @return
	 */
	protected List<SimpleTable> narrowCandidates(List<SimpleTable> tables, String requirement,
			Map<String, String> semanticTexts, TableTextProvider textProvider)
	{
		return narrowCandidates(tables, requirement, semanticTexts, textProvider, null);
	}

	protected List<SimpleTable> narrowCandidates(List<SimpleTable> tables, String requirement,
			Map<String, String> semanticTexts, TableTextProvider textProvider, String schemaId)
	{
		List<String> tokens = TextKeywords.extract(requirement);

		Map<String, String> indexTexts = (this.tableTextIndex == null || StringUtil.isEmpty(schemaId) ? null
				: this.tableTextIndex.getTableTexts(schemaId));

		if (indexTexts != null && !indexTexts.isEmpty())
		{
			// 全量索引可用时，直接按 IDF 加权打分，覆盖表名无关、仅列语义相关的表
			List<SimpleTable> ordered = orderByIdf(tables, tokens, semanticTexts, indexTexts);

			if (ordered.size() > MAX_CANDIDATES)
				return new ArrayList<SimpleTable>(ordered.subList(0, MAX_CANDIDATES));

			return ordered;
		}

		List<SimpleTable> ordered = orderByTokens(tables, tokens, semanticTexts, null);

		boolean useText = (textProvider != null && tables.size() > MAX_CANDIDATES);

		int poolSize = (useText ? Math.min(tables.size(), MAX_TEXT_RECALL_POOL) : MAX_CANDIDATES);

		if (ordered.size() > poolSize)
			ordered = new ArrayList<SimpleTable>(ordered.subList(0, poolSize));

		// 表数量很大时，仅对已预筛的候选表补充列文本，避免全量加载元数据
		if (useText)
		{
			List<String> names = new ArrayList<String>(ordered.size());

			for (SimpleTable table : ordered)
				names.add(table.getName());

			Map<String, String> tableTexts = textProvider.getTableTexts(names);

			if (tableTexts != null && !tableTexts.isEmpty())
				ordered = orderByTokens(ordered, tokens, semanticTexts, tableTexts);
		}

		if (ordered.size() > MAX_CANDIDATES)
			return new ArrayList<SimpleTable>(ordered.subList(0, MAX_CANDIDATES));

		return ordered;
	}

	/**
	 * 按关键词得分排序全部表，得分高的在前，同分保持原始顺序。
	 */
	protected List<SimpleTable> orderByTokens(List<SimpleTable> tables, List<String> tokens,
			Map<String, String> semanticTexts, Map<String, String> tableTexts)
	{
		List<ScoredTable> scored = new ArrayList<ScoredTable>(tables.size());

		for (SimpleTable table : tables)
			scored.add(new ScoredTable(table, scoreTable(table, tokens, semanticTexts, tableTexts)));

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

	/**
	 * 基于全量索引的 IDF 加权排序。
	 * <p>
	 * 高频词（如“金额”“名称”）权重低，稀有词权重高，避免宽表数据源的常见
	 * 噪声词把候选挤满。语义条目文本一并参与打分。
	 * </p>
	 */
	protected List<SimpleTable> orderByIdf(List<SimpleTable> tables, List<String> tokens,
			Map<String, String> semanticTexts, Map<String, String> indexTexts)
	{
		if (tokens.isEmpty())
			return tables;

		int docCount = Math.max(indexTexts.size(), 1);
		Map<String, Integer> documentFrequencies = new HashMap<String, Integer>();

		for (String text : indexTexts.values())
		{
			String lower = text.toLowerCase(Locale.ROOT);

			for (String token : tokens)
			{
				if (lower.contains(token))
					documentFrequencies.merge(token, 1, Integer::sum);
			}
		}

		List<ScoredTable> scored = new ArrayList<ScoredTable>(tables.size());

		for (SimpleTable table : tables)
		{
			String text = indexTexts.get(table.getName());

			if (StringUtil.isEmpty(text))
			{
				text = table.getName() + " " + (table.getComment() == null ? "" : table.getComment());
			}

			String semanticText = (semanticTexts == null ? null : semanticTexts.get(table.getName()));

			if (!StringUtil.isEmpty(semanticText))
				text = text + " " + semanticText;

			String lower = text.toLowerCase(Locale.ROOT);
			double score = 0;

			for (String token : tokens)
			{
				if (!lower.contains(token))
					continue;

				int frequency = documentFrequencies.getOrDefault(token, 0);
				score += Math.log(1.0 + (double) docCount / (1.0 + frequency));
			}

			scored.add(new ScoredTable(table, (int) Math.round(score * 1000)));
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

	protected int scoreTable(SimpleTable table, List<String> tokens, Map<String, String> semanticTexts,
			Map<String, String> tableTexts)
	{
		if (tokens.isEmpty())
			return 0;

		StringBuilder text = new StringBuilder();
		text.append(table.getName());

		if (table.getComment() != null)
			text.append(" ").append(table.getComment());

		if (semanticTexts != null && semanticTexts.get(table.getName()) != null)
			text.append(" ").append(semanticTexts.get(table.getName()));

		if (tableTexts != null)
		{
			String extra = tableTexts.get(table.getName());

			if (!StringUtil.isEmpty(extra))
			{
				if (extra.length() > MAX_TABLE_TEXT_LENGTH)
					extra = extra.substring(0, MAX_TABLE_TEXT_LENGTH);

				text.append(" ").append(extra);
			}
		}

		return TextKeywords.score(tokens, text.toString());
	}

	protected List<String> selectByModel(AiProviderEntity provider, List<SimpleTable> candidates, String requirement,
			Map<String, String> semanticTexts)
	{
		return selectByModel(provider, candidates, requirement, semanticTexts, null);
	}

	protected List<String> selectByModel(AiProviderEntity provider, List<SimpleTable> candidates, String requirement,
			Map<String, String> semanticTexts, Map<String, String> columnHints)
	{
		if (this.aiClient == null || provider == null || candidates.isEmpty())
			return new ArrayList<String>();

		StringBuilder tableList = new StringBuilder();

		int promptSize = Math.min(candidates.size(), MAX_PROMPT_CANDIDATES);

		for (int i = 0; i < promptSize; i++)
		{
			SimpleTable table = candidates.get(i);

			tableList.append("- ").append(table.getName());

			if (!StringUtil.isEmpty(table.getComment()))
				tableList.append("（").append(table.getComment()).append("）");

			if (columnHints != null)
			{
				String hint = columnHints.get(table.getName());

				if (!StringUtil.isEmpty(hint))
					tableList.append(" 列：").append(hint);
			}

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
		return fallbackByKeyword(tables, requirement, semanticTexts, null);
	}

	protected List<String> fallbackByKeyword(List<SimpleTable> tables, String requirement,
			Map<String, String> semanticTexts, TableTextProvider textProvider)
	{
		List<String> tokens = TextKeywords.extract(requirement);

		Map<String, String> tableTexts = null;

		if (textProvider != null && !tables.isEmpty())
		{
			List<String> names = new ArrayList<String>(tables.size());

			for (SimpleTable table : tables)
				names.add(table.getName());

			tableTexts = textProvider.getTableTexts(names);
		}

		List<SimpleTable> ordered = orderByTokens(tables, tokens, semanticTexts, tableTexts);

		List<String> re = new ArrayList<String>();

		for (SimpleTable table : ordered)
		{
			if (re.size() >= FALLBACK_TABLE_COUNT)
				break;

			if (scoreTable(table, tokens, semanticTexts, tableTexts) > 0)
				re.add(table.getName());
		}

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
