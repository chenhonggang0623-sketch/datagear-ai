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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.datagear.ai.AiClient;
import org.datagear.ai.AiRequest;
import org.datagear.ai.schema.SemanticEntry;
import org.datagear.management.domain.AiProviderEntity;
import org.junit.Test;

/**
 * {@linkplain TableDraftService}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class TableDraftServiceTest
{
	@Test
	public void testDraft()
	{
		String json = "{\"tableName\":\"客户表\",\"tableComment\":\"客户基础信息\",\"columns\":["
				+ "{\"name\":\"CUST_NAME\",\"businessName\":\"客户名称\",\"synonyms\":\"客户名,姓名\",\"definition\":\"签约主体\"},"
				+ "{\"name\":\"UNKNOWN\",\"businessName\":\"不存在\",\"synonyms\":\"\",\"definition\":\"\"}]}";

		TableDraftService service = new TableDraftService(new StubAiClient(json));

		List<SemanticEntry> entries = service.draft(provider(), fileTable());

		assertEquals(2, entries.size());

		SemanticEntry tableEntry = entries.get(0);
		assertEquals(SemanticEntry.TYPE_TABLE, tableEntry.getType());
		assertEquals("客户表", tableEntry.getName());
		assertEquals("客户基础信息", tableEntry.getDefinition());

		SemanticEntry columnEntry = entries.get(1);
		assertEquals(SemanticEntry.TYPE_COLUMN, columnEntry.getType());
		assertEquals("CUST_NAME", columnEntry.getColumnName());
		assertEquals("客户名称", columnEntry.getName());
		assertEquals("客户名,姓名", columnEntry.getSynonyms());
	}

	@Test
	public void testDraftWithFence()
	{
		String json = "```json\n{\"tableName\":\"客户表\",\"tableComment\":\"\",\"columns\":[]}\n```";

		TableDraftService service = new TableDraftService(new StubAiClient(json));

		List<SemanticEntry> entries = service.draft(provider(), fileTable());

		assertEquals(1, entries.size());
		assertTrue(entries.get(0).getName().contains("客户"));
	}

	protected static FileTable fileTable()
	{
		FileTable table = new FileTable();
		table.setTableName("t_cust");
		table.setColumns(Arrays.asList(new FileColumn("CUST_NAME", FileColumn.TYPE_VARCHAR)));

		return table;
	}

	protected static AiProviderEntity provider()
	{
		AiProviderEntity provider = new AiProviderEntity("p1");
		provider.setBaseUrl("http://localhost/v1");
		provider.setModel("m");
		provider.setTimeout(30);
		provider.setMaxTokens(1024);

		return provider;
	}

	protected static class StubAiClient implements AiClient
	{
		private final String output;

		public StubAiClient(String output)
		{
			super();
			this.output = output;
		}

		@Override
		public String complete(AiRequest request)
		{
			return this.output;
		}
	}
}
