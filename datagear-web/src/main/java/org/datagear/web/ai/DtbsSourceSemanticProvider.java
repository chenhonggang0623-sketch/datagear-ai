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
import java.util.List;

import org.datagear.ai.schema.SemanticEntry;
import org.datagear.ai.schema.SemanticProvider;
import org.datagear.management.domain.AiSemanticEntity;
import org.datagear.management.service.AiSemanticService;

/**
 * 基于平台持久化数据的语义层提供者。
 *
 * @author datagear@163.com
 *
 */
public class DtbsSourceSemanticProvider implements SemanticProvider
{
	private AiSemanticService aiSemanticService;

	public DtbsSourceSemanticProvider()
	{
		super();
	}

	public DtbsSourceSemanticProvider(AiSemanticService aiSemanticService)
	{
		super();
		this.aiSemanticService = aiSemanticService;
	}

	public AiSemanticService getAiSemanticService()
	{
		return aiSemanticService;
	}

	public void setAiSemanticService(AiSemanticService aiSemanticService)
	{
		this.aiSemanticService = aiSemanticService;
	}

	@Override
	public List<SemanticEntry> getSemantics(String schemaId)
	{
		List<AiSemanticEntity> entities = this.aiSemanticService.getBySchemaId(schemaId);
		List<SemanticEntry> re = new ArrayList<SemanticEntry>(entities.size());

		for (AiSemanticEntity entity : entities)
		{
			SemanticEntry entry = new SemanticEntry();
			entry.setType(entity.getType());
			entry.setTableName(entity.getTableName());
			entry.setColumnName(entity.getColumnName());
			entry.setName(entity.getName());
			entry.setSynonyms(entity.getSynonyms());
			entry.setDefinition(entity.getDefinition());
			entry.setExampleQuestion(entity.getExampleQuestion());
			entry.setExampleSql(entity.getExampleSql());

			re.add(entry);
		}

		return re;
	}
}
