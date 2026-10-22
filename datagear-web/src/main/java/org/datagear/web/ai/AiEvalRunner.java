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

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.datagear.ai.sql.SqlGenerationResult;
import org.datagear.ai.sql.SqlGenerationService;
import org.datagear.connection.ConnectionSource;
import org.datagear.management.domain.AiProviderEntity;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.service.AiProviderService;
import org.datagear.management.service.DtbsSourceService;
import org.datagear.management.util.DtbsSourceConnectionSupport;
import org.datagear.util.StringUtil;
import org.springframework.boot.CommandLineRunner;
import org.yaml.snakeyaml.Yaml;

/**
 * AI生成评测。
 * <p>
 * 通过启动参数{@code --ai.eval=<yaml路径>}触发，按用例生成SQL并统计可用率。
 * 用例格式：
 * </p>
 * <pre>
 * cases:
 *   - name: 按客户统计订单金额
 *     dtbsSourceId: xxxxx
 *     requirement: 按客户统计订单总金额
 *     expectTables: [customers, orders]
 *     expectFields: [NAME, AMOUNT]
 * </pre>
 *
 * @author datagear@163.com
 *
 */
public class AiEvalRunner implements CommandLineRunner
{
	public static final String EVAL_REPORT_DIR = "eval/report";

	private SqlGenerationService sqlGenerationService;

	private AiProviderService aiProviderService;

	private DtbsSourceService dtbsSourceService;

	private ConnectionSource connectionSource;

	private DtbsSourceConnectionSupport connectionSupport = new DtbsSourceConnectionSupport();

	private String configPath;

	/** 用例间隔毫秒数，用于避让调用频次限制 */
	private long intervalMs = 12500L;

	public AiEvalRunner()
	{
		super();
	}

	public AiEvalRunner(SqlGenerationService sqlGenerationService, AiProviderService aiProviderService,
			DtbsSourceService dtbsSourceService, ConnectionSource connectionSource, String configPath)
	{
		super();
		this.sqlGenerationService = sqlGenerationService;
		this.aiProviderService = aiProviderService;
		this.dtbsSourceService = dtbsSourceService;
		this.connectionSource = connectionSource;
		this.configPath = configPath;
	}

	@Override
	public void run(String... args) throws Exception
	{
		if (StringUtil.isEmpty(this.configPath))
			return;

		File configFile = new File(this.configPath);

		if (!configFile.exists())
		{
			System.out.println("[eval] 用例文件不存在：" + configFile.getAbsolutePath());
			return;
		}

		List<EvalCase> cases = loadCases(configFile);

		if (cases.isEmpty())
		{
			System.out.println("[eval] 没有用例");
			return;
		}

		AiProviderEntity provider = resolveProvider();

		if (provider == null)
		{
			System.out.println("[eval] 没有已启用的模型配置");
			return;
		}

		System.out.println("[eval] 开始评测，用例数：" + cases.size());

		List<CaseResult> results = new ArrayList<CaseResult>();

		for (int i = 0; i < cases.size(); i++)
		{
			EvalCase evalCase = cases.get(i);
			System.out.println("[eval] (" + (i + 1) + "/" + cases.size() + ") " + evalCase.name);

			results.add(evaluate(provider, evalCase));

			if (i + 1 < cases.size() && this.intervalMs > 0)
			{
				try
				{
					Thread.sleep(this.intervalMs);
				}
				catch (InterruptedException e)
				{
					Thread.currentThread().interrupt();
					break;
				}
			}
		}

		writeReport(provider, results);
	}

