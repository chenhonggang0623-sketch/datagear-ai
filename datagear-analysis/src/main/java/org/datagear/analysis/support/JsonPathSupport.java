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

package org.datagear.analysis.support;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.datagear.util.StringUtil;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.InvalidPathException;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.JacksonJsonProvider;
import com.jayway.jsonpath.spi.mapper.JacksonMappingProvider;

/**
 * JsonPath支持类。
 * 
 * @author datagear@163.com
 *
 */
public class JsonPathSupport
{
	public static final JsonPathSupport INSTANCE = new JsonPathSupport();

	private Configuration configuration = Configuration.builder()
			.jsonProvider(new JacksonJsonProvider()).mappingProvider(new JacksonMappingProvider()).build();

	public JsonPathSupport()
	{
		super();
	}

	public Configuration getConfiguration()
	{
		return configuration;
	}

	public void setConfiguration(Configuration configuration)
	{
		this.configuration = configuration;
	}

	/**
	 * 将对象转换为JSON字符串。
	 * 
	 * @param value
	 *            允许{@code null}
	 * @return {@code value}为{@code null}时返回{@code "null"}，序列化失败时返回{@code null}
	 */
	public String toJsonString(Object value)
	{
		if (value == null)
			return "null";

		try
		{
			return JsonSupport.generate(value);
		}
		catch (JsonProcessingException e)
		{
			return null;
		}
	}

	/**
	 * 解析JSON路径结果。
	 * 
	 * @param data
	 *            允许{@code null}
	 * @param jsonPath
	 *            允许{@code null}，支持省略{@code '$'}的简化模式，
	 *            比如：{@linkplain "$[0].a"}可简写为{@linkplain "[0].a"}、{@linkplain "$.a.b"}可简写为{@linkplain "a.b"}
	 * @return
	 * @throws ReadJsonDataPathException
	 */
	public Object resolve(Object data, String jsonPath) throws ReadJsonDataPathException
	{
		if (data == null || StringUtil.isEmpty(jsonPath))
			return data;

		String stdDataJsonPath = jsonPath.trim();

		if (!StringUtil.isEmpty(stdDataJsonPath))
		{
			Configuration configuration = getConfiguration();

			// 转换"stores[0].books"、"[1].stores"简化模式为规范的JSONPath
			if (!stdDataJsonPath.startsWith("$"))
			{
				if (stdDataJsonPath.startsWith("["))
					stdDataJsonPath = "$" + stdDataJsonPath;
				else
					stdDataJsonPath = "$." + stdDataJsonPath;
			}

			try
			{
				data = JsonPath.compile(stdDataJsonPath).read(data, configuration);
			}
			catch (Throwable t)
			{
				if (isNullIntermediatePath(data, stdDataJsonPath))
					return null;

				throw new ReadJsonDataPathException(jsonPath, t);
			}
		}

		return data;
	}

	/**
	 * 读取JSON路径结果的整数值。
	 * 
	 * @param root
	 *            允许{@code null}
	 * @param path
	 *            允许{@code null}，支持省略{@code '$'}的简化模式
	 * @param fallback
	 *            路径缺失或无法解析时返回的默认值
	 * @return
	 */
	public int readInt(Object root, String path, int fallback)
	{
		if (root == null || StringUtil.isBlank(path))
			return fallback;

		Object value;

		try
		{
			value = resolve(root, path);
		}
		catch (Throwable t)
		{
			return fallback;
		}

		if (!(value instanceof Number))
			return fallback;

		Number number = (Number) value;

		if (number instanceof Byte || number instanceof Short || number instanceof Integer)
			return number.intValue();

		if (number instanceof Long)
		{
			long valueLong = number.longValue();

			return (valueLong >= Integer.MIN_VALUE && valueLong <= Integer.MAX_VALUE ? (int) valueLong : fallback);
		}

		if (number instanceof Float || number instanceof Double)
		{
			double valueDouble = number.doubleValue();

			if (Double.isNaN(valueDouble) || Double.isInfinite(valueDouble) || valueDouble != Math.rint(valueDouble))
				return fallback;

			if (valueDouble < Integer.MIN_VALUE || valueDouble > Integer.MAX_VALUE)
				return fallback;

			return (int) valueDouble;
		}

		try
		{
			return new BigDecimal(number.toString()).intValueExact();
		}
		catch (NumberFormatException | ArithmeticException e)
		{
			return fallback;
		}
	}

