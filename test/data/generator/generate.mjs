#!/usr/bin/env node
/*
 * 仿真零售库生成器。
 *
 * 生成 MySQL / PostgreSQL 两套结构一致的建表与数据脚本，固定随机种子，结果可重复。
 * 输出直接写入 docker-compose.yml 挂载的初始化目录：
 *
 *   test/data/mysql/00-init.sql、10-schema.sql.gz、20-data.sql.gz、30-analyze.sql
 *   test/data/postgresql/10-schema.sql.gz、20-data.sql.gz、30-analyze.sql
 *
 * 同时把未压缩的 SQL 写到 test/data/.generated/ 便于排查（已在 .gitignore 中忽略）。
 *
 * 用法：
 *   node test/data/generator/generate.mjs [--seed 20250101]
 *
 * 修改表结构或数据规则后重跑本脚本，然后 docker compose down -v && docker compose up -d 重新灌库。
 */

import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const DATA_DIR = path.resolve(HERE, '..');
const CACHE_DIR = path.join(DATA_DIR, '.generated');

const args = process.argv.slice(2);
const seedArgIndex = args.indexOf('--seed');
const SEED = seedArgIndex >= 0 ? Number(args[seedArgIndex + 1]) : 20250101;

// 数据规模：单库约 7.6 万行，压缩后约数百 KB
const SIZE = {
	customers: 2000,
	suppliers: 40,
	stores: 30,
	products: 500,
	orders: 12000
};

//------------------------------------------------------------------------- 随机数

/** mulberry32：固定种子的确定性伪随机数 */
function createRandom(seed)
{
	let state = seed >>> 0;

	const next = () =>
	{
		state = (state + 0x6D2B79F5) >>> 0;
		let t = state;
		t = Math.imul(t ^ (t >>> 15), t | 1);
		t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
		return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
	};

	const randInt = (min, max) => min + Math.floor(next() * (max - min + 1));
	const pick = arr => arr[Math.floor(next() * arr.length)];
	const chance = percent => next() * 100 < percent;

	const weighted = (entries) =>
	{
		const total = entries.reduce((s, e) => s + e[1], 0);
		let r = next() * total;

		for (const [value, weight] of entries)
		{
			r -= weight;
			if (r <= 0)
				return value;
		}

		return entries[entries.length - 1][0];
	};

	/** 生成 [start, end] 内随机日期（按天） */
	const date = (start, end) => new Date(randInt(start.getTime(), end.getTime()));

	return { next, randInt, pick, chance, weighted, date };
}

const rnd = createRandom(SEED);

//------------------------------------------------------------------------- 词表

const REGION_CITIES = {
	'华东': ['上海', '南京', '杭州', '苏州', '合肥', '济南', '青岛', '福州', '厦门'],
	'华北': ['北京', '天津', '石家庄', '太原', '呼和浩特'],
	'华南': ['广州', '深圳', '南宁', '海口', '东莞', '佛山'],
	'华中': ['武汉', '长沙', '郑州'],
	'西南': ['成都', '重庆', '昆明', '贵阳'],
	'西北': ['西安', '兰州', '乌鲁木齐', '银川'],
	'东北': ['沈阳', '大连', '长春', '哈尔滨']
};

const SURNAMES = '张王李赵刘陈杨黄周吴徐孙马朱胡郭何高林罗郑梁谢宋唐许韩冯邓曹彭曾肖田董袁潘于蒋蔡余杜叶程苏魏吕丁任沈姚卢姜崔钟谭陆汪范金石廖贾夏韦付方白邹孟熊秦邱江尹薛闫段雷侯龙史陶黎贺顾毛郝龚邵万钱严覃武戴莫孔向汤';
const GIVEN_NAMES = ['伟', '芳', '娜', '秀英', '敏', '静', '丽', '强', '磊', '军', '洋', '勇', '艳', '杰', '娟', '涛', '明', '超', '秀兰', '霞', '平', '刚', '桂英', '玉兰', '萍', '红', '玉梅', '琳', '倩', '云', '建华', '志强', '建国', '建军', '国强', '晓明', '晓东', '小红', '雪梅', '海燕'];