	@SuppressWarnings("unchecked")
	protected List<EvalCase> loadCases(File file) throws Exception
	{
		List<EvalCase> re = new ArrayList<EvalCase>();

		try (InputStream in = new FileInputStream(file))
		{
			Yaml yaml = new Yaml();
			Map<String, Object> root = yaml.loadAs(in, Map.class);

			if (root == null)
				return re;

			Object casesObj = root.get("cases");

			if (!(casesObj instanceof List))
				return re;

			for (Object item : (List<Object>) casesObj)
			{
				if (!(item instanceof Map))
					continue;

				Map<String, Object> map = (Map<String, Object>) item;

				EvalCase evalCase = new EvalCase();
				evalCase.name = asString(map.get("name"));
				evalCase.dtbsSourceId = asString(map.get("dtbsSourceId"));
				evalCase.requirement = asString(map.get("requirement"));
				evalCase.expectTables = asStringList(map.get("expectTables"));
				evalCase.expectFields = asStringList(map.get("expectFields"));

				re.add(evalCase);
			}
		}

		return re;
	}

	@SuppressWarnings("unchecked")
	protected List<String> asStringList(Object value)
	{
		List<String> re = new ArrayList<String>();

		if (value instanceof List)
		{
			for (Object item : (List<Object>) value)
				re.add(String.valueOf(item));
		}

		return re;
	}

	protected String asString(Object value)
	{
		return (value == null ? null : String.valueOf(value));
	}

	protected AiProviderEntity resolveProvider()
	{
		List<AiProviderEntity> providers = this.aiProviderService.getEnabledProviders();

		return (providers == null || providers.isEmpty() ? null : providers.get(0));
	}

	protected CaseResult evaluate(AiProviderEntity provider, EvalCase evalCase)
	{
		CaseResult result = new CaseResult();
		result.evalCase = evalCase;

		long startTime = System.currentTimeMillis();

		SqlGenerationResult generation;

		try
		{
			generation = this.sqlGenerationService.generate(provider, "eval", evalCase.dtbsSourceId, null,
					evalCase.requirement);
		}
		catch (Exception e)
		{
			result.error = e.getMessage();
			result.costMs = System.currentTimeMillis() - startTime;
			return result;
		}

		result.costMs = System.currentTimeMillis() - startTime;
		result.sql = generation.getSql();
		result.valid = generation.isSuccess();

		if (!generation.isSuccess())
		{
			result.error = generation.getError();
			return result;
		}

		result.executable = tryExecute(evalCase.dtbsSourceId, result.sql);

		String lowerSql = result.sql.toLowerCase(Locale.ROOT);

		result.tablesHit = containsAll(lowerSql, evalCase.expectTables);
		result.fieldsHit = containsAll(lowerSql, evalCase.expectFields);

		return result;
	}

	protected boolean containsAll(String lowerSql, List<String> expected)
	{
		if (expected == null || expected.isEmpty())
			return true;

		for (String item : expected)
		{
			if (item == null)
				continue;

			if (!lowerSql.contains(item.toLowerCase(Locale.ROOT)))
				return false;
		}

		return true;
	}

	protected boolean tryExecute(String dtbsSourceId, String sql)
	{
		Connection cn = null;

		try
		{
			DtbsSource dtbsSource = this.dtbsSourceService.getById(dtbsSourceId);

			if (dtbsSource == null)
				return false;

			cn = this.connectionSupport.getDtbsSourceConnection(this.connectionSource, dtbsSource);

			try (Statement st = cn.createStatement())
			{
				st.setMaxRows(1);

				try (ResultSet rs = st.executeQuery(sql))
				{
					rs.next();
				}
			}

			return true;
		}
		catch (Exception e)
		{
			return false;
		}
		finally
		{
			if (cn != null)
			{
				try
				{
					cn.close();
				}
				catch (Exception ignore)
				{
				}
			}
		}
	}

