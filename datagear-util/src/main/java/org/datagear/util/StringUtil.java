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

package org.datagear.util;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringTokenizer;

/**
 * 字符串工具类。
 * 
 * @author datagear@163.com
 *
 */
public class StringUtil
{
	private StringUtil()
	{
		throw new UnsupportedOperationException();
	}

	/**
	 * 字符串是否为{@code null}、空格串。
	 * 
	 * @param s
	 * @return
	 */
	public static boolean isBlank(String s)
	{
		if (s == null)
			return true;

		int len = s.length();

		if (len == 0)
			return true;

		for (int i = 0; i < len; i++)
		{
			if (!Character.isWhitespace(s.charAt(i)))
				return false;
		}

		return true;
	}

	/**
	 * 字符串是否不为{@code null}、空格串。
	 * 
	 * @param s
	 * @return
	 */
	public static boolean isNotBlank(String s)
	{
		return !isBlank(s);
	}

	/**
	 * 字符串数组是否全部为{@code null}、空格串。
	 * <p>
	 * 数组为{@code null}、空，或者所有元素为{@code null}、空格串时返回{@code true}；否则返回{@code false}。
	 * </p>
	 * 
	 * @param values
	 * @return
	 */
	public static boolean isAllBlank(String... values)
	{
		if (values == null || values.length == 0)
			return true;

		for (String value : values)
		{
			if (!isBlank(value))
				return false;
		}

		return true;
	}

	/**
	 * 返回第一个非{@code null}且非空格串的值。
	 * <p>
	 * 如果{@code values}为{@code null}、空，或者所有元素均为{@code null}、空格串，则返回{@code null}。
	 * </p>
	 * 
	 * @param values
	 * @return
	 */
	public static String firstNonBlank(String... values)
	{
		if (values == null || values.length == 0)
			return null;

		for (String value : values)
		{
			if (!isBlank(value))
				return value;
		}

		return null;
	}

	/**
	 * 删除字符串中的所有空白字符。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @return
	 */
	public static String removeWhitespace(String s)
	{
		if (s == null)
			return null;

		int len = s.length();

		if (len == 0)
			return s;

		StringBuilder sb = new StringBuilder(len);

		for (int i = 0; i < len; i++)
		{
			char c = s.charAt(i);

			if (!Character.isWhitespace(c))
				sb.append(c);
		}

		return sb.toString();
	}

	/**
	 * 字符串是否包含空白字符。
	 * <p>
	 * 如果{@code s}为{@code null}、空串，返回{@code false}；否则，只要包含任意空白字符即返回{@code true}。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @return
	 */
	public static boolean containsWhitespace(String s)
	{
		if (s == null || s.isEmpty())
			return false;

		int len = s.length();

		for (int i = 0; i < len; i++)
		{
			if (Character.isWhitespace(s.charAt(i)))
				return true;
		}

		return false;
	}

	/**
	 * 字符串是否为{@code null}、空。
	 * 
	 * @param s
	 * @return
	 */
	public static boolean isEmpty(String s)
	{
		return (s == null || s.isEmpty());
	}

	/**
	 * 数组是否为{@code null}、空。
	 * 
	 * @param obj
	 * @return
	 */
	public static boolean isEmpty(Object[] obj)
	{
		return (obj == null || obj.length == 0);
	}

	/**
	 * 集合是否为{@code null}、空。
	 * 
	 * @param obj
	 * @return
	 */
	public static boolean isEmpty(Collection<?> obj)
	{
		return (obj == null || obj.isEmpty());
	}

	/**
	 * 映射表是否为{@code null}、空。
	 * 
	 * @param obj
	 * @return
	 */
	public static boolean isEmpty(Map<?, ?> obj)
	{
		return (obj == null || obj.isEmpty());
	}

	/**
	 * 判断对象、字符串、数组、集合、Map是否为{@code null}、空、空元素。
	 * 
	 * @param obj
	 * @return
	 */
	public static boolean isEmpty(Object obj)
	{
		if (obj == null)
		{
			return true;
		}
		else if (obj instanceof String)
		{
			return isEmpty((String) obj);
		}
		else if (obj instanceof Object[])
		{
			return isEmpty((Object[]) obj);
		}
		else if (obj instanceof Collection<?>)
		{
			return isEmpty((Collection<?>) obj);
		}
		else if (obj instanceof Map<?, ?>)
		{
			return isEmpty((Map<?, ?>) obj);
		}
		else
			return false;
	}

	/**
	 * 判断两个对象是否相等。
	 * 
	 * @param a
	 *            允许为{@code null}
	 * @param b
	 *            允许为{@code null}
	 * @return
	 */
	public static boolean isEquals(Object a, Object b)
	{
		if (a == null)
			return (b == null);
		else
			return a.equals(b);
	}

	/**
	 * 统计字符串中的单词数。
	 * <p>
	 * 按空白字符分词统计，{@code s}为{@code null}或全空白时返回{@code 0}。
	 * </p>
	 * 
	 * @param s
	 *            允许为{@code null}
	 * @return
	 */
	public static int countWords(String s)
	{
		if (isBlank(s))
			return 0;

		return new StringTokenizer(s).countTokens();
	}

	/**
	 * 统计字符串中指定标记的非重叠出现次数。
	 * <p>
	 * 如果{@code source}、{@code token}为{@code null}，或者{@code token}为空串，返回{@code 0}。
	 * </p>
	 * 
	 * @param source
	 *            允许为{@code null}
	 * @param token
	 *            允许为{@code null}
	 * @return
	 */
	public static int countMatches(String source, String token)
	{
		if (source == null || token == null || token.isEmpty())
			return 0;

		int count = 0;
		int index = 0;

		while ((index = source.indexOf(token, index)) >= 0)
		{
			count++;
			index += token.length();
		}

		return count;
	}

	/**
	 * 统计字符串中指定字符的出现次数。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code 0}。
	 * </p>
	 * 
	 * @param s
	 *            允许为{@code null}
	 * @param c
	 * @return
	 */
	public static int countChar(String s, char c)
	{
		if (s == null)
			return 0;

		int count = 0;

		for (int i = 0; i < s.length(); i++)
		{
			if (s.charAt(i) == c)
				count++;
		}

		return count;
	}

