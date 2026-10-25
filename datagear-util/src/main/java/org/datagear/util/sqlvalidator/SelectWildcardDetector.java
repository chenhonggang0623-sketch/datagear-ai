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

package org.datagear.util.sqlvalidator;

import org.datagear.util.StringUtil;

/**
 * SELECT通配符检测器。
 * <p>
 * 检测SQL的SELECT列表中是否包含{@code *}或{@code 表别名.*}，
 * 用于提示用户显式列出字段，从而让数据集输出字段与查询结果保持一致。
 * </p>
 * <p>
 * 字符串、注释、引用标识符内部的内容不参与检测；
 * {@code COUNT(*)}等函数内的{@code *}、{@code A * B}等乘法运算不视为通配符。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class SelectWildcardDetector
{
	/** SELECT关键字 */
	private static final String[] SELECT_END_KEYWORDS = { "FROM", "UNION", "INTERSECT", "EXCEPT", "MINUS", "INTO" };

	public SelectWildcardDetector()
	{
		super();
	}

	/**
	 * 检测SQL的SELECT列表中是否包含通配符。
	 *
	 * @param sql
	 *            允许{@code null}
	 * @return
	 */
	public boolean detect(String sql)
	{
		if (StringUtil.isEmpty(sql))
			return false;

		String simplified = simplify(sql);
		int len = simplified.length();

		for (int i = 0; i < len; i++)
		{
			if (!isWordChar(simplified, i - 1) && regionMatchesIgnoreCase(simplified, i, "SELECT")
					&& !isWordChar(simplified, i + 6))
			{
				if (selectListHasWildcard(simplified, i + 6))
					return true;

				i += 5;
			}
		}

		return false;
	}

	/**
	 * 判断SELECT列表是否包含通配符。
	 *
	 * @param sql
	 * @param offset
	 *            SELECT关键字之后的起始位置
	 * @return
	 */
	protected boolean selectListHasWildcard(String sql, int offset)
	{
		int len = sql.length();
		int depth = 0;
		int itemStart = offset;

		for (int i = offset; i < len; i++)
		{
			char c = sql.charAt(i);

			if (c == '(')
				depth++;
			else if (c == ')')
			{
				if (depth == 0)
					return isWildcardItem(sql, itemStart, i);

				depth--;
			}
			else if (depth == 0)
			{
				if (c == ',')
				{
					if (isWildcardItem(sql, itemStart, i))
						return true;

					itemStart = i + 1;
				}
				else if (isSelectEndKeyword(sql, i))
					return isWildcardItem(sql, itemStart, i);
			}
		}

		return isWildcardItem(sql, itemStart, len);
	}

	/**
	 * 判断单个SELECT列表项是否为通配符。
	 *
	 * @param sql
	 * @param start
	 * @param end
	 * @return
	 */
	protected boolean isWildcardItem(String sql, int start, int end)
	{
		if (start < 0)
			start = 0;
		if (end > sql.length())
			end = sql.length();
		if (start >= end)
			return false;

		String item = sql.substring(start, end).trim();

		item = trimLeadingKeyword(item, "DISTINCTROW");
		item = trimLeadingKeyword(item, "DISTINCT");
		item = trimLeadingKeyword(item, "UNIQUE");
		item = trimLeadingKeyword(item, "ALL");

		if (item.isEmpty())
			return false;

		if ("*".equals(item))
			return true;

		// 表别名.*
		int last = item.length() - 1;
		if (item.charAt(last) == '*')
		{
			int dot = last - 1;
			while (dot >= 0 && isWhitespace(item.charAt(dot)))
				dot--;

			return (dot >= 0 && item.charAt(dot) == '.');
		}

		return false;
	}

	protected String trimLeadingKeyword(String text, String keyword)
	{
		if (!regionMatchesIgnoreCase(text, 0, keyword))
			return text;

		int keywordEnd = keyword.length();

		if (keywordEnd < text.length() && isWordChar(text.charAt(keywordEnd)))
			return text;

		return text.substring(keywordEnd).trim();
	}

	/**
	 * 判断指定位置是否为SELECT列表结束关键字。
	 *
	 * @param sql
	 * @param index
	 * @return
	 */
	protected boolean isSelectEndKeyword(String sql, int index)
	{
		for (String keyword : SELECT_END_KEYWORDS)
		{
			if (regionMatchesIgnoreCase(sql, index, keyword) && !isWordChar(sql, index - 1)
					&& !isWordChar(sql, index + keyword.length()))
				return true;
		}

		return false;
	}

	/**
	 * 删除SQL中的注释、字符串和引用标识符内容。
	 * <p>
	 * 被删除内容替换为空格，以保证字符位置不变。
	 * </p>
	 *
	 * @param sql
	 * @return
	 */
	protected String simplify(String sql)
	{
		int len = sql.length();
		char[] re = sql.toCharArray();

		int i = 0;

		while (i < len)
		{
			char c = sql.charAt(i);

			// 行注释
			if (c == '-' && i + 1 < len && sql.charAt(i + 1) == '-')
			{
				while (i < len && sql.charAt(i) != '\n')
					re[i++] = ' ';
			}
			// 块注释
			else if (c == '/' && i + 1 < len && sql.charAt(i + 1) == '*')
			{
				re[i++] = ' ';
				re[i++] = ' ';

				while (i < len)
				{
					if (sql.charAt(i) == '*' && i + 1 < len && sql.charAt(i + 1) == '/')
					{
						re[i++] = ' ';
						re[i++] = ' ';
						break;
					}

					re[i++] = ' ';
				}
			}
			// 字符串、引用标识符
			else if (c == '\'' || c == '"' || c == '`')
			{
				char quote = c;
				i++;

				while (i < len)
				{
					char cc = sql.charAt(i);

					// 转义引号
					if (cc == quote && i + 1 < len && sql.charAt(i + 1) == quote)
					{
						re[i++] = ' ';
						re[i++] = ' ';
						continue;
					}

					if (cc == quote)
					{
						i++;
						break;
					}

					re[i++] = ' ';
				}
			}
			else
				i++;
		}

		return new String(re);
	}

	protected boolean regionMatchesIgnoreCase(String text, int index, String word)
	{
		if (index < 0 || index + word.length() > text.length())
			return false;

		return text.regionMatches(true, index, word, 0, word.length());
	}

	protected boolean isWordChar(String text, int index)
	{
		if (index < 0 || index >= text.length())
			return false;

		return isWordChar(text.charAt(index));
	}

	protected boolean isWordChar(char c)
	{
		return (Character.isLetterOrDigit(c) || c == '_' || c == '$');
	}

	protected boolean isWhitespace(char c)
	{
		return (c == ' ' || c == '\t' || c == '\r' || c == '\n' || c == '\f');
	}
}
