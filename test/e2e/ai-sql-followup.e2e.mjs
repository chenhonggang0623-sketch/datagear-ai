#!/usr/bin/env node
/*
 * DataGear AI 生成报表SQL多轮追问 E2E 测试。
 *
 * 前置条件：
 * 1. DataGear 已启动，且登录验证码已关闭（启动参数 --disableLoginCheckCode=true）。
 * 2. 已配置并启用一套 OpenAI 兼容模型。
 * 3. 已存在一个可用的 SQL 数据源，库中存在指定表。
 *
 * 运行：
 *   node test/e2e/ai-sql-followup.e2e.mjs
 *
 * 环境变量：
 *   BASE_URL           默认 http://localhost:50401
 *   DG_USER            默认 admin
 *   DG_PASSWORD        默认 admin
 *   DG_DATASOURCE_ID   可选，指定数据源 ID；缺省时按标题 SQLite-E2E 查找
 *   DG_TABLE           默认 t_order
 */

const BASE_URL = process.env.BASE_URL || 'http://localhost:50401';
const USER = process.env.DG_USER || 'admin';
const PASSWORD = process.env.DG_PASSWORD || 'admin';
const TABLE = process.env.DG_TABLE || 't_order';

let sessionCookie = '';
let passCount = 0;
let failCount = 0;

function log(name, ok, detail)
{
	console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  ' + detail : ''}`);
	if (ok)
		passCount++;
	else
		failCount++;
}

async function rawRequest(path, options = {})
{
	const headers = Object.assign({}, options.headers || {});

	if (sessionCookie)
		headers['Cookie'] = sessionCookie;

	if (options.body !== undefined && !headers['Content-Type'])
		headers['Content-Type'] = 'application/json';

	headers['Origin'] = BASE_URL;

	const res = await fetch(BASE_URL + path, Object.assign({}, options, { headers, redirect: 'manual' }));
	const setCookie = res.headers.getSetCookie ? res.headers.getSetCookie() : [];

	for (const sc of setCookie)
	{
		const m = /JSESSIONID=([^;]+)/.exec(sc);
		if (m)
			sessionCookie = 'JSESSIONID=' + m[1];
	}

	return res;
}

async function requestJson(path, body, method = 'POST')
{
	const res = await rawRequest(path, {
		method,
		body: body === undefined ? undefined : JSON.stringify(body)
	});

	const text = await res.text();

	if (res.status === 302 || res.status === 401)
		throw new Error(`未认证或会话失效：${path} -> ${res.status}`);

	if (!text)
		return {};

	return JSON.parse(text);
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

async function findDataSourceId()
{
	if (process.env.DG_DATASOURCE_ID)
		return process.env.DG_DATASOURCE_ID;

	const res = await rawRequest('/dtbsSource/queryData', { method: 'GET' });
	const list = JSON.parse(await res.text());
	const found = list.find(x => x.title === 'SQLite-E2E') || list.find(x => /sqlite/i.test(x.url || ''));

	if (!found)
		throw new Error('未找到数据源，请先创建，或通过 DG_DATASOURCE_ID 指定');

	return found.id;
}

async function main()
{
	await login();

	const dtbsSourceId = await findDataSourceId();
	log('数据源可用', !!dtbsSourceId, dtbsSourceId);

	const firstRequirement = '查询全部记录';
	const first = await requestJson('/ai/sql/generate', {
		dtbsSourceId,
		tables: [TABLE],
		requirement: firstRequirement
	});

	log('首轮生成成功', first.success === true && !!first.sql, first.error || '');
	log('首轮返回选中表', Array.isArray(first.selectedTables) && first.selectedTables.includes(TABLE),
		(first.selectedTables || []).join(','));

	const history = [
		{ role: 'USER', content: firstRequirement },
		{ role: 'ASSISTANT', sql: first.sql }
	];
	const secondRequirement = '只查询前10条记录';
	const second = await requestJson('/ai/sql/generate', {
		dtbsSourceId,
		tables: first.selectedTables,
		requirement: secondRequirement,
		history
	});

	log('追问生成成功', second.success === true && !!second.sql, second.error || '');
	log('追问复用选中表', Array.isArray(second.selectedTables) && second.selectedTables.includes(TABLE),
		(second.selectedTables || []).join(','));

	const tooLongHistory = [];

	for (let i = 0; i < 21; i++)
		tooLongHistory.push({ role: 'USER', content: '第' + i + '轮需求' });

	const rejected = await requestJson('/ai/sql/generate', {
		dtbsSourceId,
		tables: [TABLE],
		requirement: '查询全部记录',
		history: tooLongHistory
	});

	log('超长历史被拒绝', rejected.success === false && /历史对话过长/.test(rejected.error || ''),
		rejected.error || '');

	const adopted = await requestJson('/ai/sql/adopt', { recordId: second.recordId });
	log('追问结果可采纳', adopted.success === true && !!second.recordId, second.recordId || '');

	console.log(`\n结果：${passCount} 通过，${failCount} 失败`);

	process.exit(failCount === 0 ? 0 : 1);
}

main().catch(e =>
{
	console.error('E2E 失败：', e.message);
	process.exit(1);
});
