# E2E 测试

## 数据集字段同步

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

## AI 分析工作台

验证以下行为：

- 登录后创建分析会话
- 提问后收到 `sql`、`result`、`delta`、`done` 事件
- 结论文本非空，结果行列可读
- 生成的 SQL 可存为数据集
- 会话消息已落库
- 测试结束自动删除数据集与会话

### 前置条件

1. 启动应用并关闭登录验证码。
2. 已配置并启用一套 OpenAI 兼容模型；为保证确定性，建议指向本地桩模型。
3. 已存在可用的 SQL 数据源（默认按标题 `SQLite-E2E` 查找）。

```bash
node test/e2e/ai-chat.e2e.mjs
```

### 环境变量

| 变量 | 默认值 | 说明 |
|---|---|---|
| `BASE_URL` | `http://localhost:50401` | 应用地址 |
| `DG_USER` | `admin` | 登录账号 |
| `DG_PASSWORD` | `admin` | 登录密码 |
| `DG_DATASOURCE_ID` | 空 | 指定数据源 ID；缺省按标题 `SQLite-E2E` 查找 |
| `DG_QUESTION` | `按区域统计订单金额` | 提问内容 |

## AI 分析师闭环

验证一条完整链路：提问 → 结果表 → 存为数据集 → 存为看板 → 定时任务 → 站内通知。

脚本会自行启动本地 OpenAI 兼容桩模型（`test/e2e/stub-openai.mjs`），并创建、清理临时模型配置、会话、数据集、看板与任务，不依赖公网模型额度。

```bash
DG_DATASOURCE_ID=<mysql-id> node test/e2e/ai-closed-loop.e2e.mjs
```

| 变量 | 默认值 | 说明 |
|---|---|---|
| `DG_DATASOURCE_ID` | 空 | 缺省按标题 `MySQL-Docker` 查找 |
| `STUB_PORT` | `50999` | 本地桩模型端口 |

桩模型固定返回 `SELECT COUNT(*) AS order_count FROM orders WHERE STATUS = '已支付'` 与固定结论，仅用于链路验证，不参与效果评测。

## 外接真实数据源（MySQL / PostgreSQL 容器）

仿真零售库的搭建与数据说明见 [test/data/README.md](../data/README.md)。

```bash
docker compose up -d                                  # 两库就绪
./start.sh --with-db --disable-login-check-code       # 启动应用与数据库
node test/data/seed-datasource.mjs                    # 上传 driver、建数据源

node test/e2e/real-datasource.e2e.mjs                 # MySQL 数据源
DG_DATASOURCE_TITLE=PostgreSQL-Docker node test/e2e/real-datasource.e2e.mjs
test/e2e/run-all.sh                                   # 汇总：两方言 + AI 工作台
```

### 验证内容

- 通过上传的 JDBC driver 连接真实库
- 10 张业务表全部识别，`orders` 表元数据字段齐全
- JOIN + 中文条件 SQL 预览
- `SELECT *` 通配符识别
- 保存 SQL 数据集时字段与结果列同步
- 含 `${}` 参数的 SQL 保存时保留提交字段

### 环境变量

| 变量 | 默认值 | 说明 |
|---|---|---|
| `BASE_URL` | `http://localhost:50401` | 应用地址 |
| `DG_USER` | `admin` | 登录账号 |
| `DG_PASSWORD` | `admin` | 登录密码 |
| `DG_DATASOURCE_ID` | 空 | 指定数据源 ID；缺省按标题查找 |
| `DG_DATASOURCE_TITLE` | `MySQL-Docker` | 按标题查找的数据源 |
| `DG_AI` | 空 | 设为 `1` 时追加 AI 工作台会话用例 |

### 与仿真库配合使用现有用例

`dataset-fields.e2e.mjs` 默认按 4 列断言 `SELECT *`，换成 7 列的仿真 `customers` 表时需显式传入：

```bash
DG_DATASOURCE_ID=<mysql-id> DG_TABLE=customers \
DG_STAR_FIELDS="ID,NAME,REGION,LEVEL,CITY,PHONE,CREATED_AT" \
node test/e2e/dataset-fields.e2e.mjs
```

### 方言差异

仿真库的 PostgreSQL 分支使用带引号的大写标识符（与 `eval/schema/postgresql.sql` 一致），
所以 PG 数据源上的 SQL 需要引用列名（`"ID"`、`"AMOUNT"`）；`real-datasource.e2e.mjs` 会依据数据源 URL 自动切换引用方式。
`dataset-fields.e2e.mjs` 的 SQL 不含引用，仅适用于 MySQL 数据源。
