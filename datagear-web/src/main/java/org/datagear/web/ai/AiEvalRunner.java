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

import org.datagear.ai.chat.ChatAnalysisRequest;
import org.datagear.ai.chat.ChatAnalysisResult;
import org.datagear.ai.chat.ChatAnalysisService;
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

	/** 默认阈值：只读校验通过率 */
	public static final int DEFAULT_VALID_THRESHOLD = 100;

	/** 默认阈值：可执行率 */
	public static final int DEFAULT_EXECUTABLE_THRESHOLD = 90;

	/** 默认阈值：期望表命中率 */
	public static final int DEFAULT_TABLES_HIT_THRESHOLD = 85;

	/** 默认阈值：期望字段命中率 */
	public static final int DEFAULT_FIELDS_HIT_THRESHOLD = 80;

	/** 失败归类 */
	public static final String CATEGORY_PASS = "通过";

	public static final String CATEGORY_MODEL = "模型失败";

	public static final String CATEGORY_VALIDATION = "只读校验";

	public static final String CATEGORY_EXECUTE = "执行失败";

	public static final String CATEGORY_TABLES = "表未命中";

	public static final String CATEGORY_FIELDS = "字段未命中";

	public static final String CATEGORY_ANSWER = "结论为空";

	private SqlGenerationService sqlGenerationService;

	private ChatAnalysisService chatAnalysisService;

	private AiProviderService aiProviderService;

	private DtbsSourceService dtbsSourceService;

	private ConnectionSource connectionSource;

	private DtbsSourceConnectionSupport connectionSupport = new DtbsSourceConnectionSupport();

	private String configPath;

	private int validThreshold = DEFAULT_VALID_THRESHOLD;

	private int executableThreshold = DEFAULT_EXECUTABLE_THRESHOLD;

	private int tablesHitThreshold = DEFAULT_TABLES_HIT_THRESHOLD;

	private int fieldsHitThreshold = DEFAULT_FIELDS_HIT_THRESHOLD;

	/** 用例间隔毫秒数，用于避让调用频次限制 */
	private long intervalMs = 12500L;

	public AiEvalRunner()
	{
		super();
	}

	public AiEvalRunner(SqlGenerationService sqlGenerationService, ChatAnalysisService chatAnalysisService,
			AiProviderService aiProviderService, DtbsSourceService dtbsSourceService,
			ConnectionSource connectionSource, String configPath)
	{
		super();
		this.sqlGenerationService = sqlGenerationService;
		this.chatAnalysisService = chatAnalysisService;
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

			readThresholds(root);

			String defaultDialect = asString(root.get("dialect"));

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
				evalCase.dialect = asString(map.get("dialect"));

				if (StringUtil.isEmpty(evalCase.dialect))
					evalCase.dialect = defaultDialect;

				evalCase.chat = "chat".equalsIgnoreCase(asString(map.get("type")));

				re.add(evalCase);
			}
		}

		return re;
	}

	@SuppressWarnings("unchecked")
	protected void readThresholds(Map<String, Object> root)
	{
		Object thresholdsObj = root.get("thresholds");

		if (!(thresholdsObj instanceof Map))
			return;

		Map<String, Object> thresholds = (Map<String, Object>) thresholdsObj;

		this.validThreshold = asInt(thresholds.get("valid"), this.validThreshold);
		this.executableThreshold = asInt(thresholds.get("executable"), this.executableThreshold);
		this.tablesHitThreshold = asInt(thresholds.get("tablesHit"), this.tablesHitThreshold);
		this.fieldsHitThreshold = asInt(thresholds.get("fieldsHit"), this.fieldsHitThreshold);
	}

	protected int asInt(Object value, int defaultValue)
	{
		if (value instanceof Number)
			return ((Number) value).intValue();

		if (value != null)
		{
			try
			{
				return Integer.parseInt(String.valueOf(value).trim());
			}
			catch (NumberFormatException e)
			{
			}
		}

		return defaultValue;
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

	/**
	 * 每个用例使用独立用户标识，避免被调用频次限制拦截。
	 *
	 * @param evalCase
	 * @return
	 */
	protected String evalUserId(EvalCase evalCase)
	{
		return "eval-" + (evalCase.name == null ? "" : Integer.toHexString(evalCase.name.hashCode()));
	}

	protected CaseResult evaluate(AiProviderEntity provider, EvalCase evalCase)	{
		if (evalCase.chat)
			return evaluateChat(provider, evalCase);

		return evaluateSql(provider, evalCase);
	}

	/**
	 * 评测工作台两阶段链路：要求生成SQL且结论文本非空。
	 *
	 * @param provider
	 * @param evalCase
	 * @return
	 */
	protected CaseResult evaluateChat(AiProviderEntity provider, EvalCase evalCase)
	{
		CaseResult result = new CaseResult();
		result.evalCase = evalCase;

		long startTime = System.currentTimeMillis();

		ChatAnalysisRequest request = new ChatAnalysisRequest();
		request.setProvider(provider);
		request.setUserId(evalUserId(evalCase));
		request.setSchemaId(evalCase.dtbsSourceId);
		request.setQuestion(evalCase.requirement);
		request.setMaxRows(10);
		request.setTimeoutSeconds(30);
		request.setSampleRows(0);
		request.setMaxTurns(20);

		ChatAnalysisResult analysis;

		try
		{
			analysis = this.chatAnalysisService.analyze(request, null);
		}
		catch (Exception e)
		{
			result.error = e.getMessage();
			result.costMs = System.currentTimeMillis() - startTime;
			return result;
		}

		result.costMs = System.currentTimeMillis() - startTime;
		result.sql = analysis.getSql();

		if (!analysis.isSuccess())
		{
			result.error = analysis.getError();
			return result;
		}

		result.valid = !StringUtil.isEmpty(result.sql);
		result.answerOk = !StringUtil.isEmpty(analysis.getAnswer());
		result.executable = (analysis.getExecution() != null && analysis.getExecution().isSuccess());

		if (StringUtil.isEmpty(result.sql))
		{
			result.error = "未生成SQL";
			return result;
		}

		String lowerSql = result.sql.toLowerCase(Locale.ROOT);
		result.tablesHit = containsAll(lowerSql, evalCase.expectTables);
		result.fieldsHit = containsAll(lowerSql, evalCase.expectFields);

		if (!result.answerOk)
			result.error = "结论为空";

		return result;
	}

	protected CaseResult evaluateSql(AiProviderEntity provider, EvalCase evalCase)
	{
		CaseResult result = new CaseResult();
		result.evalCase = evalCase;

		long startTime = System.currentTimeMillis();

		SqlGenerationResult generation;

		try
		{
			generation = this.sqlGenerationService.generate(provider, evalUserId(evalCase), evalCase.dtbsSourceId,
					null, evalCase.requirement);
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

		int valid = 0, executable = 0, tablesHit = 0, fieldsHit = 0, answerOk = 0, chatTotal = 0;
		long totalCost = 0;

		Map<String, List<CaseResult>> byDialect = new java.util.LinkedHashMap<String, List<CaseResult>>();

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

			if (result.evalCase.chat)
			{
				chatTotal++;

				if (result.answerOk)
					answerOk++;
			}

			totalCost += result.costMs;

			String dialect = (StringUtil.isEmpty(result.evalCase.dialect) ? "未标注" : result.evalCase.dialect);
			byDialect.computeIfAbsent(dialect, k -> new ArrayList<CaseResult>()).add(result);
		}

		int total = results.size();
		boolean thresholdPassed = meetsThresholds(total, valid, executable, tablesHit, fieldsHit);

		StringBuilder sb = new StringBuilder();
		sb.append("# AI生成评测报告\n\n");
		sb.append("- 时间：").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())).append("\n");
		sb.append("- 模型：").append(provider.getName()).append(" / ").append(provider.getModel()).append("\n");
		sb.append("- 用例数：").append(total).append("\n");
		sb.append("- 只读校验通过：").append(valid).append(" (").append(percent(valid, total)).append(")\n");
		sb.append("- 可执行：").append(executable).append(" (").append(percent(executable, total)).append(")\n");
		sb.append("- 期望表命中：").append(tablesHit).append(" (").append(percent(tablesHit, total)).append(")\n");
		sb.append("- 期望字段命中：").append(fieldsHit).append(" (").append(percent(fieldsHit, total)).append(")\n");

		if (chatTotal > 0)
			sb.append("- 工作台结论非空：").append(answerOk).append("/").append(chatTotal).append(" (")
					.append(percent(answerOk, chatTotal)).append(")\n");

		sb.append("- 平均耗时：").append(total == 0 ? 0 : totalCost / total).append(" ms\n");
		sb.append("- 阈值判定：").append(thresholdPassed ? "通过" : "未通过").append("\n\n");

		sb.append("## 阈值\n\n");
		sb.append("| 指标 | 实际 | 阈值 | 结果 |\n");
		sb.append("|---|---|---|---|\n");
		sb.append(thresholdRow("只读校验", percent(valid, total), this.validThreshold));
		sb.append(thresholdRow("可执行", percent(executable, total), this.executableThreshold));
		sb.append(thresholdRow("期望表命中", percent(tablesHit, total), this.tablesHitThreshold));
		sb.append(thresholdRow("期望字段命中", percent(fieldsHit, total), this.fieldsHitThreshold));
		sb.append("\n");

		sb.append("## 按方言\n\n");
		sb.append("| 方言 | 用例 | 校验 | 可执行 | 表命中 | 字段命中 | 结论非空 |\n");
		sb.append("|---|---|---|---|---|---|---|\n");

		for (Map.Entry<String, List<CaseResult>> entry : byDialect.entrySet())
		{
			List<CaseResult> dialectResults = entry.getValue();
			int dTotal = dialectResults.size();
			int dValid = 0, dExecutable = 0, dTables = 0, dFields = 0, dAnswer = 0, dChat = 0;

			for (CaseResult result : dialectResults)
			{
				if (result.valid)
					dValid++;
				if (result.executable)
					dExecutable++;
				if (result.tablesHit)
					dTables++;
				if (result.fieldsHit)
					dFields++;

				if (result.evalCase.chat)
				{
					dChat++;

					if (result.answerOk)
						dAnswer++;
				}
			}

			sb.append("| ").append(entry.getKey()).append(" | ").append(dTotal);
			sb.append(" | ").append(percent(dValid, dTotal)).append("%");
			sb.append(" | ").append(percent(dExecutable, dTotal)).append("%");
			sb.append(" | ").append(percent(dTables, dTotal)).append("%");
			sb.append(" | ").append(percent(dFields, dTotal)).append("%");
			sb.append(" | ").append(dChat == 0 ? "-" : percent(dAnswer, dChat) + "%").append(" |\n");
		}

		sb.append("\n## 用例明细\n\n");
		sb.append("| 用例 | 方言 | 类型 | 校验 | 可执行 | 表命中 | 字段命中 | 结论非空 | 归类 | 耗时(ms) | 备注 |\n");
		sb.append("|---|---|---|---|---|---|---|---|---|---|---|\n");

		for (CaseResult result : results)
		{
			sb.append("| ").append(escape(result.evalCase.name));
			sb.append(" | ").append(escape(result.evalCase.dialect));
			sb.append(" | ").append(result.evalCase.chat ? "工作台" : "SQL");
			sb.append(" | ").append(result.valid ? "是" : "否");
			sb.append(" | ").append(result.executable ? "是" : "否");
			sb.append(" | ").append(result.tablesHit ? "是" : "否");
			sb.append(" | ").append(result.fieldsHit ? "是" : "否");
			sb.append(" | ").append(result.evalCase.chat ? (result.answerOk ? "是" : "否") : "-");
			sb.append(" | ").append(category(result));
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
		System.out.println("[eval] 阈值判定：" + (thresholdPassed ? "通过" : "未通过"));

		if (!thresholdPassed)
			throw new IllegalStateException("[eval] 评测未达阈值");
	}

	protected boolean meetsThresholds(int total, int valid, int executable, int tablesHit, int fieldsHit)
	{
		if (total == 0)
			return false;

		return percent(valid, total) >= this.validThreshold
				&& percent(executable, total) >= this.executableThreshold
				&& percent(tablesHit, total) >= this.tablesHitThreshold
				&& percent(fieldsHit, total) >= this.fieldsHitThreshold;
	}

	protected String thresholdRow(String name, int actual, int threshold)
	{
		return "| " + name + " | " + actual + "% | " + threshold + "% | " + (actual >= threshold ? "通过" : "未通过")
				+ " |\n";
	}

	/**
	 * 归类失败原因，便于快速定位。
	 *
	 * @param result
	 * @return
	 */
	protected String category(CaseResult result)
	{
		if (result.error != null && !result.valid)
		{
			if (result.evalCase.chat && result.sql != null)
				return CATEGORY_VALIDATION;

			return CATEGORY_MODEL;
		}

		if (!result.valid)
			return CATEGORY_VALIDATION;

		if (!result.executable && !result.evalCase.chat)
			return CATEGORY_EXECUTE;

		if (!result.tablesHit)
			return CATEGORY_TABLES;

		if (!result.fieldsHit)
			return CATEGORY_FIELDS;

		if (result.evalCase.chat && !result.answerOk)
			return CATEGORY_ANSWER;

		return CATEGORY_PASS;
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

		/** 数据库方言 */
		private String dialect = "";

		/** 是否为工作台两阶段用例 */
		private boolean chat = false;

		public String getName()
		{
			return name;
		}

		public String getDtbsSourceId()
		{
			return dtbsSourceId;
		}

		public String getRequirement()
		{
			return requirement;
		}

		public List<String> getExpectTables()
		{
			return expectTables;
		}

		public List<String> getExpectFields()
		{
			return expectFields;
		}

		public String getDialect()
		{
			return dialect;
		}

		public boolean isChat()
		{
			return chat;
		}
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

		private boolean answerOk;

		private long costMs;

		public EvalCase getEvalCase()
		{
			return evalCase;
		}

		public String getSql()
		{
			return sql;
		}

		public String getError()
		{
			return error;
		}

		public boolean isValid()
		{
			return valid;
		}

		public boolean isExecutable()
		{
			return executable;
		}

		public boolean isTablesHit()
		{
			return tablesHit;
		}

		public boolean isFieldsHit()
		{
			return fieldsHit;
		}

		public boolean isAnswerOk()
		{
			return answerOk;
		}

		public long getCostMs()
		{
			return costMs;
		}
	}
}
