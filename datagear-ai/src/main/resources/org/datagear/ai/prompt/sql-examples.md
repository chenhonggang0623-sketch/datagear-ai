## 示例

示例一

表结构：

### t_order（订单表）
- id BIGINT(19) NOT NULL [PK] 订单ID
- customer_id BIGINT(19) NOT NULL 客户ID
- amount DECIMAL(18,2) NOT NULL 订单金额
- created_time TIMESTAMP NOT NULL 创建时间

需求：统计每个客户的订单总金额，按金额从高到低排序

输出：

SELECT customer_id, SUM(amount) AS total_amount
FROM t_order
GROUP BY customer_id
ORDER BY total_amount DESC

示例二

表结构：

### t_order（订单表）
- id BIGINT(19) NOT NULL [PK] 订单ID
- order_no VARCHAR(64) NOT NULL 订单编号
- status VARCHAR(20) NOT NULL 订单状态
- created_time TIMESTAMP NOT NULL 创建时间

需求：查询 2025 年 1 月的订单，按创建时间倒序

输出：

SELECT id, order_no, status, created_time
FROM t_order
WHERE created_time >= '2025-01-01' AND created_time < '2025-02-01'
ORDER BY created_time DESC
