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

/**
 * 表匹配文本提供者。
 * <p>
 * 表选择阶段除表名与注释外，还可结合列名、列注释做召回。批量接口便于实现方复用一次数据库连接，
 * 调用方只应传入已按表名预筛的候选表。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public interface TableTextProvider
{
	/**
	 * 批量获取表的附加匹配文本。
	 *
	 * @param tableNames
	 *            表名
	 * @return 表名 - 文本，无内容的表可不出现在结果中
	 */
	Map<String, String> getTableTexts(List<String> tableNames);
}