const PRODUCT_CATEGORIES = {
	'电子产品': ['无线键盘', '蓝牙鼠标', '机械键盘', '显示器', '移动硬盘', 'U盘', '头戴耳机', '摄像头', '路由器', '充电宝', '数据线', '蓝牙音箱'],
	'办公用品': ['笔记本', '中性笔', '文件柜', '订书机', '便利贴', '打印纸', '文件夹', '白板', '计算器', '桌面收纳盒'],
	'家用电器': ['电饭煲', '空气炸锅', '电水壶', '吸尘器', '电风扇', '加湿器', '微波炉', '电烤箱', '净水器', '电磁炉'],
	'服饰鞋包': ['T恤', '牛仔裤', '运动鞋', '双肩包', '外套', '衬衫', '棒球帽', '围巾', '皮带', '棉袜'],
	'食品饮料': ['咖啡豆', '茶叶', '坚果礼盒', '矿泉水', '巧克力', '曲奇饼干', '蜂蜜', '纯牛奶', '果汁', '东北大米'],
	'家居日用': ['拖把', '收纳箱', '毛巾', '枕头', '床单', '晾衣架', '垃圾桶', '雨伞', '保温杯', '剪刀']
};

const SUPPLIER_BRANDS = ['华强电子', '恒达办公', '万家电器', '锦绣服饰', '山野食品', '温馨家居', '远航商贸', '鼎盛供应链', '嘉禾实业', '蓝天日化'];
const COUNTRIES = ['中国', '中国', '中国', '中国', '中国', '中国', '中国', '中国', '中国', '越南', '德国', '日本'];

const ORDER_STATUS = [
	['已支付', 72],
	['待支付', 10],
	['已取消', 8],
	['已退款', 10]
];

const CHANNELS = [['线上', 55], ['门店', 30], ['小程序', 15]];
const DISCOUNTS = [[0, 45], [0.05, 25], [0.1, 20], [0.15, 10]];
const CUSTOMER_LEVELS = [['A', 15], ['B', 35], ['C', 40], ['D', 10]];

const PAY_METHODS = [['微信支付', 45], ['支付宝', 35], ['银行卡', 15], ['现金', 5]];
const CARRIERS = ['顺丰速运', '中通快递', '圆通速递', '韵达快递', '京东物流'];
const SHIP_STATUS = [['已签收', 78], ['运输中', 15], ['已发货', 7]];
const RETURN_REASONS = ['质量问题', '尺寸不合适', '与描述不符', '七天无理由', '发错货', '包装破损'];
const RETURN_STATUS = [['已完成', 85], ['处理中', 15]];

//------------------------------------------------------------------------- 工具

const pad = (n, width) => String(n).padStart(width, '0');

const fmtDate = d =>
	`${d.getFullYear()}-${pad(d.getMonth() + 1, 2)}-${pad(d.getDate(), 2)}`;

const fmtDateTime = d =>
	`${fmtDate(d)} ${pad(d.getHours(), 2)}:${pad(d.getMinutes(), 2)}:${pad(d.getSeconds(), 2)}`;

const addDays = (d, days) =>
{
	const copy = new Date(d.getTime());
	copy.setDate(copy.getDate() + days);
	return copy;
};

const addMinutes = (d, minutes) => new Date(d.getTime() + minutes * 60000);

const money = n => (Math.round(n * 100) / 100).toFixed(2);

const randomPhone = () =>
{
	const prefix = rnd.pick(['138', '139', '150', '151', '158', '159', '186', '187', '188', '133']);
	let tail = '';
	for (let i = 0; i < 8; i++)
		tail += rnd.randInt(0, 9);
	return prefix + tail;
};

const randomChineseName = () => rnd.pick(SURNAMES.split('')) + rnd.pick(GIVEN_NAMES);

const randomRegion = () => rnd.pick(Object.keys(REGION_CITIES));
const randomCity = region => rnd.pick(REGION_CITIES[region || randomRegion()]);

//------------------------------------------------------------------------- 造数

const START_DATE = new Date(2022, 0, 1);
const ORDER_START = new Date(2023, 0, 1);
const ORDER_END = new Date(2026, 8, 30);
const TODAY = new Date(2026, 9, 31);