	/**
	 * 判断字符串是否包含指定标记，忽略大小写。
	 * <p>
	 * 如果{@code s}、{@code token}为{@code null}，返回{@code false}。
	 * </p>
	 * 
	 * @param s
	 *            允许为{@code null}
	 * @param token
	 *            允许为{@code null}
	 * @return
	 */
	public static boolean containsIgnoreCase(String s, String token)
	{
		if (s == null || token == null)
			return false;

		return s.toLowerCase(Locale.ROOT).contains(token.toLowerCase(Locale.ROOT));
	}

	/**
	 * 在字符串中查找指定标记的索引，忽略大小写，从{@code fromIndex}处开始查找。
	 * <p>
	 * 如果{@code s}、{@code token}为{@code null}，返回{@code -1}；如果{@code fromIndex}小于{@code 0}，
	 * 则按{@code 0}处理。
	 * </p>
	 * 
	 * @param s
	 *            允许为{@code null}
	 * @param token
	 *            允许为{@code null}
	 * @param fromIndex
	 *            起始索引
	 * @return 索引，{@code -1}表示未找到
	 */
	public static int indexOfIgnoreCase(String s, String token, int fromIndex)
	{
		if (s == null || token == null)
			return -1;

		if (fromIndex < 0)
			fromIndex = 0;

		int sLen = s.length();
		int tokenLen = token.length();

		if (tokenLen == 0)
			return (fromIndex > sLen ? sLen : fromIndex);

		int max = sLen - tokenLen;

		for (int i = fromIndex; i <= max; i++)
		{
			if (s.regionMatches(true, i, token, 0, tokenLen))
				return i;
		}

		return -1;
	}

	/**
	 * 字符串是否为数字。
	 * <p>
	 * {@code null}、空串、非数字内容将返回{@code false}，纯数字（可带正负号）将返回{@code true}。
	 * </p>
	 * 
	 * @param s
	 * @return
	 */
	public static boolean isNumeric(String s)
	{
		if (isEmpty(s))
			return false;

		int len = s.length();
		int start = 0;
		char first = s.charAt(0);

		if (first == '+' || first == '-')
			start = 1;

		if (start >= len)
			return false;

		for (int i = start; i < len; i++)
		{
			if (!Character.isDigit(s.charAt(i)))
				return false;
		}

		return true;
	}

	/**
	 * 字符串是否全部为字母。
	 * <p>
	 * {@code null}、空串将返回{@code false}，全部为字母返回{@code true}，含其它字符返回{@code false}。
	 * </p>
	 * 
	 * @param s
	 * @return
	 */
	public static boolean isAlpha(String s)
	{
		if (isEmpty(s))
			return false;

		int len = s.length();

		for (int i = 0; i < len; i++)
		{
			if (!Character.isLetter(s.charAt(i)))
				return false;
		}

		return true;
	}

	/**
	 * 字符串是否全部为大写字母。
	 * <p>
	 * {@code null}、空串将返回{@code false}，全部字母为大写返回{@code true}。
	 * </p>
	 * 
	 * @param s
	 * @return
	 */
	public static boolean isUpperCase(String s)
	{
		if (isEmpty(s))
			return false;

		boolean hasLetter = false;

		for (int i = 0; i < s.length(); i++)
		{
			char c = s.charAt(i);

			if (Character.isLetter(c))
			{
				if (!Character.isUpperCase(c))
					return false;

				hasLetter = true;
			}
		}

		return hasLetter;
	}

	/**
	 * 简单拆分字符串，空片段将被忽略。
	 * 
	 * @param text
	 *            允许{@code null}
	 * @param splitter
	 * @param trim
	 * @return
	 */
	public static String[] split(String text, String splitter, boolean trim)
	{
		List<String> re = splitOfList(text, splitter, trim);
		return re.toArray(new String[re.size()]);
	}

	/**
	 * 拆分字符串，空片段将被忽略，并删除元素两边的空格。
	 * <p>
	 * 如果{@code s}为{@code null}，返回空列表。
	 * </p>
	 * 
	 * @param str
	 * @param splitter
	 * @return
	 */
	public static List<String> splitWithTrim(String str, String splitter)
	{
		return splitOfList(str, splitter, true);
	}

	protected static List<String> splitOfList(String text, String splitter, boolean trim)
	{
		if (isEmpty(text))
			return Collections.emptyList();

		StringTokenizer st = new StringTokenizer(text, splitter);
		List<String> tokens = new ArrayList<>();

		while (st.hasMoreTokens())
		{
			String token = st.nextToken();
			if (trim)
				token = token.trim();

			// 忽略空片段
			if (!token.isEmpty())
			{
				tokens.add(token);
			}
		}

		return tokens;
	}

	/**
	 * 分隔字符串同时处理'\'转义，空片段将被忽略。
	 * <p>
	 * 如果{@code s}为{@code null}、{@code ""}，返回空列表。
	 * </p>
	 * 
	 * @param str
	 *            允许{@code null}
	 * @param splitter
	 *            分隔符
	 * @param trim
	 *            是否删除片段首尾空格
	 * @return
	 */
	public static List<String> splitWithEscape(String str, char splitter, boolean trim)
	{
		if (splitter == '\\')
			throw new IllegalArgumentException("Splitter must not be '\\'");

		if (isEmpty(str))
			return Collections.emptyList();

		List<String> re = new ArrayList<>();

		char[] cs = str.toCharArray();
		StringBuilder segment = new StringBuilder();
		boolean escapeMode = false;

		for (int i = 0; i < cs.length; i++)
		{
			char c = cs[i];

			if (escapeMode)
			{
				segment.append(c);
				escapeMode = false;
			}
			else if (c == '\\')
			{
				escapeMode = true;
			}
			else if (c == splitter)
			{
				String sv = segment.toString();
				if (trim)
					sv = sv.trim();

				if (!sv.isEmpty())
					re.add(sv);

				segment.setLength(0);
			}
			else
			{
				segment.append(c);
			}
		}

		String sv = segment.toString();
		if (trim)
			sv = sv.trim();

		if (!sv.isEmpty())
			re.add(sv);

		return re;
	}

