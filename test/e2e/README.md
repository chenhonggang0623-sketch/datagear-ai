# 数据集字段同步 E2E 测试

验证以下行为：

- 数据集预览表格的列等于 SQL 查询结果列
- 保存 SQL 数据集时，输出字段按结果列同步
- 预览列以 SQL 实际结果列为准，表单里残留的旧字段不会出现在预览中
- SQL 含 `${}` 参数时跳过同步，保留提交的字段
- SQL 查询字段不存在时保存失败
- `SELECT *` 与 `表.*` 被识别为通配符，`COUNT(*)`、乘法、字符串与注释内的 `*` 不误报

## 前置条件

1. 启动应用并关闭登录验证码：

   ```bash
   ./end.sh
   java -jar datagear-webapp/target/datagear-6.1.0-bin/datagear-6.1.0/datagear-6.1.0.jar \
     --DATAGEAR_HOME="$HOME/.datagear-ai" --server.port=50401 --disableLoginCheckCode=true
   ```

2. 已存在 SQLite 数据源（默认按标题 `SQLite-E2E` 查找），其库中存在 `customers` 表，列为 `ID`、`NAME`、`REGION`、`LEVEL`。

3. 脚本只依赖 Node.js 18+ 内置 `fetch`，无需安装 npm 依赖：

   ```bash
   node test/e2e/dataset-fields.e2e.mjs
   ```

## 环境变量

| 变量 | 默认值 | 说明 |
|---|---|---|
| `BASE_URL` | `http://localhost:50401` | 应用地址 |
| `DG_USER` | `admin` | 登录账号 |
| `DG_PASSWORD` | `admin` | 登录密码 |
| `DG_DATASOURCE_ID` | 空 | 指定数据源 ID；缺省按标题 `SQLite-E2E` 查找 |
| `DG_TABLE` | `customers` | 测试表名 |
| `DG_LOWER_FIELDS` | 空 | 设为 `1` 时按小写字段名断言（PostgreSQL 未加引号的标识符） |

脚本结束时自动删除本次创建的数据集。退出码 0 表示全部用例通过。