function buildData()
{
	const data = {};

	// 供应商
	data.suppliers = [];
	for (let i = 1; i <= SIZE.suppliers; i++)
	{
		data.suppliers.push({
			ID: i,
			SUPPLIER_NAME: `${rnd.pick(SUPPLIER_BRANDS)}${rnd.pick(['有限公司', '贸易有限公司', '供应链有限公司'])}${i}`,
			CONTACT: randomChineseName(),
			COUNTRY: rnd.pick(COUNTRIES),
			CREATED_AT: fmtDate(rnd.date(START_DATE, new Date(2023, 11, 31)))
		});
	}

	// 客户
	data.customers = [];
	for (let i = 1; i <= SIZE.customers; i++)
	{
		const region = randomRegion();

		data.customers.push({
			ID: i,
			NAME: randomChineseName(),
			REGION: region,
			LEVEL: rnd.chance(12) ? null : rnd.weighted(CUSTOMER_LEVELS),
			CITY: randomCity(region),
			PHONE: rnd.chance(8) ? null : randomPhone(),
			CREATED_AT: fmtDate(rnd.date(START_DATE, new Date(2025, 5, 30)))
		});
	}

	// 门店
	data.stores = [];
	for (let i = 1; i <= SIZE.stores; i++)
	{
		const region = randomRegion();
		const city = randomCity(region);

		data.stores.push({
			ID: i,
			STORE_NAME: `${city}${rnd.pick(['城东', '城西', '中心', '高新', '滨江', '万达', '新天地'])}店`,
			CITY: city,
			REGION: region,
			OPEN_DATE: fmtDate(rnd.date(new Date(2019, 0, 1), new Date(2025, 11, 31))),
			STATUS: rnd.chance(96) ? '营业中' : '已关闭'
		});
	}

	// 商品
	data.products = [];
	const categories = Object.keys(PRODUCT_CATEGORIES);
	for (let i = 1; i <= SIZE.products; i++)
	{
		const category = rnd.pick(categories);
		const productName = rnd.pick(PRODUCT_CATEGORIES[category]);

		data.products.push({
			ID: i,
			PRODUCT_NAME: `${productName}${rnd.pick(['', ' 标准版', ' 升级款', ' 家用款', ' 旗舰版'])}`,
			CATEGORY: category,
			UNIT_PRICE: money(rnd.randInt(900, 480000) / 100),
			SUPPLIER_ID: rnd.randInt(1, SIZE.suppliers),
			ON_SALE: rnd.chance(92) ? 1 : 0,
			CREATED_AT: fmtDate(rnd.date(START_DATE, new Date(2025, 11, 31)))
		});
	}

	// 订单与订单明细
	data.orders = [];
	data.orderItems = [];

	let itemId = 1;
	const itemCounts = [[1, 35], [2, 30], [3, 20], [4, 10], [5, 5]];

	for (let i = 1; i <= SIZE.orders; i++)
	{
		const orderDate = rnd.date(ORDER_START, ORDER_END);
		const status = rnd.weighted(ORDER_STATUS);
		const discount = rnd.weighted(DISCOUNTS);
		const itemCount = rnd.weighted(itemCounts);

		let amount = 0;
		for (let j = 0; j < itemCount; j++)
		{
			const product = data.products[rnd.randInt(1, SIZE.products) - 1];
			const quantity = rnd.randInt(1, 5);
			const price = Number(product.UNIT_PRICE);
			const lineAmount = price * quantity;

			amount += lineAmount;

			data.orderItems.push({
				ID: itemId++,
				ORDER_ID: i,
				PRODUCT_ID: product.ID,
				PRODUCT_NAME: product.PRODUCT_NAME,
				QUANTITY: quantity,
				PRICE: money(price),
				AMOUNT: money(lineAmount)
			});
		}

		amount = Math.round(amount * (1 - discount) * 100) / 100;

		data.orders.push({
			ID: i,
			ORDER_NO: `SO-${fmtDate(orderDate).replace(/-/g, '')}-${pad(i, 6)}`,
			CUSTOMER_ID: rnd.randInt(1, SIZE.customers),
			STORE_ID: rnd.randInt(1, SIZE.stores),
			AMOUNT: money(amount),
			DISCOUNT: money(discount),
			STATUS: status,
			CHANNEL: rnd.weighted(CHANNELS),
			ORDER_DATE: fmtDate(orderDate)
		});
	}

	// 支付：已支付、已退款订单必然有支付记录
	data.payments = [];
	let paymentId = 1;
	for (const order of data.orders)
	{
		if (order.STATUS !== '已支付' && order.STATUS !== '已退款')
			continue;

		const paidAt = addMinutes(new Date(`${order.ORDER_DATE}T00:00:00`), rnd.randInt(60, 4320));

		data.payments.push({
			ID: paymentId++,
			ORDER_ID: order.ID,
			PAY_METHOD: rnd.weighted(PAY_METHODS),
			PAID_AMOUNT: order.AMOUNT,
			PAID_AT: fmtDateTime(paidAt),
			STATUS: order.STATUS === '已退款' ? '已退款' : '成功'
		});
	}

	// 发货：已支付订单 85% 发货
	data.shipments = [];
	let shipmentId = 1;
	for (const order of data.orders)
	{
		if (order.STATUS !== '已支付' || !rnd.chance(85))
			continue;

		const shipDate = addDays(new Date(`${order.ORDER_DATE}T00:00:00`), rnd.randInt(0, 2));
		const status = rnd.weighted(SHIP_STATUS);
		const delivered = status === '运输中' ? null : fmtDate(addDays(shipDate, rnd.randInt(1, 5)));

		data.shipments.push({
			ID: shipmentId++,
			ORDER_ID: order.ID,
			SHIP_DATE: fmtDate(shipDate),
			DELIVER_DATE: delivered,
			CARRIER: rnd.pick(CARRIERS),
			STATUS: status
		});
	}

	// 退货：约 8% 的已支付订单
	data.returns = [];
	let returnId = 1;
	for (const order of data.orders)
	{
		if (order.STATUS !== '已支付' || !rnd.chance(8))
			continue;

		const fullRefund = rnd.chance(70);
		const refundAmount = fullRefund ? Number(order.AMOUNT) : Math.round(Number(order.AMOUNT) * 0.3 * 100) / 100;
		const returnDate = addDays(new Date(`${order.ORDER_DATE}T00:00:00`), rnd.randInt(2, 30));

		data.returns.push({
			ID: returnId++,
			ORDER_ID: order.ID,
			RETURN_DATE: fmtDate(returnDate > TODAY ? TODAY : returnDate),
			REASON: rnd.pick(RETURN_REASONS),
			REFUND_AMOUNT: money(refundAmount),
			STATUS: rnd.weighted(RETURN_STATUS)
		});
	}

	// 库存：门店 × 商品
	data.inventory = [];
	let inventoryId = 1;
	for (let s = 1; s <= SIZE.stores; s++)
	{
		for (let p = 1; p <= SIZE.products; p++)
		{
			data.inventory.push({
				ID: inventoryId++,
				STORE_ID: s,
				PRODUCT_ID: p,
				STOCK_QTY: rnd.chance(6) ? 0 : rnd.randInt(1, 5000),
				UPDATED_AT: fmtDateTime(rnd.date(new Date(2026, 0, 1), TODAY))
			});
		}
	}

	return data;
}

