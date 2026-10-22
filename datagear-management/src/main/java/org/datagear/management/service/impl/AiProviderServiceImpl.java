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

package org.datagear.management.service.impl;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.session.SqlSessionFactory;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.management.service.AiProviderService;
import org.datagear.management.util.Query;
import org.datagear.management.util.dialect.MbSqlDialect;
import org.datagear.util.StringUtil;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.security.crypto.encrypt.TextEncryptor;

/**
 * {@linkplain AiProviderService}实现类。
 *
 * @author datagear@163.com
 *
 */
public class AiProviderServiceImpl extends AbstractMybatisEntityService<String, AiProviderEntity>
		implements AiProviderService
{
	protected static final String SQL_NAMESPACE = AiProviderEntity.class.getName();

	/** 密钥加密器，为{@code null}时不加密 */
	private TextEncryptor textEncryptor;

	public AiProviderServiceImpl()
	{
		super();
	}

	public AiProviderServiceImpl(SqlSessionFactory sqlSessionFactory, MbSqlDialect dialect)
	{
		super(sqlSessionFactory, dialect);
	}

	public AiProviderServiceImpl(SqlSessionTemplate sqlSessionTemplate, MbSqlDialect dialect)
	{
		super(sqlSessionTemplate, dialect);
	}

	@Override
	public List<AiProviderEntity> getEnabledProviders()
	{
		Map<String, Object> params = buildParamMap();
		params.put("enabledOnly", true);

		return query("query", new Query(), params, true);
	}

	@Override
	public AiProviderEntity getEnabledProvider(String id)
	{
		AiProviderEntity entity = getById(id);

		if (entity == null || !entity.isEnabled())
			return null;

		return entity;
	}

	@Override
	protected String getSqlNamespace()
	{
		return SQL_NAMESPACE;
	}

	public TextEncryptor getTextEncryptor()
	{
		return textEncryptor;
	}

	public void setTextEncryptor(TextEncryptor textEncryptor)
	{
		this.textEncryptor = textEncryptor;
	}

	@Override
	protected void add(AiProviderEntity entity, Map<String, Object> params)
	{
		encryptApiKey(entity);
		super.add(entity, params);
	}

	@Override
	protected boolean update(AiProviderEntity entity, Map<String, Object> params)
	{
		encryptApiKey(entity);
		return super.update(entity, params);
	}

	@Override
	protected AiProviderEntity postProcessGet(AiProviderEntity entity)
	{
		decryptApiKey(entity);
		return entity;
	}

	@Override
	protected void postProcessQuery(List<AiProviderEntity> entities)
	{
		for (AiProviderEntity entity : entities)
			decryptApiKey(entity);
	}

	protected void encryptApiKey(AiProviderEntity entity)
	{
		if (this.textEncryptor == null)
			return;

		String apiKey = entity.getApiKey();

		if (StringUtil.isEmpty(apiKey))
		{
			entity.setApiKey(null);
			return;
		}

		entity.setApiKey(this.textEncryptor.encrypt(apiKey));
	}

	protected void decryptApiKey(AiProviderEntity entity)
	{
		if (this.textEncryptor == null)
			return;

		String apiKey = entity.getApiKey();

		if (StringUtil.isEmpty(apiKey))
			return;

		entity.setApiKey(this.textEncryptor.decrypt(apiKey));
	}
}
