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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import org.junit.Test;

/**
 * {@linkplain AiEvalRunner}单元测试。
 *
 * @author datagear@163.com
 *
 */
public class AiEvalRunnerTest
{
	@Test
	public void testLoadCasesWithDialectAndChat() throws Exception
	{
		String yaml = "dialect: mysql\n" //
				+ "thresholds:\n" //
				+ "  valid: 100\n" //
				+ "  executable: 90\n" //
				+ "cases:\n" //
				+ "  - name: sql-case\n" //
				+ "    dtbsSourceId: s1\n" //
				+ "    requirement: 统计订单\n" //
				+ "    expectTables: [orders]\n" //
				+ "  - name: chat-case\n" //
				+ "    type: chat\n" //
				+ "    dialect: postgresql\n" //
				+ "    dtbsSourceId: s2\n" //
				+ "    requirement: 分析订单\n";

		File file = File.createTempFile("ai-eval", ".yml");
		file.deleteOnExit();
		Files.write(file.toPath(), yaml.getBytes(StandardCharsets.UTF_8));

		AiEvalRunner runner = new AiEvalRunner();
		List<AiEvalRunner.EvalCase> cases = runner.loadCases(file);

		assertEquals(2, cases.size());

		AiEvalRunner.EvalCase first = cases.get(0);
		assertEquals("sql-case", first.getName());
		assertEquals("mysql", first.getDialect());
		assertFalse(first.isChat());

		AiEvalRunner.EvalCase second = cases.get(1);
		assertEquals("postgresql", second.getDialect());
		assertTrue(second.isChat());
	}

	@Test
	public void testMeetsThresholds()
	{
		AiEvalRunner runner = new AiEvalRunner();

		assertTrue(runner.meetsThresholds(20, 20, 19, 18, 17, 17));
		assertFalse(runner.meetsThresholds(20, 19, 19, 18, 17, 17));
		assertFalse(runner.meetsThresholds(20, 20, 17, 18, 17, 17));
		assertFalse(runner.meetsThresholds(20, 20, 19, 16, 17, 17));
		assertFalse(runner.meetsThresholds(20, 20, 19, 18, 17, 15));
		assertTrue(runner.meetsThresholds(20, 20, 19, 18, 17, 17, 10, 10, 9));
		assertFalse(runner.meetsThresholds(20, 20, 19, 18, 17, 17, 10, 9, 9));
		assertFalse(runner.meetsThresholds(0, 0, 0, 0, 0, 0));
	}
}
