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

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.datagear.ai.AiException;
import org.datagear.ai.file.FileColumn;
import org.datagear.ai.file.FileTable;
import org.datagear.ai.file.TableDdlBuilder;
import org.datagear.ai.schema.SemanticEntry;
import org.datagear.connection.ConnectionSource;
import org.datagear.management.domain.AiSemanticEntity;
import org.datagear.management.domain.DataSetEntity;
import org.datagear.management.domain.DtbsSource;
import org.datagear.management.domain.User;
import org.datagear.management.service.AiSemanticService;
import org.datagear.management.service.DtbsSourceService;
import org.datagear.management.util.DtbsSourceConnectionSupport;
import org.datagear.util.IDUtil;
import org.datagear.util.StringUtil;

/**
 * 文件建模服务。
 * <p>
 * 解析CSV/Excel，按内容推断列类型，在数据源中建表并导入数据，然后创建SQL数据集。
 * 不发送任何数据行给模型。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class FileModelingService
{
	/** 最大导入行数 */
	public static final int MAX_ROWS = 50000;

	/** 最大列数 */
	public static final int MAX_COLUMNS = 100;

	/** 类型推断采样行数 */
	public static final int TYPE_SAMPLE_ROWS = 200;

	/** 列名最大长度 */
	public static final int MAX_COLUMN_NAME_LENGTH = 60;

	/** 批量插入大小 */
	public static final int BATCH_SIZE = 500;

	private DtbsSourceService dtbsSourceService;

	private ConnectionSource connectionSource;

	private DtbsSourceConnectionSupport connectionSupport = new DtbsSourceConnectionSupport();

	private AiSemanticService aiSemanticService;

	private AiDashboardSaveService dashboardSaveService;

	private TableDdlBuilder ddlBuilder = new TableDdlBuilder();

	public FileModelingService()
	{
		super();
	}

	public FileModelingService(DtbsSourceService dtbsSourceService, ConnectionSource connectionSource,
			AiSemanticService aiSemanticService, AiDashboardSaveService dashboardSaveService)
	{
		super();
		this.dtbsSourceService = dtbsSourceService;
		this.connectionSource = connectionSource;
		this.aiSemanticService = aiSemanticService;
		this.dashboardSaveService = dashboardSaveService;
	}

	public DtbsSourceService getDtbsSourceService()
	{
		return dtbsSourceService;
	}

	public void setDtbsSourceService(DtbsSourceService dtbsSourceService)
	{
		this.dtbsSourceService = dtbsSourceService;
	}

	public ConnectionSource getConnectionSource()
	{
		return connectionSource;
	}

	public void setConnectionSource(ConnectionSource connectionSource)
	{
		this.connectionSource = connectionSource;
	}

	public AiSemanticService getAiSemanticService()
	{
		return aiSemanticService;
	}

	public void setAiSemanticService(AiSemanticService aiSemanticService)
	{
		this.aiSemanticService = aiSemanticService;
	}

	public AiDashboardSaveService getDashboardSaveService()
	{
		return dashboardSaveService;
	}

	public void setDashboardSaveService(AiDashboardSaveService dashboardSaveService)
	{
		this.dashboardSaveService = dashboardSaveService;
	}

	public TableDdlBuilder getDdlBuilder()
	{
		return ddlBuilder;
	}

	public void setDdlBuilder(TableDdlBuilder ddlBuilder)
	{
		this.ddlBuilder = ddlBuilder;
	}

	/**
	 * 解析文件。
	 *
	 * @param fileName
	 * @param inputStream
	 * @return
	 * @throws Exception
	 */
	public ParsedFile parse(String fileName, InputStream inputStream) throws Exception
	{
		ParsedFile parsed;

		if (isExcel(fileName))
			parsed = parseExcel(inputStream);
		else
			parsed = parseCsv(inputStream);

		if (parsed.rows.isEmpty())
			throw new AiException("文件没有数据行");

		return parsed;
	}

	/**
	 * 创建表、导入数据、创建数据集并保存语义。
	 *
	 * @param user
	 * @param schemaId
	 * @param dialect
	 * @param table
	 * @param rows
	 * @param semantics
	 * @return
	 * @throws Throwable
	 */
	public String createTableAndDataSet(User user, String schemaId, String dialect, FileTable table,
			List<String[]> rows, List<SemanticEntry> semantics) throws Throwable
	{
		validateTable(table);

		DtbsSource dtbsSource = this.dtbsSourceService.getById(user, schemaId);

		if (dtbsSource == null)
			throw new AiException("数据源不存在或无权访问");

		Connection cn = openConnection(dtbsSource);
		String dataSetId = null;

		try
		{
			if (tableExists(cn, table.getTableName(), dialect))
				throw new AiException("表[" + table.getTableName() + "]已存在，请更换表名");

			createTable(cn, table, dialect);
			insertRows(cn, table, rows, dialect);

			String sql = this.ddlBuilder.buildSelect(table.getTableName(), dialect);
			DataSetEntity dataSet = this.dashboardSaveService.createSqlDataSet(user, dtbsSource, sql,
					"文件数据集-" + table.getTableName());
			dataSetId = dataSet.getId();

			saveSemantics(user, schemaId, table, semantics);

			return dataSetId;
		}
		catch (Exception e)
		{
			if (dataSetId != null)
			{
				try
				{
					this.dashboardSaveService.deleteDataSet(user, dataSetId);
				}
				catch (Exception ignore)
				{
					// 忽略回滚失败
				}
			}

			dropTableQuietly(cn, table.getTableName(), dialect);

			throw e;
		}
		finally
		{
			close(cn);
		}
	}

	protected void validateTable(FileTable table)
	{
		if (table == null || StringUtil.isEmpty(table.getTableName()))
			throw new AiException("表名不能为空");

		if (!this.ddlBuilder.isValidName(table.getTableName()))
			throw new AiException("表名不合法");

		if (table.getColumns() == null || table.getColumns().isEmpty())
			throw new AiException("列不能为空");

		if (table.getColumns().size() > MAX_COLUMNS)
			throw new AiException("列数不能超过" + MAX_COLUMNS);

		Set<String> names = new HashSet<String>();

		for (FileColumn column : table.getColumns())
		{
			if (!this.ddlBuilder.isValidName(column.getName()))
				throw new AiException("列名[" + column.getName() + "]不合法");

			if (!names.add(column.getName()))
				throw new AiException("列名[" + column.getName() + "]重复");
		}
	}

	protected boolean tableExists(Connection cn, String tableName, String dialect) throws SQLException
	{
		String sql = "SELECT 1 FROM " + this.ddlBuilder.quote(tableName, dialect) + " WHERE 1 = 0";

		try (Statement st = cn.createStatement())
		{
			st.executeQuery(sql);
			return true;
		}
		catch (SQLException e)
		{
			return false;
		}
	}

	protected void createTable(Connection cn, FileTable table, String dialect) throws SQLException
	{
		String sql = this.ddlBuilder.buildCreateTable(table, dialect);

		try (Statement st = cn.createStatement())
		{
			st.execute(sql);
		}
	}

	protected void insertRows(Connection cn, FileTable table, List<String[]> rows, String dialect) throws SQLException
	{
		String sql = this.ddlBuilder.buildInsert(table, dialect);
		List<FileColumn> columns = table.getColumns();

		cn.setAutoCommit(false);

		try (PreparedStatement ps = cn.prepareStatement(sql))
		{
			int count = 0;

			for (String[] row : rows)
			{
				for (int i = 0; i < columns.size(); i++)
				{
					String value = (i < row.length ? row[i] : null);
					setParameter(ps, i + 1, columns.get(i), value);
				}

				ps.addBatch();
				count++;

				if (count % BATCH_SIZE == 0)
					ps.executeBatch();
			}

			if (count % BATCH_SIZE != 0)
				ps.executeBatch();

			cn.commit();
		}
		catch (SQLException e)
		{
			try
			{
				cn.rollback();
			}
			catch (SQLException ignore)
			{
				// 忽略回滚失败
			}

			throw e;
		}
		finally
		{
			cn.setAutoCommit(true);
		}
	}

	protected void setParameter(PreparedStatement ps, int index, FileColumn column, String value) throws SQLException
	{
		if (StringUtil.isEmpty(value))
		{
			ps.setNull(index, java.sql.Types.NULL);
			return;
		}

		value = value.trim();

		try
		{
			if (FileColumn.TYPE_INT.equals(column.getType()))
				ps.setInt(index, Integer.parseInt(value));
			else if (FileColumn.TYPE_BIGINT.equals(column.getType()))
				ps.setLong(index, Long.parseLong(value));
			else if (FileColumn.TYPE_DECIMAL.equals(column.getType()))
				ps.setBigDecimal(index, new BigDecimal(value));
			else if (FileColumn.TYPE_DATE.equals(column.getType()))
				ps.setDate(index, Date.valueOf(normalizeDate(value)));
			else if (FileColumn.TYPE_TIMESTAMP.equals(column.getType()))
				ps.setTimestamp(index, Timestamp.valueOf(normalizeDateTime(value)));
			else
				ps.setString(index, value);
		}
		catch (IllegalArgumentException e)
		{
			ps.setNull(index, java.sql.Types.NULL);
		}
	}

	protected void saveSemantics(User user, String schemaId, FileTable table, List<SemanticEntry> semantics)
			throws Throwable
	{
		if (semantics == null || semantics.isEmpty())
			return;

		for (SemanticEntry entry : semantics)
		{
			AiSemanticEntity entity = new AiSemanticEntity(IDUtil.uuid());
			entity.setSchemaId(schemaId);
			entity.setType(entry.getType());
			entity.setTableName(table.getTableName());
			entity.setColumnName(entry.getColumnName());
			entity.setName(entry.getName());
			entity.setSynonyms(entry.getSynonyms());
			entity.setDefinition(entry.getDefinition());
			entity.setCreateUserId(user.getId());
			entity.setCreateTime(new java.util.Date());

			this.aiSemanticService.add(entity);
		}
	}

	protected void dropTableQuietly(Connection cn, String tableName, String dialect)
	{
		try (Statement st = cn.createStatement())
		{
			st.execute("DROP TABLE " + this.ddlBuilder.quote(tableName, dialect));
		}
		catch (Exception e)
		{
			// 忽略回滚失败
		}
	}

	protected Connection openConnection(DtbsSource dtbsSource) throws Exception
	{
		return this.connectionSupport.getDtbsSourceConnection(this.connectionSource, dtbsSource);
	}

	protected void close(Connection cn)
	{
		if (cn == null)
			return;

		try
		{
			cn.close();
		}
		catch (SQLException e)
		{
			// 忽略关闭异常
		}
	}

	/*-------------------------------------------------------------------*/
	/* 文件解析 */
	/*-------------------------------------------------------------------*/

	protected boolean isExcel(String fileName)
	{
		if (fileName == null)
			return false;

		String lower = fileName.toLowerCase(Locale.ROOT);

		return (lower.endsWith(".xlsx") || lower.endsWith(".xls"));
	}

	protected ParsedFile parseCsv(InputStream inputStream) throws Exception
	{
		List<List<String>> records = new ArrayList<List<String>>();
		InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
		BufferedReader bufferedReader = new BufferedReader(reader);

		String line = bufferedReader.readLine();

		if (line != null && line.length() > 0 && line.charAt(0) == '﻿')
			line = line.substring(1);

		while (line != null)
		{
			if (!line.trim().isEmpty())
				records.add(parseCsvLine(line));

			if (records.size() > MAX_ROWS + 1)
				throw new AiException("行数不能超过" + MAX_ROWS);

			line = bufferedReader.readLine();
		}

		return buildParsedFile(records);
	}

	protected List<String> parseCsvLine(String line)
	{
		List<String> values = new ArrayList<String>();
		StringBuilder current = new StringBuilder();
		boolean quoted = false;

		for (int i = 0; i < line.length(); i++)
		{
			char c = line.charAt(i);

			if (quoted)
			{
				if (c == '"')
				{
					if (i + 1 < line.length() && line.charAt(i + 1) == '"')
					{
						current.append('"');
						i++;
					}
					else
						quoted = false;
				}
				else
					current.append(c);
			}
			else
			{
				if (c == '"')
					quoted = true;
				else if (c == ',')
				{
					values.add(current.toString());
					current.setLength(0);
				}
				else
					current.append(c);
			}
		}

		values.add(current.toString());

		return values;
	}

	protected ParsedFile parseExcel(InputStream inputStream) throws Exception
	{
		List<List<String>> records = new ArrayList<List<String>>();

		try (Workbook workbook = WorkbookFactory.create(inputStream))
		{
			Sheet sheet = workbook.getSheetAt(0);

			if (sheet == null)
				throw new AiException("Excel没有工作表");

			DataFormatter formatter = new DataFormatter();
			int lastRow = sheet.getLastRowNum();

			for (int i = 0; i <= lastRow; i++)
			{
				Row row = sheet.getRow(i);

				if (row == null)
					continue;

				List<String> values = new ArrayList<String>();
				int lastCell = row.getLastCellNum();

				for (int j = 0; j < lastCell; j++)
				{
					Cell cell = row.getCell(j);
					values.add(cell == null ? "" : formatter.formatCellValue(cell));
				}

				boolean empty = true;

				for (String value : values)
				{
					if (!StringUtil.isEmpty(value))
					{
						empty = false;
						break;
					}
				}

				if (empty)
					continue;

				records.add(values);

				if (records.size() > MAX_ROWS + 1)
					throw new AiException("行数不能超过" + MAX_ROWS);
			}
		}

		return buildParsedFile(records);
	}

	protected ParsedFile buildParsedFile(List<List<String>> records)
	{
		if (records.isEmpty())
			throw new AiException("文件没有数据");

		int columnCount = 0;

		for (List<String> record : records)
			columnCount = Math.max(columnCount, record.size());

		if (columnCount > MAX_COLUMNS)
			throw new AiException("列数不能超过" + MAX_COLUMNS);

		List<String> headers = records.get(0);

		while (headers.size() < columnCount)
			headers.add("");

		List<String> names = normalizeColumnNames(headers);
		List<FileColumn> columns = new ArrayList<FileColumn>(columnCount);

		for (int i = 0; i < columnCount; i++)
		{
			FileColumn column = inferColumn(names.get(i), records, i);
			columns.add(column);
		}

		FileTable table = new FileTable();
		table.setColumns(columns);

		List<String[]> rows = new ArrayList<String[]>();

		for (int i = 1; i < records.size(); i++)
		{
			List<String> record = records.get(i);
			String[] row = new String[columnCount];

			for (int j = 0; j < columnCount; j++)
				row[j] = (j < record.size() ? record.get(j) : null);

			rows.add(row);
		}

		ParsedFile parsed = new ParsedFile();
		parsed.table = table;
		parsed.rows = rows;

		return parsed;
	}

	protected List<String> normalizeColumnNames(List<String> headers)
	{
		List<String> names = new ArrayList<String>(headers.size());
		Map<String, Integer> used = new HashMap<String, Integer>();

		for (int i = 0; i < headers.size(); i++)
		{
			String name = sanitizeName(headers.get(i), "COL_" + (i + 1));

			Integer count = used.get(name);

			if (count == null)
			{
				used.put(name, 1);
				names.add(name);
			}
			else
			{
				int next = count + 1;
				used.put(name, next);
				names.add(sanitizeName(name + "_" + next, "COL_" + (i + 1)));
			}
		}

		return names;
	}

	/**
	 * 规范化表名、列名：保留中英文与数字，其余替换为下划线，超长截断。
	 *
	 * @param raw
	 * @param fallback
	 * @return
	 */
	public String sanitizeName(String raw, String fallback)
	{
		if (raw == null)
			return fallback;

		StringBuilder sb = new StringBuilder();

		for (int i = 0; i < raw.length(); i++)
		{
			char c = raw.charAt(i);

			if (Character.isLetterOrDigit(c) || c == '_')
				sb.append(c);
			else if (Character.isWhitespace(c) || c == '-' || c == '.' || c == '/' || c == '\\')
				sb.append('_');
		}

		String name = sb.toString();

		if (name.length() > MAX_COLUMN_NAME_LENGTH)
			name = name.substring(0, MAX_COLUMN_NAME_LENGTH);

		return (name.length() == 0 ? fallback : name);
	}

	protected FileColumn inferColumn(String name, List<List<String>> records, int index)
	{
		boolean hasValue = false;
		boolean allInt = true;
		boolean allLong = true;
		boolean allDecimal = true;
		boolean allDate = true;
		boolean allTimestamp = true;
		int maxLength = 1;
		int maxRows = Math.min(records.size() - 1, TYPE_SAMPLE_ROWS);

		for (int i = 1; i <= maxRows; i++)
		{
			List<String> record = records.get(i);
			String value = (index < record.size() ? record.get(index) : null);

			if (StringUtil.isEmpty(value) || value.trim().isEmpty())
				continue;

			value = value.trim();
			hasValue = true;
			maxLength = Math.max(maxLength, value.length());

			if (!value.matches("-?\\d{1,9}"))
				allInt = false;

			if (!value.matches("-?\\d+"))
				allLong = false;

			if (!value.matches("-?\\d+(\\.\\d+)?"))
				allDecimal = false;

			if (!value.matches("\\d{4}-\\d{2}-\\d{2}"))
				allDate = false;

			if (!value.matches("\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}:\\d{2}.*"))
				allTimestamp = false;
		}

		FileColumn column = new FileColumn(name, FileColumn.TYPE_VARCHAR);
		column.setNullable(true);

		if (!hasValue)
			return column;

		if (allInt)
			column.setType(FileColumn.TYPE_INT);
		else if (allLong)
			column.setType(FileColumn.TYPE_BIGINT);
		else if (allDecimal)
			column.setType(FileColumn.TYPE_DECIMAL);
		else if (allTimestamp)
			column.setType(FileColumn.TYPE_TIMESTAMP);
		else if (allDate)
			column.setType(FileColumn.TYPE_DATE);
		else
		{
			column.setType(FileColumn.TYPE_VARCHAR);
			column.setLength(Math.max(50, Math.min(maxLength * 2, TableDdlBuilder.MAX_VARCHAR_LENGTH)));
		}

		return column;
	}

	protected String normalizeDate(String value)
	{
		if (value.length() > 10)
			return value.substring(0, 10);

		return value;
	}

	protected String normalizeDateTime(String value)
	{
		String re = value.replace('T', ' ');

		if (re.length() == 10)
			re = re + " 00:00:00";

		if (re.length() > 19)
			re = re.substring(0, 19);

		return re;
	}

	/**
	 * 解析结果。
	 */
	public static class ParsedFile
	{
		private FileTable table;

		private List<String[]> rows;

		public ParsedFile()
		{
			super();
		}

		public FileTable getTable()
		{
			return table;
		}

		public void setTable(FileTable table)
		{
			this.table = table;
		}

		public List<String[]> getRows()
		{
			return rows;
		}

		public void setRows(List<String[]> rows)
		{
			this.rows = rows;
		}
	}
}
