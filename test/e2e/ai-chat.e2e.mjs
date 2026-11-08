#!/usr/bin/env node
/*
 * DataGear AI 分析工作台 E2E 测试。
 *
 * 前置条件：
 * 1. DataGear 已启动，且登录验证码已关闭（启动参数 --disableLoginCheckCode=true）。
 * 2. 已配置并启用一套 OpenAI 兼容模型，建议指向本地桩模型以保证确定性。
 * 3. 已存在一个可用的 SQL 数据源，库中存在订单表。
 *
 * 运行：
 *   node test/e2e/ai-chat.e2e.mjs
 *
 * 环境变量：
 *   BASE_URL           默认 http://localhost:50401
 *   DG_USER            默认 admin
 *   DG_PASSWORD        默认 admin
 *   DG_DATASOURCE_ID   可选，指定数据源 ID；缺省时按标题 SQLite-E2E 查找
 *   DG_QUESTION        默认「按区域统计订单金额」
 */

const BASE_URL = process.env.BASE_URL || 'http://localhost:50401';
const USER = process.env.DG_USER || 'admin';
const PASSWORD = process.env.DG_PASSWORD || 'admin';
const QUESTION = process.env.DG_QUESTION || '按区域统计订单金额';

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

	const data = JSON.parse(text);

	if (data.type === 'FAIL' || data.success === false)
		throw new Error(`接口失败：${path} -> ${data.message || data.error || text.substring(0, 200)}`);

	return data;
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
		throw new Error('未找到 SQLite 数据源，请先创建，或通过 DG_DATASOURCE_ID 指定');

	return found.id;
}

/**
 * 读取 SSE 响应，返回事件数组。
 */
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

async function main()
{
	await login();

	const dtbsSourceId = await findDataSourceId();
	log('数据源可用', !!dtbsSourceId, dtbsSourceId);

	const session = await requestJson('/ai/chat/session/saveAdd', {
		dtbsSourceId,
		title: 'E2E-AI分析工作台'
	});

	log('创建会话', !!session.id, session.id);

	const sessionId = session.id;
	let dataSetId = null;

	try
	{
		const res = await rawRequest(`/ai/chat/session/${sessionId}/ask`, {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify({ question: QUESTION })
		});

		if (res.status !== 200)
			throw new Error(`提问失败：HTTP ${res.status}`);

		const events = await readSse(res);
		const names = events.map(e => e.event);

		const sqlEvent = events.find(e => e.event === 'sql');
		const resultEvent = events.find(e => e.event === 'result');
		const errorEvent = events.find(e => e.event === 'error');
		const doneEvent = events.find(e => e.event === 'done');

		log('收到 sql 事件', !!sqlEvent, sqlEvent && sqlEvent.data.sql);
		log('返回计算口径', !!(sqlEvent && sqlEvent.data.lineage && sqlEvent.data.lineage.tables.length > 0),
			sqlEvent && sqlEvent.data.lineage && sqlEvent.data.lineage.tables.join(','));
		log('收到 result 事件', !!resultEvent,
			resultEvent && `${resultEvent.data.rowCount} 行 / ${resultEvent.data.columns.length} 列`);
		log('收到结论文本', events.some(e => e.event === 'delta'),
			events.filter(e => e.event === 'delta').map(e => e.data.text).join('').substring(0, 50));
		log('流正常结束', !!doneEvent && doneEvent.data.success === true, names.join(','));
		log('无错误事件', !errorEvent, errorEvent && errorEvent.data.message);

		if (sqlEvent && resultEvent)
		{
			const saved = await requestJson('/ai/chat/saveDataSet', {
				dtbsSourceId,
				sql: sqlEvent.data.sql,
				name: 'E2E-AI-CHAT-数据集'
			});

			dataSetId = saved.id;
			log('存为数据集', !!dataSetId, dataSetId);
		}

		const messages = await requestJson(`/ai/chat/session/messages?sessionId=${sessionId}`, undefined, 'GET');
		log('消息已落库', Array.isArray(messages) && messages.length >= 2, `${messages.length} 条`);

		const assistant = (messages || []).find(m => m.role === 'ASSISTANT' && m.sql);
		log('历史消息带口径', !!(assistant && assistant.lineage && assistant.lineage.tables.length > 0),
			assistant && assistant.lineage ? assistant.lineage.tables.join(',') : '无');

		if (sqlEvent)
		{
			const edited = await requestJson('/ai/chat/runSql', {
				sessionId,
				sql: sqlEvent.data.sql
			});
			log('编辑后SQL可运行', edited.success === true,
				edited.success ? `${edited.rowCount} 行` : edited.error);

			let rejected = null;
			let rejectedMessage = '';

			try
			{
				rejected = await requestJson('/ai/chat/runSql', {
					sessionId,
					sql: 'DELETE FROM orders'
				});
			}
			catch (e)
			{
				rejectedMessage = e.message;
			}

			const writeRejected = (rejected === null || rejected.success !== true);

			log('写操作被拒绝', writeRejected,
				rejected ? rejected.error : rejectedMessage.substring(0, 80));
		}
	}
	finally
	{
		if (dataSetId)
			await requestJson('/dataSet/delete', [dataSetId]).catch(() => {});

		await requestJson('/ai/chat/session/delete', { ids: [sessionId] }).catch(() => {});
	}

	console.log(`\n结果：${passCount} 通过，${failCount} 失败`);

	process.exit(failCount === 0 ? 0 : 1);
}

main().catch(e =>
{
	console.error('E2E 失败：', e.message);
	process.exit(1);
});
