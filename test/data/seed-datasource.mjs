#!/usr/bin/env node
/*
 * 通过产品 REST 接口准备测试数据源。
 *
 * 做什么：
 * 1. 登录（需以 --disableLoginCheckCode=true 启动应用）。
 * 2. 上传 test/data/drivers/ 下的 JDBC driver，按类名去重。
 * 3. 创建 MySQL-Docker / PostgreSQL-Docker 数据源，按标题去重。
 * 4. 对每个数据源执行连接测试。
 * 5. 生成 eval/generated/ 下的评测用例（数据源 ID 已回填）。
 *
 * 前置条件：
 *   docker compose up -d        # 两库就绪
 *   应用已启动，端口与 BASE_URL 一致
 *
 * 用法：
 *   node test/data/seed-datasource.mjs [--oracle]
 *
 * 环境变量：
 *   BASE_URL      默认 http://localhost:50401
 *   DG_USER       默认 admin
 *   DG_PASSWORD   默认 admin
 *   MYSQL_URL / POSTGRESQL_URL  覆盖 JDBC 连接串
 */

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const DATA_DIR = HERE;
const REPO_DIR = path.resolve(HERE, '..', '..');

const BASE_URL = process.env.BASE_URL || 'http://localhost:50401';
const USER = process.env.DG_USER || 'admin';
const PASSWORD = process.env.DG_PASSWORD || 'admin';
const WRITE_EVAL_CASES = !process.argv.includes('--no-eval');

const DATASOURCES = [
	{
		key: 'mysql',
		title: 'MySQL-Docker',
		dbms: 'MySQL',
		url: process.env.MYSQL_URL || 'jdbc:mysql://127.0.0.1:3306/dg_demo?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai',
		user: 'root',
		password: 'root',
		driverFile: 'mysql-connector-java-8.0.12.jar',
		driverPath: 'datagear-connection/src/test/resources/drivers/mysql-jre8/mysql-connector-java-8.0.12.jar',
		driverClassName: 'com.mysql.cj.jdbc.Driver',
		driverDisplayName: 'MySQL Connector/J 8.0.12（Docker 测试库）',
		driverJreVersion: '1.8'
	},
	{
		key: 'mysqlLegacy',
		title: 'MySQL-Legacy',
		semantics: false,
		dbms: 'MySQL',
		url: process.env.MYSQL_LEGACY_URL || 'jdbc:mysql://127.0.0.1:3306/dg_legacy?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai',
		user: 'root',
		password: 'root',
		driverFile: 'mysql-connector-java-8.0.12.jar',
		driverPath: 'datagear-connection/src/test/resources/drivers/mysql-jre8/mysql-connector-java-8.0.12.jar',
		driverClassName: 'com.mysql.cj.jdbc.Driver',
		driverDisplayName: 'MySQL Connector/J 8.0.12（Docker 测试库）',
		driverJreVersion: '1.8'
	},
	{
		key: 'postgresql',
		title: 'PostgreSQL-Docker',		dbms: 'PostgreSQL',
		// 使用 localhost：部分机器为 JVM 配置了 socksProxyHost，PgJDBC 连接 IP 字面量时会走代理并抛 UnknownHostException
		url: process.env.POSTGRESQL_URL || 'jdbc:postgresql://localhost:5432/dg_demo',
		user: 'postgres',
		password: 'postgres',
		driverFile: 'postgresql-42.7.4.jar',
		driverPath: 'test/data/drivers/postgresql-42.7.4.jar',
		driverClassName: 'org.postgresql.Driver',
		driverDisplayName: 'PostgreSQL JDBC 42.7.4（Docker 测试库）',
		driverJreVersion: '1.8'
	},
	{
		key: 'mysqlScale',
		title: 'MySQL-Scale',
		optional: true,
		semantics: false,
		dbms: 'MySQL',
		url: process.env.MYSQL_SCALE_URL || 'jdbc:mysql://127.0.0.1:3306/dg_scale?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai',
		user: 'root',
		password: 'root',
		driverFile: 'mysql-connector-java-8.0.12.jar',
		driverPath: 'datagear-connection/src/test/resources/drivers/mysql-jre8/mysql-connector-java-8.0.12.jar',
		driverClassName: 'com.mysql.cj.jdbc.Driver',
		driverDisplayName: 'MySQL Connector/J 8.0.12（Docker 测试库）',
		driverJreVersion: '1.8'
	},
	{
		key: 'postgresqlScale',
		title: 'PostgreSQL-Scale',
		optional: true,
		semantics: false,
		dbms: 'PostgreSQL',
		url: process.env.POSTGRESQL_SCALE_URL || 'jdbc:postgresql://localhost:5432/dg_scale',
		user: 'postgres',
		password: 'postgres',
		driverFile: 'postgresql-42.7.4.jar',
		driverPath: 'test/data/drivers/postgresql-42.7.4.jar',
		driverClassName: 'org.postgresql.Driver',
		driverDisplayName: 'PostgreSQL JDBC 42.7.4（Docker 测试库）',
		driverJreVersion: '1.8'
	}
];

