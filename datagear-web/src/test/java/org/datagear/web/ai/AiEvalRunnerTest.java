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
import static org.junit.Assert.assertNull;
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

	@Test
	public void testLoadCasesWithReferenceSql() throws Exception
	{
		String yaml = "cases:\n" //
				+ "  - name: with-ref\n" //
				+ "    dtbsSourceId: s1\n" //
				+ "    requirement: 统计订单\n" //
				+ "    referenceSql: SELECT COUNT(*) FROM T_ORD_MAIN\n" //
				+ "  - name: without-ref\n" //
				+ "    dtbsSourceId: s1\n" //
				+ "    requirement: 统计客户\n";

		File file = File.createTempFile("ai-eval-ref", ".yml");
		file.deleteOnExit();
		Files.write(file.toPath(), yaml.getBytes(StandardCharsets.UTF_8));

		List<AiEvalRunner.EvalCase> cases = new AiEvalRunner().loadCases(file);

		assertEquals(2, cases.size());
		assertEquals("SELECT COUNT(*) FROM T_ORD_MAIN", cases.get(0).getReferenceSql());
		assertNull(cases.get(1).getReferenceSql());
	}

	@Test
	public void testMeetsThresholdsWithExact()
	{
		AiEvalRunner runner = new AiEvalRunner();

		assertFalse(runner.meetsThresholds(20, 20, 19, 18, 17, 17, 0, 0, 0, 20, 16));
		assertTrue(runner.meetsThresholds(20, 20, 19, 18, 17, 17, 0, 0, 0, 20, 17));
		assertTrue(runner.meetsThresholds(20, 20, 19, 18, 17, 17, 0, 0, 0, 0, 0));
	}

	@Test
	public void testNormalizeValue()
	{
		AiEvalRunner runner = new AiEvalRunner();

		assertEquals("\u0000NULL", runner.normalizeValue(null));
		assertEquals("1", runner.normalizeValue(new java.math.BigDecimal("1.00")));
		assertEquals("1.5", runner.normalizeValue(new java.math.BigDecimal("1.50")));
		assertEquals("0.3333", runner.normalizeValue(new java.math.BigDecimal("0.33333333")));
		assertEquals("已支付", runner.normalizeValue(" 已支付 "));
		assertEquals("[binary]", runner.normalizeValue(new byte[] { 1, 2 }));
	}
}
