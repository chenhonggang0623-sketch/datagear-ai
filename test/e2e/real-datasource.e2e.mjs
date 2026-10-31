#!/usr/bin/env node
/*
 * 外接真实数据源 E2E 测试（MySQL / PostgreSQL 容器库）。
 *
 * 验证以下行为：
 * - 产品能通过上传的 JDBC driver 连上真实库
 * - 库中 10 张业务表能被正确识别
 * - 表元数据字段齐全
 * - JOIN + 中文条件 SQL 预览可用
 * - SELECT * 通配符识别正确
 * - 保存 SQL 数据集时输出字段与结果列一致
 * - 含 ${} 参数的 SQL 保存时保留提交字段
 * - AI 分析工作台可用（需已配置模型，DG_AI=1 时启用）
 *
 * 前置条件：
 * 1. docker compose up -d 已灌入仿真数据。
 * 2. 应用已启动且关闭登录验证码。
 * 3. 已执行 node test/data/seed-datasource.mjs 创建数据源。
 *
 * 用法：
 *   node test/e2e/real-datasource.e2e.mjs
 *
 * 环境变量：
 *   BASE_URL             默认 http://localhost:50401
 *   DG_USER              默认 admin
 *   DG_PASSWORD          默认 admin
 *   DG_DATASOURCE_ID     指定数据源 ID；缺省按标题查找
 *   DG_DATASOURCE_TITLE  默认 MySQL-Docker
 *   DG_AI                设为 1 时追加 AI 工作台用例
 */

const BASE_URL = process.env.BASE_URL || 'http://localhost:50401';
const USER = process.env.DG_USER || 'admin';
const PASSWORD = process.env.DG_PASSWORD || 'admin';
const TITLE = process.env.DG_DATASOURCE_TITLE || 'MySQL-Docker';
const WITH_AI = process.env.DG_AI === '1';

const EXPECTED_TABLES = ['customers', 'suppliers', 'stores', 'products', 'orders',
	'order_items', 'payments', 'shipments', 'returns', 'inventory'];

let sessionCookie = '';
let passCount = 0;
let failCount = 0;
const createdDataSetIds = [];

function log(name, ok, detail)
{
	console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  ' + detail : ''}`);
	if (ok)
		passCount++;
	else
		failCount++;
}

async function rawRequest(requestPath, options = {})
{
	const headers = Object.assign({}, options.headers || {});

	if (sessionCookie)
		headers['Cookie'] = sessionCookie;

	if (options.body !== undefined && !headers['Content-Type'])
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
		throw new Error(`未认证或会话失效：${requestPath} -> ${res.status} ${res.headers.get('location') || ''}`);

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
		throw new Error('登录失败，请检查账号密码，或确认已关闭登录验证码');

	await res.text();
}

async function findDataSource()
{
	let dataSource = null;

	if (process.env.DG_DATASOURCE_ID)
	{
		const list = await requestJson('/dtbsSource/queryData', undefined, 'GET');
		dataSource = (list || []).find(x => x.id === process.env.DG_DATASOURCE_ID) || null;
	}
	else
	{
		const list = await requestJson('/dtbsSource/queryData', undefined, 'GET');
		dataSource = (list || []).find(x => x.title === TITLE) || null;
	}

	if (!dataSource)
		throw new Error(`未找到数据源「${TITLE}」，请先执行 node test/data/seed-datasource.mjs`);

	return dataSource;
}

/** 仿真实例的表结构使用大写列名，PostgreSQL 需要加双引号才能按原样引用 */
function q(identifier)
{
	return DIALECT === 'postgresql' ? `"${identifier}"` : identifier;
}

let DIALECT = 'mysql';

function fieldNames(fields)
{
	return (fields || []).map(f => f.name);
}

async function testTableList(dtbsSourceId)
{
	const paging = await requestJson(`/dtbsSource/${dtbsSourceId}/pagingQueryTable`, { page: 1, pageSize: 100, keyword: '' });
	const names = (paging.items || []).map(x => x.name);
	const missing = EXPECTED_TABLES.filter(t => !names.includes(t));

	log('识别到全部业务表', missing.length === 0,
		missing.length === 0 ? `${names.length} 张表` : `缺少 ${missing.join(',')}`);
}

async function testTableMeta(dtbsSourceId)
{
	const table = await requestJson(`/dtbsSource/${dtbsSourceId}/table/orders?reload=true`, undefined, 'GET');
	const columns = (table.columns || []).map(c => c.name);
	const expected = ['ID', 'ORDER_NO', 'CUSTOMER_ID', 'STORE_ID', 'AMOUNT', 'DISCOUNT', 'STATUS', 'CHANNEL', 'ORDER_DATE'];
	const missing = expected.filter(c => !columns.includes(c));

	log('orders 表元数据字段齐全', missing.length === 0,
		missing.length === 0 ? `${columns.length} 列` : `缺少 ${missing.join(',')}`);
}