//------------------------------------------------------------------------- 建表

const TABLES = [
	{
		name: 'customers',
		comment: '客户',
		columns: [
			['ID', 'INT', '主键'],
			['NAME', 'VARCHAR(50)', '客户名称'],
			['REGION', 'VARCHAR(50)', '所属区域'],
			['LEVEL', 'VARCHAR(10)', '客户等级'],
			['CITY', 'VARCHAR(50)', '城市'],
			['PHONE', 'VARCHAR(20)', '手机号'],
			['CREATED_AT', 'DATE', '注册日期']
		],
		pk: 'ID',
		nullable: ['LEVEL', 'PHONE'],
		indexes: [['idx_customers_region', ['REGION']], ['idx_customers_level', ['LEVEL']]]
	},
	{
		name: 'suppliers',
		comment: '供应商',
		columns: [
			['ID', 'INT', '主键'],
			['SUPPLIER_NAME', 'VARCHAR(100)', '供应商名称'],
			['CONTACT', 'VARCHAR(50)', '联系人'],
			['COUNTRY', 'VARCHAR(50)', '所属国家'],
			['CREATED_AT', 'DATE', '合作开始日期']
		],
		pk: 'ID',
		indexes: []
	},
	{
		name: 'stores',
		comment: '门店',
		columns: [
			['ID', 'INT', '主键'],
			['STORE_NAME', 'VARCHAR(100)', '门店名称'],
			['CITY', 'VARCHAR(50)', '城市'],
			['REGION', 'VARCHAR(50)', '所属区域'],
			['OPEN_DATE', 'DATE', '开业日期'],
			['STATUS', 'VARCHAR(20)', '门店状态']
		],
		pk: 'ID',
		indexes: [['idx_stores_region', ['REGION']]]
	},
	{
		name: 'products',
		comment: '商品',
		columns: [
			['ID', 'INT', '主键'],
			['PRODUCT_NAME', 'VARCHAR(100)', '商品名称'],
			['CATEGORY', 'VARCHAR(50)', '商品分类'],
			['UNIT_PRICE', 'DECIMAL(10, 2)', '单价'],
			['SUPPLIER_ID', 'INT', '供应商ID'],
			['ON_SALE', 'SMALLINT', '是否在售，1是0否'],
			['CREATED_AT', 'DATE', '上架日期']
		],
		pk: 'ID',
		indexes: [['idx_products_category', ['CATEGORY']]],
		fks: [['fk_products_supplier', 'SUPPLIER_ID', 'suppliers', 'ID']]
	},
	{
		name: 'orders',
		comment: '订单',
		columns: [
			['ID', 'INT', '主键'],
			['ORDER_NO', 'VARCHAR(50)', '订单编号'],
			['CUSTOMER_ID', 'INT', '客户ID'],
			['STORE_ID', 'INT', '门店ID'],
			['AMOUNT', 'DECIMAL(12, 2)', '订单金额'],
			['DISCOUNT', 'DECIMAL(5, 2)', '折扣比例'],
			['STATUS', 'VARCHAR(20)', '订单状态'],
			['CHANNEL', 'VARCHAR(20)', '下单渠道'],
			['ORDER_DATE', 'DATE', '下单日期']
		],
		pk: 'ID',
		unique: [['uk_orders_no', ['ORDER_NO']]],
		indexes: [['idx_orders_customer', ['CUSTOMER_ID']], ['idx_orders_date', ['ORDER_DATE']], ['idx_orders_status', ['STATUS']]],
		fks: [['fk_orders_customer', 'CUSTOMER_ID', 'customers', 'ID'], ['fk_orders_store', 'STORE_ID', 'stores', 'ID']]
	},
	{
		name: 'order_items',
		comment: '订单明细',
		columns: [
			['ID', 'INT', '主键'],
			['ORDER_ID', 'INT', '订单ID'],
			['PRODUCT_ID', 'INT', '商品ID'],
			['PRODUCT_NAME', 'VARCHAR(100)', '商品名称'],
			['QUANTITY', 'INT', '数量'],
			['PRICE', 'DECIMAL(10, 2)', '成交单价'],
			['AMOUNT', 'DECIMAL(12, 2)', '明细金额']
		],
		pk: 'ID',
		indexes: [['idx_order_items_order', ['ORDER_ID']], ['idx_order_items_product', ['PRODUCT_ID']]],
		fks: [['fk_order_items_order', 'ORDER_ID', 'orders', 'ID'], ['fk_order_items_product', 'PRODUCT_ID', 'products', 'ID']]
	},
	{
		name: 'payments',
		comment: '支付记录',
		columns: [
			['ID', 'INT', '主键'],
			['ORDER_ID', 'INT', '订单ID'],
			['PAY_METHOD', 'VARCHAR(20)', '支付方式'],
			['PAID_AMOUNT', 'DECIMAL(12, 2)', '支付金额'],
			['PAID_AT', 'DATETIME', '支付时间'],
			['STATUS', 'VARCHAR(20)', '支付状态']
		],
		pk: 'ID',
		indexes: [['idx_payments_order', ['ORDER_ID']]],
		fks: [['fk_payments_order', 'ORDER_ID', 'orders', 'ID']]
	},
	{
		name: 'shipments',
		comment: '发货记录',
		columns: [
			['ID', 'INT', '主键'],
			['ORDER_ID', 'INT', '订单ID'],
			['SHIP_DATE', 'DATE', '发货日期'],
			['DELIVER_DATE', 'DATE', '签收日期'],
			['CARRIER', 'VARCHAR(50)', '承运商'],
			['STATUS', 'VARCHAR(20)', '物流状态']
		],
		pk: 'ID',
		nullable: ['DELIVER_DATE'],
		indexes: [['idx_shipments_order', ['ORDER_ID']]],
		fks: [['fk_shipments_order', 'ORDER_ID', 'orders', 'ID']]
	},
	{
		name: 'returns',
		comment: '退货记录',
		columns: [
			['ID', 'INT', '主键'],
			['ORDER_ID', 'INT', '订单ID'],
			['RETURN_DATE', 'DATE', '退货日期'],
			['REASON', 'VARCHAR(100)', '退货原因'],
			['REFUND_AMOUNT', 'DECIMAL(12, 2)', '退款金额'],
			['STATUS', 'VARCHAR(20)', '退货状态']
		],
		pk: 'ID',
		indexes: [['idx_returns_order', ['ORDER_ID']]],
		fks: [['fk_returns_order', 'ORDER_ID', 'orders', 'ID']]
	},
	{
		name: 'inventory',
		comment: '门店库存',
		columns: [
			['ID', 'INT', '主键'],
			['STORE_ID', 'INT', '门店ID'],
			['PRODUCT_ID', 'INT', '商品ID'],
			['STOCK_QTY', 'INT', '库存数量'],
			['UPDATED_AT', 'DATETIME', '更新时间']
		],
		pk: 'ID',
		unique: [['uk_inventory_store_product', ['STORE_ID', 'PRODUCT_ID']]],
		indexes: [['idx_inventory_product', ['PRODUCT_ID']]],
		fks: [['fk_inventory_store', 'STORE_ID', 'stores', 'ID'], ['fk_inventory_product', 'PRODUCT_ID', 'products', 'ID']]
	}
];

