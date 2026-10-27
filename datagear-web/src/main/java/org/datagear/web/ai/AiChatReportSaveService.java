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
import java.util.Date;
import java.util.List;

import org.datagear.ai.chat.ChatReportHtmlBuilder;
import org.datagear.ai.sql.ReadOnlySelectSqlValidator;
import org.datagear.analysis.TplDashboardWidgetResManager;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.domain.HtmlTplDashboardWidgetEntity;
import org.datagear.management.domain.User;
import org.datagear.management.service.DtbsSourceService;
import org.datagear.management.service.HtmlTplDashboardWidgetEntityService;
import org.datagear.util.IDUtil;
import org.datagear.util.StringUtil;
import org.datagear.util.sqlvalidator.DatabaseProfile;
import org.datagear.util.sqlvalidator.SqlValidation;

/**
 * 分析报表保存服务。
 * <p>
 * 将工作台结论、SQL 与查询结果固化为看板模板，复用看板实体与模板文件管理，不新增报告实体。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class AiChatReportSaveService
{
	/** 报表默认模板名 */
	public static final String DEFAULT_TEMPLATE = "index.html";

	private HtmlTplDashboardWidgetEntityService dashboardWidgetEntityService;

	private TplDashboardWidgetResManager resManager;

	private DtbsSourceService dtbsSourceService;

	private ReadOnlySelectSqlValidator sqlValidator = new ReadOnlySelectSqlValidator();

	private ChatReportHtmlBuilder htmlBuilder = new ChatReportHtmlBuilder();

	public AiChatReportSaveService()
	{
		super();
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

	public DtbsSourceService getDtbsSourceService()
	{
		return dtbsSourceService;
	}

	public void setDtbsSourceService(DtbsSourceService dtbsSourceService)
	{
		this.dtbsSourceService = dtbsSourceService;
	}

	public ReadOnlySelectSqlValidator getSqlValidator()
	{
		return sqlValidator;
	}

	public void setSqlValidator(ReadOnlySelectSqlValidator sqlValidator)
	{
		this.sqlValidator = sqlValidator;
	}

	public ChatReportHtmlBuilder getHtmlBuilder()
	{
		return htmlBuilder;
	}

	public void setHtmlBuilder(ChatReportHtmlBuilder htmlBuilder)
	{
		this.htmlBuilder = htmlBuilder;
	}

	/**
	 * 保存报表。
	 *
	 * @param user
	 * @param dtbsSourceId
	 * @param title
	 * @param answer
	 * @param sql
	 * @param columns
	 * @param rows
	 * @param truncated
	 * @return
	 * @throws Throwable
	 */
	public ReportSaveResult save(User user, String dtbsSourceId, String title, String answer, String sql,
			List<String> columns, List<List<String>> rows, boolean truncated) throws Throwable
	{
		DtbsSource dtbsSource = this.dtbsSourceService.getById(user, dtbsSourceId);

		if (dtbsSource == null)
			return ReportSaveResult.failure("数据源不存在或无权访问");

		if (StringUtil.isEmpty(answer))
			return ReportSaveResult.failure("分析结论不能为空");

		if (!StringUtil.isEmpty(sql))
		{
			SqlValidation validation = this.sqlValidator.validate(sql, new DatabaseProfile());

			if (!validation.isValid())
				return ReportSaveResult.failure("SQL未通过校验：" + validation.getInvalidMessage());
		}

		String name = (StringUtil.isEmpty(title) ? "AI-分析报表-" + System.currentTimeMillis()
				: "AI-报表-" + title.trim());
		String html = this.htmlBuilder.build(name, answer, sql, columns, rows, truncated);

		String dashboardId = null;

		try
		{
			HtmlTplDashboardWidgetEntity dashboard = new HtmlTplDashboardWidgetEntity();
			dashboard.setId(IDUtil.randomIdOnTime20());
			dashboard.setName(name);
			dashboard.setTemplates(DEFAULT_TEMPLATE);
			dashboard.setApiVersion("2.0");
			dashboard.setCreateUser(user);
			dashboard.setCreateTime(new Date());

			this.dashboardWidgetEntityService.add(user, dashboard);
			dashboardId = dashboard.getId();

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

			return ReportSaveResult.success(dashboardId);
		}
		catch (Exception e)
		{
			if (dashboardId != null)
			{
				try
				{
					this.dashboardWidgetEntityService.deleteById(user, dashboardId);
					this.resManager.delete(dashboardId);
				}
				catch (Exception ignore)
				{
				}
			}

			throw e;
		}
	}

	/**
	 * 报表保存结果。
	 */
	public static class ReportSaveResult
	{
		private final boolean success;

		private final String dashboardId;

		private final String error;

		public ReportSaveResult(boolean success, String dashboardId, String error)
		{
			super();
			this.success = success;
			this.dashboardId = dashboardId;
			this.error = error;
		}

		public static ReportSaveResult success(String dashboardId)
		{
			return new ReportSaveResult(true, dashboardId, null);
		}

		public static ReportSaveResult failure(String error)
		{
			return new ReportSaveResult(false, null, error);
		}

		public boolean isSuccess()
		{
			return success;
		}

		public String getDashboardId()
		{
			return dashboardId;
		}

		public String getError()
		{
			return error;
		}
	}
}
