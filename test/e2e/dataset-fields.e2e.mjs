#!/usr/bin/env node
/*
 * DataGear 数据集字段同步与 SELECT 通配符检测 E2E 测试。
 *
 * 前置条件：
 * 1. DataGear 已启动，且登录验证码已关闭（启动参数 --disableLoginCheckCode=true）。
 * 2. 已存在一个可用的 SQLite 数据源（脚本默认按标题 SQLite-E2E 查找）。
 * 3. SQLite 库中存在 customers 表，列为 ID、NAME、REGION、LEVEL。
 *
 * 运行：
 *   node test/e2e/dataset-fields.e2e.mjs
 *
 * 环境变量：
 *   BASE_URL        默认 http://localhost:50401
 *   DG_USER         默认 admin
 *   DG_PASSWORD     默认 admin
 *   DG_DATASOURCE_ID  可选，指定数据源 ID；缺省时按标题 SQLite-E2E 查找
 *   DG_TABLE        默认 customers
 *   DG_STAR_FIELDS  SELECT * 的期望列，逗号分隔，默认 ID,NAME,REGION,LEVEL
 */

const BASE_URL = process.env.BASE_URL || 'http://localhost:50401';
const USER = process.env.DG_USER || 'admin';
const PASSWORD = process.env.DG_PASSWORD || 'admin';
const TABLE = process.env.DG_TABLE || 'customers';
const LOWER_FIELDS = process.env.DG_LOWER_FIELDS === '1';
// SELECT * 的期望列，默认对应 SQLite-E2E 演示库；换成仿真零售库时可用 DG_STAR_FIELDS 覆盖
const STAR_FIELDS = (process.env.DG_STAR_FIELDS || 'ID,NAME,REGION,LEVEL').split(',').map(s => s.trim());

