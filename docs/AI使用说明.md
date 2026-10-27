# DataGear AI 使用说明

本文档面向部署者与使用者，说明 AI 功能的配置、使用方式与限制。

## 1. 环境要求

| 项目 | 要求 |
|---|---|
| JDK | 17（脚本可自动下载） |
| 内存 | 建议 2GB 以上 |
| 数据库 | 系统库默认使用内嵌 Derby；外部业务库支持 MySQL、PostgreSQL、Oracle、SQL Server 等 |
| 模型 | 任意 OpenAI 兼容接口：OpenAI、DeepSeek、通义、vLLM、Ollama、OneAPI 等 |

## 2. 启动与停止

```bash
./start.sh
```

首次启动会自动检测并准备依赖：

- 未找到 JDK 17 时，下载 Temurin 17 到 `.runtime/jdk-17`
- 未找到 Maven 且需要构建时，下载 Maven 3.9.9
- 应用包不存在时自动执行 `mvn -DskipTests package`

常用参数：

```bash
./start.sh --port 50401                  # 指定端口
./start.sh --home ~/.datagear-ai         # 指定数据目录，默认即为该目录
./start.sh --jdk-home /path/to/jdk17     # 使用已有 JDK
./start.sh --with-mysql                  # 用 Docker 启动 MySQL（容器名 dg-mysql）
./start.sh --build                       # 强制重新构建
./start.sh --offline                     # 离线模式，禁止下载

./end.sh                                 # 停止应用
./end.sh --home ~/.datagear-ai --port 50401
```

启动后访问 `http://localhost:50401`，默认账号 `admin` / `admin`。

数据目录默认 `~/.datagear-ai`，与官方 DataGear 的 `~/.datagear` 相互隔离。

## 3. 模型配置

1. 使用管理员账号登录
2. 右上角菜单 → 管理员菜单 → **AI模型配置**
3. 填写接口地址、模型标识、密钥，保存
4. 可配置多套模型，用于内网模型与公网 API 并存

接口地址示例：

```
OpenAI        https://api.openai.com/v1
DeepSeek      https://api.deepseek.com/v1
Ollama        http://127.0.0.1:11434/v1
vLLM          http://127.0.0.1:8000/v1
```

密钥仅在保存时写入，列表接口只返回脱敏值；编辑时留空表示不修改。

## 4. 接入外部数据源

菜单「数据源」→ 添加，填写 JDBC URL、用户名、密码。系统会自动选择已安装的驱动。

文件建模与建表功能要求数据源账号具备建表与写入权限。

## 5. AI 语义层

语义层用于告诉模型业务术语与口径，提升生成准确率。

入口：数据源管理页选中一个数据源 → 工具栏「AI语义层」。

支持四类条目：

| 类型 | 用途 | 示例 |
|---|---|---|
| 表 | 表别名、同义词、业务含义 | `t_cust` → 客户、客户档案 |
| 字段 | 字段别名、同义词、口径 | `c_name` → 客户名称、签约主体名称 |
| 术语 | 跨表业务术语 | 活跃客户 = 近 90 天有订单的客户 |
| 示例 | 问题与 SQL 对照 | 按客户统计订单金额 → `SELECT ...` |

生成时：

- 表与字段语义内联进表结构提示词
- 术语单独成块置于表结构之前
- 示例按关键词重合度选取最多 3 条

## 6. 生成报表 SQL

入口：数据集 → 新建 SQL 数据集 → 选择数据源 → 点击「AI生成」。

1. 填写需求描述，例如「按客户统计订单总金额，按金额倒序」
2. 系统自动选择相关表（表数不超过 20 时全部参与，超过时先按关键词预筛）
3. 模型生成 SQL 后经过只读校验，再交给数据库预编译一次，用于发现字段或表不存在的错误；预编译不执行查询、不返回数据
4. 校验或预编译失败时，会把错误信息回灌模型重试一次
5. 人工确认后保存

生成与执行分离，生成过程不会执行任何 SQL。

## 7. 生成看板

右上角菜单 → **AI生成看板**。

流程：选择数据源 → 填写需求 → 生成 SQL → 生成看板计划 → 预览 → 保存。

看板计划中的图表字段必须来自 SQL 查询结果字段，不匹配会被拒绝保存。

## 8. 文件建模

右上角菜单 → **AI文件建模**。

1. 选择目标数据源
2. 上传 CSV 或 Excel（xlsx/xls），首行为列名
3. 系统解析列名并推断类型
4. 可点击「AI起草语义」，生成表与列的业务名称、同义词、口径
5. 确认表名与列定义后点击「创建表与数据集」

