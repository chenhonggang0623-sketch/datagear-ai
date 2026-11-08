#!/usr/bin/env node
/*
 * DataGear AI 分析师闭环 E2E：提问 → 结果 → 存为数据集 → 存为看板 → 定时任务 → 站内通知。
 *
 * 前置条件：
 * 1. DataGear 已启动，且登录验证码已关闭（启动参数 --disableLoginCheckCode=true）。
 * 2. 已存在可用的 MySQL 数据源，库中存在 orders 与 customers 表。
 *
 * 运行：
 *   node test/e2e/ai-closed-loop.e2e.mjs
 *
 * 脚本会自行启动本地 OpenAI 兼容桩模型，并创建/清理临时 provider、会话、数据集、看板与任务。
 *
 * 环境变量：
 *   BASE_URL           默认 http://localhost:50401
 *   DG_USER            默认 admin
 *   DG_PASSWORD        默认 admin
 *   DG_DATASOURCE_ID   可选，缺省按标题 MySQL-Docker 查找
 *   STUB_PORT          默认 50999
 */

import { spawn } from 'node:child_process';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const BASE_URL = process.env.BASE_URL || 'http://localhost:50401';
const USER = process.env.DG_USER || 'admin';
const PASSWORD = process.env.DG_PASSWORD || 'admin';
const STUB_PORT = Number(process.env.STUB_PORT || 50999);
const STUB_URL = `http://127.0.0.1:${STUB_PORT}`;
const HERE = dirname(fileURLToPath(import.meta.url));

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
	const found = list.find(x => x.title === 'MySQL-Docker') || list.find(x => /mysql/i.test(x.url || ''));

	if (!found)
		throw new Error('未找到 MySQL 数据源，请先创建，或通过 DG_DATASOURCE_ID 指定');

	return found.id;
}

async function readSse(response)
{
	const events = [];
	const reader = response.body.getReader();
	const decoder = new TextDecoder('utf-8');
	let buffer = '';

	function handleBlock(block)
	{
		let eventName = 'message';
		let dataText = '';

		for (const line of block.split('\n'))
		{
			if (line.indexOf('event:') === 0)
				eventName = line.substring(6).trim();
			else if (line.indexOf('data:') === 0)
				dataText += line.substring(5).trim();
		}

		if (!dataText)
			return;

		try
		{
			events.push({ event: eventName, data: JSON.parse(dataText) });
		}
		catch (e)
		{
		}
	}

	while (true)
	{
		const chunk = await reader.read();

		if (chunk.done)
			break;

		buffer += decoder.decode(chunk.value, { stream: true });

		let index = buffer.indexOf('\n\n');

		while (index > -1)
		{
			handleBlock(buffer.substring(0, index));
			buffer = buffer.substring(index + 2);
			index = buffer.indexOf('\n\n');
		}
	}

	if (buffer.length > 0)
		handleBlock(buffer);

	return events;
}

async function waitForStub(timeoutMs)
{
	const start = Date.now();

	while (Date.now() - start < timeoutMs)
	{
		try
		{
			const res = await fetch(STUB_URL + '/health');
			if (res.ok)
				return;
		}
		catch (e)
		{
		}

		await new Promise(r => setTimeout(r, 200));
	}

	throw new Error('桩模型启动超时');
}