const DATA_KEY = {
	customers: 'customers',
	suppliers: 'suppliers',
	stores: 'stores',
	products: 'products',
	orders: 'orders',
	order_items: 'orderItems',
	payments: 'payments',
	shipments: 'shipments',
	returns: 'returns',
	inventory: 'inventory'
};

//------------------------------------------------------------------------- SQL 输出

/** 标识符引用：两种方言都全量引用，避免与保留字冲突 */
function quote(dialect, identifier)
{
	return dialect === 'mysql' ? `\`${identifier}\`` : `"${identifier}"`;
}

function quoteLiteral(dialect, value)
{
	if (value === null || value === undefined)
		return 'NULL';

	if (typeof value === 'number')
		return String(value);

	let text = String(value);

	// MySQL 默认把反斜杠当作转义符，需要转义；PostgreSQL 使用 standard_conforming_strings，无需处理
	if (dialect === 'mysql')
		text = text.replace(/\\/g, '\\\\');

	return `'${text.replace(/'/g, "''")}'`;
}

/** 数据类型映射：DATETIME 在 PostgreSQL 中对应 TIMESTAMP */
function dialectType(dialect, type)
{
	if (dialect === 'postgresql')
	{
		if (/^DATETIME/.test(type))
			return type.replace(/^DATETIME/, 'TIMESTAMP');
		if (/^INT\b/.test(type))
			return type.replace(/^INT\b/, 'INTEGER');
	}

	return type;
}

