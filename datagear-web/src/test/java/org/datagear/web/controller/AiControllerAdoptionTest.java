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

package org.datagear.web.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.datagear.ai.chat.ChatAnalysisResult;
import org.datagear.management.domain.AiChatSessionEntity;
import org.datagear.management.domain.AiGenRecordEntity;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.management.domain.User;
import org.datagear.management.service.AiGenRecordService;
import org.datagear.management.util.PagingQuery;
import org.datagear.management.util.Query;
import org.datagear.util.query.PagingData;
import org.junit.Test;

/**
 * {@linkplain AiController} 采纳标记逻辑测试。
 *
 * @author datagear@163.com
 *
 */
public class AiControllerAdoptionTest
{
	@Test
	public void savedRecordId_success()
	{
		StubGenRecordService service = new StubGenRecordService();
		AiController controller = buildController(service);

		ChatAnalysisResult result = new ChatAnalysisResult();
		result.setSuccess(true);
		result.setSql("SELECT 1");
		result.setCostMs(12);

		String recordId = controller.savedRecordId(result, new User("u1"), session("s1"), provider("p1"), "问题");

		assertNotNull(recordId);

		AiGenRecordEntity record = service.added.get(0);
		assertEquals(recordId, record.getId());
		assertEquals(AiGenRecordEntity.TYPE_SQL, record.getType());
		assertEquals("u1", record.getUserId());
		assertEquals("s1", record.getSchemaId());
		assertEquals("p1", record.getProviderId());
		assertEquals("问题", record.getPrompt());
		assertEquals("SELECT 1", record.getResult());
		assertFalse(record.isAdopted());
		assertEquals(12, record.getCostMs());
	}

	@Test
	public void savedRecordId_failureOrNoSql_returnsNull()
	{
		StubGenRecordService service = new StubGenRecordService();
		AiController controller = buildController(service);

		ChatAnalysisResult failed = ChatAnalysisResult.failure("模型失败", 1);
		failed.setSql("SELECT 1");

		assertNull(controller.savedRecordId(failed, new User("u1"), session("s1"), provider("p1"), "问题"));

		ChatAnalysisResult noSql = new ChatAnalysisResult();
		noSql.setSuccess(true);

		assertNull(controller.savedRecordId(noSql, new User("u1"), session("s1"), provider("p1"), "问题"));

		assertTrue(service.added.isEmpty());
	}

	@Test
	public void markRecordAdopted_ownRecord()
	{
		StubGenRecordService service = new StubGenRecordService();
		AiController controller = buildController(service);

		AiGenRecordEntity record = record("r1", "u1", false);
		service.records.put(record.getId(), record);

		controller.markRecordAdopted(new User("u1"), "r1", null);

		assertTrue(service.updated.get("r1"));
		assertEquals(Boolean.TRUE, service.updated.get("r1"));
	}

	@Test
	public void markRecordAdopted_reportsCorrection()
	{
		StubGenRecordService service = new StubGenRecordService();
		AiController controller = buildController(service);

		AiGenRecordEntity record = record("r1", "u1", false);
		record.setResult("SELECT 1");
		service.records.put(record.getId(), record);

		assertTrue(controller.markRecordAdopted(new User("u1"), "r1", "SELECT 2"));
		assertTrue(record.isAdopted());

		AiGenRecordEntity same = record("r2", "u1", false);
		same.setResult("SELECT 1");
		service.records.put(same.getId(), same);

		assertFalse(controller.markRecordAdopted(new User("u1"), "r2", " SELECT 1 "));
	}

	@Test
	public void markRecordAdopted_otherUserRecord()
	{
		StubGenRecordService service = new StubGenRecordService();
		AiController controller = buildController(service);

		AiGenRecordEntity record = record("r1", "u2", false);
		service.records.put(record.getId(), record);

		controller.markRecordAdopted(new User("u1"), "r1", null);

		assertFalse(service.updated.containsKey("r1"));
		assertFalse(record.isAdopted());
	}