async function main()
{
	const stub = spawn(process.execPath, [join(HERE, 'stub-openai.mjs')], {
		env: Object.assign({}, process.env, { PORT: String(STUB_PORT) }),
		stdio: ['ignore', 'ignore', 'pipe']
	});
	let stubError = '';
	stub.stderr.on('data', chunk => stubError += chunk.toString());

	const cleanup = {
		providerId: null,
		sessionId: null,
		dataSetId: null,
		dashboardId: null,
		taskId: null,
		semanticId: null
	};

	try
	{
		await waitForStub(10000);
		log('桩模型可用', true, STUB_URL);

		await login();

		const dtbsSourceId = await findDataSourceId();
		log('数据源可用', !!dtbsSourceId, dtbsSourceId);

		const provider = await requestJson('/ai/provider/saveAdd', {
			name: 'E2E-Stub-' + Date.now(),
			baseUrl: STUB_URL + '/v1',
			model: 'stub-model',
			apiKey: 'stub-key',
			timeout: 30,
			maxTokens: 1024,
			enabled: true
		});
		cleanup.providerId = provider.id;
		log('创建桩模型配置', !!provider.id, provider.id);

		const chatSession = await requestJson('/ai/chat/session/saveAdd', {
			dtbsSourceId,
			title: 'E2E-AI闭环'
		});
		cleanup.sessionId = chatSession.id;
		log('创建分析会话', !!chatSession.id, chatSession.id);

		const unreadBefore = (await requestJson('/ai/notification/unreadCount', undefined, 'GET')).count;

		const askRes = await rawRequest(`/ai/chat/session/${chatSession.id}/ask`, {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify({ question: '统计已支付订单数', providerId: provider.id })
		});

		if (askRes.status !== 200)
			throw new Error(`提问失败：HTTP ${askRes.status}`);

		const events = await readSse(askRes);
		const sqlEvent = events.find(e => e.event === 'sql');
		const resultEvent = events.find(e => e.event === 'result');
		const doneEvent = events.find(e => e.event === 'done');
		const errorEvent = events.find(e => e.event === 'error');
		const answer = events.filter(e => e.event === 'delta').map(e => e.data.text).join('');

		log('收到 SQL', !!sqlEvent && /COUNT/.test(sqlEvent.data.sql), sqlEvent && sqlEvent.data.sql);
		log('收到结果行', !!resultEvent && resultEvent.data.rowCount > 0,
			resultEvent && `${resultEvent.data.rowCount} 行 / ${resultEvent.data.columns.length} 列`);
		log('收到分析结论', !!answer, answer.substring(0, 30));
		log('流正常结束', !!doneEvent && doneEvent.data.success === true, errorEvent && errorEvent.data.message);
		log('返回生成记录ID', !!(doneEvent && doneEvent.data.recordId), doneEvent && doneEvent.data.recordId);

		if (!sqlEvent || !resultEvent || !doneEvent || doneEvent.data.success !== true)
			throw new Error('提问链路未完成，终止后续验证');

		const recordId = doneEvent.data.recordId;

		const dataSet = await requestJson('/ai/chat/saveDataSet', {
			dtbsSourceId,
			sql: sqlEvent.data.sql,
			name: 'E2E-AI闭环-数据集',
			recordId
		});
		cleanup.dataSetId = dataSet.id;
		log('存为数据集', !!dataSet.id, dataSet.id);

		const editRes = await rawRequest(`/dataSet/edit/${dataSet.id}`, { method: 'GET' });
		log('数据集可打开', editRes.status === 200, 'HTTP ' + editRes.status);
		await editRes.text();

		const report = await requestJson('/ai/chat/saveReport', {
			dtbsSourceId,
			title: 'E2E-AI闭环-看板',
			answer,
			sql: sqlEvent.data.sql,
			columns: resultEvent.data.columns,
			rows: resultEvent.data.rows,
			truncated: resultEvent.data.truncated === true,
			recordId
		});
		cleanup.dashboardId = report.dashboardId;
		log('存为看板', report.success === true && !!report.dashboardId, report.error || report.dashboardId);

		const records = await requestJson('/ai/gen/record', {});
		const adoptedRecord = (records.items || []).find(r => r.id === recordId);
		log('保存后标记采纳', !!adoptedRecord && adoptedRecord.adopted === true,
			adoptedRecord ? String(adoptedRecord.adopted) : '记录未找到');

		const examplesBefore = (await requestJson(`/ai/semantic/query?dtbsSourceId=${dtbsSourceId}`, undefined, 'GET'))
			.filter(e => e.type === 'EXAMPLE').length;
		const asExample = await requestJson('/ai/gen/record/adoptAsExample', { recordId });

		if (!asExample.existed)
			cleanup.semanticId = asExample.id;

		const examplesAfter = (await requestJson(`/ai/semantic/query?dtbsSourceId=${dtbsSourceId}`, undefined, 'GET'))
			.filter(e => e.type === 'EXAMPLE').length;
		log('批准为示例', !!asExample.id && (asExample.existed || examplesAfter === examplesBefore + 1),
			`${examplesBefore} -> ${examplesAfter}`);

		if (report.dashboardId)
		{
			const dvRes = await rawRequest(`/dv/${report.dashboardId}/`, { method: 'GET' });
			log('看板可渲染', dvRes.status === 200, 'HTTP ' + dvRes.status);
			await dvRes.text();
		}

		const task = await requestJson('/ai/reportTask/saveAdd', {
			name: 'E2E-AI闭环-任务',
			cron: '0 0 3 * * ?',
			dashboardId: report.dashboardId,
			recipients: '',
			enabled: false
		});
		cleanup.taskId = task.id;
		log('创建定时任务', !!task.id, task.id);

		const runNow = await requestJson('/ai/reportTask/runNow', { id: task.id });
		log('任务立即执行', runNow.success === true, String(runNow.success));

		const history = await requestJson(`/ai/reportTask/history?taskId=${task.id}`, undefined, 'GET');
		log('任务执行历史', Array.isArray(history) && history.length > 0 && history[0].success === true,
			Array.isArray(history) ? `${history.length} 条` : String(history));

		const unreadAfter = (await requestJson('/ai/notification/unreadCount', undefined, 'GET')).count;
		log('收到站内通知', unreadAfter > unreadBefore, `${unreadBefore} -> ${unreadAfter}`);
	}
	finally
	{
		if (cleanup.taskId)
			await requestJson('/ai/reportTask/delete', { ids: [cleanup.taskId] }).catch(() => {});

		if (cleanup.dashboardId)
			await requestJson('/dashboard/delete', [cleanup.dashboardId]).catch(() => {});

		if (cleanup.dataSetId)
			await requestJson('/dataSet/delete', [cleanup.dataSetId]).catch(() => {});

		if (cleanup.sessionId)
			await requestJson('/ai/chat/session/delete', { ids: [cleanup.sessionId] }).catch(() => {});

		if (cleanup.semanticId)
			await requestJson('/ai/semantic/delete', [cleanup.semanticId]).catch(() => {});

		if (cleanup.providerId)
			await requestJson('/ai/provider/delete', [cleanup.providerId]).catch(() => {});

		stub.kill('SIGTERM');
	}

	if (stubError.trim())
		console.error(stubError.trim());

	console.log(`\n结果：${passCount} 通过，${failCount} 失败`);

	process.exit(failCount === 0 ? 0 : 1);
}

main().catch(e =>
{
	console.error('E2E 失败：', e.message);
	process.exit(1);
});
