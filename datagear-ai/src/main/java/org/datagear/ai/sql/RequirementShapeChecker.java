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

import java.util.Locale;

/**
 * 需求形态检查器。
 * <p>
 * 检查生成的SQL是否满足需求里的形状要求。与只读校验、预编译检查不同，
 * 这里发现的是「能执行但答非所问」的问题，例如需求要求按维度分组，却返回了全局合计。
 * </p>
 * <p>
 * 只做确定性的文本判定，不调用模型，因此零延迟、无额外费用。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class RequirementShapeChecker
{
	/** 表示「按维度分别统计」的中文词 */
	protected static final String[] GROUPING_WORDS = { "每个", "各家", "各个", "各", "按", "分别", "分组" };

	/**
	 * 检查需求与SQL的形态是否一致。
	 *
	 * @param requirement
	 * @param sql
	 * @return 一致返回{@code null}，否则返回提示信息
	 */
	public String check(String requirement, String sql)
	{
		if (requirement == null || requirement.isEmpty() || sql == null || sql.isEmpty())
			return null;

		String lowerSql = sql.toLowerCase(Locale.ROOT);

		if (!requiresGrouping(requirement))
			return null;

		// 窗口函数已隐含分组语义，不再要求GROUP BY
		if (lowerSql.contains("group by") || lowerSql.contains(" over "))
			return null;

		return "需求要求按维度分别统计，但SQL没有分组，会返回整体合计";
	}

	protected boolean requiresGrouping(String requirement)
	{
		for (String word : GROUPING_WORDS)
		{
			if (requirement.contains(word))
				return true;
		}

		return false;
	}
}