function createSchemaSql(dialect)
{
	const lines = [];

	lines.push(`-- 仿真零售库表结构（${dialect}），由 test/data/generator/generate.mjs 生成，请勿手工修改`);
	lines.push('');

	if (dialect === 'mysql')
	{
		lines.push('SET NAMES utf8mb4;');
		lines.push('SET FOREIGN_KEY_CHECKS = 0;');
		lines.push('');
	}

	// 逆依赖顺序删表，避免外键约束阻塞
	for (const table of [...TABLES].reverse())
		lines.push(`DROP TABLE IF EXISTS ${quote(dialect, table.name)};`);

	lines.push('');

	for (const table of TABLES)
	{
		const nullable = new Set(table.nullable || []);

		const columnLines = table.columns.map(([name, type, comment]) =>
		{
			const nullability = nullable.has(name) ? 'NULL' : 'NOT NULL';
			const autoIncrement = dialect === 'mysql' && name === table.pk ? ' AUTO_INCREMENT' : '';

			return dialect === 'mysql'
				? `\t${quote(dialect, name)} ${dialectType(dialect, type)} ${nullability}${autoIncrement} COMMENT ${quoteLiteral(dialect, comment)}`
				: `\t${quote(dialect, name)} ${dialectType(dialect, type)} ${nullability}${autoIncrement}`;
		});

		const constraints = [`\tPRIMARY KEY (${quote(dialect, table.pk)})`];

		for (const [name, columns] of table.unique || [])
			constraints.push(`\tCONSTRAINT ${quote(dialect, name)} UNIQUE (${columns.map(c => quote(dialect, c)).join(', ')})`);

		for (const [name, column, refTable, refColumn] of table.fks || [])
			constraints.push(`\tCONSTRAINT ${quote(dialect, name)} FOREIGN KEY (${quote(dialect, column)}) REFERENCES ${quote(dialect, refTable)} (${quote(dialect, refColumn)})`);

		const body = columnLines.concat(constraints).join(',\n');

		if (dialect === 'mysql')
			lines.push(`CREATE TABLE ${quote(dialect, table.name)}\n(\n${body}\n) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT=${quoteLiteral(dialect, table.comment)};`);
		else
			lines.push(`CREATE TABLE ${quote(dialect, table.name)}\n(\n${body}\n);`);

		if (dialect !== 'mysql')
		{
			lines.push(`COMMENT ON TABLE ${quote(dialect, table.name)} IS ${quoteLiteral(dialect, table.comment)};`);

			for (const [name, , comment] of table.columns)
				lines.push(`COMMENT ON COLUMN ${quote(dialect, table.name)}.${quote(dialect, name)} IS ${quoteLiteral(dialect, comment)};`);
		}

		for (const [name, columns] of table.indexes || [])
		{
			if (dialect === 'mysql')
				lines.push(`CREATE INDEX ${quote(dialect, name)} ON ${quote(dialect, table.name)} (${columns.map(c => quote(dialect, c)).join(', ')});`);
			else
				lines.push(`CREATE INDEX ${quote(dialect, name)} ON ${quote(dialect, table.name)} (${columns.map(c => quote(dialect, c)).join(', ')});`);
		}

		lines.push('');
	}

	if (dialect === 'mysql')
	{
		lines.push('SET FOREIGN_KEY_CHECKS = 1;');
		lines.push('');
	}

	return lines.join('\n');
}