	/**
	 * 读取JSON路径结果的长整数值。
	 * 
	 * @param root
	 *            允许{@code null}
	 * @param path
	 *            允许{@code null}，支持省略{@code '$'}的简化模式
	 * @param fallback
	 *            路径缺失或无法解析时返回的默认值
	 * @return
	 */
	public long readLong(Object root, String path, long fallback)
	{
		if (root == null || StringUtil.isBlank(path))
			return fallback;

		Object value;

		try
		{
			value = resolve(root, path);
		}
		catch (Throwable t)
		{
			return fallback;
		}

		if (value == null)
			return fallback;

		if (value instanceof Number)
			return ((Number) value).longValue();

		if (value instanceof CharSequence)
		{
			String valueString = value.toString().trim();

			if (valueString.isEmpty())
				return fallback;

			try
			{
				return Long.parseLong(valueString);
			}
			catch (NumberFormatException e)
			{
				return fallback;
			}
		}

		return fallback;
	}

	/**
	 * 读取JSON路径结果的布尔值。
	 * <p>
	 * 仅支持{@linkplain Boolean}，以及忽略大小写为{@code "true"}、{@code "false"}的字符串；
	 * 数字、数组、对象及其他字符串均视为无法解析。
	 * </p>
	 * 
	 * @param root
	 *            允许{@code null}
	 * @param path
	 *            允许{@code null}，支持省略{@code '$'}的简化模式
	 * @param fallback
	 *            路径缺失或无法解析时返回的默认值
	 * @return
	 */
	public boolean readBoolean(Object root, String path, boolean fallback)
	{
		if (root == null || StringUtil.isBlank(path))
			return fallback;

		Object value;

		try
		{
			value = resolve(root, path);
		}
		catch (Throwable t)
		{
			return fallback;
		}

		if (value instanceof Boolean)
			return ((Boolean) value).booleanValue();

		if (value instanceof String)
		{
			String str = ((String) value).trim();

			if ("true".equalsIgnoreCase(str))
				return true;

			if ("false".equalsIgnoreCase(str))
				return false;
		}

		return fallback;
	}

/**
	 * 读取JSON路径结果的浮点数值。
	 * 
	 * @param root
	 *            允许{@code null}
	 * @param path
	 *            允许{@code null}，支持省略{@code '$'}的简化模式
	 * @param fallback
	 *            路径缺失或无法解析时返回的默认值
	 * @return
	 */
	public double readDouble(Object root, String path, double fallback)
	{
		if (root == null || StringUtil.isBlank(path))
			return fallback;

		Object value;

		try
		{
			value = resolve(root, path);
		}
		catch (Throwable t)
		{
			return fallback;
		}

		if (value == null)
			return fallback;

		if (value instanceof Number)
		{
			double valueDouble = ((Number) value).doubleValue();

			if (Double.isNaN(valueDouble) || Double.isInfinite(valueDouble))
				return fallback;

			return valueDouble;
		}

		if (value instanceof CharSequence)
		{
			String valueString = value.toString().trim();

			if (valueString.isEmpty())
				return fallback;

			try
			{
				double valueDouble = Double.parseDouble(valueString);

				if (Double.isNaN(valueDouble) || Double.isInfinite(valueDouble))
					return fallback;

				return valueDouble;
			}
			catch (NumberFormatException e)
			{
				return fallback;
			}
		}

		return fallback;
	}
	/**
	 * 判断JSON路径是否存在且值非{@code null}。
	 * 
	 * @param data
	 *            允许{@code null}
	 * @param jsonPath
	 *            允许{@code null}，支持省略{@code '$'}的简化模式
	 * @return 路径存在且值非{@code null}时返回{@code true}，路径非法或不存在时返回{@code false}
	 */
	public boolean hasPath(Object data, String jsonPath)
	{
		if (data == null || StringUtil.isEmpty(jsonPath))
			return false;

		String stdDataJsonPath = jsonPath.trim();

		if (StringUtil.isEmpty(stdDataJsonPath))
			return false;

		if (!stdDataJsonPath.startsWith("$"))
		{
			if (stdDataJsonPath.startsWith("["))
				stdDataJsonPath = "$" + stdDataJsonPath;
			else
				stdDataJsonPath = "$." + stdDataJsonPath;
		}

		try
		{
			Object value = JsonPath.compile(stdDataJsonPath).read(data, getConfiguration());
			return (value != null);
		}
		catch (PathNotFoundException e)
		{
			return false;
		}
		catch (InvalidPathException e)
		{
			return false;
		}
	}

