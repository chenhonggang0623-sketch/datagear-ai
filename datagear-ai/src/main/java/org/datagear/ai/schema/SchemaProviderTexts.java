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

import java.util.List;
import java.util.Map;

import org.datagear.meta.Column;
import org.datagear.meta.Table;
import org.datagear.util.StringUtil;

/**
 * {@linkplain TableTextProvider}通用实现工具。
 * <p>
 * 基于{@linkplain SchemaProvider}读取列名与列注释，供表选择阶段做列级召回。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public final class SchemaProviderTexts
{
	private SchemaProviderTexts()
	{
		super();
	}

	/**
	 * 由表元数据构建匹配文本。
	 *
	 * @param table
	 * @return 无可用元数据时返回{@code null}
	 */
	public static String text(Table table)
	{
		if (table == null || table.getColumns() == null)
			return null;

		StringBuilder sb = new StringBuilder();

		for (Column column : table.getColumns())
		{
			sb.append(column.getName());

			if (!StringUtil.isEmpty(column.getComment()))
				sb.append(" ").append(column.getComment());

			sb.append(" ");
		}

		return sb.toString().trim();
	}

	/**
	 * 构建固定数据源的表文本提供者。
	 *
	 * @param schemaProvider
	 * @param schemaId
	 * @return
	 */
	public static TableTextProvider provider(final SchemaProvider schemaProvider, final String schemaId)
	{
		return new TableTextProvider()
		{
			@Override
			public Map<String, String> getTableTexts(List<String> tableNames)
			{
				if (schemaProvider == null || StringUtil.isEmpty(schemaId) || tableNames == null
						|| tableNames.isEmpty())
					return null;

				return schemaProvider.getTableTexts(schemaId, tableNames);
			}
		};
	}
}
