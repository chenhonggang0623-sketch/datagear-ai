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

package org.datagear.ai.chat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import org.datagear.util.StringUtil;

/**
 * 分析报表HTML拼装器。
 * <p>
 * 将结论、SQL 与查询结果固化为静态看板模板，不包含模型输出的HTML。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class ChatReportHtmlBuilder
{
	/** 模板中最多渲染的结果行数 */
	public static final int MAX_RENDER_ROWS = 200;

	/**
	 * 拼装报表HTML。
	 *
	 * @param title
	 * @param answer
	 * @param sql
	 * @param columns
	 * @param rows
	 * @param truncated
	 * @return
	 */
	public String build(String title, String answer, String sql, List<String> columns, List<List<String>> rows,
			boolean truncated)
	{
		StringBuilder sb = new StringBuilder();

		sb.append("<!DOCTYPE html>\n");
		sb.append("<html>\n<head>\n<meta charset=\"UTF-8\">\n");
		sb.append("<title>").append(escapeHtml(title)).append("</title>\n");
		appendStyle(sb);
		sb.append("</head>\n<body>\n");
		sb.append("<div class=\"dg-report\">\n");

		sb.append("<h1>").append(escapeHtml(title)).append("</h1>\n");
		sb.append("<div class=\"dg-report-meta\">生成时间：")
				.append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())).append("</div>\n");

		sb.append("<section class=\"dg-report-section\">\n<h2>分析结论</h2>\n");
		sb.append("<div class=\"dg-report-answer\">").append(formatText(answer)).append("</div>\n</section>\n");

		if (!StringUtil.isEmpty(sql))
		{
			sb.append("<section class=\"dg-report-section\">\n<h2>查询SQL</h2>\n");
			sb.append("<pre class=\"dg-report-sql\">").append(escapeHtml(sql)).append("</pre>\n</section>\n");
		}

		if (columns != null && !columns.isEmpty())
		{
			sb.append("<section class=\"dg-report-section\">\n<h2>查询结果</h2>\n");
			appendTable(sb, columns, rows, truncated);
			sb.append("</section>\n");
		}

		sb.append("</div>\n</body>\n</html>\n");

		return sb.toString();
	}

	protected void appendStyle(StringBuilder sb)
	{
		sb.append("<style>\n");
		sb.append("html,body{margin:0;padding:0;background:#f7f8fa;font-family:sans-serif;color:#333;}\n");
		sb.append(".dg-report{max-width:1200px;margin:0 auto;padding:24px;}\n");
		sb.append("h1{font-size:24px;margin:0 0 6px 0;}\n");
		sb.append(".dg-report-meta{color:#8a939e;font-size:12px;margin-bottom:18px;}\n");
		sb.append(".dg-report-section{background:#fff;border:1px solid #e3e6eb;border-radius:6px;")
				.append("padding:16px;margin-bottom:14px;}\n");
		sb.append("h2{font-size:16px;margin:0 0 10px 0;}\n");
		sb.append(".dg-report-answer{line-height:1.8;white-space:pre-wrap;}\n");
		sb.append(".dg-report-sql{background:#f3f5f8;border-radius:4px;padding:12px;overflow:auto;")
				.append("font-size:13px;}\n");
		sb.append("table{width:100%;border-collapse:collapse;font-size:13px;}\n");
		sb.append("th,td{border-bottom:1px solid #e3e6eb;padding:6px 8px;text-align:left;white-space:nowrap;}\n");
		sb.append("th{background:#f3f5f8;}\n");
		sb.append(".dg-report-truncated{color:#8a939e;font-size:12px;margin-top:8px;}\n");
		sb.append("</style>\n");
	}

	protected void appendTable(StringBuilder sb, List<String> columns, List<List<String>> rows, boolean truncated)
	{
		sb.append("<div style=\"overflow:auto;\">\n<table>\n<thead>\n<tr>\n");

		for (String column : columns)
			sb.append("<th>").append(escapeHtml(column)).append("</th>\n");

		sb.append("</tr>\n</thead>\n<tbody>\n");

		int count = (rows == null ? 0 : Math.min(rows.size(), MAX_RENDER_ROWS));

		for (int r = 0; r < count; r++)
		{
			List<String> row = rows.get(r);

			sb.append("<tr>\n");

			for (int c = 0; c < columns.size(); c++)
			{
				String value = (c < row.size() ? row.get(c) : null);
				sb.append("<td>").append(escapeHtml(value)).append("</td>\n");
			}

			sb.append("</tr>\n");
		}

		sb.append("</tbody>\n</table>\n</div>\n");

		if (truncated)
			sb.append("<div class=\"dg-report-truncated\">查询结果已按行数上限截断。</div>\n");
	}

	protected String formatText(String text)
	{
		if (text == null)
			return "";

		return escapeHtml(text);
	}

	protected String escapeHtml(String text)
	{
		if (text == null)
			return "";

		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}
}
