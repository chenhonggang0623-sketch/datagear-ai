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

package org.datagear.ai.sql;

/**
 * 多轮SQL生成的历史消息。
 *
 * @author datagear@163.com
 *
 */
public class SqlHistoryMessage
{
	/** 角色：用户 */
	public static final String ROLE_USER = "USER";

	/** 角色：助手 */
	public static final String ROLE_ASSISTANT = "ASSISTANT";

	/** 角色 */
	private String role;

	/** 消息内容；助手消息中为失败原因或说明 */
	private String content;

	/** 助手消息生成的SQL */
	private String sql;

	public SqlHistoryMessage()
	{
		super();
	}

	public SqlHistoryMessage(String role, String content, String sql)
	{
		super();
		this.role = role;
		this.content = content;
		this.sql = sql;
	}

	public String getRole()
	{
		return role;
	}

	public void setRole(String role)
	{
		this.role = role;
	}

	public String getContent()
	{
		return content;
	}

	public void setContent(String content)
	{
		this.content = content;
	}

	public String getSql()
	{
		return sql;
	}

	public void setSql(String sql)
	{
		this.sql = sql;
	}
}