let sessionCookie = '';
const createdDataSetIds = [];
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
		throw new Error(`未认证或会话失效：${path} -> ${res.status} ${res.headers.get('location') || ''}`);

	if (!text)
		return {};

	try
	{
		return JSON.parse(text);
	}
	catch (e)
	{
		throw new Error(`响应不是JSON：${path} -> ${text.substring(0, 200)}`);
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

function dataSetBody(name, sql, fields, dtbsSourceId)
{
	return {
		name,
		sql,
		fields: fields || [],
		dtbsCnFty: { dtbsSource: { id: dtbsSourceId } }
	};
}

async function previewSql(sql, dtbsSourceId, fields)
{
	const result = await requestJson('/dataSet/preview/SQL', {
		dataSet: { name: 'e2e-preview', sql, dtbsCnFty: { dtbsSource: { id: dtbsSourceId } }, fields: (fields || []) },
		query: { resultFetchSize: 10, paramValues: {} }
	});

	if (result.type === 'FAIL')
		throw new Error('预览失败：' + result.message);

	return result;
}

function fieldNames(fields)
{
	return (fields || []).map(f => f.name);
}

function expected(names)
{
	return LOWER_FIELDS ? names.map(n => n.toLowerCase()) : names;
}

function assertSame(actual, expected)
{
	return JSON.stringify(actual) === JSON.stringify(expected);
}

async function testPreviewExplicitFields(dtbsSourceId)
{
	const sql = `SELECT ID, NAME FROM ${TABLE}`;
	const result = await previewSql(sql, dtbsSourceId);

	log('预览：显式字段只返回查询列',
		assertSame(fieldNames(result.fields), expected(['ID', 'NAME'])) && result.selectWildcard === false,
		JSON.stringify(fieldNames(result.fields)) + ', selectWildcard=' + result.selectWildcard);
}

async function testPreviewIgnoresStaleFields(dtbsSourceId)
{
	// 编辑已有数据集时表单里可能留着旧字段定义，预览列仍应以SQL实际结果为准
	const sql = `SELECT ID, NAME FROM ${TABLE}`;
	const result = await previewSql(sql, dtbsSourceId, [ { name: 'ID' }, { name: 'NAME' }, { name: 'STALE_COL' } ]);

	log('预览：查询未返回的旧字段不出现在列里',
		assertSame(fieldNames(result.fields), expected(['ID', 'NAME'])),
		JSON.stringify(fieldNames(result.fields)));
}

async function testPreviewSelectStar(dtbsSourceId)
{
	const sql = `SELECT * FROM ${TABLE}`;
	const result = await previewSql(sql, dtbsSourceId);

	log('预览：SELECT * 返回全部列并提示通配符',
		assertSame(fieldNames(result.fields), expected(STAR_FIELDS)) && result.selectWildcard === true,
		JSON.stringify(fieldNames(result.fields)) + ', selectWildcard=' + result.selectWildcard);
}

async function testPreviewFunctionStar(dtbsSourceId)
{
	const result = await previewSql(`SELECT COUNT(*) FROM ${TABLE}`, dtbsSourceId);

	log('预览：COUNT(*) 不误报通配符',
		result.selectWildcard === false,
		JSON.stringify(fieldNames(result.fields)));
}

async function testSaveSyncFields(dtbsSourceId)
{
	const res = await requestJson('/dataSet/saveAdd/SQL', dataSetBody('E2E-显式字段', `SELECT ID, NAME FROM ${TABLE}`, [], dtbsSourceId));

	if (res.type === 'SUCCESS')
		createdDataSetIds.push(res.data.id);

	log('保存：显式字段SQL同步输出字段',
		res.type === 'SUCCESS' && assertSame(fieldNames(res.data.fields), expected(['ID', 'NAME'])),
		res.type === 'SUCCESS' ? JSON.stringify(fieldNames(res.data.fields)) : res.message);
}

async function testSaveSelectStar(dtbsSourceId)
{
	const res = await requestJson('/dataSet/saveAdd/SQL', dataSetBody('E2E-星号', `SELECT * FROM ${TABLE}`, [], dtbsSourceId));

	if (res.type === 'SUCCESS')
		createdDataSetIds.push(res.data.id);

	log('保存：SELECT * 同步全部结果列',
		res.type === 'SUCCESS' && assertSame(fieldNames(res.data.fields), expected(STAR_FIELDS)),
		res.type === 'SUCCESS' ? JSON.stringify(fieldNames(res.data.fields)) : res.message);
}

async function testSaveParamSkipSync(dtbsSourceId)
{
	const sql = `SELECT ID, NAME FROM ${TABLE} WHERE REGION = '\${region}'`;
	const res = await requestJson('/dataSet/saveAdd/SQL',
		dataSetBody('E2E-参数', sql, [{ name: 'KEEP', type: 'string', fullname: 'KEEP' }], dtbsSourceId));

	if (res.type === 'SUCCESS')
		createdDataSetIds.push(res.data.id);

	log('保存：含${}参数时跳过同步，保留提交字段',
		res.type === 'SUCCESS' && assertSame(fieldNames(res.data.fields), ['KEEP']),
		res.type === 'SUCCESS' ? JSON.stringify(fieldNames(res.data.fields)) : res.message);
}

async function testSaveInvalidSqlRejected(dtbsSourceId)
{
	const res = await requestJson('/dataSet/saveAdd/SQL', dataSetBody('E2E-坏字段', 'SELECT NOT_EXIST FROM ' + TABLE, [], dtbsSourceId));

	log('保存：字段不存在时保存失败',
		res.type === 'FAIL',
		res.type === 'FAIL' ? res.message : '预期失败但成功了');
}

async function testEditSyncFields(dtbsSourceId)
{
	const created = await requestJson('/dataSet/saveAdd/SQL', dataSetBody('E2E-编辑同步', `SELECT ID FROM ${TABLE}`, [], dtbsSourceId));

	if (created.type !== 'SUCCESS')
	{
		log('编辑：修改SQL后同步输出字段', false, created.message);
		return;
	}

	createdDataSetIds.push(created.data.id);

	const res = await requestJson('/dataSet/saveEdit/SQL', {
		id: created.data.id,
		name: 'E2E-编辑同步',
		sql: `SELECT ID, REGION FROM ${TABLE}`,
		fields: [{ name: 'OLD', type: 'string', fullname: 'OLD' }],
		dtbsCnFty: { dtbsSource: { id: dtbsSourceId } }
	});

	log('编辑：修改SQL后同步输出字段',
		res.type === 'SUCCESS' && assertSame(fieldNames(res.data.fields), expected(['ID', 'REGION'])),
		res.type === 'SUCCESS' ? JSON.stringify(fieldNames(res.data.fields)) : res.message);
}

async function cleanup()
{
	if (createdDataSetIds.length === 0)
		return;

	try
	{
		await requestJson('/dataSet/delete', createdDataSetIds);
		console.log('已清理测试数据集：' + createdDataSetIds.join(','));
	}
	catch (e)
	{
		console.log('清理测试数据集失败：' + e.message);
	}
}

async function main()
{
	await login();
	const dtbsSourceId = await findDataSourceId();
	console.log(`使用数据源：${dtbsSourceId}，表：${TABLE}`);

	await testPreviewExplicitFields(dtbsSourceId);
	await testPreviewIgnoresStaleFields(dtbsSourceId);
	await testPreviewSelectStar(dtbsSourceId);
	await testPreviewFunctionStar(dtbsSourceId);
	await testSaveSyncFields(dtbsSourceId);
	await testSaveSelectStar(dtbsSourceId);
	await testSaveParamSkipSync(dtbsSourceId);
	await testSaveInvalidSqlRejected(dtbsSourceId);
	await testEditSyncFields(dtbsSourceId);
}

main()
	.then(async () => {
		await cleanup();
		console.log(`\n结果：通过 ${passCount}，失败 ${failCount}`);
		process.exit(failCount === 0 ? 0 : 1);
	})
	.catch(async (e) => {
		console.error('ERROR: ' + e.message);
		await cleanup();
		process.exit(1);
	});
