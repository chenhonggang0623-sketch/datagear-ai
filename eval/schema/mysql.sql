-- AI 评测演示库（MySQL）
-- 用法：mysql -u root -p < eval/schema/mysql.sql

CREATE DATABASE IF NOT EXISTS eval_demo DEFAULT CHARACTER SET utf8mb4;
USE eval_demo;

DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS customers;
DROP TABLE IF EXISTS file_test;

CREATE TABLE customers
(
	ID INT NOT NULL,
	NAME VARCHAR(50) NOT NULL,
	REGION VARCHAR(50),
	LEVEL VARCHAR(10),
	PRIMARY KEY (ID)
) COMMENT='客户';

CREATE TABLE orders
(
	ID INT NOT NULL,
	ORDER_NO VARCHAR(50) NOT NULL,
	CUSTOMER_ID INT,
	AMOUNT DECIMAL(12, 2),
	STATUS VARCHAR(20),
	ORDER_DATE DATE,
	PRIMARY KEY (ID)
) COMMENT='订单';

CREATE TABLE order_items
(
	ID INT NOT NULL,
	ORDER_ID INT,
	PRODUCT_NAME VARCHAR(100),
	QUANTITY INT,
	PRICE DECIMAL(12, 2),
	PRIMARY KEY (ID)
) COMMENT='订单明细';

CREATE TABLE file_test
(
	`所属区域` VARCHAR(50),
	`订单金额` DECIMAL(12, 2)
) COMMENT='文件导入测试';

INSERT INTO customers VALUES (1, '张三', '华东', 'A'), (2, '李四', '华北', 'B'), (3, '王五', '华东', 'A');

INSERT INTO orders VALUES
	(1, 'SO-2025-001', 1, 1200.00, '已支付', '2025-03-05'),
	(2, 'SO-2025-002', 2, 800.00, '已支付', '2025-03-12'),
	(3, 'SO-2025-003', 3, 500.00, '待支付', '2025-04-01');

INSERT INTO order_items VALUES
	(1, 1, '键盘', 2, 300.00),
	(2, 1, '鼠标', 1, 600.00),
	(3, 2, '显示器', 1, 800.00);

INSERT INTO file_test VALUES ('华东', 1200.00), ('华北', 800.00);
