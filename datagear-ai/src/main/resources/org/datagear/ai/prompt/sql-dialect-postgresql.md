当前数据库方言：PostgreSQL

方言约束：

- 标识符使用双引号引用，如 `"order"`、`"user_name"`；未加引号时按小写处理。
- 表结构中的大小写必须原样保留；通过别名引用字段时也要加引号，例如 `c."ID"`，不能写成 `c.ID` 或 `c.id`。
- 分页使用 `LIMIT n OFFSET m`。
- 日期格式化使用 `TO_CHAR(col, 'YYYY-MM')`，日期截取可用 `DATE_TRUNC('month', col)`。
- 字符串拼接使用 `||` 或 `CONCAT(a, b)`。
- 空值处理使用 `COALESCE(col, 默认值)`。
- 除法运算中整数相除会得到整数，需要小数结果时使用 `CAST(x AS NUMERIC)`。
- 表名与字段名按用户提供的大小写原样使用。
