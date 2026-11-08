#!/usr/bin/env node
/*
 * 生成"遗留风格"数据库脚本：把 dg_demo 的表名、字段名改成真实企业库常见的缩写形式，
 * 保留中文列注释，用于 text→SQL 准确率评测。
 *
 * 用法：
 *   node test/data/legacy/generate-legacy.mjs > test/data/legacy/10-legacy-schema.sql
 *
 * 输入：运行 mysql 客户端导出的列元数据（见文件底部注释的导出命令）。
 */

import fs from 'node:fs';

const TABLE_MAP = {
	customers: { name: 'T_CUST_MAIN', comment: '客户主表' },
	stores: { name: 'T_STORE_INFO', comment: '门店信息表' },
	products: { name: 'T_PROD_INFO', comment: '商品信息表' },
	suppliers: { name: 'T_SUPP_INFO', comment: '供应商信息表' },
	orders: { name: 'T_ORD_MAIN', comment: '订单主表' },
	order_items: { name: 'T_ORD_DTL', comment: '订单明细表' },
	payments: { name: 'T_PAY_REC', comment: '支付记录表' },
	shipments: { name: 'T_SHIP_REC', comment: '发货记录表' },
	returns: { name: 'T_RET_REC', comment: '退货记录表' },
	inventory: { name: 'T_INV_STK', comment: '库存表' }
};

const COLUMN_MAP = {
	NAME: 'CUST_NM',
	STORE_NAME: 'STORE_NM',
	PRODUCT_NAME: 'PROD_NM',
	SUPPLIER_NAME: 'SUPP_NM',
	REGION: 'RGN_CD',
	LEVEL: 'CUST_LVL',
	CITY: 'CITY_NM',
	PHONE: 'TEL_NO',
	CREATED_AT: 'CRT_DT',
	UPDATED_AT: 'UPD_TM',
	OPEN_DATE: 'OPN_DT',
	STATUS: 'STS_CD',
	CATEGORY: 'CAT_CD',
	UNIT_PRICE: 'UNIT_PRC',
	ON_SALE: 'ON_SALE_FLG',
	CONTACT: 'CONTACT_TXT',
	COUNTRY: 'CTRY_CD',
	ORDER_NO: 'ORD_NO',
	CUSTOMER_ID: 'CUST_ID',
	STORE_ID: 'STORE_ID',
	PRODUCT_ID: 'PROD_ID',
	SUPPLIER_ID: 'SUPP_ID',
	ORDER_ID: 'ORD_ID',
	AMOUNT: 'ORD_AMT',
	LINE_AMOUNT: 'LINE_AMT',
	DISCOUNT: 'DISC_AMT',
	CHANNEL: 'CHNL_CD',
	ORDER_DATE: 'ORD_DT',
	QUANTITY: 'QTY',
	PRICE: 'UNIT_PRC',
	PAY_METHOD: 'PAY_WAY',
	PAID_AMOUNT: 'PAY_AMT',
	PAID_AT: 'PAY_TM',
	RETURN_DATE: 'RET_DT',
	REASON: 'RET_RSN',
	REFUND_AMOUNT: 'REFUND_AMT',
	SHIP_DATE: 'SHIP_DT',
	DELIVER_DATE: 'DLV_DT',
	CARRIER: 'CARR_CD',
	STOCK_QTY: 'STK_QTY'
};

/** 明细类表的金额列单独命名，避免与订单主表同名造成歧义 */
const PER_TABLE_COLUMN_MAP = {
	'order_items.AMOUNT': 'LINE_AMT',
	'payments.AMOUNT': 'PAY_AMT',
	'returns.REFUND_AMOUNT': 'REFUND_AMT'
};

function mapColumn(table, column)
{
	const key = `${table}.${column}`;

	if (PER_TABLE_COLUMN_MAP[key])
		return PER_TABLE_COLUMN_MAP[key];

	return COLUMN_MAP[column] || column;
}

function pad(text, width)
{
	return text + ' '.repeat(Math.max(0, width - text.length));
}

function main()
{
	const lines = [];

	lines.push('-- 由 test/data/legacy/generate-legacy.mjs 生成，请勿手工修改');
	lines.push('-- 数据来源：dg_demo，结构与数据一致，仅表名与字段名改为遗留缩写风格');
	lines.push('');
	lines.push('CREATE DATABASE IF NOT EXISTS `dg_legacy` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;');
	lines.push('USE `dg_legacy`;');
	lines.push('');

	const tables = new Map();

	for (const line of fs.readFileSync(0, 'utf8').split('\n'))
	{
		if (!line.trim())
			continue;

		const [table, column, type, nullable, key, extra, dflt, comment] = line.split('\t');

		if (!tables.has(table))
			tables.set(table, []);

		tables.get(table).push({ column, type, nullable, key, extra, dflt, comment });
	}

	for (const [table, columns] of tables)
	{
		const mapped = TABLE_MAP[table];

		if (!mapped)
			throw new Error(`未配置表名映射：${table}`);

		const defs = [];
		const names = [];

		for (const c of columns)
		{
			const name = pad('`' + mapColumn(table, c.column) + '`', 18);
			let def = name + ' ' + c.type;

			if (c.nullable === 'NO')
				def += ' NOT NULL';

			if (c.extra && c.extra.includes('auto_increment'))
				def += ' AUTO_INCREMENT';

			if (c.dflt !== 'NULL' && c.dflt !== null && c.dflt !== '' && !c.extra.includes('auto_increment'))
				def += ' DEFAULT ' + (c.dflt.match(/^-?\d+(\.\d+)?$/) ? c.dflt : `'${c.dflt}'`);

			def += ` COMMENT '${(c.comment || '').replace(/'/g, "''")}'`;

			defs.push('\t' + def);
			names.push('`' + c.column + '`');
		}

		const pk = columns.filter(c => c.key === 'PRI').map(c => '`' + mapColumn(table, c.column) + '`');

		if (pk.length)
			defs.push('\tPRIMARY KEY (' + pk.join(', ') + ')');

		lines.push('DROP TABLE IF EXISTS `' + mapped.name + '`;');
		lines.push('CREATE TABLE `' + mapped.name + '` (');
		lines.push(defs.join(',\n'));
		lines.push(`) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='${mapped.comment}';`);
		lines.push('');
		lines.push(`INSERT INTO \`${mapped.name}\` (` + names.map(n => '`' + mapColumn(table, n.replace(/`/g, '')) + '`').join(', ')
			+ `) SELECT ` + names.join(', ') + ` FROM \`dg_demo\`.\`${table}\`;`);
		lines.push('');
	}

	process.stdout.write(lines.join('\n'));
}

main();
