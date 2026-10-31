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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.datagear.ai.schema.SchemaProvider;
import org.datagear.meta.SimpleTable;
import org.datagear.meta.Table;
import org.junit.Test;

/**
 * {@linkplain AiTableTextIndex}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class AiTableTextIndexTest
{
	@Test
	public void testBuildOnceAndInvalidate()
	{
		FakeSchemaProvider provider = new FakeSchemaProvider();
		AiTableTextIndex index = new AiTableTextIndex(provider);

		assertNotNull(index.getTableTexts("s1"));
		assertNotNull(index.getTableColumns("s1"));
		assertEquals(1, provider.getTablesCalls);

		// TTL 内复用
		assertNotNull(index.getTableTexts("s1"));
		assertEquals(1, provider.getTablesCalls);

		index.invalidate("s1");
		assertNotNull(index.getTableTexts("s1"));
		assertEquals(2, provider.getTablesCalls);
	}

	@Test
	public void testFailureCooldown()
	{
		FakeSchemaProvider provider = new FakeSchemaProvider();
		provider.empty = true;

		AiTableTextIndex index = new AiTableTextIndex(provider);

		assertNull(index.getTableTexts("s1"));
		assertNull(index.getTableTexts("s1"));
		assertEquals(1, provider.getTablesCalls);
	}

	private static class FakeSchemaProvider implements SchemaProvider
	{
		boolean empty = false;

		int getTablesCalls = 0;

		@Override
		public List<SimpleTable> getTables(String schemaId)
		{
			getTablesCalls++;

			if (empty)
				return new ArrayList<SimpleTable>();

			return Arrays.asList(new SimpleTable("t_order", "TABLE"));
		}

		@Override
		public Table getTable(String schemaId, String tableName)
		{
			return new Table(tableName, "TABLE");
		}

		@Override
		public String getDialect(String schemaId)
		{
			return "MySQL";
		}

		@Override
		public Map<String, String> getTableTexts(String schemaId, List<String> tableNames)
		{
			Map<String, String> re = new HashMap<String, String>();
			re.put("t_order", "ORDER_ID 订单编号");

			return re;
		}

		@Override
		public Map<String, List<String>> getTableColumnTexts(String schemaId, List<String> tableNames)
		{
			Map<String, List<String>> re = new HashMap<String, List<String>>();
			re.put("t_order", Arrays.asList("ORDER_ID 订单编号"));

			return re;
		}
	}
}
