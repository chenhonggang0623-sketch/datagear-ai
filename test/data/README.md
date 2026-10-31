# 测试数据与真实数据源

本目录提供一套可重复的仿真零售库，以及把库接入 DataGear 的脚本，用于替代「没有真实外接数据源」的测试空档。

## 目录

| 路径 | 说明 |
|---|---|
| `generator/generate.mjs` | 仿真数据生成器，固定随机种子，输出两种方言的 SQL |
| `drivers/` | PostgreSQL JDBC 42.7.4；MySQL driver 直接复用 `datagear-connection/src/test/resources/drivers/mysql-jre8/` |
| `seed-datasource.mjs` | 通过产品 REST 接口上传 driver、建数据源、回填 eval 用例 |
| `mysql/`、`postgresql/` | 容器初始化脚本，**不要手工修改**，由生成器产出 |
| `.generated/` | 未压缩 SQL 副本，仅供排查，已被 git 忽略 |
| `.datasources.json` | 最近一次 seed 创建的数据源 ID，已被 git 忽略 |

## 数据模型

库名 `dg_demo`，10 张表，单库约 7.6 万行，两种方言结构与数据完全一致：

| 表 | 行数 | 说明 |
|---|---:|---|
| customers | 2000 | 客户，含 `LEVEL`、`PHONE` 空值 |
| suppliers | 40 | 供应商 |
| stores | 30 | 门店 |
| products | 500 | 商品，6 个分类 |
| orders | 12000 | 订单，2023-01 至 2026-09，四种状态 |
| order_items | 26474 | 订单明细 |
| payments | 9845 | 支付记录 |
| shipments | 7425 | 发货记录，`DELIVER_DATE` 部分为空 |
| returns | 714 | 退货记录 |
| inventory | 15000 | 门店 × 商品库存 |

表中包含中文文本、NULL、外键、索引与唯一约束，可用于验证 JOIN、聚合、空值处理、编码链路与 AI 取字段准确性。

另有 `dg_scale` 大规模召回库（MySQL 库 / PostgreSQL 库），只有结构没有数据：300 张普通表 + 20 张 120 列宽表，
用于验证上千张表场景的列级召回与宽表裁剪。由 `40-scale.sql.gz` 初始化，seed 后产生 `MySQL-Scale`、`PostgreSQL-Scale` 数据源。

## 启动数据库

```bash
docker compose up -d
```

首次启动会自动建库、建表、灌入数据（只执行一次，取决于数据卷是否为空）。默认端口 `3306` / `5432`，账号：

- MySQL：`root` / `root`，库 `dg_demo`（同时创建 `dg_ai_exec_test`、`dg_test` 供单元测试）
- PostgreSQL：`postgres` / `postgres`，库 `dg_demo`

常用命令：

```bash
docker compose ps                      # 查看健康状态
docker compose logs -f mysql           # 查看初始化日志
docker compose down                    # 停止，保留数据
docker compose down -v                 # 停止并删除数据，下次启动重新灌库
```

初始化脚本只在数据卷为空时执行。已有数据卷想补建大规模召回库时：

```bash
gunzip -c test/data/mysql/40-scale.sql.gz | docker exec -i datagear-mysql-1 mysql -uroot -proot
gunzip -c test/data/postgresql/40-scale.sql.gz | docker exec -i datagear-postgres-1 psql -U postgres -d dg_demo
```

## 修改数据

```bash
node test/data/generator/generate.mjs          # 重新生成 SQL
docker compose down -v && docker compose up -d # 重建容器才会重新灌库
```

生成器同时把未压缩 SQL 写到 `test/data/.generated/`，便于核对内容。

## 接入产品

应用启动后（需关闭登录验证码，供脚本登录）：

```bash
./start.sh --with-db --disable-login-check-code
node test/data/seed-datasource.mjs
```

脚本会：

1. 上传 `drivers/` 下的 driver，按驱动类名去重。
2. 创建标题为 `MySQL-Docker`、`PostgreSQL-Docker` 的数据源，按标题去重。
3. 创建 `MySQL-Scale`、`PostgreSQL-Scale` 大规模召回数据源（`dg_scale` 不存在时跳过）。
4. 写入仿真库的语义条目（客户、区域、订单状态、支付状态、退货原因），供召回打分与提示词使用。
5. 执行连接测试。
6. 把数据源 ID 回填到 `eval/generated/` 下的评测用例。

重复执行是安全的：已存在的 driver 与数据源会复用。

环境变量：`BASE_URL`（默认 `http://localhost:50401`）、`DG_USER`、`DG_PASSWORD`、`MYSQL_URL`、`POSTGRESQL_URL`、`MYSQL_SCALE_URL`、`POSTGRESQL_SCALE_URL`。

## 真实使用测试

```bash
test/e2e/run-all.sh                                                     # 两方言 e2e + AI 工作台
eval/run-eval.sh eval/generated/retail-mysql-cases.yml                  # AI 生成评测（需先停止应用）
eval/run-eval.sh eval/generated/retail-postgresql-cases.yml
```

`run-all.sh` 依次执行：MySQL 表选择/预览/数据集、MySQL 数据集字段同步、PostgreSQL 表选择/预览/数据集、
AI 分析工作台，任一用例失败即退出非零。

评测报告包含 `valid`、`executable`、`tablesHit`、`fieldsHit`、`rows`、`recall40`、`recall8` 七项指标：
`rows` 要求查询至少返回 1 行；`recall40` / `recall8` 分别表示期望表是否进入候选与是否被模型选中。
外部模型 429 限流归类为「环境限流」，不计入指标分母。

AI 相关用例需要已配置并启用一套 OpenAI 兼容模型。

浏览器端的人工走查项见 [test/e2e/MANUAL_CHECKLIST.md](../e2e/MANUAL_CHECKLIST.md)。

## 已知限制

- 容器名由 Compose 生成（如 `datagear-mysql-1`），不使用固定名，避免与本机其他容器冲突。
- 本机若已占用 `3306` / `5432`，需修改 `docker-compose.yml` 的端口映射，并同步修改 `seed-datasource.mjs` 的连接串。
- 初始化脚本只在数据卷为空时执行；改了数据却看不到变化时，先执行 `docker compose down -v`。
