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

package org.datagear.web.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.datagear.ai.schema.SchemaProvider;
import org.datagear.ai.schema.TableTextIndex;
import org.datagear.meta.SimpleTable;
import org.datagear.util.StringUtil;

/**
 * 数据源全量表检索索引。
 * <p>
 * 首次使用时批量读取表名、注释、列名与列注释，缓存在内存中；同一数据源在 TTL 内复用。
 * 分批读取，超过构建时限则放弃本次构建并回退到关键词召回，保证请求不被大库拖死。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiTableTextIndex implements TableTextIndex
{
	/** 默认缓存时间：1 小时 */
	public static final long DEFAULT_TTL_MS = 60L * 60L * 1000L;

	/** 默认构建时限：90 秒 */
	public static final long DEFAULT_BUILD_TIMEOUT_MS = 90L * 1000L;

	/** 每批读取的表数量 */
	public static final int BUILD_BATCH_SIZE = 200;

	/** 构建失败后的重试等待时间，避免每个请求都触发全量构建 */
	public static final long FAIL_RETRY_MS = 60L * 1000L;

	private SchemaProvider schemaProvider;

	private long ttlMs = DEFAULT_TTL_MS;

	private long buildTimeoutMs = DEFAULT_BUILD_TIMEOUT_MS;

	private final Map<String, IndexEntry> entries = new ConcurrentHashMap<String, IndexEntry>();

	private final Map<String, Long> failedAt = new ConcurrentHashMap<String, Long>();

	public AiTableTextIndex()
	{
		super();
	}

	public AiTableTextIndex(SchemaProvider schemaProvider)
	{
		super();
		this.schemaProvider = schemaProvider;
	}

	public SchemaProvider getSchemaProvider()
	{
		return schemaProvider;
	}

	public void setSchemaProvider(SchemaProvider schemaProvider)
	{
		this.schemaProvider = schemaProvider;
	}

	public long getTtlMs()
	{
		return ttlMs;
	}

	public void setTtlMs(long ttlMs)
	{
		this.ttlMs = ttlMs;
	}

	public long getBuildTimeoutMs()
	{
		return buildTimeoutMs;
	}

	public void setBuildTimeoutMs(long buildTimeoutMs)
	{
		this.buildTimeoutMs = buildTimeoutMs;
	}

	/**
	 * 失效指定数据源的索引。
	 *
	 * @param schemaId
	 *            数据源ID
	 */
	public void invalidate(String schemaId)
	{
		if (!StringUtil.isEmpty(schemaId))
		{
			this.entries.remove(schemaId);
			this.failedAt.remove(schemaId);
		}
	}

	/**
	 * 失效全部索引。
	 */
	public void invalidateAll()
	{
		this.entries.clear();
		this.failedAt.clear();
	}

	@Override
	public Map<String, String> getTableTexts(String schemaId)
	{
		IndexEntry entry = ensureIndex(schemaId);

		return (entry == null ? null : entry.texts);
	}

	@Override
	public Map<String, List<String>> getTableColumns(String schemaId)
	{
		IndexEntry entry = ensureIndex(schemaId);

		return (entry == null ? null : entry.columns);
	}

	protected IndexEntry ensureIndex(String schemaId)
	{
		if (this.schemaProvider == null || StringUtil.isEmpty(schemaId))
			return null;

		IndexEntry entry = this.entries.get(schemaId);

		if (entry != null && !entry.isExpired(this.ttlMs))
			return entry;

		if (isRecentlyFailed(schemaId))
			return null;

		// 同一数据源的并发请求只构建一次
		synchronized (("dg-ai-index-" + schemaId).intern())
		{
			entry = this.entries.get(schemaId);

			if (entry != null && !entry.isExpired(this.ttlMs))
				return entry;

			if (isRecentlyFailed(schemaId))
				return null;

			entry = build(schemaId);

			if (entry == null)
			{
				this.failedAt.put(schemaId, System.currentTimeMillis());

				return null;
			}

			this.failedAt.remove(schemaId);
			this.entries.put(schemaId, entry);

			return entry;
		}
	}

	protected boolean isRecentlyFailed(String schemaId)
	{
		Long failed = this.failedAt.get(schemaId);

		return (failed != null && System.currentTimeMillis() - failed < FAIL_RETRY_MS);
	}

	protected IndexEntry build(String schemaId)
	{
		long startTime = System.currentTimeMillis();

		List<SimpleTable> tables;

		try
		{
			tables = this.schemaProvider.getTables(schemaId);
		}
		catch (Exception e)
		{
			return null;
		}

		if (tables == null || tables.isEmpty())
			return null;

		Map<String, String> texts = new HashMap<String, String>();
		Map<String, List<String>> columns = new LinkedHashMap<String, List<String>>();
		Map<String, SimpleTable> tableByName = new HashMap<String, SimpleTable>();

		for (SimpleTable table : tables)
			tableByName.put(table.getName(), table);

		for (int offset = 0; offset < tables.size(); offset += BUILD_BATCH_SIZE)
		{
			if (System.currentTimeMillis() - startTime > this.buildTimeoutMs)
				return null;

			int end = Math.min(offset + BUILD_BATCH_SIZE, tables.size());
			List<String> names = new ArrayList<String>(end - offset);

			for (int i = offset; i < end; i++)
				names.add(tables.get(i).getName());

			Map<String, String> batchTexts;
			Map<String, List<String>> batchColumns;

			try
			{
				batchTexts = this.schemaProvider.getTableTexts(schemaId, names);
				batchColumns = this.schemaProvider.getTableColumnTexts(schemaId, names);
			}
			catch (Exception e)
			{
				return null;
			}

			if (batchColumns != null)
				columns.putAll(batchColumns);

			for (String name : names)
			{
				StringBuilder text = new StringBuilder(name);

				SimpleTable table = tableByName.get(name);

				if (table != null && !StringUtil.isEmpty(table.getComment()))
					text.append(" ").append(table.getComment());

				if (batchTexts != null && !StringUtil.isEmpty(batchTexts.get(name)))
					text.append(" ").append(batchTexts.get(name));

				texts.put(name, text.toString());
			}
		}

		return new IndexEntry(texts, columns);
	}

	protected static class IndexEntry
	{
		final Map<String, String> texts;

		final Map<String, List<String>> columns;

		final long builtAt = System.currentTimeMillis();

		IndexEntry(Map<String, String> texts, Map<String, List<String>> columns)
		{
			this.texts = Collections.unmodifiableMap(texts);
			this.columns = columns;
		}

		boolean isExpired(long ttlMs)
		{
			return (System.currentTimeMillis() - this.builtAt > ttlMs);
		}
	}
}
