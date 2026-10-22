当前数据库方言：Oracle

方言约束：

- 标识符使用双引号引用；未加引号的标识符按大写处理，表名与字段名按用户提供的大小写原样使用。
- 分页使用 `OFFSET m ROWS FETCH NEXT n ROWS ONLY`（12c 及以上），不要使用 `ROWNUM` 嵌套写法。
- 日期格式化使用 `TO_CHAR(col, 'YYYY-MM')`。
- 字符串拼接使用 `||`，不支持 `CONCAT` 的多参数写法。
- 空值处理使用 `NVL(col, 默认值)` 或 `COALESCE`。
- 除法运算注意整数除法，需要小数结果时使用 `CAST(x AS NUMBER)`。
