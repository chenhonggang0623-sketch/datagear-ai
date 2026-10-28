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

import java.util.regex.Pattern;

import org.datagear.util.StringUtil;
import org.datagear.util.sqlvalidator.AbstractSqlValidator;
import org.datagear.util.sqlvalidator.DatabaseProfile;
import org.datagear.util.sqlvalidator.SqlSimplifier;
import org.datagear.util.sqlvalidator.SqlValidation;

/**
 * 只读查询SQL校验器（白名单）。
 * <p>
 * 只允许单条 {@code SELECT} 或 {@code WITH} 语句，拒绝DDL、DML、过程调用、多语句与系统表访问。
 * </p>
 * <p>
 * 校验前会忽略字符串字面量与引号标识符内容，并移除SQL注释，避免误判。
 * </p>
 *
 * @author datagear@163.com
 *
 */
public class ReadOnlySelectSqlValidator extends AbstractSqlValidator
{
	/** 允许的起始关键字 */
	public static final String[] ALLOWED_STARTS = new String[] { "SELECT", "WITH" };

	/** 禁止出现的关键字 */
	public static final String[] FORBIDDEN_KEYWORDS = new String[] { "INSERT", "UPDATE", "DELETE", "MERGE", "DROP",
			"ALTER", "CREATE", "TRUNCATE", "GRANT", "REVOKE", "CALL", "EXEC", "EXECUTE", "RENAME", "COMMIT",
			"ROLLBACK", "LOAD", "OUTFILE", "DUMPFILE", "INTO", "WAITFOR", "PRAGMA", "ATTACH", "DETACH", "VACUUM",
			"COPY", "UNLOAD" };

	/**
	 * 禁止调用的函数名。
	 * <p>
	 * 这些函数读取文件、执行命令、修改序列或占用服务端资源，即使语句是 SELECT 也具备写副作用或信息泄露风险。
	 * </p>
	 */
	public static final String[] FORBIDDEN_FUNCTIONS = new String[] { "pg_sleep", "pg_read_file",
			"pg_read_binary_file", "pg_ls_dir", "pg_terminate_backend", "pg_cancel_backend", "sleep", "benchmark",
			"load_file", "get_lock", "release_lock", "is_free_lock", "is_used_lock", "master_pos_wait", "dblink",
			"lo_import", "lo_export", "nextval", "setval", "xp_cmdshell", "sys_eval", "sys_exec" };

	/** 禁止访问的系统库/系统表前缀 */
	public static final String[] FORBIDDEN_SCHEMA_PREFIXES = new String[] { "information_schema", "pg_catalog",
			"performance_schema", "mysql", "sys", "sqlite_master", "sqlite_schema" };

	protected static final Pattern FORBIDDEN_KEYWORD_PATTERN = buildForbiddenKeywordPattern();

	protected static final Pattern FORBIDDEN_SCHEMA_PATTERN = buildForbiddenSchemaPattern();

	/** 禁止的加锁子句 */
	protected static final Pattern FORBIDDEN_LOCK_PATTERN = Pattern.compile(
			"(?i)\\bFOR\\s+(?:UPDATE|SHARE|NO\\s+KEY\\s+UPDATE|KEY\\s+SHARE)\\b|\\bLOCK\\s+IN\\s+SHARE\\s+MODE\\b");

	protected static final Pattern FORBIDDEN_FUNCTION_PATTERN = buildForbiddenFunctionPattern();

