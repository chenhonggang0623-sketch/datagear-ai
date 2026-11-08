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
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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

	/** 默认阈值：有结果数据率 */
	public static final int DEFAULT_ROWS_HIT_THRESHOLD = 80;

	/** 默认阈值：候选表召回率 */
	public static final int DEFAULT_RECALL40_THRESHOLD = 95;

	/** 默认阈值：选中表召回率 */
	public static final int DEFAULT_RECALL8_THRESHOLD = 85;

	/** 默认阈值：执行准确率，即生成结果与参照SQL结果一致的比例 */
	public static final int DEFAULT_EXACT_THRESHOLD = 85;

	/** 结果比对最多读取的行数 */
	public static final int EX_MAX_ROWS = 5000;

	/** 结果比对时数值保留的小数位，容忍模型四舍五入到分或百分点 */
	public static final int EX_SCALE = 2;

	/** 宽松比对允许搜索的列数上限，超过则不做子集匹配 */
	public static final int MAX_SUBSET_COLUMNS = 10;

	/** 失败归类 */
	public static final String CATEGORY_PASS = "通过";

	public static final String CATEGORY_MODEL = "模型失败";

	public static final String CATEGORY_VALIDATION = "只读校验";

	public static final String CATEGORY_EXECUTE = "执行失败";

	public static final String CATEGORY_TABLES = "表未命中";

	public static final String CATEGORY_RECALL = "召回失败";

	public static final String CATEGORY_SELECT = "选表失败";

	public static final String CATEGORY_FIELDS = "字段未命中";

	public static final String CATEGORY_ROWS = "无结果数据";

	/** 执行结果与参照SQL不一致 */
	public static final String CATEGORY_EXACT = "结果不一致";

	public static final String CATEGORY_ANSWER = "结论为空";

	/** 外部限流，不计入产品指标 */
	public static final String CATEGORY_RATE_LIMIT = "环境限流";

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

	private int rowsHitThreshold = DEFAULT_ROWS_HIT_THRESHOLD;

	private int recall40Threshold = DEFAULT_RECALL40_THRESHOLD;

	private int recall8Threshold = DEFAULT_RECALL8_THRESHOLD;

	private int exactThreshold = DEFAULT_EXACT_THRESHOLD;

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

		boolean passed;

		try
		{
			writeReport(provider, results);
			passed = true;
		}
		catch (IllegalStateException e)
		{
			passed = false;
		}

		// 评测是一次性任务：报告写完后必须退出，否则Spring容器与内嵌服务器会一直挂住进程
		System.exit(passed ? 0 : 1);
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
				evalCase.referenceSql = asString(map.get("referenceSql"));
				evalCase.skipExact = "true".equalsIgnoreCase(asString(map.get("skipExact")));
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
		this.rowsHitThreshold = asInt(thresholds.get("rows"), this.rowsHitThreshold);
		this.recall40Threshold = asInt(thresholds.get("recall40"), this.recall40Threshold);
		this.recall8Threshold = asInt(thresholds.get("recall8"), this.recall8Threshold);
		this.exactThreshold = asInt(thresholds.get("exact"), this.exactThreshold);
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
		// 以数据源创建者身份执行，保证数据权限校验与真实使用一致
		DtbsSource dtbsSource = this.dtbsSourceService.getById(evalCase.dtbsSourceId);

		if (dtbsSource != null && dtbsSource.getCreateUser() != null
				&& !StringUtil.isEmpty(dtbsSource.getCreateUser().getId()))
			return dtbsSource.getCreateUser().getId();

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
		result.rowsOk = (result.executable && analysis.getExecution().getRowCount() > 0);

		if (StringUtil.isEmpty(result.sql))
		{
			result.error = "未生成SQL";
			return result;
		}

		String lowerSql = result.sql.toLowerCase(Locale.ROOT);
		result.tablesHit = containsAll(lowerSql, evalCase.expectTables);
		result.fieldsHit = containsAll(lowerSql, evalCase.expectFields);

		if (result.executable)
			compareWithReference(result);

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
					null, evalCase.requirement, false);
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

		result.hasRecall = true;
		result.recall40 = containsAllTables(generation.getCandidateTables(), evalCase.expectTables);
		result.recall8 = containsAllTables(generation.getSelectedTables(), evalCase.expectTables);

		ExecuteInfo execution = tryExecute(evalCase.dtbsSourceId, result.sql);

		result.executable = execution.success;
		result.rowsOk = execution.rowCount > 0;

		if (!execution.success)
			result.error = execution.error;

		String lowerSql = result.sql.toLowerCase(Locale.ROOT);

		result.tablesHit = containsAll(lowerSql, evalCase.expectTables);
		result.fieldsHit = containsAll(lowerSql, evalCase.expectFields);

		if (execution.success)
			compareWithReference(result);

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

	/**
	 * 期望表是否全部包含在给定表名集合中（大小写不敏感）。
	 */
	protected boolean containsAllTables(List<String> tables, List<String> expected)
	{
		if (expected == null || expected.isEmpty())
			return true;

		if (tables == null)
			return false;

		Set<String> lowerTables = new HashSet<String>();

		for (String table : tables)
		{
			if (table != null)
				lowerTables.add(table.toLowerCase(Locale.ROOT));
		}

		for (String item : expected)
		{
			if (item == null)
				continue;

			if (!lowerTables.contains(item.toLowerCase(Locale.ROOT)))
				return false;
		}

		return true;
	}

	protected ExecuteInfo tryExecute(String dtbsSourceId, String sql)
	{
		Connection cn = null;

		ExecuteInfo info = new ExecuteInfo();

		try
		{
			DtbsSource dtbsSource = this.dtbsSourceService.getById(dtbsSourceId);

			if (dtbsSource == null)
			{
				info.error = "数据源不存在";
				return info;
			}

			cn = this.connectionSupport.getDtbsSourceConnection(this.connectionSource, dtbsSource);

			try (Statement st = cn.createStatement())
			{
				st.setMaxRows(2);

				try (ResultSet rs = st.executeQuery(sql))
				{
					ResultSetMetaData meta = rs.getMetaData();
					info.columns = meta.getColumnCount();

					int rows = 0;
					while (rs.next())
						rows++;

					info.rowCount = rows;
				}
			}

			info.success = true;

			return info;
		}
		catch (Exception e)
		{
			info.error = e.getMessage();

			return info;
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

	/**
	 * 与参照SQL比对执行结果，写入用例结果。
	 * <p>
	 * 未配置参照SQL时不做比对。比较口径遵循执行准确率（EX）惯例：行序无关，
	 * 按多重集比较，数值保留两位小数后比较，容忍模型四舍五入到分或百分点。
	 * </p>
	 * <p>
	 * 宽松口径 {@code exactLenient} 允许生成SQL多出参照没有的列：只要存在一组列，
	 * 其投影结果与参照一致即算通过，用于区分「多输出一列」与「算错」。
	 * </p>
	 *
	 * @param result
	 */
	protected void compareWithReference(CaseResult result)
	{
		EvalCase evalCase = result.evalCase;

		if (evalCase == null || evalCase.skipExact || StringUtil.isEmpty(evalCase.referenceSql)
				|| StringUtil.isEmpty(result.sql))
			return;

		result.exactChecked = true;

		ResultRows generated;
		ResultRows reference;

		try
		{
			generated = fetchResultRows(evalCase.dtbsSourceId, result.sql);
			reference = fetchResultRows(evalCase.dtbsSourceId, evalCase.referenceSql);
		}
		catch (Exception e)
		{
			result.exactError = e.getMessage();

			return;
		}

		if (generated.rows.size() != reference.rows.size())
		{
			result.exactError = "行数不一致：生成 " + generated.rows.size() + "，参照 " + reference.rows.size();

			return;
		}

		List<String> referenceKeys = buildRowKeys(reference, null);

		if (generated.columnCount == reference.columnCount)
		{
			result.exactMatch = buildRowKeys(generated, null).equals(referenceKeys);
			result.exactLenient = result.exactMatch;
		}
		else
		{
			result.exactMatch = false;
			result.exactLenient = matchesAnyColumnSubset(generated, referenceKeys);
		}

		if (!result.exactMatch)
			result.exactError = "结果集与参照SQL不一致";
	}

	/**
	 * 生成行的列数多于参照时，尝试所有等列数组合，判断是否存在与参照一致的一组。
	 */
	protected boolean matchesAnyColumnSubset(ResultRows generated, List<String> referenceKeys)
	{
		int target = referenceColumnCount(referenceKeys);

		if (target <= 0 || generated.columnCount <= target || generated.columnCount > MAX_SUBSET_COLUMNS)
			return false;

		int[] indexes = new int[target];

		for (int i = 0; i < target; i++)
			indexes[i] = i;

		while (true)
		{
			if (buildRowKeys(generated, indexes).equals(referenceKeys))
				return true;

			if (!nextCombination(indexes, generated.columnCount))
				return false;
		}
	}

	protected int referenceColumnCount(List<String> referenceKeys)
	{
		if (referenceKeys.isEmpty())
			return 0;

		String key = referenceKeys.get(0);
		int index = key.indexOf('|');

		return (index < 0 ? 0 : Integer.parseInt(key.substring(0, index)));
	}

	protected boolean nextCombination(int[] indexes, int size)
	{
		int k = indexes.length;

		for (int i = k - 1; i >= 0; i--)
		{
			if (indexes[i] < size - (k - i))
			{
				indexes[i]++;

				for (int j = i + 1; j < k; j++)
					indexes[j] = indexes[j - 1] + 1;

				return true;
			}
		}

		return false;
	}

	/**
	 * 把结果行规整为可比较、可排序的字符串；{@code indexes} 为 {@code null} 时取全部列。
	 */
	protected List<String> buildRowKeys(ResultRows rows, int[] indexes)
	{
		int[] use = indexes;

		if (use == null)
		{
			use = new int[rows.columnCount];

			for (int i = 0; i < use.length; i++)
				use[i] = i;
		}

		List<String> keys = new ArrayList<String>(rows.rows.size());

		for (List<String> row : rows.rows)
		{
			StringBuilder key = new StringBuilder();
			key.append(use.length).append('|');

			for (int i = 0; i < use.length; i++)
			{
				if (i > 0)
					key.append('\u0001');

				key.append(row.get(use[i]));
			}

			keys.add(key.toString());
		}

		Collections.sort(keys);

		return keys;
	}

	/**
	 * 按行读取查询结果，每行规整为可比较的字符串。
	 *
	 * @param dtbsSourceId
	 * @param sql
	 * @return
	 * @throws Exception
	 */
	protected ResultRows fetchResultRows(String dtbsSourceId, String sql) throws Exception
	{
		DtbsSource dtbsSource = this.dtbsSourceService.getById(dtbsSourceId);

		if (dtbsSource == null)
			throw new IllegalStateException("数据源不存在");

		Connection cn = null;

		try
		{
			cn = this.connectionSupport.getDtbsSourceConnection(this.connectionSource, dtbsSource);

			ResultRows re = new ResultRows();

			try (Statement st = cn.createStatement())
			{
				st.setMaxRows(EX_MAX_ROWS);

				try (ResultSet rs = st.executeQuery(sql))
				{
					ResultSetMetaData meta = rs.getMetaData();
					int columnCount = meta.getColumnCount();

					re.columnCount = columnCount;

					while (rs.next())
					{
						List<String> row = new ArrayList<String>(columnCount);

						for (int i = 1; i <= columnCount; i++)
							row.add(normalizeValue(rs.getObject(i)));

						re.rows.add(row);
					}
				}
			}

			return re;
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

	protected String normalizeValue(Object value)
	{
		if (value == null)
			return "\u0000NULL";

		if (value instanceof byte[])
			return "[binary]";

		if (value instanceof Number)
		{
			try
			{
				return new java.math.BigDecimal(value.toString()).setScale(EX_SCALE, java.math.RoundingMode.HALF_UP)
						.stripTrailingZeros().toPlainString();
			}
			catch (NumberFormatException e)
			{
				return String.valueOf(value);
			}
		}

		return String.valueOf(value).trim();
	}

	/** 查询结果，用于与参照SQL比对 */
	protected static class ResultRows
	{
		/** 结果列数 */
		int columnCount;

		/** 已规整的取值行 */
		final List<List<String>> rows = new ArrayList<List<String>>();
	}

	/** SQL执行检查结果 */
	protected static class ExecuteInfo
	{
		/** 是否执行成功 */
		boolean success;

		/** 返回行数（最多探测2行） */
		int rowCount;

		/** 结果列数 */
		int columns;

		/** 失败信息 */
		String error;
	}

	protected void writeReport(AiProviderEntity provider, List<CaseResult> results) throws Exception
	{
		File dir = new File(EVAL_REPORT_DIR);
		dir.mkdirs();

		String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
		File reportFile = new File(dir, "eval-" + stamp + ".md");

		int valid = 0, executable = 0, tablesHit = 0, fieldsHit = 0, rowsOk = 0, answerOk = 0, chatTotal = 0;
		int recallTotal = 0, recall40Hit = 0, recall8Hit = 0;
		int exactTotal = 0, exactHit = 0, exactLenientHit = 0;
		int rateLimited = 0;
		long totalCost = 0;

		Map<String, List<CaseResult>> byDialect = new java.util.LinkedHashMap<String, List<CaseResult>>();

		for (CaseResult result : results)
		{
			if (isRateLimited(result.error))
				rateLimited++;

			if (result.valid)
				valid++;
			if (result.executable)
				executable++;
			if (result.tablesHit)
				tablesHit++;
			if (result.fieldsHit)
				fieldsHit++;
			if (result.rowsOk)
				rowsOk++;

			if (result.hasRecall)
			{
				recallTotal++;

				if (result.recall40)
					recall40Hit++;
				if (result.recall8)
					recall8Hit++;
			}

			if (result.exactChecked)
			{
				exactTotal++;

				if (result.exactMatch)
					exactHit++;

				if (result.exactLenient)
					exactLenientHit++;
			}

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
		int effectiveTotal = Math.max(total - rateLimited, 0);
		boolean thresholdPassed = meetsThresholds(effectiveTotal, valid, executable, tablesHit, fieldsHit, rowsOk,
				recallTotal, recall40Hit, recall8Hit, exactTotal, exactHit);

		StringBuilder sb = new StringBuilder();
		sb.append("# AI生成评测报告\n\n");
		sb.append("- 时间：").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())).append("\n");
		sb.append("- 模型：").append(provider.getName()).append(" / ").append(provider.getModel()).append("\n");
		sb.append("- 用例数：").append(total).append("\n");

		if (rateLimited > 0)
			sb.append("- 环境限流（不计入指标）：").append(rateLimited).append("\n");

		sb.append("- 只读校验通过：").append(valid).append(" (").append(percent(valid, effectiveTotal)).append(")\n");
		sb.append("- 可执行：").append(executable).append(" (").append(percent(executable, effectiveTotal)).append(")\n");
		sb.append("- 期望表命中：").append(tablesHit).append(" (").append(percent(tablesHit, effectiveTotal)).append(")\n");
		sb.append("- 期望字段命中：").append(fieldsHit).append(" (").append(percent(fieldsHit, effectiveTotal)).append(")\n");
		sb.append("- 有结果数据：").append(rowsOk).append(" (").append(percent(rowsOk, effectiveTotal)).append(")\n");

		if (exactTotal > 0)
		{
			sb.append("- 执行准确率：").append(exactHit).append("/").append(exactTotal).append(" (")
					.append(percent(exactHit, exactTotal)).append(")\n");
			sb.append("- 执行准确率（宽松，允许多出列）：").append(exactLenientHit).append("/").append(exactTotal)
					.append(" (").append(percent(exactLenientHit, exactTotal)).append(")\n");
		}

		if (recallTotal > 0)
		{
			sb.append("- 候选表召回：").append(recall40Hit).append("/").append(recallTotal).append(" (")
					.append(percent(recall40Hit, recallTotal)).append(")\n");
			sb.append("- 选中表召回：").append(recall8Hit).append("/").append(recallTotal).append(" (")
					.append(percent(recall8Hit, recallTotal)).append(")\n");
		}

		if (chatTotal > 0)
			sb.append("- 工作台结论非空：").append(answerOk).append("/").append(chatTotal).append(" (")
					.append(percent(answerOk, chatTotal)).append(")\n");

		sb.append("- 平均耗时：").append(total == 0 ? 0 : totalCost / total).append(" ms\n");
		sb.append("- 阈值判定：").append(thresholdPassed ? "通过" : "未通过").append("\n\n");

		sb.append("## 阈值\n\n");
		sb.append("| 指标 | 实际 | 阈值 | 结果 |\n");
		sb.append("|---|---|---|---|\n");
		sb.append(thresholdRow("只读校验", percent(valid, effectiveTotal), this.validThreshold));
		sb.append(thresholdRow("可执行", percent(executable, effectiveTotal), this.executableThreshold));
		sb.append(thresholdRow("期望表命中", percent(tablesHit, effectiveTotal), this.tablesHitThreshold));
		sb.append(thresholdRow("期望字段命中", percent(fieldsHit, effectiveTotal), this.fieldsHitThreshold));
		sb.append(thresholdRow("有结果数据", percent(rowsOk, effectiveTotal), this.rowsHitThreshold));

		if (exactTotal > 0)
			sb.append(thresholdRow("执行准确率", percent(exactHit, exactTotal), this.exactThreshold));

		if (recallTotal > 0)
		{
			sb.append(thresholdRow("候选表召回", percent(recall40Hit, recallTotal), this.recall40Threshold));
			sb.append(thresholdRow("选中表召回", percent(recall8Hit, recallTotal), this.recall8Threshold));
		}
		sb.append("\n");

		sb.append("## 按方言\n\n");
		sb.append("| 方言 | 用例 | 校验 | 可执行 | 表命中 | 字段命中 | 有结果 | 结论非空 |\n");
		sb.append("|---|---|---|---|---|---|---|---|\n");

		for (Map.Entry<String, List<CaseResult>> entry : byDialect.entrySet())
		{
			List<CaseResult> dialectResults = entry.getValue();
			int dTotal = dialectResults.size();
			int dValid = 0, dExecutable = 0, dTables = 0, dFields = 0, dRows = 0, dAnswer = 0, dChat = 0;

			for (CaseResult result : dialectResults)
			{
				if (result.valid)
					dValid++;
				if (result.executable)
					dExecutable++;
				if (result.rowsOk)
					dRows++;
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
			sb.append(" | ").append(percent(dRows, dTotal)).append("%");
			sb.append(" | ").append(dChat == 0 ? "-" : percent(dAnswer, dChat) + "%").append(" |\n");
		}

		sb.append("\n## 用例明细\n\n");
		sb.append("| 用例 | 方言 | 类型 | 校验 | 可执行 | 表命中 | 字段命中 | 有结果 | 召回40 | 召回8 | 结论非空 | 归类 | 耗时(ms) | 备注 |\n");
		sb.append("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|\n");

		for (CaseResult result : results)
		{
			sb.append("| ").append(escape(result.evalCase.name));
			sb.append(" | ").append(escape(result.evalCase.dialect));
			sb.append(" | ").append(result.evalCase.chat ? "工作台" : "SQL");
			sb.append(" | ").append(result.valid ? "是" : "否");
			sb.append(" | ").append(result.executable ? "是" : "否");
			sb.append(" | ").append(result.tablesHit ? "是" : "否");
			sb.append(" | ").append(result.fieldsHit ? "是" : "否");
			sb.append(" | ").append(result.rowsOk ? "是" : "否");
			sb.append(" | ").append(result.hasRecall ? (result.recall40 ? "是" : "否") : "-");
			sb.append(" | ").append(result.hasRecall ? (result.recall8 ? "是" : "否") : "-");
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

		if (rateLimited > 0)
			System.out.println("[eval] 环境限流 " + rateLimited + " 条，不计入指标");

		System.out.println("[eval] 校验通过 " + valid + "/" + effectiveTotal + "，可执行 " + executable + "/"
				+ effectiveTotal + "，表命中 " + tablesHit + "/" + effectiveTotal + "，字段命中 " + fieldsHit + "/"
				+ effectiveTotal + "，有结果 " + rowsOk + "/" + effectiveTotal);

		if (recallTotal > 0)
			System.out.println("[eval] 候选表召回 " + recall40Hit + "/" + recallTotal + "，选中表召回 " + recall8Hit
					+ "/" + recallTotal);
		System.out.println("[eval] 阈值判定：" + (thresholdPassed ? "通过" : "未通过"));

		if (!thresholdPassed)
			throw new IllegalStateException("[eval] 评测未达阈值");
	}

	protected boolean meetsThresholds(int total, int valid, int executable, int tablesHit, int fieldsHit, int rowsOk)
	{
		return meetsThresholds(total, valid, executable, tablesHit, fieldsHit, rowsOk, 0, 0, 0, 0, 0);
	}

	protected boolean meetsThresholds(int total, int valid, int executable, int tablesHit, int fieldsHit, int rowsOk,
			int recallTotal, int recall40Hit, int recall8Hit)
	{
		return meetsThresholds(total, valid, executable, tablesHit, fieldsHit, rowsOk, recallTotal, recall40Hit,
				recall8Hit, 0, 0);
	}

	protected boolean meetsThresholds(int total, int valid, int executable, int tablesHit, int fieldsHit, int rowsOk,
			int recallTotal, int recall40Hit, int recall8Hit, int exactTotal, int exactHit)
	{
		if (total == 0)
			return false;

		boolean passed = percent(valid, total) >= this.validThreshold
				&& percent(executable, total) >= this.executableThreshold
				&& percent(tablesHit, total) >= this.tablesHitThreshold
				&& percent(fieldsHit, total) >= this.fieldsHitThreshold
				&& percent(rowsOk, total) >= this.rowsHitThreshold;

		if (recallTotal > 0)
			passed = passed && percent(recall40Hit, recallTotal) >= this.recall40Threshold
					&& percent(recall8Hit, recallTotal) >= this.recall8Threshold;

		if (exactTotal > 0)
			passed = passed && percent(exactHit, exactTotal) >= this.exactThreshold;

		return passed;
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
		if (isRateLimited(result.error))
			return CATEGORY_RATE_LIMIT;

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

		if (result.hasRecall && !result.recall40)
			return CATEGORY_RECALL;

		if (result.hasRecall && !result.recall8)
			return CATEGORY_SELECT;

		if (!result.tablesHit)
			return CATEGORY_TABLES;

		if (!result.fieldsHit)
			return CATEGORY_FIELDS;

		if (result.executable && !result.rowsOk)
			return CATEGORY_ROWS;

		if (result.exactChecked && !result.exactMatch)
			return CATEGORY_EXACT;

		if (result.evalCase.chat && !result.answerOk)
			return CATEGORY_ANSWER;

		return CATEGORY_PASS;
	}

	/**
	 * 是否为外部模型限流错误。
	 * <p>
	 * 这类失败属于运行环境问题，不应计入产品指标。
	 * </p>
	 */
	protected boolean isRateLimited(String error)
	{
		if (error == null)
			return false;

		String lower = error.toLowerCase(Locale.ROOT);

		return lower.contains("429") || lower.contains("rate limit") || lower.contains("too many requests");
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

		/** 参照SQL，配置后按执行结果比对计算准确率 */
		private String referenceSql = null;

		/** 是否跳过结果比对，用于并列导致答案不唯一的用例 */
		private boolean skipExact = false;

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

		public String getReferenceSql()
		{
			return referenceSql;
		}

		public void setReferenceSql(String referenceSql)
		{
			this.referenceSql = referenceSql;
		}

		public String getDialect()
		{
			return dialect;
		}

		public boolean isChat()
		{
			return chat;
		}

		public boolean isSkipExact()
		{
			return skipExact;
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

		private boolean rowsOk;

		private boolean tablesHit;

		private boolean fieldsHit;

		private boolean hasRecall;

		private boolean recall40;

		private boolean recall8;

		private boolean answerOk;

		/** 是否配置了参照SQL并完成了结果比对 */
		private boolean exactChecked;

		/** 生成SQL结果是否与参照SQL一致 */
		private boolean exactMatch;

		/** 宽松口径：允许生成SQL多出参照没有的列 */
		private boolean exactLenient;

		/** 结果比对失败原因 */
		private String exactError;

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

		public boolean isExactChecked()
		{
			return exactChecked;
		}

		public boolean isExactMatch()
		{
			return exactMatch;
		}

		public boolean isExactLenient()
		{
			return exactLenient;
		}

		public String getExactError()
		{
			return exactError;
		}

		public boolean isRowsOk()
		{
			return rowsOk;
		}

		public boolean isHasRecall()
		{
			return hasRecall;
		}

		public boolean isRecall40()
		{
			return recall40;
		}

		public boolean isRecall8()
		{
			return recall8;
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