function createDataSql(dialect, data)
{
	const lines = [];
	const batchSize = 500;

	lines.push(`-- 仿真零售库数据（${dialect}），由 test/data/generator/generate.mjs 生成，请勿手工修改`);
	lines.push('');

	if (dialect === 'mysql')
	{
		lines.push('SET NAMES utf8mb4;');
		lines.push('SET FOREIGN_KEY_CHECKS = 0;');
		lines.push('');
	}

	for (const table of TABLES)
	{
		const rows = data[DATA_KEY[table.name]];
		const columnNames = table.columns.map(([name]) => name);
		const quotedColumns = columnNames.map(name => quote(dialect, name)).join(', ');

		for (let offset = 0; offset < rows.length; offset += batchSize)
		{
			const batch = rows.slice(offset, offset + batchSize);
			const values = batch.map(row =>
				`(${columnNames.map(name => quoteLiteral(dialect, row[name])).join(', ')})`);

			lines.push(`INSERT INTO ${quote(dialect, table.name)} (${quotedColumns}) VALUES\n${values.join(',\n')};`);
		}

		lines.push('');
	}

	if (dialect === 'mysql')
	{
		lines.push('SET FOREIGN_KEY_CHECKS = 1;');
		lines.push('');
	}

	return lines.join('\n');
}

function createAnalyzeSql(dialect)
{
	if (dialect === 'mysql')
		return TABLES.map(t => `ANALYZE TABLE ${quote(dialect, t.name)};`).join('\n') + '\n';

	return TABLES.map(t => `ANALYZE ${quote(dialect, t.name)};`).join('\n') + '\n';
}

function createMysqlInitSql()
{
	return [
		'-- 初始化数据库：仿真演示库，以及单元测试、集成测试使用的库',
		'CREATE DATABASE IF NOT EXISTS `dg_demo` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;',
		'CREATE DATABASE IF NOT EXISTS `dg_ai_exec_test` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;',
		'CREATE DATABASE IF NOT EXISTS `dg_test` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;',
		''
	].join('\n');
}

/**
 * 大规模召回测试库：300 张普通表 + 20 张 120 列宽表，只有结构没有数据。
 * 用于验证上千张表场景下的表/列召回，不参与常规业务用例。
 */