	protected void writeReport(AiProviderEntity provider, List<CaseResult> results) throws Exception
	{
		File dir = new File(EVAL_REPORT_DIR);
		dir.mkdirs();

		String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
		File reportFile = new File(dir, "eval-" + stamp + ".md");

		int valid = 0, executable = 0, tablesHit = 0, fieldsHit = 0;
		long totalCost = 0;

		for (CaseResult result : results)
		{
			if (result.valid)
				valid++;
			if (result.executable)
				executable++;
			if (result.tablesHit)
				tablesHit++;
			if (result.fieldsHit)
				fieldsHit++;

			totalCost += result.costMs;
		}

		int total = results.size();

		StringBuilder sb = new StringBuilder();
		sb.append("# AI生成评测报告\n\n");
		sb.append("- 时间：").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())).append("\n");
		sb.append("- 模型：").append(provider.getName()).append(" / ").append(provider.getModel()).append("\n");
		sb.append("- 用例数：").append(total).append("\n");
		sb.append("- 只读校验通过：").append(valid).append(" (").append(percent(valid, total)).append(")\n");
		sb.append("- 可执行：").append(executable).append(" (").append(percent(executable, total)).append(")\n");
		sb.append("- 期望表命中：").append(tablesHit).append(" (").append(percent(tablesHit, total)).append(")\n");
		sb.append("- 期望字段命中：").append(fieldsHit).append(" (").append(percent(fieldsHit, total)).append(")\n");
		sb.append("- 平均耗时：").append(total == 0 ? 0 : totalCost / total).append(" ms\n\n");

		sb.append("| 用例 | 校验 | 可执行 | 表命中 | 字段命中 | 耗时(ms) | 备注 |\n");
		sb.append("|---|---|---|---|---|---|---|\n");

		for (CaseResult result : results)
		{
			sb.append("| ").append(escape(result.evalCase.name));
			sb.append(" | ").append(result.valid ? "是" : "否");
			sb.append(" | ").append(result.executable ? "是" : "否");
			sb.append(" | ").append(result.tablesHit ? "是" : "否");
			sb.append(" | ").append(result.fieldsHit ? "是" : "否");
			sb.append(" | ").append(result.costMs);
			sb.append(" | ").append(escape(result.error == null ? "" : result.error)).append(" |\n");
		}

		sb.append("\n## 生成的SQL\n\n");

		for (CaseResult result : results)
		{
			sb.append("### ").append(result.evalCase.name).append("\n\n");
			sb.append("需求：").append(result.evalCase.requirement).append("\n\n");

			if (result.sql != null)
			{
				sb.append("```sql\n").append(result.sql).append("\n```\n\n");
			}
			else
			{
				sb.append("失败：").append(result.error).append("\n\n");
			}
		}

		try (PrintWriter writer = new PrintWriter(reportFile, StandardCharsets.UTF_8.name()))
		{
			writer.print(sb.toString());
		}

		System.out.println("[eval] 报告：" + reportFile.getAbsolutePath());
		System.out.println("[eval] 校验通过 " + valid + "/" + total + "，可执行 " + executable + "/" + total
				+ "，表命中 " + tablesHit + "/" + total + "，字段命中 " + fieldsHit + "/" + total);
	}

	protected int percent(int value, int total)
	{
		return (total == 0 ? 0 : value * 100 / total);
	}

	protected String escape(String text)
	{
		return (text == null ? "" : text.replace("|", "\\|").replace("\n", " "));
	}

	public String getConfigPath()
	{
		return configPath;
	}

	public void setConfigPath(String configPath)
	{
		this.configPath = configPath;
	}

	public long getIntervalMs()
	{
		return intervalMs;
	}

	public void setIntervalMs(long intervalMs)
	{
		this.intervalMs = intervalMs;
	}

	/**
	 * 评测用例。
	 */
	public static class EvalCase
	{
		private String name;

		private String dtbsSourceId;

		private String requirement;

		private List<String> expectTables = new ArrayList<String>();

		private List<String> expectFields = new ArrayList<String>();
	}

	/**
	 * 用例结果。
	 */
	public static class CaseResult
	{
		private EvalCase evalCase;

		private String sql;

		private String error;

		private boolean valid;

		private boolean executable;

		private boolean tablesHit;

		private boolean fieldsHit;

		private long costMs;
	}
}
