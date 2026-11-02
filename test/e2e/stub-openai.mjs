#!/usr/bin/env node
/*
 * E2E 用 OpenAI 兼容桩模型。
 *
 * 仅实现 POST /v1/chat/completions：
 * - 表选择提示词 → 固定表清单
 * - 分析计划提示词 → 固定 SQL
 * - 结果分析提示词 → 固定结论
 *
 * 环境变量：
 *   PORT   默认 50999
 */

import http from 'node:http';

const PORT = Number(process.env.PORT || 50999);

const TABLE_SELECTION = JSON.stringify({ tables: ['orders', 'customers'] });
const PLAN = JSON.stringify({
	answer: '',
	sql: "SELECT COUNT(*) AS order_count FROM orders WHERE STATUS = '已支付'",
	chart: {}
});
const ANSWER = '已支付订单共 8727 条，占全部订单的多数。';

function textOf(content)
{
	if (typeof content === 'string')
		return content;

	if (Array.isArray(content))
		return content.map(x => (typeof x === 'string' ? x : x.text || '')).join('');

	return '';
}

function reply(body)
{
	const messages = Array.isArray(body.messages) ? body.messages : [];
	const system = messages.filter(m => m.role === 'system').map(m => textOf(m.content)).join('\n');
	const user = messages.filter(m => m.role === 'user').map(m => textOf(m.content)).join('\n');

	if (user.includes('根据查询结果回答用户问题'))
		return ANSWER;

	if (system.includes('数据库表选择助手'))
		return TABLE_SELECTION;

	return PLAN;
}

function usage(promptText, completionText)
{
	return {
		prompt_tokens: Math.max(1, Math.floor(promptText.length / 4)),
		completion_tokens: Math.max(1, Math.floor(completionText.length / 4)),
		total_tokens: Math.max(2, Math.floor((promptText.length + completionText.length) / 4))
	};
}

const server = http.createServer((req, res) =>
{
	if (req.method === 'GET' && req.url === '/health')
	{
		res.writeHead(200, { 'Content-Type': 'text/plain' });
		res.end('ok');
		return;
	}

	if (req.method !== 'POST' || !req.url.endsWith('/chat/completions'))
	{
		res.writeHead(404, { 'Content-Type': 'application/json' });
		res.end(JSON.stringify({ error: 'not found' }));
		return;
	}

	let raw = '';
	req.setEncoding('utf8');
	req.on('data', chunk => raw += chunk);
	req.on('end', () =>
	{
		let body = {};

		try
		{
			body = JSON.parse(raw || '{}');
		}
		catch (e)
		{
			res.writeHead(400, { 'Content-Type': 'application/json' });
			res.end(JSON.stringify({ error: 'invalid json' }));
			return;
		}

		const content = reply(body);
		const promptText = (Array.isArray(body.messages) ? body.messages : [])
				.map(m => textOf(m.content)).join('\n');

		if (body.stream === true)
		{
			res.writeHead(200, {
				'Content-Type': 'text/event-stream',
				'Cache-Control': 'no-cache',
				'Connection': 'keep-alive'
			});

			const size = 24;

			for (let i = 0; i < content.length; i += size)
			{
				const delta = content.substring(i, i + size);
				res.write('data: ' + JSON.stringify({ choices: [{ delta: { content: delta } }] }) + '\n\n');
			}

			res.write('data: ' + JSON.stringify({ choices: [{ delta: {} }], usage: usage(promptText, content) })
					+ '\n\n');
			res.write('data: [DONE]\n\n');
			res.end();
			return;
		}

		res.writeHead(200, { 'Content-Type': 'application/json' });
		res.end(JSON.stringify({
			choices: [{ message: { role: 'assistant', content } }],
			usage: usage(promptText, content)
		}));
	});
});

server.listen(PORT, '127.0.0.1', () =>
{
	console.log(`[stub-openai] listening on http://127.0.0.1:${PORT}`);
});