系统会依次完成：建表、批量导入数据、创建 SQL 数据集、写入语义层。

限制：最多 5 万行、100 列；表名已存在时拒绝创建。

## 9. 评测

评测用于量化生成质量，可作为发版门槛。

### 9.1 用例文件

`eval/` 下提供按方言划分的用例：

| 文件 | 方言 | 用例数 |
|---|---|---|
| `eval/sqlite-cases.yml` | SQLite | 12 |
| `eval/mysql-cases.yml` | MySQL | 12 |
| `eval/postgresql-cases.yml` | PostgreSQL | 12 |
| `eval/demo-cases.yml` | SQLite 示例 | 10 |

用例字段：

```yaml
dialect: sqlite
thresholds:
  valid: 100
  executable: 90
  tablesHit: 85
  fieldsHit: 80
cases:
  - name: 按客户统计订单金额
    dtbsSourceId: "数据源ID"
    requirement: 按客户名称统计订单总金额
    expectTables: [customers, orders]
    expectFields: [NAME, AMOUNT]

  - name: 工作台-按客户统计订单金额
    type: chat
    dtbsSourceId: "数据源ID"
    requirement: 按客户名称统计订单总金额，并说明金额最高的客户
    expectTables: [customers, orders]
    expectFields: [NAME, AMOUNT]
```

- `dtbsSourceId` 需替换为实际数据源ID
- `type: chat` 走分析工作台两阶段链路，要求生成SQL且结论文本非空
- 阈值未配置时使用默认值：只读校验 100%、可执行 90%、期望表命中 85%、期望字段命中 80%

演示库建表脚本位于 `eval/schema/`（`sqlite.sql`、`mysql.sql`、`postgresql.sql`）。

### 9.2 运行

```bash
# 直接运行
java -jar datagear-webapp/target/datagear-6.1.0-bin/datagear-6.1.0/datagear-6.1.0.jar \
  --DATAGEAR_HOME=$HOME/.datagear-ai \
  --server.port=0 \
  --ai.eval=eval/sqlite-cases.yml

# 或使用脚本
eval/run-eval.sh eval/mysql-cases.yml
```

退出码：0 达到阈值，1 未达阈值或执行失败，2 应用包不存在。适合放入 nightly 任务。

### 9.3 报告

报告写入 `eval/report/eval-<时间戳>.md`，包含：

- 总览：用例数、只读校验、可执行、表命中、字段命中、工作台结论非空率、平均耗时、阈值判定
- 阈值表：实际值、阈值、通过/未通过
- 按方言统计
- 用例明细：类型、各指标、失败归类（模型失败 / 只读校验 / 执行失败 / 表未命中 / 字段未命中 / 结论为空）
- 生成的 SQL

## 10. 已知限制

- 仅支持 OpenAI 兼容协议，不支持厂商私有协议
- 仅支持单条只读 SELECT/WITH 语句
- 生成阶段只做预编译，不执行查询；MySQL 使用服务端 `PREPARE` 校验，其他数据库使用 JDBC 预编译
- 不发送任何数据行；字段统计信息默认关闭，开启后也只发送聚合值
- 多 schema 同名表暂不区分
- 文件建模时，空值统一写入 NULL，无法区分空字符串
- 模型响应不稳定时会重试一次，仍失败则报错
- 弱模型（7B 级）在复杂多表查询上准确率有限，建议 32B 以上或云端模型

## 11. 安全说明

- API 密钥加密存储，接口只写不回显
- 生成请求记录到 `DATAGEAR_AI_GEN_RECORD`，可审计
- 生成 SQL 必须通过只读白名单校验：单语句、仅 SELECT/WITH、禁止 DDL/DML、禁止系统表
- 数据权限沿用平台 ACL，越权数据源请求会被拒绝

## 12. 平台指标与数据清理

管理员菜单 → **AI平台指标**。

- 固定时间范围：近 7 / 30 / 90 天，不提供任意区间与自定义 SQL
- 指标：生成次数、采纳率、失败率、平均耗时、Token 总量、工作台消息数
- 排行：模型配置分布、高频数据源、高频表、失败原因、配额消耗
- 页面下方展示 AI 相关表行数，可手动执行清理

每日凌晨自动清理：

| 数据 | 默认保留 |
|---|---|
| 分析会话与消息 | 90 天 | |
| 生成记录 | 180 天 |
| 定时任务执行历史 | 30 天 |

保留天数可通过 `ai.cleanup.sessionDays`、`ai.cleanup.genRecordDays`、`ai.cleanup.taskHistoryDays` 调整。
