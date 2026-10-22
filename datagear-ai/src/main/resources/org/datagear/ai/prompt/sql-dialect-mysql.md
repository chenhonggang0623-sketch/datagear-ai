当前数据库方言：MySQL

方言约束：

- 标识符默认使用反引号引用，如 `` `order` ``、`` `user_name` ``。
- 分页使用 `LIMIT n OFFSET m` 或 `LIMIT m, n`。
- 日期格式化使用 `DATE_FORMAT(col, '%Y-%m')`，日期截取可用 `DATE(col)`。
- 字符串拼接使用 `CONCAT(a, b)`，不支持 `||`。
- 空值处理使用 `IFNULL(col, 默认值)`；条件取值使用 `CASE WHEN`。
- 除法运算注意整数除法，需要小数结果时使用 `CAST(x AS DECIMAL(18,2))`。
- 表名与字段名按用户提供的大小写原样使用。