let sessionCookie = '';

function fail(message)
{
	console.error(`[seed] 失败：${message}`);
	process.exit(1);
}

async function rawRequest(requestPath, options = {})
{
	const headers = Object.assign({}, options.headers || {});

	if (sessionCookie)
		headers['Cookie'] = sessionCookie;

	if (options.body !== undefined && !(options.body instanceof FormData) && !headers['Content-Type'])
		headers['Content-Type'] = 'application/json';

	headers['Origin'] = BASE_URL;

	const res = await fetch(BASE_URL + requestPath, Object.assign({}, options, { headers, redirect: 'manual' }));
	const setCookie = res.headers.getSetCookie ? res.headers.getSetCookie() : [];

	for (const sc of setCookie)
	{
		const m = /JSESSIONID=([^;]+)/.exec(sc);
		if (m)
			sessionCookie = 'JSESSIONID=' + m[1];
	}

	return res;
}

async function requestJson(requestPath, body, method = 'POST')
{
	const res = await rawRequest(requestPath, {
		method,
		body: body === undefined ? undefined : JSON.stringify(body)
	});

	const text = await res.text();

	if (res.status === 302 || res.status === 401)
		throw new Error(`未认证或会话失效：${requestPath} -> ${res.status}`);

	if (!text)
		return {};

	try
	{
		return JSON.parse(text);
	}
	catch (e)
	{
		throw new Error(`响应不是JSON：${requestPath} -> ${text.substring(0, 200)}`);
	}
}

async function login()
{
	await rawRequest('/login', { method: 'GET' });
	await rawRequest('/login/doLogin', {
		method: 'POST',
		headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
		body: `name=${encodeURIComponent(USER)}&password=${encodeURIComponent(PASSWORD)}`
	});

	const res = await rawRequest('/driverEntity/queryData', { method: 'GET' });

	if (res.status !== 200)
		fail('登录失败，请检查账号密码，并确认应用以 --disableLoginCheckCode=true 启动');

	await res.text();
}

function randomId()
{
	const time = Date.now().toString(36);
	const random = Math.random().toString(36).slice(2);
	return (time + random).padEnd(20, '0').slice(0, 20);
}

async function ensureDriver(config)
{
	const drivers = await requestJson('/driverEntity/queryData', undefined, 'GET');
	const existing = (drivers || []).find(d => d.driverClassName === config.driverClassName);

	if (existing)
	{
		console.log(`[seed] driver 已存在：${config.driverClassName} -> ${existing.id}`);
		return existing;
	}

	const driverFile = path.join(REPO_DIR, config.driverPath);

	if (!fs.existsSync(driverFile))
		fail(`driver 文件不存在：${driverFile}`);

	const id = randomId();
	const form = new FormData();
	form.append('id', id);
	form.append('file', new Blob([fs.readFileSync(driverFile)]), config.driverFile);

	const uploadRes = await rawRequest('/driverEntity/uploadDriverFile', { method: 'POST', body: form });
	const uploadText = await uploadRes.text();

	if (uploadRes.status !== 200)
		fail(`上传 driver 失败：${uploadRes.status} ${uploadText.substring(0, 200)}`);

	const saved = await requestJson('/driverEntity/saveAdd', {
		driverEntity: {
			id,
			driverClassName: config.driverClassName,
			displayName: config.driverDisplayName,
			displayDesc: 'E2E 测试自动创建',
			jreVersion: config.driverJreVersion,
			databaseName: config.dbms
		},
		driverLibraryFileNames: [config.driverFile]
	});

	if (saved.type !== 'SUCCESS')
		fail(`保存 driver 失败：${saved.message}`);

	console.log(`[seed] driver 已创建：${config.driverClassName} -> ${saved.data.id}`);
	return saved.data;
}

async function ensureDataSource(config, driver)
{
	const list = await requestJson('/dtbsSource/queryData', undefined, 'GET');
	const existing = (list || []).find(x => x.title === config.title);

	if (existing)
	{
		const sameConnection = existing.url === config.url && existing.user === config.user;

		if (sameConnection)
		{
			console.log(`[seed] 数据源已存在：${config.title} -> ${existing.id}`);
			return existing;
		}

		const updated = await requestJson('/dtbsSource/saveEdit', {
			id: existing.id,
			title: config.title,
			url: config.url,
			user: config.user,
			password: config.password,
			driverEntity: { id: driver.id },
			createUser: existing.createUser
		});

		if (updated.type !== 'SUCCESS')
			fail(`更新数据源失败：${updated.message}`);

		console.log(`[seed] 数据源已更新：${config.title} -> ${existing.id}`);
		return updated.data;
	}

	const saved = await requestJson('/dtbsSource/saveAdd', {
		title: config.title,
		url: config.url,
		user: config.user,
		password: config.password,
		driverEntity: { id: driver.id }
	});

	if (saved.type !== 'SUCCESS')
		fail(`保存数据源失败：${saved.message}`);

	console.log(`[seed] 数据源已创建：${config.title} -> ${saved.data.id}`);
	return saved.data;
}

