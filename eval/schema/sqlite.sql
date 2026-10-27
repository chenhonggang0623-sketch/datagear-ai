-- AI 评测演示库（SQLite）
-- 用法：sqlite3 eval-demo.sqlite < eval/schema/sqlite.sql

DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS customers;
DROP TABLE IF EXISTS file_test;

CREATE TABLE customers
(
	ID INTEGER PRIMARY KEY,
	NAME TEXT NOT NULL,
	REGION TEXT,
	LEVEL TEXT
);

CREATE TABLE orders
(
	ID INTEGER PRIMARY KEY,
	ORDER_NO TEXT NOT NULL,
	CUSTOMER_ID INTEGER,
	AMOUNT NUMERIC(12, 2),
	STATUS TEXT,
	ORDER_DATE DATE
);

CREATE TABLE order_items
(
	ID INTEGER PRIMARY KEY,
	ORDER_ID INTEGER,
	PRODUCT_NAME TEXT,
	QUANTITY INTEGER,
	PRICE NUMERIC(12, 2)
);

CREATE TABLE file_test
(
	"所属区域" TEXT,
	"订单金额" NUMERIC(12, 2)
);

INSERT INTO customers VALUES (1, '张三', '华东', 'A');
INSERT INTO customers VALUES (2, '李四', '华北', 'B');
INSERT INTO customers VALUES (3, '王五', '华东', 'A');

INSERT INTO orders VALUES (1, 'SO-2025-001', 1, 1200.00, '已支付', '2025-03-05');
INSERT INTO orders VALUES (2, 'SO-2025-002', 2, 800.00, '已支付', '2025-03-12');
INSERT INTO orders VALUES (3, 'SO-2025-003', 3, 500.00, '待支付', '2025-04-01');

INSERT INTO order_items VALUES (1, 1, '键盘', 2, 300.00);
INSERT INTO order_items VALUES (2, 1, '鼠标', 1, 600.00);
INSERT INTO order_items VALUES (3, 2, '显示器', 1, 800.00);

INSERT INTO file_test VALUES ('华东', 1200.00);
INSERT INTO file_test VALUES ('华北', 800.00);
