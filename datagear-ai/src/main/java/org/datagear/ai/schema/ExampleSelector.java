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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.datagear.util.StringUtil;

/**
 * 示例对选择器。
 * <p>
 * 按关键词重合度挑选与当前需求最接近的问题-SQL示例，避免提示词膨胀。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class ExampleSelector
{
	/** 最多选取的示例数量 */
	public static final int MAX_EXAMPLES = 3;

	/** 示例SQL最大字符数，超出的示例不参与提示词 */
	public static final int MAX_EXAMPLE_SQL_LENGTH = 3000;

	/**
	 * 选择示例。
	 *
	 * @param requirement
	 * @param semantics
	 * @return 无匹配时返回空列表
	 */
	public List<SemanticEntry> select(String requirement, List<SemanticEntry> semantics)
	{
		List<SemanticEntry> re = new ArrayList<SemanticEntry>();

		if (StringUtil.isEmpty(requirement) || semantics == null || semantics.isEmpty())
			return re;

		List<String> tokens = TextKeywords.extract(requirement);

		if (tokens.isEmpty())
			return re;

		List<Scored> scored = new ArrayList<Scored>();

		for (SemanticEntry entry : semantics)
		{
			if (!SemanticEntry.TYPE_EXAMPLE.equals(entry.getType()))
				continue;

			if (StringUtil.isEmpty(entry.getExampleQuestion()) || StringUtil.isEmpty(entry.getExampleSql()))
				continue;

			if (entry.getExampleSql().length() > MAX_EXAMPLE_SQL_LENGTH)
				continue;

			int score = TextKeywords.score(tokens, entry.getExampleQuestion()) * 2;

			if (!StringUtil.isEmpty(entry.getDefinition()))
				score += TextKeywords.score(tokens, entry.getDefinition());

			if (!StringUtil.isEmpty(entry.getSynonyms()))
				score += TextKeywords.score(tokens, entry.getSynonyms());

			if (!StringUtil.isEmpty(entry.getName()))
				score += TextKeywords.score(tokens, entry.getName());

			if (score > 0)
				scored.add(new Scored(entry, score));
		}

		Collections.sort(scored, new Comparator<Scored>()
		{
			@Override
			public int compare(Scored a, Scored b)
			{
				return b.score - a.score;
			}
		});

		for (int i = 0; i < scored.size() && i < MAX_EXAMPLES; i++)
			re.add(scored.get(i).entry);

		return re;
	}

	protected static class Scored
	{
		final SemanticEntry entry;

		final int score;

		Scored(SemanticEntry entry, int score)
		{
			this.entry = entry;
			this.score = score;
		}
	}
}