async function testConnection(config, driver)
{
	const result = await requestJson('/dtbsSource/testConnection', {
		title: config.title,
		url: config.url,
		user: config.user,
		password: config.password,
		driverEntity: { id: driver.id }
	});

	if (result.type !== 'SUCCESS')
		throw new Error(`连接测试失败：${config.title} -> ${result.message}`);

	console.log(`[seed] 连接测试通过：${config.title}`);
}

// 语义层：给仿真库的常用业务名词建立条目，召回阶段会参与打分
const SEMANTIC_ENTRIES = [
	{ type: 'TABLE', tableName: 'customers', name: '客户', synonyms: '客户档案,客户主表', definition: '下单客户维表' },
	{ type: 'COLUMN', tableName: 'customers', columnName: 'REGION', name: '区域', synonyms: '地区,大区', definition: '客户所属销售区域' },
	{ type: 'COLUMN', tableName: 'orders', columnName: 'STATUS', name: '订单状态', synonyms: '已支付,待支付,已取消,已退款', definition: '订单当前状态' },
	{ type: 'COLUMN', tableName: 'payments', columnName: 'STATUS', name: '支付状态', synonyms: '成功,已退款', definition: '支付记录状态' },
	{ type: 'COLUMN', tableName: 'returns', columnName: 'REASON', name: '退货原因', synonyms: '质量问题,七天无理由', definition: '客户退货原因' }
];

async function ensureSemantics(config, dataSourceId)
{
	const existing = await requestJson(`/ai/semantic/query?dtbsSourceId=${encodeURIComponent(dataSourceId)}`, undefined, 'GET');
	const rows = Array.isArray(existing) ? existing : [];

	const seen = new Set(rows.map(row => `${row.type}|${row.tableName || ''}|${row.columnName || ''}|${row.name || ''}`));

	for (const entry of SEMANTIC_ENTRIES)
	{
		const key = `${entry.type}|${entry.tableName || ''}|${entry.columnName || ''}|${entry.name}`;

		if (seen.has(key))
			continue;

		const saved = await requestJson('/ai/semantic/saveAdd', Object.assign({}, entry, { schemaId: dataSourceId }));

		if (!saved.id)
			fail(`保存语义条目失败：${entry.name} -> ${saved.message || JSON.stringify(saved)}`);
	}

	console.log(`[seed] 语义层已就绪：${config.title}`);
}

function writeEvalCases(result)
{
	const templateDir = path.join(REPO_DIR, 'eval', 'templates');
	const outputDir = path.join(REPO_DIR, 'eval', 'generated');

	if (!fs.existsSync(templateDir))
		return;

	fs.mkdirSync(outputDir, { recursive: true });

	for (const file of fs.readdirSync(templateDir))
	{
		if (!file.endsWith('.yml'))
			continue;

		const key = file.includes('mysql') ? 'mysql' : 'postgresql';
		const id = result[key] && result[key].id;

		if (!id)
			continue;

		const content = fs.readFileSync(path.join(templateDir, file), 'utf8')
			.replace(/__DTBS_SOURCE_ID__/g, id);

		fs.writeFileSync(path.join(outputDir, file), content, 'utf8');
		console.log(`[seed] 评测用例已生成：eval/generated/${file}`);
	}
}

async function main()
{
	await login();

	const result = {};

	const only = DATASOURCES.find(d => process.argv.includes(`--only-${d.key}`));

	for (const config of DATASOURCES)
	{
		if (only && only.key !== config.key)
			continue;

		const driver = await ensureDriver(config);
		const dataSource = await ensureDataSource(config, driver);

		try
		{
			await testConnection(config, driver);
		}
		catch (e)
		{
			if (config.optional)
			{
				console.warn(`[seed] 跳过可选数据源：${e.message}`);
				continue;
			}

			throw e;
		}

		if (config.semantics !== false)
			await ensureSemantics(config, dataSource.id);

		result[config.key] = { id: dataSource.id, title: config.title, url: config.url };
	}

	fs.writeFileSync(path.join(DATA_DIR, '.datasources.json'), JSON.stringify(result, null, 2) + '\n', 'utf8');

	if (WRITE_EVAL_CASES)
		writeEvalCases(result);

	console.log('[seed] 完成');
	for (const [key, value] of Object.entries(result))
		console.log(`[seed] ${key}: DG_DATASOURCE_ID=${value.id}`);

	console.log(JSON.stringify(result));
}

main().catch(e =>
{
	console.error(`[seed] 异常：${e.message}`);
	process.exit(1);
});
