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

package org.datagear.ai.prompt;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.datagear.ai.AiException;
import org.datagear.util.StringUtil;

/**
 * 提示词资源加载器。
 * <p>
 * 提示词以classpath资源文件维护，修改提示词无需改动Java代码。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class PromptResources
{
	/** 提示词资源根路径 */
	public static final String BASE_PATH = "org/datagear/ai/prompt/";

	public static final String SQL_SYSTEM = "sql-system.md";
	public static final String SQL_EXAMPLES = "sql-examples.md";
	public static final String SQL_SCHEMA_BLOCK = "sql-schema-block.md";
	public static final String SQL_DIALECT_PREFIX = "sql-dialect-";
	public static final String SQL_DIALECT_SUFFIX = ".md";
	public static final String SQL_DIALECT_GENERIC = "generic";

	private final Map<String, String> cache = new ConcurrentHashMap<String, String>();

	public PromptResources()
	{
		super();
	}

	/**
	 * 读取指定提示词资源。
	 *
	 * @param name
	 * @return
	 * @throws AiException
	 *             资源不存在或读取失败
	 */
	public String get(String name)
	{
		String content = this.cache.get(name);

		if (content != null)
			return content;

		content = readResource(BASE_PATH + name);
		this.cache.put(name, content);

		return content;
	}

	public String getSqlSystem()
	{
		return get(SQL_SYSTEM);
	}

	public String getSqlExamples()
	{
		return get(SQL_EXAMPLES);
	}

	public String getSqlSchemaBlock()
	{
		return get(SQL_SCHEMA_BLOCK);
	}

	/**
	 * 读取方言提示词。
	 * <p>
	 * 方言文件不存在时回落通用方言。
	 * </p>
	 *
	 * @param dialectName
	 * @return
	 */
	public String getSqlDialect(String dialectName)
	{
		String name = StringUtil.isEmpty(dialectName) ? SQL_DIALECT_GENERIC : dialectName;

		String resourceName = SQL_DIALECT_PREFIX + name + SQL_DIALECT_SUFFIX;

		if (!exists(BASE_PATH + resourceName))
			resourceName = SQL_DIALECT_PREFIX + SQL_DIALECT_GENERIC + SQL_DIALECT_SUFFIX;

		return get(resourceName);
	}

	/**
	 * 替换模板中的{@code ${key}}占位符。
	 *
	 * @param template
	 * @param values
	 * @return
	 */
	public String format(String template, Map<String, String> values)
	{
		if (StringUtil.isEmpty(template) || values == null || values.isEmpty())
			return template;

		String re = template;

		for (Map.Entry<String, String> entry : values.entrySet())
		{
			String value = (entry.getValue() == null ? "" : entry.getValue());
			re = re.replace("${" + entry.getKey() + "}", value);
		}

		return re;
	}

	protected boolean exists(String path)
	{
		InputStream in = getClassLoader().getResourceAsStream(path);

		if (in == null)
			return false;

		try
		{
			in.close();
		}
		catch (IOException e)
		{
			// 忽略关闭异常
		}

		return true;
	}

	protected String readResource(String path)
	{
		InputStream in = getClassLoader().getResourceAsStream(path);

		if (in == null)
			throw new AiException("AI prompt resource not found: " + path);

		try
		{
			return readString(in);
		}
		catch (IOException e)
		{
			throw new AiException("Read AI prompt resource failed: " + path + ", " + e.getMessage(), e);
		}
	}

	protected String readString(InputStream in) throws IOException
	{
		ByteArrayOutputStream out = new ByteArrayOutputStream();

		try
		{
			byte[] buffer = new byte[4096];
			int count;

			while ((count = in.read(buffer)) > -1)
				out.write(buffer, 0, count);
		}
		finally
		{
			in.close();
		}

		return new String(out.toByteArray(), StandardCharsets.UTF_8);
	}

	protected ClassLoader getClassLoader()
	{
		ClassLoader classLoader = Thread.currentThread().getContextClassLoader();

		if (classLoader == null)
			classLoader = PromptResources.class.getClassLoader();

		return classLoader;
	}
}
