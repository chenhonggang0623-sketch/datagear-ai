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

import java.io.Writer;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.datagear.ai.AiException;
import org.datagear.ai.dashboard.ChartPluginInfo;
import org.datagear.ai.dashboard.DashboardHtmlBuilder;
import org.datagear.ai.dashboard.DashboardPlan;
import org.datagear.ai.dashboard.DashboardPlan.PlannedChart;
import org.datagear.ai.dashboard.DashboardPlanValidator;
import org.datagear.ai.sql.ReadOnlySelectSqlValidator;
import org.datagear.analysis.ChartPlugin;
import org.datagear.analysis.ChartPluginManager;
import org.datagear.analysis.DataSetBind;
import org.datagear.analysis.DataSetField;
import org.datagear.analysis.DataSetQuery;
import org.datagear.analysis.DataSign;
import org.datagear.analysis.DataSignSpec;
import org.datagear.analysis.TplDashboardWidgetResManager;
import org.datagear.analysis.support.SqlDataSet;
import org.datagear.analysis.support.TemplateResolvedDataSetResult;
import org.datagear.analysis.support.html.HtmlChartPlugin;
import org.datagear.connection.ConnectionSource;
import org.datagear.management.domain.DataSetEntity;
import org.datagear.management.domain.HtmlChartPluginVo;
import org.datagear.management.domain.HtmlChartWidgetEntity;
import org.datagear.management.domain.HtmlTplDashboardWidgetEntity;
import org.datagear.management.domain.SummaryDataSetEntity;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.domain.User;
import org.datagear.management.service.DataSetEntityService;
import org.datagear.management.service.DtbsSourceService;
import org.datagear.management.service.HtmlChartWidgetEntityService;
import org.datagear.management.service.HtmlTplDashboardWidgetEntityService;
import org.datagear.management.util.DtbsSourceConnectionFactory;
import org.datagear.util.IDUtil;
import org.datagear.util.JdbcUtil;
import org.datagear.util.StringUtil;
import org.datagear.util.sqlvalidator.DatabaseProfile;
import org.datagear.util.sqlvalidator.SqlValidation;