	@Test
	public void markRecordAdopted_alreadyAdoptedAndBlankId()
	{
		StubGenRecordService service = new StubGenRecordService();
		AiController controller = buildController(service);

		AiGenRecordEntity record = record("r1", "u1", true);
		service.records.put(record.getId(), record);

		controller.markRecordAdopted(new User("u1"), "r1", null);
		controller.markRecordAdopted(new User("u1"), "", null);
		controller.markRecordAdopted(new User("u1"), null, null);

		assertTrue(service.updated.isEmpty());
	}

	protected AiController buildController(AiGenRecordService service)
	{
		AiController controller = new AiController();
		controller.setAiGenRecordService(service);

		return controller;
	}

	protected AiChatSessionEntity session(String schemaId)
	{
		AiChatSessionEntity session = new AiChatSessionEntity("s1");
		session.setSchemaId(schemaId);

		return session;
	}

	protected AiProviderEntity provider(String id)
	{
		return new AiProviderEntity(id);
	}

	protected AiGenRecordEntity record(String id, String userId, boolean adopted)
	{
		AiGenRecordEntity record = new AiGenRecordEntity(id);
		record.setType(AiGenRecordEntity.TYPE_SQL);
		record.setUserId(userId);
		record.setAdopted(adopted);

		return record;
	}

	/**
	 * 只实现本测试需要的追加、查询与采纳更新的记录服务桩。
	 */
	protected static class StubGenRecordService implements AiGenRecordService
	{
		protected final List<AiGenRecordEntity> added = new ArrayList<AiGenRecordEntity>();

		protected final Map<String, AiGenRecordEntity> records = new LinkedHashMap<String, AiGenRecordEntity>();

		protected final Map<String, Boolean> updated = new LinkedHashMap<String, Boolean>();

		protected final Map<String, Boolean> corrected = new LinkedHashMap<String, Boolean>();

		@Override
		public void add(AiGenRecordEntity entity)
		{
			this.added.add(entity);
			this.records.put(entity.getId(), entity);
		}

		@Override
		public boolean update(AiGenRecordEntity entity)
		{
			this.updated.put(entity.getId(), entity.isAdopted());

			return true;
		}

		@Override
		public boolean deleteById(String id)
		{
			return this.records.remove(id) != null;
		}

		@Override
		public boolean[] deleteByIds(String[] ids)
		{
			boolean[] re = new boolean[ids.length];

			for (int i = 0; i < ids.length; i++)
				re[i] = deleteById(ids[i]);

			return re;
		}

		@Override
		public AiGenRecordEntity getById(String id)
		{
			return this.records.get(id);
		}

		@Override
		public List<AiGenRecordEntity> query(Query query)
		{
			return new ArrayList<AiGenRecordEntity>(this.records.values());
		}

		@Override
		public PagingData<AiGenRecordEntity> pagingQuery(PagingQuery pagingQuery)
		{
			PagingData<AiGenRecordEntity> data = new PagingData<AiGenRecordEntity>(1, this.records.size());
			data.setItems(new ArrayList<AiGenRecordEntity>(this.records.values()));

			return data;
		}

		@Override
		public PagingData<AiGenRecordEntity> pagingQueryByUser(String userId, String type, PagingQuery pagingQuery)
		{
			return pagingQuery(pagingQuery);
		}

		@Override
		public boolean updateCorrected(String id, boolean corrected)
		{
			AiGenRecordEntity entity = this.records.get(id);

			if (entity == null)
				return false;

			entity.setCorrected(corrected);
			this.corrected.put(id, corrected);

			return true;
		}

		@Override
		public boolean updateAdopted(String id, boolean adopted)
		{
			AiGenRecordEntity entity = this.records.get(id);

			if (entity == null)
				return false;

			entity.setAdopted(adopted);
			this.updated.put(id, adopted);

			return true;
		}
	}
}