	/**
	 * 判断JSON路径是否存在且值非{@code null}。
	 * 
	 * @param root
	 *            允许{@code null}
	 * @param path
	 *            允许{@code null}，支持省略{@code '$'}的简化模式
	 * @return 路径存在且值非{@code null}时返回{@code true}，否则返回{@code false}
	 */
	public boolean hasNonNull(Object root, String path)
	{
		return hasPath(root, path);
	}

	/**
	 * 读取JSON路径的字符串结果。
	 * 
	 * @param root
	 *            允许{@code null}
	 * @param path
	 *            允许{@code null}
	 * @return 路径不存在或值为{@code null}时返回{@code null}，否则返回{@linkplain String#valueOf(Object)}
	 * @throws ReadJsonDataPathException
	 */
	public String readString(Object root, String path)
	{
		Object value;

		try
		{
			value = resolve(root, path);
		}
		catch (ReadJsonDataPathException e)
		{
			if (isPathNotFoundException(e))
				return null;

			throw e;
		}

		return (value == null ? null : String.valueOf(value));
	}

	/**
	 * 读取JSON路径的列表结果。
	 * 
	 * @param root
	 *            允许{@code null}
	 * @param path
	 *            允许{@code null}，支持省略{@code '$'}的简化模式
	 * @return 路径缺失、值为{@code null}或不是数组时返回空列表，否则返回{@linkplain List}
	 */
	public List<Object> readList(Object root, String path)
	{
		if (root == null || StringUtil.isBlank(path))
			return Collections.emptyList();

		Object value;

		try
		{
			value = resolve(root, path);
		}
		catch (Throwable t)
		{
			return Collections.emptyList();
		}

		if (value == null)
			return Collections.emptyList();

		if (value instanceof List<?>)
		{
			List<?> list = (List<?>) value;
			List<Object> re = new ArrayList<Object>(list.size());

			for (Object ele : list)
				re.add(ele);

			return re;
		}

		return Collections.emptyList();
	}

	protected boolean isPathNotFoundException(Throwable t)
	{
		while (t != null)
		{
			if (t instanceof PathNotFoundException)
				return true;

			t = t.getCause();
		}

		return false;
	}

	protected boolean isNullIntermediatePath(Object data, String jsonPath)
	{
		List<Object> tokens = resolveJsonPathTokens(jsonPath);

		if (tokens == null || tokens.isEmpty())
			return false;

		Object node = data;

		for (Object token : tokens)
		{
			if (node == null)
				return true;

			if (token instanceof Integer)
			{
				int index = ((Integer) token).intValue();

				if (node instanceof List<?>)
				{
					List<?> list = (List<?>) node;

					if (index < 0 || index >= list.size())
						return false;

					node = list.get(index);
				}
				else if (node.getClass().isArray())
				{
					if (index < 0 || index >= java.lang.reflect.Array.getLength(node))
						return false;

					node = java.lang.reflect.Array.get(node, index);
				}
				else
					return false;
			}
			else
			{
				if (!(node instanceof Map<?, ?>))
					return false;

				Map<?, ?> map = (Map<?, ?>) node;
				String name = (String) token;

				if (!map.containsKey(name))
					return false;

				node = map.get(name);
			}
		}

		return false;
	}