function previewSql(sql)
{
	return requestJson('/dataSet/preview/SQL', {
		dataSet: { name: 'e2e-real-preview', sql, fields: [], dtbsCnFty: { dtbsSource: { id: currentDataSourceId } } },
		query: { resultFetchSize: 10, paramValues: {} }
	});
}

let currentDataSourceId = '';

async function testJoinPreview()
{
	const sql = `SELECT c.${q('REGION')}, COUNT(*) FROM customers c JOIN orders o ON o.${q('CUSTOMER_ID')} = c.${q('ID')} WHERE o.${q('STATUS')} = '已支付' GROUP BY c.${q('REGION')}`;
	const result = await previewSql(sql);

	if (result.type === 'FAIL')
	{
		log('JOIN + 中文条件预览', false, result.message);
		return;
	}

	const names = fieldNames(result.fields).map(n => n.toUpperCase());
	log('JOIN + 中文条件预览', names.length === 2 && names[0] === 'REGION', JSON.stringify(fieldNames(result.fields)));
}

async function testSelectStar()
{
	const result = await previewSql('SELECT * FROM customers');

	if (result.type === 'FAIL')
	{
		log('SELECT * 预览', false, result.message);
		return;
	}

	const names = fieldNames(result.fields).map(n => n.toUpperCase());
	const expected = ['ID', 'NAME', 'REGION', 'LEVEL', 'CITY', 'PHONE', 'CREATED_AT'];

	log('SELECT * 返回全部列并提示通配符',
		JSON.stringify(names) === JSON.stringify(expected) && result.selectWildcard === true,
		`${JSON.stringify(names)}, selectWildcard=${result.selectWildcard}`);
}

async function testSaveDataSet(dtbsSourceId)
{
	const saved = await requestJson('/dataSet/saveAdd/SQL', {
		name: 'E2E-真实库-订单明细',
		sql: `SELECT ${q('ID')}, ${q('ORDER_NO')}, ${q('AMOUNT')}, ${q('STATUS')} FROM orders`,
		fields: [],
		dtbsCnFty: { dtbsSource: { id: dtbsSourceId } }
	});

	if (saved.type !== 'SUCCESS')
	{
		log('保存 SQL 数据集并同步字段', false, saved.message);
		return;
	}

	createdDataSetIds.push(saved.data.id);

	const names = fieldNames(saved.data.fields);
	log('保存 SQL 数据集并同步字段',
		JSON.stringify(names) === JSON.stringify(['ID', 'ORDER_NO', 'AMOUNT', 'STATUS']),
		JSON.stringify(names));
}

async function testSaveParamDataSet(dtbsSourceId)
{
	const saved = await requestJson('/dataSet/saveAdd/SQL', {
		name: 'E2E-真实库-参数数据集',
		sql: `SELECT ${q('ID')}, ${q('NAME')} FROM customers WHERE ${q('REGION')} = '\${region}'`,
		fields: [{ name: 'REGION', type: 'string', fullname: 'REGION' }],
		dtbsCnFty: { dtbsSource: { id: dtbsSourceId } }
	});

	if (saved.type !== 'SUCCESS')
	{
		log('含参数数据集保存保留字段', false, saved.message);
		return;
	}

	createdDataSetIds.push(saved.data.id);

	const names = fieldNames(saved.data.fields);
	log('含参数数据集保存保留字段', JSON.stringify(names) === JSON.stringify(['REGION']), JSON.stringify(names));
}

async function testAiWorkbench(dtbsSourceId)
{
	const session = await requestJson('/ai/chat/session/saveAdd', {
		dtbsSourceId,
		title: 'E2E-真实库-AI工作台'
	});

	if (!session.id)
	{
		log('AI 工作台会话创建', false, session.message || JSON.stringify(session).substring(0, 120));
		return;
	}

	try
	{
		log('AI 工作台会话创建', true, session.id);
	}
	finally
	{
		await requestJson('/ai/chat/session/delete', { ids: [session.id] }).catch(() => {});
	}
}

async function cleanup()
{
	if (createdDataSetIds.length > 0)
		await requestJson('/dataSet/delete', createdDataSetIds).catch(() => {});
}

async function main()
{
	await login();

	const dataSource = await findDataSource();
	const dtbsSourceId = dataSource.id;
	DIALECT = /postgresql/i.test(dataSource.url) ? 'postgresql' : 'mysql';
	currentDataSourceId = dtbsSourceId;
	console.log(`[e2e] 数据源：${dtbsSourceId}（${DIALECT}）`);

	try
	{
		await testTableList(dtbsSourceId);
		await testTableMeta(dtbsSourceId);
		await testJoinPreview();
		await testSelectStar();
		await testSaveDataSet(dtbsSourceId);
		await testSaveParamDataSet(dtbsSourceId);

		if (WITH_AI)
			await testAiWorkbench(dtbsSourceId);
	}
	finally
	{
		await cleanup();
	}

	console.log(`\n结果：${passCount} 通过，${failCount} 失败`);
	process.exit(failCount === 0 ? 0 : 1);
}

main().catch(e =>
{
	console.error('E2E 失败：', e.message);
	process.exit(1);
});