	/**
	 * 重复字符串。
	 * <p>
	 * 如果{@code s}为{@code null}，或者{@code times}小于等于{@code 0}，返回空串。
	 * </p>
	 * 
	 * @param s
	 *            允许为{@code null}
	 * @param times
	 *            重复次数
	 * @return
	 */
	public static String repeat(String s, int times)
	{
		if (s == null || times <= 0)
			return "";

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < times; i++)
			sb.append(s);

		return sb.toString();
	}

	/**
	 * 重复字符串并以指定分隔符连接。
	 * <p>
	 * 如果{@code s}为{@code null}，或者{@code times}小于等于{@code 0}，返回空串；
	 * 如果{@code sep}为{@code null}，按空串处理。
	 * </p>
	 * 
	 * @param s
	 *            允许为{@code null}
	 * @param times
	 *            重复次数
	 * @param sep
	 *            分隔符，允许为{@code null}
	 * @return
	 */
	public static String repeatWithSeparator(String s, int times, String sep)
	{
		if (s == null || times <= 0)
			return "";

		if (sep == null)
			sep = "";

		StringBuilder sb = new StringBuilder();

		for (int i = 0; i < times; i++)
		{
			if (i > 0)
				sb.append(sep);

			sb.append(s);
		}

		return sb.toString();
	}

	/**
	 * 将文本数组以分隔符合并为一个字符串。
	 * 
	 * @param text
	 * @param splitter
	 * @return
	 */
	public static String concat(String[] texts, String splitter)
	{
		if (texts == null)
			return "";

		StringBuilder sb = new StringBuilder();

		for (int i = 0; i < texts.length; i++)
		{
			if (i > 0)
				sb.append(splitter);

			sb.append(texts[i]);
		}

		return sb.toString();
	}

	/**
	 * 将文本数组以分隔符合并为一个字符串。
	 * <p>
	 * 如果{@code parts}为{@code null}、空数组，返回空串；数组中的{@code null}元素按空串处理；
	 * 如果{@code separator}为{@code null}，按空串处理。
	 * </p>
	 * 
	 * @param parts
	 *            允许{@code null}
	 * @param separator
	 *            允许{@code null}
	 * @return
	 */
	public static String join(String[] parts, String separator)
	{
		if (parts == null || parts.length == 0)
			return "";

		if (separator == null)
			separator = "";

		StringBuilder sb = new StringBuilder();

		for (int i = 0; i < parts.length; i++)
		{
			if (i > 0)
				sb.append(separator);

			if (parts[i] != null)
				sb.append(parts[i]);
		}

		return sb.toString();
	}

	/**
	 * 将字符串第一个字符转为小写。
	 * 
	 * @param s
	 * @return
	 */
	public static String firstLowerCase(String s)
	{
		if (s == null || s.isEmpty())
			return s;

		StringBuilder sb = new StringBuilder(s.length());

		for (int i = 0; i < s.length(); i++)
		{
			char c = s.charAt(i);

			if (i == 0)
				sb.append(Character.toLowerCase(c));
			else
				sb.append(c);
		}

		return sb.toString();
	}

	/**
	 * 将字符串第一个字符转为大写。
	 * 
	 * @param s
	 * @return
	 */
	public static String firstUpperCase(String s)
	{
		if (s == null || s.isEmpty())
			return s;

		StringBuilder sb = new StringBuilder(s.length());

		for (int i = 0; i < s.length(); i++)
		{
			char c = s.charAt(i);

			if (i == 0)
				sb.append(Character.toUpperCase(c));
			else
				sb.append(c);
		}

		return sb.toString();
	}

	/**
	 * 将字符串首字母转为大写，其余字符不变。
	 * <p>
	 * 如果{@code str}为{@code null}、空串，则原样返回。
	 * </p>
	 * 
	 * @param str
	 * @return
	 */
	public static String capitalize(String str)
	{
		if (str == null || str.isEmpty())
			return str;

		int first = str.codePointAt(0);
		int upper = Character.toUpperCase(first);

		if (upper == first)
			return str;

		StringBuilder sb = new StringBuilder(str.length());
		sb.appendCodePoint(upper);
		sb.append(str, Character.charCount(first), str.length());
		return sb.toString();
	}

	/**
	 * 规范化空白字符。
	 * <p>
	 * 把连续空白折叠为单个空格并去掉首尾空白，如果{@code s}为{@code null}，返回{@code null}。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @return
	 */
	public static String normalizeSpace(String s)
	{
		if (s == null)
			return null;

		int len = s.length();

		if (len == 0)
			return s;

		StringBuilder sb = new StringBuilder(len);
		boolean inWhitespace = false;
		boolean hasContent = false;

		for (int i = 0; i < len; i++)
		{
			char c = s.charAt(i);

			if (Character.isWhitespace(c))
			{
				if (hasContent)
					inWhitespace = true;
			}
			else
			{
				if (inWhitespace)
				{
					sb.append(' ');
					inWhitespace = false;
				}

				sb.append(c);
				hasContent = true;
			}
		}

		return sb.toString();
	}

	/**
	 * 反转字符串。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；处理时不会拆分代理对。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @return
	 */
	public static String reverse(String s)
	{
		if (s == null)
			return null;

		int len = s.length();

		if (len <= 1)
			return s;

		StringBuilder sb = new StringBuilder(len);

		for (int i = len; i > 0;)
		{
			int codePoint = s.codePointBefore(i);
			sb.appendCodePoint(codePoint);
			i -= Character.charCount(codePoint);
		}

		return sb.toString();
	}

	/**
	 * 返回两个字符串的公共前缀。
	 * <p>
	 * 如果任一参数为{@code null}，返回空串。比较时区分大小写。
	 * </p>
	 * 
	 * @param a
	 *            允许为{@code null}
	 * @param b
	 *            允许为{@code null}
	 * @return 公共前缀，可能为空串
	 */
	public static String commonPrefix(String a, String b)
	{
		if (a == null || b == null)
			return "";

		int len = Math.min(a.length(), b.length());
		int i = 0;

		for (; i < len; i++)
		{
			if (a.charAt(i) != b.charAt(i))
				break;
		}

		return a.substring(0, i);
	}

	/**
	 * 字符串是否为回文。
	 * <p>
	 * 判断时忽略大小写与非字母数字字符；{@code null}、空串，以及不含任何字母数字字符的字符串，都返回{@code false}。
	 * </p>
	 *
	 * @param s
	 *            允许为{@code null}
	 * @return
	 */
	public static boolean isPalindrome(String s)
	{
		if (isEmpty(s))
			return false;

		int start = 0;
		int end = s.length() - 1;
		int letterOrDigitCount = 0;

		while (start <= end)
		{
			char c1 = s.charAt(start);

			if (!Character.isLetterOrDigit(c1))
			{
				start++;
				continue;
			}

			char c2 = s.charAt(end);

			if (!Character.isLetterOrDigit(c2))
			{
				end--;
				continue;
			}

			letterOrDigitCount++;

			if (Character.toLowerCase(c1) != Character.toLowerCase(c2))
				return false;

			start++;
			end--;
		}

		return letterOrDigitCount > 0;
	}

	/**
	 * 转义JSON字符串。
	 * <p>
	 * 转义双引号、反斜杠与控制字符（{@code \n}、{@code \t}、{@code \r}）。
	 * </p>
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}。
	 * </p>
	 * 
	 * @param s
	 * @return
	 */
	public static String escapeJson(String s)
	{
		if (s == null)
			return null;

		int len = s.length();

		if (len == 0)
			return s;

		StringBuilder sb = new StringBuilder(len);

		for (int i = 0; i < len; i++)
		{
			char c = s.charAt(i);

			switch (c)
			{
				case '"':
				{
					sb.append("\\\"");
					break;
				}
				case '\\':
				{
					sb.append("\\\\");
					break;
				}
				case '\n':
				{
					sb.append("\\n");
					break;
				}
				case '\t':
				{
					sb.append("\\t");
					break;
				}
				case '\r':
				{
					sb.append("\\r");
					break;
				}
				default:
				{
					sb.append(c);
				}
			}
		}

		return sb.toString();
	}

	/**
	 * 转义HTML字符串。
	 * 
	 * @param s
	 * @return
	 */
	public static String escapeHtml(String s)
	{
		if (s == null || s.isEmpty())
			return s;

		StringBuilder sb = new StringBuilder(s.length());

		char[] cs = s.toCharArray();

		for (int i=0; i<cs.length; i++)
		{
			char c = cs[i];
			
			switch(c)
			{
				case '<':
				{
					sb.append("&lt;");
					break;
				}
				case '>':
				{
					sb.append("&gt;");
					break;
				}
				case '"':
				{
					sb.append("&quot;");
					break;
				}
				case '\'':
				{
					sb.append("&#39;");
					break;
				}
				case '&':
				{
					sb.append("&amp;");
					break;
				}
				default:
				{
					sb.append(c);
				}
			}
		}

		return sb.toString();
	}

	/**
	 * 转换为JavaScript字符串，首尾将添加双引号。
	 * 
	 * @param s
	 * @return
	 */
	public static String toJavaScriptString(String s)
	{
		return toJavaScriptString(s, true);
	}

	/**
	 * 转换为JavaScript字符串。
	 * 
	 * @param s
	 * @param quote
	 *            是否首位添加双引号
	 * @return
	 */
	public static String toJavaScriptString(String s, boolean quote)
	{
		if (s == null)
			return "null";

		StringBuilder sb = new StringBuilder(s.length());

		if (quote)
			sb.append("\"");

		char[] cs = s.toCharArray();

		for (int i=0; i<cs.length; i++)
		{
			char c = cs[i];
			
			switch(c)
			{
				case '\\':
				{
					sb.append("\\\\");
					break;
				}
				case '\'':
				{
					sb.append("\\\'");
					break;
				}
				case '"':
				{
					sb.append("\\\"");
					break;
				}
				case '\t':
				{
					sb.append("\\\t");
					break;
				}
				case '\n':
				{
					sb.append("\\\n");
					break;
				}
				case '\r':
				{
					sb.append("\\\r");
					break;
				}
				default:
				{
					sb.append(c);
				}
			}
		}

		if (quote)
			sb.append("\"");

		return sb.toString();
	}

	/**
	 * 在数组中查找元素索引。
	 * 
	 * @param array
	 *            数组，允许为{@code null}
	 * @param element
	 *            查找元素，允许为{@code null}
	 * @return 数组索引，{@code -1}表示未找到
	 */
	public static int search(Object[] array, Object element)
	{
		if (array == null)
			return -1;

		for (int i = 0; i < array.length; i++)
		{
			if (element == null)
			{
				if (array[i] == null)
					return i;
			}
			else if (element.equals(array[i]))
				return i;
		}

		return -1;
	}

	/**
	 * 脱敏处理字符串，生成类似{@code "abc****def"}的字符串。
	 * 
	 * @param str
	 *            允许{@code null}
	 * @param prefixCount
	 * @param suffixCount
	 * @param maskCount
	 * @return
	 */
	public static String mask(String str, int prefixCount, int suffixCount, int maskCount)
	{
		prefixCount = (prefixCount < 0 ? 0 : prefixCount);
		suffixCount = (suffixCount < 0 ? 0 : suffixCount);
		maskCount = (maskCount < 0 ? 0 : maskCount);

		String prefix = "", suffix = "";

		int len = (str == null ? 0 : str.length());

		if (prefixCount == 0 || len == 0)
			prefix = "";
		else if (len > prefixCount)
			prefix = str.substring(0, prefixCount);
		else
			prefix = str;

		if (suffixCount == 0 || len == 0)
			suffix = "";
		else if (len >= (prefixCount + suffixCount))
			suffix = str.substring(len - suffixCount);
		else if (len > prefixCount)
			suffix = str.substring(prefixCount);
		else
			suffix = "";

		StringBuilder sb = new StringBuilder(prefix);
		for (int i = 0; i < maskCount; i++)
			sb.append("*");
		sb.append(suffix);

		return sb.toString();
	}

	/**
	 * 脱敏处理邮箱字符串中的用户名部分（{@linkplain '@'}之前），生成类似{@code "abc****def"}的字符串。
	 * 
	 * @param email
	 *            允许{@code null}
	 * @param prefixCount
	 * @param suffixCount
	 * @param maskCount
	 * @return
	 */
	public static String maskEmail(String email, int prefixCount, int suffixCount, int maskCount)
	{
		if (email == null)
			return mask(email, prefixCount, suffixCount, maskCount);

		String prefix = email;
		String suffix = "";
		
		int idx = email.indexOf('@');
		if(idx > 0)
		{
			prefix = email.substring(0, idx);
			suffix = email.substring(idx);
		}

		prefix = mask(prefix, prefixCount, suffixCount, maskCount);

		return prefix + suffix;
	}

	/**
	 * 脱敏处理JDBC URL字符串。
	 * 
	 * @param url
	 *            允许{@code null}
	 * @param prefixCount
	 * @param suffixCount
	 * @param maskCount
	 * @return
	 */
	public static String maskJdbcUrl(String url, int prefixCount, int suffixCount, int maskCount)
	{
		if (url == null)
			return mask(url, prefixCount, suffixCount, maskCount);

		String prefix = "";
		String suffix = url;

		// JDBC规范格式：jdbc:<subprotocol>:<subname>
		// 这里仅对<subname>脱敏处理

		int idx = url.indexOf(':');

		if (idx > 0)
		{
			int idx2 = url.indexOf(':', idx + 1);

			if (idx2 > idx)
				idx = idx2;
		}

		if (idx > 0 && idx < url.length())
		{
			prefix = url.substring(0, idx + 1);
			suffix = url.substring(idx + 1);
		}

		suffix = mask(suffix, prefixCount, suffixCount, maskCount);

		return prefix + suffix;
	}

	/**
	 * 解码URL。
	 * 
	 * @param url
	 *            允许{@code null}
	 * @param encoding
	 * @return
	 * @throws UnsupportedEncodingException
	 */
	public static String decodeURL(String url, String encoding) throws UnsupportedEncodingException
	{
		if (url == null)
			return null;

		return URLDecoder.decode(url, encoding);
	}

	/**
	 * 解码URL。
	 * <p>
	 * 此方法内部出现的{@linkplain UnsupportedEncodingException}异常将被包裹为{@linkplain UnsupportedOperationException}。
	 * </p>
	 * 
	 * @param url
	 *            允许{@code null}
	 * @param encoding
	 * @return
	 * @throws UnsupportedOperationException
	 */
	public static String decodeURLUnchecked(String url, String encoding) throws UnsupportedOperationException
	{
		try
		{
			return decodeURL(url, encoding);
		}
		catch (UnsupportedEncodingException e)
		{
			throw new UnsupportedOperationException(e);
		}
	}

	/**
	 * 编码URL。
	 * 
	 * @param url
	 *            允许{@code null}
	 * @param encoding
	 * @return
	 * @throws UnsupportedEncodingException
	 */
	public static String encodeURL(String url, String encoding) throws UnsupportedEncodingException
	{
		if (url == null)
			return null;

		return URLEncoder.encode(url, encoding);
	}

	/**
	 * 编码URL。
	 * <p>
	 * 此方法内部出现的{@linkplain UnsupportedEncodingException}异常将被包裹为{@linkplain UnsupportedOperationException}。
	 * </p>
	 * 
	 * @param url
	 *            允许{@code null}
	 * @param encoding
	 * @return
	 * @throws UnsupportedOperationException
	 */
	public static String encodeURLUnchecked(String url, String encoding) throws UnsupportedOperationException
	{
		try
		{
			return encodeURL(url, encoding);
		}
		catch (UnsupportedEncodingException e)
		{
			throw new UnsupportedOperationException(e);
		}
	}

	/**
	 * 编码路径URL。
	 * <p>
	 * 将字符串中除了'/'的字符都进行URL编码。
	 * </p>
	 * 
	 * @param url
	 * @param encoding
	 * @return
	 * @throws UnsupportedEncodingException
	 */
	public static String encodePathURL(String url, String encoding) throws UnsupportedEncodingException
	{
		if (url == null)
			return null;

		StringBuilder re = new StringBuilder();

		StringBuilder node = new StringBuilder();
		char[] cs = url.toCharArray();

		for (char c : cs)
		{
			if (c == '/')
			{
				if (node.length() > 0)
				{
					re.append(encodeURL(node.toString(), encoding));
					node.setLength(0);
				}

				re.append(c);
			}
			else
			{
				node.append(c);
			}
		}

		if (node.length() > 0)
		{
			re.append(encodeURL(node.toString(), encoding));
		}

		return re.toString();
	}

	/**
	 * 编码路径URL。
	 * <p>
	 * 将字符串中除了'/'的字符都进行URL编码。
	 * </p>
	 * <p>
	 * 此方法内部出现的{@linkplain UnsupportedEncodingException}异常将被包裹为{@linkplain UnsupportedOperationException}。
	 * </p>
	 * 
	 * @param url
	 *            允许{@code null}
	 * @param encoding
	 * @return
	 * @throws UnsupportedOperationException
	 */
	public static String encodePathURLUnchecked(String url, String encoding) throws UnsupportedOperationException
	{
		try
		{
			return encodePathURL(url, encoding);
		}
		catch (UnsupportedEncodingException e)
		{
			throw new UnsupportedOperationException(e);
		}
	}

	/**
	 * 将指定URI转换为RFC 2396规范编码的URI。
	 * <p>
	 * 例如：
	 * </p>
	 * <p>
	 * <code>http://中文.def.com/中文一/ghi?param1=中文二&amp;param2=b#中文三</code>
	 * </p>
	 * <p>
	 * 将被转换为：
	 * </p>
	 * <p>
	 * <code>http://%E4%B8%AD%E6%96%87.def.com/%E4%B8%AD%E6%96%87%E4%B8%80/ghi?param1=%E4%B8%AD%E6%96%87%E4%BA%8C&amp;param2=b#%E4%B8%AD%E6%96%87%E4%B8%89</code>
	 * </p>
	 * 
	 * @param uri
	 * @return
	 */
	public static String toAsciiURI(String uri)
	{
		return URI.create(uri).toASCIIString();
	}

	/**
	 * 字符串转换为布尔值。
	 * <p>
	 * 返回{@code true}的字符串（忽略大小写）：
	 * </p>
	 * <p>
	 * {@code "true"}、{@code "1"}、{@code "y"}、{@code "yes"}、{@code "on"}、{@code "是"}
	 * </p>
	 * <p>
	 * 其他情况都将返回{@code false}。
	 * </p>
	 * 
	 * @param v
	 * @return
	 */
	public static boolean toBoolean(String v)
	{
		if (v == null)
			return false;

		return ("true".equalsIgnoreCase(v) || "1".equals(v) || "y".equalsIgnoreCase(v) || "yes".equalsIgnoreCase(v)
				|| "on".equalsIgnoreCase(v) || "是".equals(v));
	}

	/**
	 * 数值转换为布尔值。
	 * <p>
	 * 数值大于{@code 0}时返回{@code true}，否则返回{@code true}。
	 * </p>
	 * 
	 * @param v
	 * @return
	 */
	public static boolean toBoolean(Number v)
	{
		if (v == null)
			return false;

		return (v.intValue() > 0);
	}

	/**
	 * 转换为字符串。
	 * 
	 * @param o
	 * @return 当{@code o}为{@code null}时将返回{@code null}
	 * @see {@linkplain #toString(Object, String)}
	 */
	public static String toString(Object o)
	{
		return toString(o, null);
	}

	/**
	 * 转换为字符串。
	 * <p>
	 * 如果不是{@linkplain String}类型，将调用{@linkplain Object#toString()}。
	 * </p>
	 * 
	 * @param o
	 * @param nullValue
	 *            当{@code o}为{@code null}时的返回值
	 * @return
	 */
	public static String toString(Object o, String nullValue)
	{
		if (o == null)
		{
			return nullValue;
		}
		else if (o instanceof String)
		{
			return (String) o;
		}
		else
		{
			return o.toString();
		}
	}

	/**
	 * 在字符串右侧补齐至指定长度。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；如果{@code s}的长度不小于{@code width}，
	 * 则原样返回；否则在右侧用{@code pad}补齐至{@code width}。
	 * </p>
	 * <p>
	 * 当{@code width}小于等于{@code 0}时，视为无需补齐，原样返回，不会抛出异常。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @param width
	 *            目标长度
	 * @param pad
	 *            补齐字符
	 * @return
	 */
	public static String padRight(String s, int width, char pad)
	{
		if (s == null)
			return null;

		int len = s.length();

		if (len >= width)
			return s;

		StringBuilder sb = new StringBuilder(width);
		sb.append(s);

		for (int i = len; i < width; i++)
			sb.append(pad);

		return sb.toString();
	}

	/**
	 * 在字符串左侧补齐至指定长度。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；如果{@code s}的长度不小于{@code width}，
	 * 则原样返回；否则在左侧用{@code pad}补齐至{@code width}。
	 * </p>
	 * <p>
	 * 当{@code width}小于等于{@code 0}时，视为无需补齐，原样返回，不会抛出异常。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @param width
	 *            目标长度
	 * @param pad
	 *            补齐字符
	 * @return
	 */
	public static String leftPad(String s, int width, char pad)
	{
		if (s == null)
			return null;

		int len = s.length();

		if (len >= width)
			return s;

		StringBuilder sb = new StringBuilder(width);

		for (int i = len; i < width; i++)
			sb.append(pad);

		sb.append(s);

		return sb.toString();
	}

	/**
	 * 缩写字符串。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；如果{@code s}的长度不大于{@code max}，
	 * 则原样返回；否则截断并以{@code "..."}结尾，且总长度不超过{@code max}。
	 * </p>
	 * <p>
	 * 当{@code max}小于{@code 3}时，直接截断，不添加{@code "..."}。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @param max
	 *            最大长度
	 * @return
	 */
	public static String abbreviate(String s, int max)
	{
		if (s == null)
			return null;

		if (s.length() <= max)
			return s;

		if (max < 3)
			return s.substring(0, (max < 0 ? 0 : max));

		return s.substring(0, max - 3) + "...";
	}

	/**
	 * 截断字符串，保留首尾并以{@code "..."}居中省略。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；如果{@code s}的长度不大于{@code max}，
	 * 则原样返回；否则保留首尾，中间以{@code "..."}省略，且总长度不超过{@code max}。
	 * </p>
	 * <p>
	 * 当{@code max}小于{@code 3}时，直接截断，不添加{@code "..."}；当{@code max}不大于{@code 0}时，返回空串。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @param max
	 *            最大长度
	 * @return
	 */
	public static String truncateMiddle(String s, int max)
	{
		if (s == null)
			return null;

		int len = s.length();

		if (len <= max)
			return s;

		if (max < 3)
			return s.substring(0, safePrefixEnd(s, (max < 0 ? 0 : max)));

		int remain = max - 3;
		int suffixLen = remain / 2;
		int prefixLen = remain - suffixLen;

		int prefixEnd = safePrefixEnd(s, prefixLen);
		int suffixStart = safeSuffixStart(s, suffixLen);

		return s.substring(0, prefixEnd) + "..." + s.substring(suffixStart);
	}

	private static int safePrefixEnd(String s, int charCount)
	{
		int end = (charCount > s.length() ? s.length() : charCount);

		if (end > 0 && end < s.length() && Character.isHighSurrogate(s.charAt(end - 1))
				&& Character.isLowSurrogate(s.charAt(end)))
			end--;

		return end;
	}

	private static int safeSuffixStart(String s, int charCount)
	{
		int start = s.length() - charCount;

		if (start > 0 && start < s.length() && Character.isLowSurrogate(s.charAt(start))
				&& Character.isHighSurrogate(s.charAt(start - 1)))
			start++;

		return start;
	}

	/**
	 * 截断字符串。
	 * 
	 * @param o
	 * @param len
	 * @param ellipsis
	 * @return
	 */
	public static Object truncate(Object o, int len, String ellipsis)
	{
		if (o == null)
			return o;

		if (o instanceof String)
			o = truncate((String) o, len, ellipsis);

		return o;
	}

	/**
	 * 从左侧截断字符串，保留末尾部分并在前面添加{@code "..."}。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；如果{@code s}的长度不大于{@code max}，
	 * 则原样返回；否则保留末尾字符并在前面添加{@code "..."}，且总长度不超过{@code max}。
	 * </p>
	 * <p>
	 * 当{@code max}不大于{@code 3}且大于{@code 0}时，直接保留末尾{@code max}个字符，不添加{@code "..."}；
	 * 当{@code max}不大于{@code 0}时，返回空串。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @param max
	 *            最大长度
	 * @return
	 */
	public static String truncateLeft(String s, int max)
	{
		if (s == null)
			return null;

		int len = s.length();

		if (len <= max)
			return s;

		if (max <= 0)
			return "";

		if (max <= 3)
			return s.substring(len - max);

		return "..." + s.substring(len - (max - 3));
	}

	/**
	 * 截断字符串。
	 * 
	 * @param s
	 * @param len
	 * @param ellipsis
	 * @return
	 */
	public static String truncate(String s, int len, String ellipsis)
	{
		if (s == null)
			return s;

		if (len < 0)
			return "";

		if (s.length() <= len)
			return s;

		s = s.substring(0, len);

		if (ellipsis != null)
			s += ellipsis;

		return s;
	}

	/**
	 * 移除字符串前缀。
	 * <p>
	 * 如果{@code s}、{@code prefix}为{@code null}，返回{@code s}；如果{@code s}不以{@code prefix}开头，原样返回{@code s}。
	 * </p>
	 * 
	 * @param s
	 *            允许{@code null}
	 * @param prefix
	 *            允许{@code null}
	 * @return
	 */
	public static String removePrefix(String s, String prefix)
	{
		if (s == null || prefix == null)
			return s;

		if (s.startsWith(prefix))
			return s.substring(prefix.length());

		return s;
	}

	/**
	 * 将字符串转换为驼峰命名。
	 * <p>
	 * 以{@code '_'}、{@code '-'}、空格作为分隔符分词，首词小写、后续词首字母大写。
	 * </p>
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；如果{@code s}为空串，返回空串。
	 * </p>
	 * 
	 * @param s
	 * @return
	 */
	public static String toCamelCase(String s)
	{
		if (s == null)
			return null;

		if (s.isEmpty())
			return s;

		StringTokenizer st = new StringTokenizer(s, "_- ");
		StringBuilder sb = new StringBuilder(s.length());
		boolean first = true;

		while (st.hasMoreTokens())
		{
			String token = st.nextToken();

			if (token.isEmpty())
				continue;

			if (first)
			{
				sb.append(token.toLowerCase());
				first = false;
			}
			else
			{
				sb.append(Character.toUpperCase(token.charAt(0)));

				if (token.length() > 1)
					sb.append(token.substring(1).toLowerCase());
			}
		}

		return first ? "" : sb.toString();
	}

	/**
	 * 移除字符串尾部指定后缀。
	 * <p>
	 * 如果{@code s}为{@code null}，或者{@code suffix}为{@code null}，或者{@code s}不以{@code suffix}结尾，
	 * 则返回原字符串{@code s}。
	 * </p>
	 * 
	 * @param s
	 * @param suffix
	 * @return
	 */
	public static String removeSuffix(String s, String suffix)
	{
		if (s == null || suffix == null)
			return s;

		if (!s.endsWith(suffix))
			return s;

		return s.substring(0, s.length() - suffix.length());
	}

	/**
	 * 交换字符串中的大小写字符。
	 * <p>
	 * 大写字符转换为小写，小写字符转换为大写，其他字符保持不变。
	 * </p>
	 * <p>
	 * 如果{@code str}为{@code null}，返回{@code null}。
	 * </p>
	 * 
	 * @param str
	 * @return
	 */
	public static String swapCase(String str)
	{
		if (str == null)
			return null;

		int len = str.length();

		if (len == 0)
			return str;

		StringBuilder sb = new StringBuilder(len);

		for (int i = 0; i < len; i = str.offsetByCodePoints(i, 1))
		{
			int c = str.codePointAt(i);

			if (Character.isUpperCase(c))
				sb.appendCodePoint(Character.toLowerCase(c));
			else if (Character.isLowerCase(c))
				sb.appendCodePoint(Character.toUpperCase(c));
			else
				sb.appendCodePoint(c);
		}

		return sb.toString();
	}

	/**
	 * 包裹字符串。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；如果{@code prefix}、{@code suffix}为{@code null}，按空串处理。
	 * </p>
	 * 
	 * @param s
	 * @param prefix
	 * @param suffix
	 * @return
	 */
	public static String wrap(String s, String prefix, String suffix)
	{
		if (s == null)
			return null;

		if (prefix == null)
			prefix = "";

		if (suffix == null)
			suffix = "";

		return prefix + s + suffix;
	}

	/**
	 * 将驼峰命名字符串转换为下划线小写格式。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；如果{@code s}为空串，返回空串。
	 * </p>
	 * 
	 * @param s
	 * @return
	 */
	public static String toSnakeCase(String s)
	{
		if (s == null)
			return null;

		if (s.isEmpty())
			return s;

		StringBuilder sb = new StringBuilder(s.length() + 4);

		for (int i = 0; i < s.length(); i++)
		{
			char c = s.charAt(i);

			if (Character.isUpperCase(c))
			{
				if (i > 0)
				{
					char prev = s.charAt(i - 1);

					if (Character.isLowerCase(prev) || Character.isDigit(prev)
							|| (Character.isUpperCase(prev) && i + 1 < s.length()
									&& Character.isLowerCase(s.charAt(i + 1))))
					{
						sb.append('_');
					}
				}

				sb.append(Character.toLowerCase(c));
			}
			else
			{
				sb.append(c);
			}
		}

		return sb.toString();
	}

	/**
	 * 按逗号拆分字符串。
	 * <p>
	 * 按{@code ','}切分并去掉每段首尾空白，跳过空段。如果{@code s}为{@code null}或空白字符串，返回空列表。
	 * </p>
	 * 
	 * @param s
	 * @return
	 */
	public static List<String> splitByComma(String s)
	{
		if (isBlank(s))
			return Collections.emptyList();

		return splitOfList(s, ",", true);
	}

	/**
	 * 判断字符串是否与指定标记数组中的任一元素相等。
	 * <p>
	 * 如果{@code s}为{@code null}，或者{@code tokens}为{@code null}、空数组，返回{@code false}；
	 * 否则在遇到首个与{@code s}相等的非{@code null}元素时返回{@code true}，均未命中则返回{@code false}。
	 * </p>
	 * 
	 * @param s
	 * @param tokens
	 * @return
	 */
	public static boolean containsAny(String s, String[] tokens)
	{
		if (s == null || tokens == null || tokens.length == 0)
			return false;

		for (String token : tokens)
		{
			if (token != null && token.equals(s))
				return true;
		}

		return false;
	}

	/**
	 * 转义CSV字符串。
	 * <p>
	 * 如果{@code str}为{@code null}，返回{@code null}；如果包含逗号、双引号、换行符，则整体加双引号并把内部双引号翻倍。
	 * </p>
	 * 
	 * @param str
	 * @return
	 */
	public static String escapeCsv(String str)
	{
		if (str == null)
			return null;

		boolean needQuote = false;
		int len = str.length();

		for (int i = 0; i < len; i++)
		{
			char c = str.charAt(i);

			if (c == ',' || c == '"' || c == '\n' || c == '\r')
			{
				needQuote = true;
				break;
			}
		}

		if (!needQuote)
			return str;

		StringBuilder sb = new StringBuilder(len + 2);
		sb.append('"');

		for (int i = 0; i < len; i++)
		{
			char c = str.charAt(i);

			if (c == '"')
				sb.append("\"\"");
			else
				sb.append(c);
		}

		sb.append('"');

		return sb.toString();
	}

	/**
	 * 去掉字符串末尾连续的指定字符。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}。
	 * </p>
	 * 
	 * @param s
	 * @param c
	 * @return
	 */
	public static String stripEnd(String s, char c)
	{
		if (s == null)
			return null;

		int len = s.length();

		while (len > 0 && s.charAt(len - 1) == c)
			len--;

		return s.substring(0, len);
	}

	/**
	 * 返回第一对{@code open}/{@code close}之间的内容。
	 * <p>
	 * 如果{@code s}、{@code open}、{@code close}任一为{@code null}，返回{@code null}；
	 * 如果未找到匹配的{@code open}，或者在其后未找到{@code close}，返回{@code null}。
	 * </p>
	 * 
	 * @param s
	 * @param open
	 * @param close
	 * @return
	 */
	public static String between(String s, String open, String close)
	{
		if (s == null || open == null || close == null)
			return null;

		int openIdx = s.indexOf(open);

		if (openIdx < 0)
			return null;

		int start = openIdx + open.length();
		int closeIdx = s.indexOf(close, start);

		if (closeIdx < 0)
			return null;

		return s.substring(start, closeIdx);
	}

	/**
	 * 转义正则表达式字符串。
	 * <p>
	 * 转义正则元字符 {@code . \ + * ? [ ^ ] $ ( ) { } = ! < > | : -}。
	 * </p>
	 * <p>
	 * 如果{@code str}为{@code null}，返回{@code null}。
	 * </p>
	 * 
	 * @param str
	 * @return
	 */
	public static String escapeRegex(String str)
	{
		if (str == null)
			return null;

		int len = str.length();

		if (len == 0)
			return str;

		StringBuilder sb = new StringBuilder(len);

		for (int i = 0; i < len; i++)
		{
			char c = str.charAt(i);

			switch (c)
			{
				case '.':
				case '\\':
				case '+':
				case '*':
				case '?':
				case '[':
				case '^':
				case ']':
				case '$':
				case '(':
				case ')':
				case '{':
				case '}':
				case '=':
				case '!':
				case '<':
				case '>':
				case '|':
				case ':':
				case '-':
				{
					sb.append('\\');
					sb.append(c);
					break;
				}
				default:
				{
					sb.append(c);
				}
			}
		}

		return sb.toString();
	}

	/**
	 * 删除字符串两端所有出现在指定字符集中的字符。
	 * <p>
	 * 如果{@code s}为{@code null}，返回{@code null}；如果{@code chars}为{@code null}或空串，返回{@code s}。
	 * </p>
	 * 
	 * @param s
	 * @param chars
	 * @return
	 */
	public static String stripAll(String s, String chars)
	{
		if (s == null)
			return null;

		if (chars == null || chars.isEmpty())
			return s;

		int start = 0;
		int end = s.length();

		while (start < end && chars.indexOf(s.charAt(start)) >= 0)
			start++;

		while (end > start && chars.indexOf(s.charAt(end - 1)) >= 0)
			end--;

		return s.substring(start, end);
	}

/**
	 * 字符串是否全部为小写字母。
	 * <p>
	 * {@code null}、空串将返回{@code false}，全部字母为小写返回{@code true}。
	 * </p>
	 * 
	 * @param s
	 * @return
	 */
	public static boolean isLowerCase(String s)
	{
		if (isEmpty(s))
			return false;

		boolean hasLetter = false;
		int len = s.length();

		for (int i = 0; i < len; i++)
		{
			char c = s.charAt(i);

			if (Character.isLetter(c))
			{
				if (!Character.isLowerCase(c))
					return false;

				hasLetter = true;
			}
		}

		return hasLetter;
	}
}