	protected List<Object> resolveJsonPathTokens(String jsonPath)
	{
		if (jsonPath == null)
			return null;

		List<Object> tokens = new ArrayList<>();
		int length = jsonPath.length();
		int i = 0;

		if (i < length && jsonPath.charAt(i) == '$')
			i++;

		while (i < length)
		{
			char c = jsonPath.charAt(i);

			if (c == '.')
			{
				i++;

				int start = i;

				while (i < length && jsonPath.charAt(i) != '.' && jsonPath.charAt(i) != '[')
					i++;

				if (start == i)
					return null;

				String name = jsonPath.substring(start, i);

				if (name.indexOf('*') >= 0 || name.indexOf('?') >= 0)
					return null;

				tokens.add(name);
			}
			else if (c == '[')
			{
				i++;

				if (i >= length)
					return null;

				char quote = jsonPath.charAt(i);

				if (quote == '\'' || quote == '"')
				{
					i++;

					StringBuilder name = new StringBuilder();
					boolean closed = false;

					while (i < length)
					{
						char cc = jsonPath.charAt(i++);

						if (cc == '\\' && i < length)
							name.append(jsonPath.charAt(i++));
						else if (cc == quote)
						{
							closed = true;
							break;
						}
						else
							name.append(cc);
					}

					if (!closed || i >= length || jsonPath.charAt(i) != ']')
						return null;

					i++;
					tokens.add(name.toString());
				}
				else
				{
					int start = i;

					while (i < length && jsonPath.charAt(i) != ']')
						i++;

					if (i >= length)
						return null;

					String content = jsonPath.substring(start, i);
					i++;

					try
					{
						tokens.add(Integer.valueOf(content.trim()));
					}
					catch (NumberFormatException e)
					{
						return null;
					}
				}
			}
			else
				return null;
		}

		return tokens;
	}

	/**
	 * 解析JSON路径结果映射表。
	 * 
	 * @param data
	 *            允许{@code null}
	 * @param jsonPaths
	 *            允许{@code null}，JSON路径映射表，关键字作为返回映射表的关键字，值则是JSON路径
	 * @return
	 * @throws ReadJsonDataPathException
	 */
	public Map<String, Object> resolveMap(Object data, Map<String, String> jsonPaths) throws ReadJsonDataPathException
	{
		if (data == null || jsonPaths == null || jsonPaths.isEmpty())
			return Collections.emptyMap();

		Map<String, Object> re = new HashMap<>();

		for (Map.Entry<String, String> entry : jsonPaths.entrySet())
		{
			String name = entry.getKey();
			String path = entry.getValue();
			Object value = resolve(data, path);
			re.put(name, value);
		}

		return re;
	}

	/**
	 * 解析JSON路径结果映射表。
	 * 
	 * @param data
	 *            允许{@code null}
	 * @param jsonPathsConfig
	 *            允许{@code null}，{@linkplain #resolveMap(Object, Map)}中的{@code jsonPaths}的JSON格式
	 * @return
	 * @throws ReadJsonDataPathException
	 * @throws JsonProcessingException
	 * @throws JsonMappingException
	 */
	public Map<String, Object> resolveMap(Object data, String jsonPathsJson)
			throws ReadJsonDataPathException, JsonMappingException, JsonProcessingException
	{
		if (StringUtil.isEmpty(jsonPathsJson))
			return Collections.emptyMap();

		@SuppressWarnings("unchecked")
		Map<String, String> jsonPaths = getObjectMapperNonStardand().readValue(jsonPathsJson, Map.class);

		if (jsonPaths == null || jsonPaths.isEmpty())
			return Collections.emptyMap();

		return resolveMap(data, jsonPaths);
	}

	protected ObjectMapper getObjectMapperNonStardand()
	{
		return JsonSupport.getObjectMapperNonStardand();
	}

/**
	 * 读取JSON路径结果的映射表。
	 * <p>
	 * 路径缺失、值为{@code null}或不是对象时返回空映射表。
	 * </p>
	 * 
	 * @param root
	 *            允许{@code null}
	 * @param path
	 *            允许{@code null}，支持省略{@code '$'}的简化模式
	 * @return
	 */
	public Map<String, Object> readMap(Object root, String path)
	{
		if (root == null || StringUtil.isBlank(path))
			return Collections.emptyMap();

		Object value;

		try
		{
			value = resolve(root, path);
		}
		catch (Throwable t)
		{
			return Collections.emptyMap();
		}

		if (!(value instanceof Map<?, ?>))
			return Collections.emptyMap();

		Map<?, ?> map = (Map<?, ?>) value;
		Map<String, Object> re = new LinkedHashMap<>(map.size());

		for (Map.Entry<?, ?> entry : map.entrySet())
		{
			re.put(String.valueOf(entry.getKey()), entry.getValue());
		}

		return re;
	}
}