function createScaleSql(dialect)
{
	const q = name => quote(dialect, name);
	const lines = [];

	lines.push(`-- 大规模召回测试库（${dialect}），由 test/data/generator/generate.mjs 生成，请勿手工修改`);
	lines.push('');

	if (dialect === 'mysql')
	{
		lines.push('CREATE DATABASE IF NOT EXISTS `dg_scale` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;');
		lines.push('USE `dg_scale`;');
	}
	else
	{
		lines.push('CREATE DATABASE dg_scale;');
		lines.push('\\connect dg_scale');
	}

	lines.push('');

	for (let i = 1; i <= 300; i++)
	{
		const name = 'scale_t_' + pad(i, 3);
		const comment = `第 ${i} 张召回测试表`;
		const suffix = (dialect === 'mysql' ? ` ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='${comment}'` : '');

		lines.push(`DROP TABLE IF EXISTS ${q(name)};`);
		lines.push(`CREATE TABLE ${q(name)} (`
			+ `\n\t${q('ID')} INT NOT NULL,`
			+ `\n\t${q('NAME')} ${dialectType(dialect, 'VARCHAR(50)')} NULL,`
			+ `\n\t${q('CATEGORY')} ${dialectType(dialect, 'VARCHAR(30)')} NULL,`
			+ `\n\t${q('AMOUNT')} ${dialectType(dialect, 'DECIMAL(12, 2)')} NULL,`
			+ `\n\t${q('CREATED_AT')} ${dialectType(dialect, 'DATE')} NULL,`
			+ `\n\tPRIMARY KEY (${q('ID')})`
			+ `\n)${suffix};`);

		if (dialect !== 'mysql')
			lines.push(`COMMENT ON TABLE ${q(name)} IS '${comment}';`);
	}

	for (let i = 1; i <= 20; i++)
	{
		const name = 'scale_wide_' + pad(i, 3);
		const columns = [];

		for (let c = 1; c <= 120; c++)
			columns.push(`\t${q('C' + pad(c, 3))} VARCHAR(10) NULL`);

		lines.push(`DROP TABLE IF EXISTS ${q(name)};`);
		lines.push(`CREATE TABLE ${q(name)} (`
			+ `\n\t${q('ID')} INT NOT NULL,`
			+ `\n${columns.join(',\n')},`
			+ `\n\tPRIMARY KEY (${q('ID')})`
			+ `\n)${dialect === 'mysql' ? ` ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第 ${i} 张宽表测试表'` : ''};`);

		if (dialect !== 'mysql')
			lines.push(`COMMENT ON TABLE ${q(name)} IS '第 ${i} 张宽表测试表';`);
	}

	lines.push('');

	return lines.join('\n');
}

function writeFile(file, content)
{
	fs.mkdirSync(path.dirname(file), { recursive: true });
	fs.writeFileSync(file, content, 'utf8');
}

function writeGzip(file, content)
{
	fs.mkdirSync(path.dirname(file), { recursive: true });
	fs.writeFileSync(file, zlib.gzipSync(Buffer.from(content, 'utf8'), { level: 9 }));
}

function main()
{
	const data = buildData();

	const summary = TABLES.map(t => `${t.name}=${data[DATA_KEY[t.name]].length}`);
	console.log(`[generate] seed=${SEED}`);
	console.log(`[generate] 行数：${summary.join(' ')}`);

	for (const dialect of ['mysql', 'postgresql'])
	{
		const schemaSql = createSchemaSql(dialect);
		const dataSql = createDataSql(dialect, data);
		const analyzeSql = createAnalyzeSql(dialect);

		// docker-entrypoint-initdb.d 同时执行 .sql 与 .sql.gz，两份并存会重复灌数，因此只放压缩版
		writeGzip(path.join(DATA_DIR, dialect, '10-schema.sql.gz'), schemaSql);
		writeGzip(path.join(DATA_DIR, dialect, '20-data.sql.gz'), dataSql);
		writeGzip(path.join(DATA_DIR, dialect, '40-scale.sql.gz'), createScaleSql(dialect));
		writeFile(path.join(DATA_DIR, dialect, '30-analyze.sql'), analyzeSql);

		// 便于排查的未压缩副本，不参与初始化
		writeFile(path.join(CACHE_DIR, dialect, '10-schema.sql'), schemaSql);
		writeFile(path.join(CACHE_DIR, dialect, '20-data.sql'), dataSql);

		console.log(`[generate] ${dialect}: schema ${(Buffer.byteLength(schemaSql) / 1024).toFixed(1)}KB，data ${(Buffer.byteLength(dataSql) / 1024 / 1024).toFixed(1)}MB`);
	}

	writeFile(path.join(DATA_DIR, 'mysql', '00-init.sql'), createMysqlInitSql());

	console.log('[generate] 输出：test/data/mysql、test/data/postgresql');
}

main();