/**
 * AI看板保存服务。
 * <p>
 * 保存链路：校验SQL与看板计划 → 创建SQL数据集 → 创建图表 → 创建看板并写入模板文件；
 * 任一步失败则回滚已创建的对象与文件。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiDashboardSaveService
{
	/** 看板默认模板名 */
	public static final String DEFAULT_TEMPLATE = "index.html";

	private DataSetEntityService dataSetEntityService;

	private HtmlChartWidgetEntityService chartWidgetEntityService;

	private HtmlTplDashboardWidgetEntityService dashboardWidgetEntityService;

	private TplDashboardWidgetResManager resManager;

	private ChartPluginManager chartPluginManager;

	private ConnectionSource connectionSource;

	private DtbsSourceService dtbsSourceService;

	private DashboardPlanValidator planValidator = new DashboardPlanValidator();

	private ReadOnlySelectSqlValidator sqlValidator = new ReadOnlySelectSqlValidator();

	private DashboardHtmlBuilder htmlBuilder = new DashboardHtmlBuilder();

	public AiDashboardSaveService()
	{
		super();
	}

	public DataSetEntityService getDataSetEntityService()
	{
		return dataSetEntityService;
	}

	public void setDataSetEntityService(DataSetEntityService dataSetEntityService)
	{
		this.dataSetEntityService = dataSetEntityService;
	}

	public HtmlChartWidgetEntityService getChartWidgetEntityService()
	{
		return chartWidgetEntityService;
	}

	public void setChartWidgetEntityService(HtmlChartWidgetEntityService chartWidgetEntityService)
	{
		this.chartWidgetEntityService = chartWidgetEntityService;
	}

	public HtmlTplDashboardWidgetEntityService getDashboardWidgetEntityService()
	{
		return dashboardWidgetEntityService;
	}

	public void setDashboardWidgetEntityService(HtmlTplDashboardWidgetEntityService dashboardWidgetEntityService)
	{
		this.dashboardWidgetEntityService = dashboardWidgetEntityService;
	}

	public TplDashboardWidgetResManager getResManager()
	{
		return resManager;
	}

	public void setResManager(TplDashboardWidgetResManager resManager)
	{
		this.resManager = resManager;
	}

	public ChartPluginManager getChartPluginManager()
	{
		return chartPluginManager;
	}

	public void setChartPluginManager(ChartPluginManager chartPluginManager)
	{
		this.chartPluginManager = chartPluginManager;
	}

	public ConnectionSource getConnectionSource()
	{
		return connectionSource;
	}

	public void setConnectionSource(ConnectionSource connectionSource)
	{
		this.connectionSource = connectionSource;
	}

	public DtbsSourceService getDtbsSourceService()
	{
		return dtbsSourceService;
	}

	public void setDtbsSourceService(DtbsSourceService dtbsSourceService)
	{
		this.dtbsSourceService = dtbsSourceService;
	}

	/**
	 * 保存AI生成的看板。
	 *
	 * @param user
	 * @param dtbsSourceId
	 * @param sql
	 * @param plan
	 * @return
	 * @throws Exception
	 */
	public DashboardSaveResult save(User user, String dtbsSourceId, String sql, DashboardPlan plan) throws Throwable
	{
		DtbsSource dtbsSource = this.dtbsSourceService.getById(user, dtbsSourceId);

		if (dtbsSource == null)
			return new DashboardSaveResult("数据源不存在或无权访问");

		SqlValidation validation = this.sqlValidator.validate(sql, new DatabaseProfile());

		if (!validation.isValid())
			return new DashboardSaveResult("SQL未通过校验：" + validation.getInvalidMessage());

		List<DataSetField> fields = resolveFields(dtbsSource, sql);

		if (fields.isEmpty())
			return new DashboardSaveResult("SQL没有查询结果字段");

		List<String> fieldNames = new ArrayList<String>(fields.size());

		for (DataSetField field : fields)
			fieldNames.add(field.getName());

		List<String> errors = this.planValidator.validate(plan, buildPluginInfos(plan), fieldNames);

		if (!errors.isEmpty())
			return new DashboardSaveResult("看板计划校验未通过：" + String.join("；", errors));

		List<String> createdChartIds = new ArrayList<String>();
		String dataSetId = null;
		String dashboardId = null;

		try
		{
			DataSetEntity dataSet = createDataSet(user, dtbsSource, sql, fields);
			dataSetId = dataSet.getId();

			for (PlannedChart plannedChart : plan.getCharts())
			{
				HtmlChartWidgetEntity chart = createChart(user, plannedChart, dataSet);
				this.chartWidgetEntityService.add(user, chart);
				plannedChart.setWidgetId(chart.getId());
				createdChartIds.add(chart.getId());
			}

			HtmlTplDashboardWidgetEntity dashboard = createDashboard(user, plan);
			this.dashboardWidgetEntityService.add(user, dashboard);
			dashboardId = dashboard.getId();

			String html = this.htmlBuilder.build(plan, false);

			Writer writer = this.resManager.getWriter(dashboard, DEFAULT_TEMPLATE);

			try
			{
				writer.write(html);
				writer.flush();
			}
			finally
			{
				writer.close();
			}

			return new DashboardSaveResult(dashboardId, dataSetId);
		}
		catch (Exception e)
		{
			rollback(user, dataSetId, createdChartIds, dashboardId);
			throw e;
		}
	}

	/**
	 * 解析SQL查询结果字段名。
	 * <p>
	 * 供看板计划生成使用，确保计划中绑定的字段与保存时一致。
	 * </p>
	 *
	 * @param user
	 * @param dtbsSourceId
	 * @param sql
	 * @return
	 * @throws Throwable
	 */
	public List<String> resolveFieldNames(User user, String dtbsSourceId, String sql) throws Throwable
	{
		List<String> fieldNames = new ArrayList<String>();

		if (StringUtil.isEmpty(sql))
			return fieldNames;

		DtbsSource dtbsSource = this.dtbsSourceService.getById(user, dtbsSourceId);

		if (dtbsSource == null)
			throw new AiException("数据源不存在或无权访问");

		SqlValidation validation = this.sqlValidator.validate(sql, new DatabaseProfile());

		if (!validation.isValid())
			throw new AiException("SQL未通过校验：" + validation.getInvalidMessage());

		List<DataSetField> fields = resolveFields(dtbsSource, sql);

		for (DataSetField field : fields)
			fieldNames.add(field.getName());

		return fieldNames;
	}

	protected void rollback(User user, String dataSetId, List<String> chartIds, String dashboardId)
	{
		try
		{
			if (dashboardId != null)
			{
				this.dashboardWidgetEntityService.deleteById(user, dashboardId);
				this.resManager.delete(dashboardId);
			}

			for (String chartId : chartIds)
				this.chartWidgetEntityService.deleteById(user, chartId);

			if (dataSetId != null)
				this.dataSetEntityService.deleteById(user, dataSetId);
		}
		catch (Exception e)
		{
			// 回滚失败时不再抛出，保留原始异常
		}
	}

	protected DataSetEntity createDataSet(User user, DtbsSource dtbsSource, String sql, List<DataSetField> fields)
	{
		return createDataSet(user, dtbsSource, sql, fields, "AI-数据集-" + System.currentTimeMillis());
	}

	/**
	 * 创建SQL数据集。
	 *
	 * @param user
	 * @param dtbsSource
	 * @param sql
	 * @param name
	 * @return
	 * @throws Throwable
	 */
	public DataSetEntity createSqlDataSet(User user, DtbsSource dtbsSource, String sql, String name)
			throws Throwable
	{
		SqlValidation validation = this.sqlValidator.validate(sql, new DatabaseProfile());

		if (!validation.isValid())
			throw new AiException("SQL未通过只读校验：" + validation.getInvalidMessage());

		List<DataSetField> fields = resolveFields(dtbsSource, sql);

		if (fields.isEmpty())
			throw new AiException("SQL没有查询结果字段");

		return createDataSet(user, dtbsSource, sql, fields, name);
	}

	/**
	 * 删除数据集。
	 *
	 * @param user
	 * @param dataSetId
	 */
	public void deleteDataSet(User user, String dataSetId)
	{
		this.dataSetEntityService.deleteById(user, dataSetId);
	}

	protected DataSetEntity createDataSet(User user, DtbsSource dtbsSource, String sql, List<DataSetField> fields,
			String name)
	{
		org.datagear.management.domain.SqlDataSetEntity entity = new org.datagear.management.domain.SqlDataSetEntity();
		entity.setId(IDUtil.randomIdOnTime20());
		entity.setName(name);
		entity.setDataSetType(DataSetEntity.DATA_SET_TYPE_SQL);
		entity.setSql(sql);
		entity.setFields(fields);
		entity.setMutableModel(true);
		entity.setCreateUser(user);
		entity.setCreateTime(new Date());
		entity.setDtbsCnFty(new DtbsSourceConnectionFactory(this.connectionSource, dtbsSource));

		this.dataSetEntityService.add(user, entity);

		return entity;
	}

	protected HtmlChartWidgetEntity createChart(User user, PlannedChart plannedChart, DataSetEntity dataSet)
	{
		ChartPlugin plugin = this.chartPluginManager.get(plannedChart.getPluginId());

		if (!(plugin instanceof HtmlChartPlugin))
			throw new IllegalArgumentException("图表类型不可用：" + plannedChart.getPluginId());

		HtmlChartWidgetEntity chart = new HtmlChartWidgetEntity();
		chart.setId(IDUtil.randomIdOnTime20());
		chart.setName("AI-" + (StringUtil.isEmpty(plannedChart.getTitle()) ? "图表" : plannedChart.getTitle())
				+ "-" + System.currentTimeMillis());
		chart.setCreateUser(user);
		chart.setCreateTime(new Date());
		chart.setPluginVo(new HtmlChartPluginVo((HtmlChartPlugin) plugin, false));

		SummaryDataSetEntity summaryDataSet = new SummaryDataSetEntity(dataSet.getId(), dataSet.getName(),
				dataSet.getDataSetType(), user);
		summaryDataSet.setFields(dataSet.getFields());

		DataSetBind bind = new DataSetBind(summaryDataSet);
		bind.setFieldSigns(buildFieldSigns(plugin, plannedChart.getFields(), dataSet.getFields()));

		chart.setDataSetBinds(new DataSetBind[] { bind });

		Map<String, Object> configValues = new LinkedHashMap<String, Object>();

		if (plannedChart.getConfig() != null)
			configValues.putAll(plannedChart.getConfig());

		chart.setConfigValues(configValues);

		return chart;
	}

	/**
	 * 将计划中的字段映射到插件的数据标记。
	 *
	 * @param plugin
	 * @param plannedFields
	 * @param dataSetFields
	 * @return
	 */
	protected Map<String, List<String>> buildFieldSigns(ChartPlugin plugin, List<String> plannedFields,
			List<DataSetField> dataSetFields)
	{
		// 字段全名 -> 数据标记全名列表
		Map<String, List<String>> re = new LinkedHashMap<String, List<String>>();

		List<DataSign> fieldSigns = new ArrayList<DataSign>();

		DataSignSpec spec = plugin.getDataSignSpec();

		if (spec != null && spec.getDataSigns() != null)
		{
			for (DataSign sign : spec.getDataSigns())
			{
				if (sign.getTargets() == null)
					continue;

				for (String target : sign.getTargets())
				{
					if (DataSign.TARGET_FIELD.equals(target))
					{
						fieldSigns.add(sign);
						break;
					}
				}
			}
		}

		if (fieldSigns.isEmpty() || plannedFields.isEmpty())
			return re;

		// 优先使用必需标记，可选标记（比如类别）不自动填充
		List<DataSign> assignSigns = new ArrayList<DataSign>();

		for (DataSign sign : fieldSigns)
		{
			if (sign.isRequired())
				assignSigns.add(sign);
		}

		if (assignSigns.isEmpty())
			assignSigns.addAll(fieldSigns);

		Map<String, String> fieldFullnames = new LinkedHashMap<String, String>();

		if (dataSetFields != null)
		{
			for (DataSetField field : dataSetFields)
			{
				String fullname = (StringUtil.isEmpty(field.getFullname()) ? field.getName() : field.getFullname());
				fieldFullnames.put(field.getName(), fullname);
			}
		}

		int fieldIndex = 0;
		String lastMultipleSignName = null;
		String lastName = null;

		for (DataSign sign : assignSigns)
		{
			if (fieldIndex >= plannedFields.size())
				break;

			String signFullname = (StringUtil.isEmpty(sign.getFullname()) ? sign.getName() : sign.getFullname());
			lastName = signFullname;

			if (sign.isMultiple())
			{
				for (int i = fieldIndex; i < plannedFields.size(); i++)
					putSign(re, fieldFullnames, plannedFields.get(i), signFullname);

				fieldIndex = plannedFields.size();
				lastMultipleSignName = signFullname;
			}
			else
			{
				putSign(re, fieldFullnames, plannedFields.get(fieldIndex), signFullname);
				fieldIndex++;
			}
		}

		if (fieldIndex < plannedFields.size())
		{
			String target = (lastMultipleSignName != null ? lastMultipleSignName : lastName);

			if (target != null)
			{
				for (int i = fieldIndex; i < plannedFields.size(); i++)
					putSign(re, fieldFullnames, plannedFields.get(i), target);
			}
		}

		return re;
	}

	protected void putSign(Map<String, List<String>> signs, Map<String, String> fieldFullnames, String fieldName,
			String signFullname)
	{
		String fullname = fieldFullnames.get(fieldName);

		if (StringUtil.isEmpty(fullname))
			fullname = fieldName;

		List<String> list = signs.get(fullname);

		if (list == null)
		{
			list = new ArrayList<String>();
			signs.put(fullname, list);
		}

		if (!list.contains(signFullname))
			list.add(signFullname);
	}

	protected HtmlTplDashboardWidgetEntity createDashboard(User user, DashboardPlan plan)
	{
		HtmlTplDashboardWidgetEntity dashboard = new HtmlTplDashboardWidgetEntity();
		dashboard.setId(IDUtil.randomIdOnTime20());
		dashboard.setName("AI-" + (StringUtil.isEmpty(plan.getTitle()) ? "看板" : plan.getTitle()) + "-"
				+ System.currentTimeMillis());
		dashboard.setTemplates(DEFAULT_TEMPLATE);
		dashboard.setApiVersion("2.0");
		dashboard.setCreateUser(user);
		dashboard.setCreateTime(new Date());

		return dashboard;
	}

	protected List<ChartPluginInfo> buildPluginInfos(DashboardPlan plan)
	{
		List<ChartPluginInfo> re = new ArrayList<ChartPluginInfo>();

		for (PlannedChart chart : plan.getCharts())
			re.add(new ChartPluginInfo(chart.getPluginId(), chart.getPluginId()));

		return re;
	}

	/**
	 * 执行SQL解析结果字段。
	 *
	 * @param dtbsSource
	 * @param sql
	 * @return
	 * @throws Throwable
	 */
	protected List<DataSetField> resolveFields(DtbsSource dtbsSource, String sql) throws Throwable
	{
		FieldResolvingSqlDataSet dataSet = new FieldResolvingSqlDataSet();
		dataSet.setSql(sql);
		dataSet.setConnectionFactory(new ReadOnlyDtbsSourceConnectionFactory(this.connectionSource, dtbsSource));

		return dataSet.resolveFields();
	}

	/**
	 * 只读连接工厂。
	 * <p>
	 * 解析结果字段时仍会执行SQL，必须使用只读连接作为只读校验之外的第二道防线。
	 * </p>
	 */
	protected static class ReadOnlyDtbsSourceConnectionFactory extends DtbsSourceConnectionFactory
	{
		private static final long serialVersionUID = 1L;

		public ReadOnlyDtbsSourceConnectionFactory(ConnectionSource connectionSource, DtbsSource dtbsSource)
		{
			super(connectionSource, dtbsSource);
		}

		@Override
		public java.sql.Connection get() throws Exception
		{
			java.sql.Connection cn = super.get();
			JdbcUtil.setReadonlyIfSupports(cn, true);

			return cn;
		}
	}

	/**
	 * 用于解析结果字段的SQL数据集。
	 */
	protected static class FieldResolvingSqlDataSet extends SqlDataSet
	{
		private static final long serialVersionUID = 1L;

		public List<DataSetField> resolveFields() throws Throwable
		{
			// 仅为获取字段信息，限制只取一行，避免大结果集全部读入内存
			DataSetQuery query = new DataSetQuery();
			query.setResultFetchSize(1);

			TemplateResolvedDataSetResult result = resolveResult(query, true);

			return (result == null ? new ArrayList<DataSetField>() : result.getFields());
		}
	}

	/**
	 * 保存结果。
	 */
	public static class DashboardSaveResult
	{
		private final boolean success;

		private final String dashboardId;

		private final String dataSetId;

		private final String error;

		public DashboardSaveResult(String dashboardId, String dataSetId)
		{
			super();
			this.success = true;
			this.dashboardId = dashboardId;
			this.dataSetId = dataSetId;
			this.error = null;
		}

		public DashboardSaveResult(String error)
		{
			super();
			this.success = false;
			this.dashboardId = null;
			this.dataSetId = null;
			this.error = error;
		}

		public boolean isSuccess()
		{
			return success;
		}

		public String getDashboardId()
		{
			return dashboardId;
		}

		public String getDataSetId()
		{
			return dataSetId;
		}

		public String getError()
		{
			return error;
		}
	}
}