	protected static final Pattern BLOCK_COMMENT_PATTERN = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);

	protected static final Pattern LINE_COMMENT_PATTERN = Pattern.compile("--[^\\r\\n]*");

	protected static final Pattern SHARP_COMMENT_PATTERN = Pattern.compile("#[^\\r\\n]*");

	public ReadOnlySelectSqlValidator()
	{
		super();
	}

	@Override
	public SqlValidation validate(String sql, DatabaseProfile profile)
	{
		if (StringUtil.isEmpty(sql))
			return invalid("SQL is empty");

		String simplified = simplify(sql, profile);

		String[] statements = splitStatements(simplified);

		if (statements.length == 0)
			return invalid("SQL is empty");

		if (statements.length > 1)
			return invalid("multiple statements are not allowed");

		String statement = statements[0].trim();

		String firstKeyword = resolveFirstKeyword(statement);

		if (!isAllowedStart(firstKeyword))
			return invalid("only SELECT or WITH statements are allowed");

		java.util.regex.Matcher forbidden = FORBIDDEN_KEYWORD_PATTERN.matcher(statement);

		if (forbidden.find())
			return invalid("forbidden keyword [" + forbidden.group(1) + "] is not allowed");

		java.util.regex.Matcher lock = FORBIDDEN_LOCK_PATTERN.matcher(statement);

		if (lock.find())
			return invalid("locking clause is not allowed");

		java.util.regex.Matcher function = FORBIDDEN_FUNCTION_PATTERN.matcher(statement);

		if (function.find())
			return invalid("forbidden function [" + function.group(1) + "] is not allowed");

		// 引用标识符内容已在simplify中被清空，此处使用保留引号标识符的版本检查系统库前缀
		String withIdentifiers = stripComments(simplifyKeepingIdentifiers(sql, profile));

		java.util.regex.Matcher schema = FORBIDDEN_SCHEMA_PATTERN.matcher(withIdentifiers);

		if (schema.find())
			return invalid("access to system schema [" + schema.group(1) + "] is not allowed");

		return new SqlValidation(true);
	}

	protected SqlValidation invalid(String reason)
	{
		return new SqlValidation(reason);
	}

	/**
	 * 忽略字符串与引号标识符内容，并移除注释。
	 *
	 * @param sql
	 * @param profile
	 * @return
	 */
	protected String simplify(String sql, DatabaseProfile profile)
	{
		String identifierQuote = (profile == null ? null : profile.getIdentifierQuote());

		SqlSimplifier simplifier = new SqlSimplifier(identifierQuote);
		simplifier.setHandleString(true);
		simplifier.setHandleQuoteIdentifier(true);

		return stripComments(simplifier.simplify(sql));
	}

	/**
	 * 保留引号标识符内容，仅忽略字符串字面量并移除注释。
	 * <p>
	 * 用于检查带引号的系统库前缀访问，避免简化时把标识符内容一并清空而漏检。
	 * </p>
	 *
	 * @param sql
	 * @param profile
	 * @return
	 */
	protected String simplifyKeepingIdentifiers(String sql, DatabaseProfile profile)
	{
		String identifierQuote = (profile == null ? null : profile.getIdentifierQuote());

		SqlSimplifier simplifier = new SqlSimplifier(identifierQuote);
		simplifier.setHandleString(true);
		simplifier.setHandleQuoteIdentifier(false);

		return simplifier.simplify(sql);
	}

	protected String stripComments(String sql)
	{
		String simplified = BLOCK_COMMENT_PATTERN.matcher(sql).replaceAll(" ");
		simplified = LINE_COMMENT_PATTERN.matcher(simplified).replaceAll(" ");
		simplified = SHARP_COMMENT_PATTERN.matcher(simplified).replaceAll(" ");

		return simplified;
	}

	protected String[] splitStatements(String simplified)
	{
		String[] parts = simplified.split(";");
		java.util.List<String> statements = new java.util.ArrayList<String>(parts.length);

		for (String part : parts)
		{
			if (!StringUtil.isEmpty(part) && !part.trim().isEmpty())
				statements.add(part);
		}

		return statements.toArray(new String[statements.size()]);
	}

	protected String resolveFirstKeyword(String statement)
	{
		int i = 0;

		while (i < statement.length() && Character.isWhitespace(statement.charAt(i)))
			i++;

		int start = i;

		while (i < statement.length() && (Character.isLetter(statement.charAt(i)) || statement.charAt(i) == '('))
			i++;

		String keyword = statement.substring(start, i).trim();

		if (keyword.startsWith("("))
			keyword = keyword.substring(1).trim();

		return keyword.toUpperCase(java.util.Locale.ROOT);
	}

	protected boolean isAllowedStart(String firstKeyword)
	{
		for (String allowed : ALLOWED_STARTS)
		{
			if (allowed.equals(firstKeyword))
				return true;
		}

		return false;
	}

	protected static Pattern buildForbiddenKeywordPattern()
	{
		StringBuilder sb = new StringBuilder();
		sb.append("(?i)\\b(");

		for (int i = 0; i < FORBIDDEN_KEYWORDS.length; i++)
		{
			if (i > 0)
				sb.append('|');

			sb.append(FORBIDDEN_KEYWORDS[i]);
		}

		sb.append(")\\b");

		return Pattern.compile(sb.toString());
	}

	protected static Pattern buildForbiddenSchemaPattern()
	{
		StringBuilder sb = new StringBuilder();
		// 允许前缀两侧带引号标识符标记，避免通过 "information_schema"."tables" 之类写法绕过
		sb.append("(?i)(?<![A-Za-z0-9_$])[\"`\\[]?(");

		for (int i = 0; i < FORBIDDEN_SCHEMA_PREFIXES.length; i++)
		{
			if (i > 0)
				sb.append('|');

			sb.append(FORBIDDEN_SCHEMA_PREFIXES[i]);
		}

		sb.append(")[\"`\\]]?\\s*\\.");

		return Pattern.compile(sb.toString());
	}

	protected static Pattern buildForbiddenFunctionPattern()
	{
		StringBuilder sb = new StringBuilder();
		sb.append("(?i)\\b(");

		for (int i = 0; i < FORBIDDEN_FUNCTIONS.length; i++)
		{
			if (i > 0)
				sb.append('|');

			sb.append(FORBIDDEN_FUNCTIONS[i]);
		}

		sb.append(")\\s*\\(");

		return Pattern.compile(sb.toString());
	}
}
