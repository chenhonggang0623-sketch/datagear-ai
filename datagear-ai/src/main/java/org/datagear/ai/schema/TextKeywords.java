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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.datagear.util.StringUtil;

/**
 * 文本关键词工具。
 * <p>
 * 用于示例召回与表预筛。中文按二元组切分，英文与数字按单词切分，不引入分词组件。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public final class TextKeywords
{
	/** 关键词最小长度 */
	public static final int MIN_TOKEN_LENGTH = 2;

	private TextKeywords()
	{
		super();
	}

	/**
	 * 提取文本关键词。
	 *
	 * @param text
	 * @return
	 */
	public static List<String> extract(String text)
	{
		List<String> re = new ArrayList<String>();

		if (StringUtil.isEmpty(text))
			return re;

		Set<String> tokens = new LinkedHashSet<String>();

		StringBuilder latin = new StringBuilder();
		StringBuilder cjk = new StringBuilder();

		for (int i = 0; i < text.length(); i++)
		{
			char c = text.charAt(i);

			if (isCjk(c))
			{
				flushLatin(latin, tokens);
				cjk.append(c);
			}
			else if (Character.isLetterOrDigit(c))
			{
				flushCjk(cjk, tokens);
				latin.append(c);
			}
			else
			{
				flushLatin(latin, tokens);
				flushCjk(cjk, tokens);
			}
		}

		flushLatin(latin, tokens);
		flushCjk(cjk, tokens);

		re.addAll(tokens);

		return re;
	}

	/**
	 * 计算查询词在目标文本中的命中的关键词数量。
	 *
	 * @param queryTokens
	 * @param target
	 * @return
	 */
	public static int score(List<String> queryTokens, String target)
	{
		if (queryTokens == null || queryTokens.isEmpty() || StringUtil.isEmpty(target))
			return 0;

		String lowerTarget = target.toLowerCase(Locale.ROOT);
		int score = 0;

		for (String token : queryTokens)
		{
			if (lowerTarget.contains(token))
				score++;
		}

		return score;
	}

	protected static void flushLatin(StringBuilder latin, Set<String> tokens)
	{
		if (latin.length() >= MIN_TOKEN_LENGTH)
			tokens.add(latin.toString().toLowerCase(Locale.ROOT));

		latin.setLength(0);
	}

	protected static void flushCjk(StringBuilder cjk, Set<String> tokens)
	{
		if (cjk.length() == 1)
			tokens.add(cjk.toString());
		else
		{
			for (int i = 0; i + 1 < cjk.length(); i++)
				tokens.add(cjk.substring(i, i + 2));
		}

		cjk.setLength(0);
	}

	protected static boolean isCjk(char c)
	{
		return Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN;
	}
}
