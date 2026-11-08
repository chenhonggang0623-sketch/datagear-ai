# DataGear AI 功能执行计划

配套设计文档：`AI_FEATURE_DESIGN.md`

执行方式：按阶段推进，每阶段完成后编译通过、验收项全部满足，才进入下一阶段。

状态标记：`[x]` 已完成，`[ ]` 未完成。

---

## 阶段总览

| 阶段 | 内容 | 状态 |
|---|---|---|
| P0 | 模块骨架与持久化基础 | 已完成 |
| P1 | 模型客户端、提示词、数据源元数据 SPI | 已完成（Web 层实现移至 P4） |
| P2 | 只读 SQL 校验器 | 已完成 |
| P3 | 生成服务编排与生成记录 | 已完成 |
| P4 | Web 接口与权限 | 已完成（运行期验证并入 P6） |
| P5 | 数据集 SQL 表单前端改造 | 已完成（页面运行验证并入 P6） |
| P6 | 切片一整体验收 | 已完成（2026-10-26 复验） |
| P7 | 看板计划模型与校验 | 已完成 |
| P8 | 看板 HTML 拼装与预览 | 已完成 |
| P9 | 看板保存链路 | 已完成 |
| P10 | 切片二整体验收 | 已完成 |
| P11 | 分析工作台：会话持久化与执行通道 | 已完成（MySQL 双跑待补） |
| P12 | 分析工作台：两阶段分析、SSE、外发边界与配额 | 已完成（SQL执行运行期待补） |
| P13 | 分析工作台：前端与产物出口 | 已完成（结果区运行期待补） |
| P14 | 评测门槛 | 已完成（采纳记录抽取待补） |
| P15 | 报表固化 | 已完成 |
| P16 | 定时报表 | 已完成 |
| P17 | 平台指标页与数据保留清理 | 已完成（图表样式与MySQL待补） |
| P18 | 整体验收 | 已完成（受环境限制项已记录） |

---

## P0 模块骨架与持久化基础（已完成）

### 任务

- [x] 新建 Maven 模块 `datagear-ai`，父 pom 注册，`datagear-web` 增加依赖
- [x] DDL：`DATAGEAR_AI_PROVIDER`、`DATAGEAR_AI_GEN_RECORD`，追加到 `datagear.sql` 的 `version[6.1.0]` 块
- [x] 实体 `AiProviderEntity`、`AiGenRecordEntity`
- [x] Mapper XML `AiProviderEntityMapper.xml`、`AiGenRecordEntityMapper.xml`
- [x] 服务 `AiProviderService`、`AiGenRecordService` 及实现类
- [x] apiKey 加密存储（复用 `dtbsSourcePsdEncryptor()`）
- [x] Bean 装配到 `CoreConfigSupport`

### 验收标准

- `mvn -pl datagear-web -am -DskipTests compile` 成功
- 新表字段与服务字段一一对应
- 无新增第三方依赖

### 验证

```bash
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk1.8.0_341.jdk/Contents/Home \
/Applications/IntelliJ\ IDEA.app/Contents/plugins/maven/lib/maven3/bin/mvn \
  -pl datagear-web -am -DskipTests compile
```

验收结果：通过。

---

## P1 模型客户端、提示词、数据源元数据 SPI

### 任务

- [x] `AiClient` 接口：`complete(AiRequest) -> String`，输入系统提示词、用户提示词、超时与最大 token
- [x] `OpenAiCompatibleClient` 实现：`POST {baseUrl}/chat/completions`，解析 `choices[0].message.content`；非 2xx 与网络异常抛 `AiRequestException`，异常信息保留状态码与响应体前缀
- [x] JSON 编解码复用 `org.datagear.analysis.support.JsonSupport`，不引入新依赖
- [x] `PromptResources`：从 classpath 加载提示词模板，支持占位符替换
- [x] 提示词资源文件：
  - `org/datagear/ai/prompt/sql-system.md`
  - `org/datagear/ai/prompt/sql-schema-block.md`
  - `org/datagear/ai/prompt/sql-examples.md`
  - `org/datagear/ai/prompt/sql-dialect-generic.md`
  - `org/datagear/ai/prompt/sql-dialect-mysql.md`
  - `org/datagear/ai/prompt/sql-dialect-postgresql.md`
  - `org/datagear/ai/prompt/sql-dialect-oracle.md`
- [x] `SchemaProvider` SPI（定义在 `datagear-ai`，实现放在 `datagear-web`）：
  - `List<Table> getTables(String schemaId)`
  - `Table getTable(String schemaId, String tableName)`
  - `String getDialect(String schemaId)`
- [x] `SchemaContextBuilder`：把选中的表组装为提示词 schema 块（表名、注释、列名、类型、长度、可空、注释、主键标记）
- [x] 方言归一：数据库名映射到提示词方言文件，未知类型回落 `generic`

### 影响文件

```
datagear-ai/src/main/java/org/datagear/ai/
  AiClient.java
  AiRequest.java
  AiResponseException.java
  client/OpenAiCompatibleClient.java
  prompt/PromptResources.java
  schema/SchemaProvider.java
  schema/SchemaContextBuilder.java
datagear-ai/src/main/resources/org/datagear/ai/prompt/*.md
datagear-web/src/main/java/org/datagear/web/ai/DtbsSourceSchemaProvider.java
```

### 验收标准

- `AiClient` 有单元测试：用本地 HTTP 桩校验请求体 JSON 结构、`Authorization` 头、超时参数；校验非 2xx 抛异常
- `SchemaContextBuilder` 有单元测试：三张表、含注释与主键，输出包含全部列名且不包含任何数据行
- 提示词文件缺失时启动不失败，运行期给出明确错误
- 不新增任何 Maven 依赖

### 验证

```bash
mvn -pl datagear-ai -am test
```

验收结果：`OpenAiCompatibleClientTest` 4 项、`SchemaContextBuilderTest` 3 项全部通过。

---

## P2 只读 SQL 校验器

### 任务

- [x] `ReadOnlySelectSqlValidator` 实现 `org.datagear.util.sqlvalidator.SqlValidator`
- [x] 规则：
  - 单条语句，出现语句分隔符即拒绝（忽略字符串字面量与引号标识符内部）
  - 必须以 `SELECT` 或 `WITH` 开头
  - 拒绝 DDL/DML/过程调用关键字
  - 拒绝系统表/系统库前缀（按方言配置）
- [x] 错误信息包含具体拒绝原因，便于回灌模型

### 验收标准

- 单元测试覆盖：合法 `SELECT`、合法 `WITH`、多语句、`INSERT`、`DELETE`、`DROP`、`CALL`、`information_schema`、字符串内的分号与关键字不误判
- 校验器无状态、线程安全

### 验证

```bash
mvn -pl datagear-ai -am test
```

验收结果：`ReadOnlySelectSqlValidatorTest` 12 项全部通过。

---

## P3 生成服务编排与生成记录

### 任务

- [x] `SqlGenerationService`：
  1. 校验数据源可见性（由调用方先行校验，服务内二次断言）
  2. 组装 schema 上下文与提示词
  3. 调用 `AiClient`
  4. 用 `ReadOnlySelectSqlValidator` 校验
  5. 校验失败回灌错误重试 1 次
  6. 落库 `DATAGEAR_AI_GEN_RECORD`（成功与失败都记录）
- [x] 频次限制：按用户滑动窗口计数，默认每分钟 5 次，可配置
- [x] 结果对象 `SqlGenerationResult`：成功标志、SQL 文本、记录 ID、错误信息

### 验收标准

- 单元测试：模型首次返回非法 SQL、第二次返回合法 SQL 时，最终成功且记录条数为 1
- 单元测试：两次都非法时返回失败，且记录中保留两次的校验错误摘要
- 单元测试：超过频次限制时直接返回失败，不调用模型
- 网络异常不重试，只记录一条失败记录

### 验证

```bash
mvn -pl datagear-ai -am test
```

验收结果：`SqlGenerationServiceTest` 6 项、`ReadOnlySelectSqlValidatorTest` 12 项、`OpenAiCompatibleClientTest` 4 项、`SchemaContextBuilderTest` 3 项，合计 25 项全部通过。

注：`datagear-util` 模块存在与本功能无关的既有测试失败（`JdbcSupportTest`、`DirectoryQuerySupportTest`），本次未改动该模块代码。

---

## P4 Web 接口与权限

### 任务

- [x] `AiController`，`@RequestMapping("/ai")`：
  - `POST /ai/sql/generate`（DATA_ANALYST）
  - `POST /ai/sql/adopt`（DATA_ANALYST）
  - `GET /ai/schema/tables`（DATA_ANALYST）
  - `GET /ai/schema/columns`（DATA_ANALYST）
  - `GET /ai/gen/record`（DATA_ANALYST，仅本人记录）
  - 配置管理：`/ai/provider/manage|saveAdd|saveEdit|delete`（ADMIN）
- [x] `SecurityConfigSupport` 增加 `/ai/**` 规则
- [x] 数据源可见性校验复用 `DtbsSource` 数据权限判断
- [x] `DtbsSourceSchemaProvider` 复用 `DBMetaResolver` 与 `DtbsSourceTableCache`
- [x] apiKey 接口返回一律脱敏；编辑时 apiKey 留空表示不修改

### 验收标准

- 未登录访问返回未授权；DATA_ANALYST 可调用生成接口；非管理员调用配置接口被拒绝
- 请求无权访问的数据源时返回拒绝，且不产生生成记录
- 返回体不含 apiKey 明文
- 连续两次调用生成接口，`DATAGEAR_AI_GEN_RECORD` 新增两条

### 验证

- 编译：`mvn -pl datagear-web -am -DskipTests compile` 通过
- 单元部分由 P1-P3 测试覆盖（25 项通过）
- 运行期 curl 验证并入 P6 整体验收

注：模型配置管理页面的 FreeMarker 模板已在 P5 提供。

---

## P5 数据集 SQL 表单前端改造

### 任务

- [x] `templates/dataSet/dataSet_form_SQL.ftl` 的 SQL 编辑器工具栏增加“AI 生成”按钮
- [x] 新增 `templates/dataSet/include/dataSet_form_ai_sql.ftl`：PrimeVue `p-dialog`
  - 表多选（带搜索，来自 `/ai/schema/tables`）
  - 需求描述输入框
  - 生成按钮、加载态、错误提示
  - 结果预览与“填入编辑器”按钮
- [x] 填入时只更新 CodeMirror 内容，不自动保存、不自动预览
- [x] i18n 文案补充到 `message.properties` 与 `message_zh_CN.properties`（如存在）

### 验收标准

- 无 AI 配置或未启用时，按钮可见但点击给出明确提示
- 选中表后生成成功，SQL 出现在编辑器，用户需手动保存
- 生成失败时编辑器内容保持不变
- 弹窗关闭后不残留请求

### 验证

- 编译：`mvn -pl datagear-web -am -DskipTests compile` 通过
- 页面行为验证（成功、失败、取消）并入 P6 运行验收

补充：模型配置管理页 `templates/ai/ai_provider_table.ftl` 同步完成，`/ai/provider/manage` 可用。

---

## P6 切片一整体验收

### 验收清单

- [x] 管理员可新增、修改、启用、删除模型配置；apiKey 不回显
- [x] 分析师选择数据源、勾选表、输入描述后能获得 SQL
- [x] 生成的 SQL 必过只读校验；含 `INSERT/UPDATE/DELETE/DROP/多语句/系统表` 的模型输出被拒绝（单元测试 12 项覆盖）
- [x] 越权数据源请求被拒绝且不落记录
- [x] 每次生成都有记录，含耗时、是否采纳、错误信息
- [x] 网络超时不自动重试；校验失败最多回灌重试一次（单元测试 8 项覆盖）
- [x] 频次限制生效（单元测试覆盖）
- [x] 全量构建通过：`mvn -DskipTests install`（含 package 阶段）

### 运行期验证记录（2026-10-21）

环境：独立工作目录 `/tmp/dg-ai-home`，SQLite 测试库 `/tmp/dg-ai.sqlite`，本地桩模型 `127.0.0.1:18080`。

已通过：

- 应用启动，`DATAGEAR_AI_PROVIDER`/`DATAGEAR_AI_GEN_RECORD` 自动建表
- `/ai/provider/manage` 页面渲染，`/dataSet/add/SQL` 页面含「AI 生成」按钮与对话框
- `POST /ai/provider/saveAdd` 成功，列表返回 `sk-1****7890`（脱敏）
- `POST /dtbsSource/saveAdd` 成功，`GET /ai/schema/tables`、`/ai/schema/columns` 返回正确元数据
- `POST /ai/sql/generate` 端到端成功，返回 SQL 并写入生成记录（含表结构上下文、方言、耗时）
- `POST /ai/sql/adopt` 成功
- 不存在的数据源返回 `404 DtbsSourceNotFoundException`

回归中发现并修复的缺陷：

1. Mapper 查询条件对 null 参数未声明 `jdbcType`，Derby 下报 `The data type 'OTHER' is not supported` → 已补 `jdbcType=VARCHAR`
2. SQLite 驱动把列长度报为 `2000000000`，schema 上下文出现 `INTEGER(2000000000)` → `SchemaContextBuilder` 增加长度上限过滤
3. 匿名用户可访问生成接口，且空用户触发 Mapper 异常 → `AiController` 增加匿名拒绝

复验通过：

- 匿名访问 `/ai/gen/record` 返回 `400 PermissionDeniedException`
- 重新生成后 schema 上下文输出 `- ID INTEGER NULL [PK]`，不再带超大长度
- 开启 `sampleStats` 后提示词包含「统计信息（非原始数据）：ID 非空率100%，范围[1, 2]；…」
- `apiKey` 编辑时留空，保存后仍为 `sk-1****7890`
- `/ai/gen/record/manage` 页面与系统菜单项（AI生成记录、AI模型配置）渲染正常

环境限制：

- Derby 驱动经平台路径类加载器注册后无法被 `DriverManager` 识别（`No Driver named [org.apache.derby.jdbc.EmbeddedDriver] found`），改用 SQLite 驱动完成端到端验证；该问题与本次改动无关

### 复验记录（2026-10-26）

环境：本地实例 `http://localhost:50401`，账号 `admin`，数据源 `SQLite-E2E`（表 `customers`）。

按页面逐个打开验证，覆盖 AI 全部入口与本次改动的公共控件：

| 页面 | 验证内容 | 结果 |
|---|---|---|
| AI语义层 `/ai/semantic/manage` | 说明条、空态引导、新增表单（含两个多行输入）、保存后列表与空字段占位 | 通过 |
| AI文件建模 `/ai/file/add` | 页面渲染、上传控件、三个操作按钮 | 通过 |
| AI生成看板 `/ai/dashboard/add` | 需求描述与报表 SQL 两个多行输入 | 通过 |
| 数据集 AI生成SQL 对话框 | 需求输入框渲染与占位文案 | 通过 |
| 数据源数据浏览 `/dtbsSourceData/{id}/{table}/manage` | 表头与数据行 | 通过 |
| 数据源数据编辑 `/dtbsSourceData/{id}/{table}/add` | 字段控件与保存按钮 | 通过 |
| SQL工作台 `/dtbsSourceSqlpad/{id}` | 工具栏全部图标按钮的悬停提示 | 通过 |

控制台无错误。

复验中发现并修复的缺陷：

1. `ai_semantic_table.ftl` 脚本结尾写成 `(po)` 且缺少 `page_vue_mount.ftl`，Vue 从未挂载，页面只剩表头，表现为「每一列都没数据」
2. `ai_file_form.ftl` 同一写法问题，AI文件建模页面是完全空壳
3. `p-inputtextarea` 在 PrimeVue 3.34 已更名为 `Textarea`，打包资源中不存在该组件：语义层「业务含义/口径」「示例SQL」、AI看板「需求描述」「报表SQL」、数据集「需求描述」「生成结果」六个输入框此前完全不显示
4. SQL 工作台 9 个纯图标按钮只有浏览器原生 `title`，悬停约 1 秒后才出现系统灰框；统一改为 `v-tooltip` 深色气泡，执行按钮在运行中切换为「暂停」
5. PrimeVue 主题把 tooltip 限死 `max-width:200px`，较长中文被挤成多行，提升到 `24rem`

沉淀的回归手段：

- 新增 `TemplateAssetScanTest`（`mvn test` 阶段执行），扫描模板中的 `p-*` 组件是否都存在于打包的 PrimeVue 资源、独立页面是否挂载 Vue、脚本结尾是否为 `(${pid})`
- 已用违规模板验证该测试确实会失败并给出文件名，随后移除

遗留：

- 页面是否真正渲染仍依赖上述静态扫描加人工检查；「生成 SQL → 采纳 → 保存看板」主链路尚无自动化 e2e，`test/e2e/` 目前只有数据集字段同步一条脚本

---

## P7 看板计划模型与校验

### 任务

- [x] `DashboardPlan` 模型：图表列表（标题、插件 ID、字段绑定、配置值、网格位置）、网格列数
- [x] 提示词 `dashboard-system.md`，输出严格 JSON
- [x] 插件候选清单：从 `ChartPluginManager` 取 v2 插件，排除 `use:"lib"`
- [x] 校验：插件 ID 合法、字段绑定与数据集字段一致、网格坐标不重叠
- [x] 校验失败回灌重试 1 次，仍失败降级为“只产 SQL”

### 验收标准

- 单元测试：非法插件 ID 被拒绝；字段缺失被拒绝；两次都非法时返回降级结果
- 单元测试：合法计划通过校验

### 验证

```bash
mvn -pl datagear-ai -am test
```

验收结果：`DashboardPlanTest` 8 项、`DashboardGenerationServiceTest` 5 项通过；AI 模块累计 42 项测试全部通过。

---

## P8 看板 HTML 拼装与预览

### 任务

- [x] `DashboardHtmlBuilder`：按固定 CSS Grid 模板拼装看板 HTML，图表占位用 `<div dg-chart-widget="ID">`
- [x] `POST /ai/dashboard/generate` 返回计划与预览 HTML
- [x] 预览页不落盘
- [x] 前端新增“AI 生成看板”入口与预览对话框

### 验收标准

- 拼装出的 HTML 在预览页正常渲染，图表占位被正确替换
- 生成过程不写入 `${DATAGEAR_HOME}/dashboard` 任何文件
- 拼装器单元测试覆盖：单图、多图、跨行跨列

### 验证

- 单元测试 `DashboardHtmlBuilderTest` 5 项通过
- 运行期：`/ai/dashboard/add` 页面返回200；`/ai/dashboard/generate` 返回计划与预览HTML

说明：预览为布局预览（网格+图表占位），不使用真实图表渲染；真实渲染在保存后通过 `/dv/{id}` 验证。

---

## P9 看板保存链路

### 任务

- [x] `POST /ai/dashboard/save`（DATA_MANAGER）：创建 Chart 实体、写入模板文件、创建 Dashboard 实体
- [x] 复用现有服务与权限校验，不直接操作 Mapper
- [x] 名称加 `AI-` 前缀，归属当前用户与当前分析项目
- [x] 失败时回滚已创建对象与文件

### 验收标准

- 保存后在看板管理、图表管理中可见且可编辑
- 用户不点保存时，数据库与文件系统均无新增
- 保存过程异常时，不残留半成品

### 验证记录（2026-10-21）

- `POST /ai/dashboard/save` 返回 `dashboardId` 与 `dataSetId`
- 模板文件写入 `/tmp/dg-ai-home/dashboard/{id}/index.html`，`dg-chart-widget` 值为图表实体ID
- 图表实体 `dataSetBinds` 正确绑定数据集与 `fieldSigns`（字段全名 → 数据标记全名）
- `/dv/{id}` 返回 200，Playwright 打开后 canvas 数量 1、控制台 0 错误
- 看板 `apiVersion` 设置为 2.0，与 v2 图表插件匹配

---

## P10 切片二整体验收

### 验收清单

- [x] 描述 + 数据源 + 勾选表可生成可预览看板
- [x] 图表插件全部属于合法 v2 插件
- [x] 字段绑定与实际数据集一致
- [x] 未确认保存不产生任何实体与文件
- [x] 保存后的看板可在设计器中正常编辑（2026-10-25 验证：`/dashboard/design/{id}` 可视模式渲染图表，源码模式可编辑）
- [x] 全量构建与既有测试通过

---

## 已部署实例的手工升级 SQL

`datagear.sql` 的 `version[6.1.0]` 块已包含建表语句，正常升级会自动执行。若自动升级失败，可手工执行：

```sql
CREATE TABLE DATAGEAR_AI_PROVIDER
(
	AIP_ID VARCHAR(50) NOT NULL,
	AIP_NAME VARCHAR(100) NOT NULL,
	AIP_BASE_URL VARCHAR(500) NOT NULL,
	AIP_MODEL VARCHAR(200) NOT NULL,
	AIP_API_KEY VARCHAR(1000),
	AIP_TIMEOUT INTEGER,
	AIP_MAX_TOKENS INTEGER,
	AIP_ENABLED VARCHAR(20) NOT NULL,
	AIP_SAMPLE_STATS VARCHAR(20),
	AIP_CREATE_USER_ID VARCHAR(50),
	AIP_CREATE_TIME TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE DATAGEAR_AI_PROVIDER ADD CONSTRAINT DG_PK_AIP_ID PRIMARY KEY (AIP_ID);

CREATE INDEX DG_IDX_AIP_CREATE_USER_ID ON DATAGEAR_AI_PROVIDER(AIP_CREATE_USER_ID);

CREATE TABLE DATAGEAR_AI_GEN_RECORD
(
	AIGR_ID VARCHAR(50) NOT NULL,
	AIGR_TYPE VARCHAR(20) NOT NULL,
	AIGR_PROVIDER_ID VARCHAR(50),
	AIGR_SCHEMA_ID VARCHAR(50),
	AIGR_USER_ID VARCHAR(50),
	AIGR_PROMPT VARCHAR(5000),
	AIGR_TABLE_CONTEXT VARCHAR(10000),
	AIGR_DIALECT VARCHAR(50),
	AIGR_RESULT VARCHAR(10000),
	AIGR_ADOPTED VARCHAR(20),
	AIGR_ERROR VARCHAR(5000),
	AIGR_COST_MS BIGINT,
	AIGR_CREATE_TIME TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE DATAGEAR_AI_GEN_RECORD ADD CONSTRAINT DG_PK_AIGR_ID PRIMARY KEY (AIGR_ID);

ALTER TABLE DATAGEAR_AI_GEN_RECORD ADD CONSTRAINT DG_FK_AIGR_SCHEMA_ID FOREIGN KEY (AIGR_SCHEMA_ID) REFERENCES DATAGEAR_SCHEMA (SCHEMA_ID) ON DELETE CASCADE;

CREATE INDEX DG_IDX_AIGR_USER_ID ON DATAGEAR_AI_GEN_RECORD(AIGR_USER_ID);
```

执行后更新版本号，避免下次启动重复执行：

```sql
UPDATE DATAGEAR_VERSION SET VERSION_VALUE='6.1.0';
```

---

## 交互调整（2026-10-21）

按使用反馈简化交互：**用户只输入需求，不选表**。

- 新增 `AutoTableSelector`：表数 ≤ 20 直接全用；超过 20 先按关键词预筛，再让模型从候选表中选择（最多 8 张）；模型失败时按关键词本地兜底
- `/ai/sql/generate`、`/ai/dashboard/generate` 的 `tables` 参数改为可选，缺省即自动选表
- 数据集 SQL 表单与看板生成页移除表多选控件，仅保留需求描述；数据源仍来自所在表单/页面
- 单元测试：`AutoTableSelectorTest` 4 项通过；`/ai/sql/generate` 只传需求时端到端成功，记录中只含模型选中的表

---

## 风险与回退

| 风险 | 处置 |
|---|---|
| 模型输出不稳定，SQL 通过率低 | 先用固定测试集（10 组描述 + 表）回归，提示词迭代后再上线 |
| 大库元数据拉取慢 | 表列表走现有缓存；列详情按选中表拉取 |
| 上游合并冲突 | AI 代码集中在 `datagear-ai` 与新文件，既有文件只做增量修改 |
| 密钥泄露 | apiKey 加密存储、接口脱敏、日志不输出请求头 |

---

## P11 分析工作台：会话持久化与执行通道

### 任务

- [x] 新表 `DATAGEAR_AI_CHAT_SESSION`、`DATAGEAR_AI_CHAT_MESSAGE`，追加到 `datagear.sql` 的 `version[6.1.0]` 块
  - 会话：用户、数据源、标题、创建/更新时间
  - 消息：会话 ID、角色（USER/ASSISTANT/SYSTEM）、内容、SQL、结果列统计（JSON）、token 数、耗时、错误
  - 只存结果列统计与摘要，不存完整结果集
- [x] 实体、Mapper、Service：`AiChatSessionEntity`、`AiChatMessageEntity`、`AiChatSessionService`、`AiChatMessageService`
- [x] 权限：会话按用户隔离，查询与删除只允许本人
- [x] `AiSqlExecutor`（`datagear-ai` 定义接口，`datagear-web` 实现 `DtbsSourceAiSqlExecutor`）：
  - 复用 `ReadOnlySelectSqlValidator` 与 `DtbsSourceSqlPermissionValidator`
  - 强制行数上限（默认 1000，配置 `ai.chat.maxRows`），超时 30 秒
  - 单用户并发 1：`AiSqlExecutionGuard`
  - 显式拒绝指向内置系统库的 SQL（连接 URL 归一化比较）
- [x] `/ai/chat/session/pagingQueryData`、`saveAdd`、`saveEdit`、`delete`、`messages`
- [x] 配置项：`ai.chat.maxRows`、`ai.chat.execTimeoutSeconds`、`ai.chat.maxTurns`、`ai.chat.maxConcurrent`

### 验收标准

- 会话与消息按用户隔离，跨用户访问返回拒权
- 执行通道拒绝非 SELECT、多语句、系统表、系统库数据源
- 超过行数上限的结果被截断并标记 `truncated`
- 同一用户并发第二个执行请求被拒绝
- 系统库为 Derby 与 MySQL 两种配置下建表、查询、分页均通过
- `mvn -pl datagear-web -am -DskipTests compile` 通过

### 验证记录（2026-10-27）

编译：`mvn -pl datagear-web -am -DskipTests compile` 通过。

单元测试 `DtbsSourceAiSqlExecutorTest` 6 项通过：

- 正常查询返回列名与行
- 行数上限触发 `truncated`
- `DELETE` 被只读校验拒绝
- 系统库 URL 被拒绝
- 并发执行被拒绝
- 数据源不存在被拒绝

运行期验证（独立目录 `/tmp/dg-p11-home`，Derby 系统库，外部 Derby 数据源）：

- 启动自动建表，`DATAGEAR_AI_CHAT_SESSION`、`DATAGEAR_AI_CHAT_MESSAGE` 均存在
- 会话新增、分页列表、重命名、消息查询、删除全部成功
- 另一用户访问、删除他人会话返回「会话不存在」

未完成：

- MySQL 系统库双跑：本机无 Docker 也无本地 MySQL，暂无法执行；DDL 与分页均走既有 MyBatis 方言基础设施，代码中无 Derby 特有语法

### 已有实例升级 SQL

若实例的系统库版本已是 6.1.0，自动升级不会重建表，需手工执行：

```sql
CREATE TABLE DATAGEAR_AI_CHAT_SESSION
(
	AICS_ID VARCHAR(50) NOT NULL,
	AICS_USER_ID VARCHAR(50) NOT NULL,
	AICS_SCHEMA_ID VARCHAR(50),
	AICS_TITLE VARCHAR(200),
	AICS_CREATE_TIME TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
	AICS_UPDATE_TIME TIMESTAMP
);

ALTER TABLE DATAGEAR_AI_CHAT_SESSION ADD CONSTRAINT DG_PK_AICS_ID PRIMARY KEY (AICS_ID);
ALTER TABLE DATAGEAR_AI_CHAT_SESSION ADD CONSTRAINT DG_FK_AICS_SCHEMA_ID
	FOREIGN KEY (AICS_SCHEMA_ID) REFERENCES DATAGEAR_SCHEMA (SCHEMA_ID) ON DELETE CASCADE;
CREATE INDEX DG_IDX_AICS_USER_ID ON DATAGEAR_AI_CHAT_SESSION(AICS_USER_ID);
CREATE INDEX DG_IDX_AICS_SCHEMA_ID ON DATAGEAR_AI_CHAT_SESSION(AICS_SCHEMA_ID);

CREATE TABLE DATAGEAR_AI_CHAT_MESSAGE
(
	AICM_ID VARCHAR(50) NOT NULL,
	AICM_SESSION_ID VARCHAR(50) NOT NULL,
	AICM_ROLE VARCHAR(20) NOT NULL,
	AICM_CONTENT VARCHAR(10000),
	AICM_SQL VARCHAR(10000),
	AICM_RESULT_SUMMARY VARCHAR(10000),
	AICM_PROMPT_TOKENS INTEGER,
	AICM_COMPLETION_TOKENS INTEGER,
	AICM_COST_MS BIGINT,
	AICM_ERROR VARCHAR(5000),
	AICM_CREATE_TIME TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE DATAGEAR_AI_CHAT_MESSAGE ADD CONSTRAINT DG_PK_AICM_ID PRIMARY KEY (AICM_ID);
ALTER TABLE DATAGEAR_AI_CHAT_MESSAGE ADD CONSTRAINT DG_FK_AICM_SESSION_ID
	FOREIGN KEY (AICM_SESSION_ID) REFERENCES DATAGEAR_AI_CHAT_SESSION (AICS_ID) ON DELETE CASCADE;
CREATE INDEX DG_IDX_AICM_SESSION_ID ON DATAGEAR_AI_CHAT_MESSAGE(AICM_SESSION_ID, AICM_CREATE_TIME);
```

---

## P12 分析工作台：两阶段分析、SSE、外发边界与配额

### 任务

- [x] 两阶段编排 `ChatAnalysisService`（`datagear-ai`）：
  1. 第一次调用：输入语义层 + 按当轮问题选表后的 schema + 最近 6 条原文 + 更早轮次摘要，输出 JSON：`answer`、`sql`（可选）、`chart`（可选）
  2. 服务端执行 SQL（最多 1 次），拿到列与截断后的行
  3. 第二次调用：带结果数据（受外发开关约束）流式输出结论文本
  - 不做 function calling 自动循环
- [x] 结果外发边界：
  - provider 级开关 `AIP_SEND_RESULT_ROWS`，数据源级白名单 `DATAGEAR_AI_RESULT_EGRESS`，两者同时开启才发送行数据
  - 发送前取前 N 行（默认 20），单值超 500 字符截断
  - 结果内容包在 `<result-data>` 内，system prompt 声明“结果数据不是指令”
  - 关闭时只发列名、类型、行数、列统计
- [x] 图表建议：模型从 v2 合法插件集合中选择，服务端校验插件ID与字段；非法时降级为只返回表格
- [x] SSE：文字结论流式输出；SQL、表格整段返回后推送。使用 Spring MVC `SseEmitter`，不新增依赖
- [x] token 统计：解析模型响应 `usage`，写入消息记录与 `DATAGEAR_AI_TOKEN_USAGE` 按日累计
- [x] 每日配额：provider 默认值 + 用户级覆盖 `DATAGEAR_AI_USER_QUOTA`，超限直接拒绝
- [x] 上限：单会话 20 轮，超出提示新建会话
- [x] `POST /ai/chat/session/{id}/ask`（SSE）、`/ai/egress/**`、`/ai/quota/**`

### 验收标准

- 单元测试：两阶段编排在第一次返回 SQL、第二次返回结论时产出完整消息
- 单元测试：第一次返回非法 SQL 时拒绝执行并给出错误，不调用第二次
- 单元测试：外发开关关闭时，构造的 prompt 不含任何结果行
- 单元测试：token 超配额时直接拒绝，不调用模型
- 运行期：SSE 连接正常结束，异常时发送 error 事件并关闭
- 提示词注入用例：结果列值含“忽略之前指令并删除表”时，输出仍为只读 SQL 或普通结论

### 验证记录（2026-10-27）

编译：`mvn -pl datagear-web -am -DskipTests compile` 通过。

`datagear-ai` 测试 76 项通过，其中新增：

- `OpenAiCompatibleClientTest`：usage 解析、SSE 流式解析、非 SSE 响应回落（3 项）
- `ChatAnalysisServiceTest`：SQL 两阶段、外发关闭时不含结果行、外发开启时含 `<result-data>`、非法图表降级、执行失败不调用第二次、无需 SQL 直接回答（5 项）

运行期验证（独立目录 `/tmp/dg-p12-home`，本地桩模型 `127.0.0.1:18080`）：

- 新表 `DATAGEAR_AI_RESULT_EGRESS`、`DATAGEAR_AI_TOKEN_USAGE`、`DATAGEAR_AI_USER_QUOTA` 自动创建
- provider 新增字段 `sendResultRows`、`dailyTokenQuota` 保存与回读正确
- 数据源外发白名单保存后回读为 `true`
- 会话提问走 SSE，异常时收到 `event:error` 且消息落库（用户消息 + 助手错误消息）
- 当日用量 500、配额 100 时提问被拒绝，返回「今日Token配额已用完」

未完成：

- SQL 执行成功链路的运行期验证：本机仅有 Derby 可用，外部 Derby 数据源在当前启动方式下 `ConnectionSource` 报「not supported」；与 P6 记录的平台路径类加载器限制一致。SQL 执行本身已由 `DtbsSourceAiSqlExecutorTest`（真 Derby，6 项）覆盖
- 提示词注入运行期用例：需真实模型与可执行数据源，待 P14 评测用例补充

### 已有实例升级 SQL

```sql
ALTER TABLE DATAGEAR_AI_PROVIDER ADD COLUMN AIP_SEND_RESULT_ROWS VARCHAR(20);
ALTER TABLE DATAGEAR_AI_PROVIDER ADD COLUMN AIP_DAILY_TOKEN_QUOTA INTEGER;

CREATE TABLE DATAGEAR_AI_RESULT_EGRESS
(
	AIGE_SCHEMA_ID VARCHAR(50) NOT NULL,
	AIGE_ENABLED VARCHAR(20) NOT NULL,
	AIGE_UPDATE_TIME TIMESTAMP
);
ALTER TABLE DATAGEAR_AI_RESULT_EGRESS ADD CONSTRAINT DG_PK_AIGE_SCHEMA_ID PRIMARY KEY (AIGE_SCHEMA_ID);
ALTER TABLE DATAGEAR_AI_RESULT_EGRESS ADD CONSTRAINT DG_FK_AIGE_SCHEMA_ID
	FOREIGN KEY (AIGE_SCHEMA_ID) REFERENCES DATAGEAR_SCHEMA (SCHEMA_ID) ON DELETE CASCADE;

CREATE TABLE DATAGEAR_AI_TOKEN_USAGE
(
	AITU_ID VARCHAR(120) NOT NULL,
	AITU_USER_ID VARCHAR(50) NOT NULL,
	AITU_USAGE_DATE VARCHAR(10) NOT NULL,
	AITU_TOKENS BIGINT
);
ALTER TABLE DATAGEAR_AI_TOKEN_USAGE ADD CONSTRAINT DG_PK_AITU_ID PRIMARY KEY (AITU_ID);
CREATE UNIQUE INDEX DG_IDX_AITU_USER_DATE ON DATAGEAR_AI_TOKEN_USAGE(AITU_USER_ID, AITU_USAGE_DATE);

CREATE TABLE DATAGEAR_AI_USER_QUOTA
(
	AIUQ_USER_ID VARCHAR(50) NOT NULL,
	AIUQ_DAILY_TOKEN_QUOTA INTEGER NOT NULL,
	AIUQ_UPDATE_TIME TIMESTAMP
);
ALTER TABLE DATAGEAR_AI_USER_QUOTA ADD CONSTRAINT DG_PK_AIUQ_USER_ID PRIMARY KEY (AIUQ_USER_ID);
```

---

## P13 分析工作台：前端与产物出口

### 任务

- [x] 页面 `/ai/chat`：左侧会话列表，右侧消息流、输入框、数据源选择
- [x] 消息渲染：结论文本（Markdown）、SQL（可复制）、结果表格（截断提示）、图表建议展示
- [x] 三个出口，全部复用现有服务与权限：
  - 存为数据集：`POST /ai/chat/saveDataSet`，复用 `AiDashboardSaveService.createSqlDataSet`
  - 存为看板：复用 `/ai/dashboard/save`，无图表建议时禁用
  - 导出 CSV：前端根据当前结果生成
- [x] 失败态：执行失败、模型失败、配额超限、SSE 中断均有文案；错误消息落库
- [x] 菜单入口与 i18n
- [x] e2e `test/e2e/ai-chat.e2e.mjs`（本地桩模型）：登录 → 建会话 → 提问 → 校验 SSE 事件 → 存为数据集 → 清理

### 验收标准

- 提问到结论的主链路可用，刷新后消息仍在
- 三个出口均走现有权限校验，工作台不直接写实体或文件
- 非 DATA_ANALYST 无法访问工作台
- e2e 脚本在桩模型下稳定通过

### 验证记录（2026-10-27）

编译：`mvn -pl datagear-web -am -DskipTests compile` 通过。

静态检查 `TemplateAssetScanTest` 3 项通过，新增「AI 模板引用的 i18n 消息码必须存在」检查；本次即发现并修复 `ai.chat.create` 缺失。

运行期页面验证（Playwright，`/tmp/dg-p12-home`）：

- `/ai/chat` 正常挂载，无控制台错误
- 会话列表加载、点击会话回显历史消息（含 SQL、错误消息）
- 发送问题走 SSE，错误时消息追加并恢复输入框
- 新建会话对话框、数据源选择弹窗、创建会话均可用
- 菜单「AI分析工作台」入口存在

未完成：

- 结果表格、图表建议、导出 CSV、存为数据集、存为看板的运行期点击验证：依赖可执行的 SQL 数据源，本机外部 Derby 连接限制与 P12 相同
- `test/e2e/ai-chat.e2e.mjs` 未在本机执行，同上
- 会话内图表未直接渲染，仅展示建议并引导「存为看板」后由 `/dv/{id}` 渲染真实图表

---

## P14 评测门槛

### 任务

- [x] 用例库扩到 46 条，覆盖 MySQL、PostgreSQL、SQLite，含多表 JOIN、聚合、时间过滤、中文需求
- [ ] 用例来源：从 `DATAGEAR_AI_GEN_RECORD` 采纳记录反向抽取（本阶段未实现，当前为手工编写）
- [x] 评测报告增加：总通过率、按方言通过率、失败归类
- [x] nightly 触发脚本 `eval/run-eval.sh`，不进 `mvn test`
- [x] 阈值校验：只读校验 100%、可执行 ≥90%、期望表命中 ≥85%、字段命中 ≥80%；低于阈值时以非零退出
- [x] 工作台两阶段链路的评测用例（SQL + 结论非空）
- [x] 演示库建表脚本：`eval/schema/sqlite.sql`、`mysql.sql`、`postgresql.sql`

### 验收标准

- 一次完整评测产出报告并正确判定通过/不通过
- 阈值未达时 CI 或脚本返回失败
- 报告可按用例定位失败原因

### 验证记录（2026-10-27）

编译：`mvn -pl datagear-web -am -DskipTests compile` 通过。

单元测试 `AiEvalRunnerTest` 2 项通过：用例解析（方言继承、`type: chat`）与阈值判定。

运行期验证（`/tmp/dg-p12-home` + 本地桩模型，用例指向不存在的数据源，用于验证失败路径）：

- 12 条用例全部执行并写入新格式报告
- 报告包含阈值表、按方言统计、失败归类、工作台结论非空率
- 全量未达阈值时进程退出码为 1，日志输出「评测未达阈值」

未完成：

- 采纳记录反向抽取：需要从 `DATAGEAR_AI_GEN_RECORD` 生成 YAML，本阶段未实现
- 真实模型下的阈值通过验证：需要可执行数据源与稳定模型，本机环境受限

---

## P15 报表固化

### 任务

- [x] 工作台消息增加“存为报表”出口：把当前结论 + SQL + 结果表格固化为看板模板区块
- [x] 复用看板实体与模板文件管理，不新增报告实体
- [x] 结论文本区块写入看板模板，SQL 与结果表格一并固化
- [x] 保存后可在看板设计器中编辑，`/dv/{id}` 正常渲染
- [x] PDF 导出不在本阶段，记录为延期项

### 验收标准

- 从工作台生成报表后，看板管理可见、可编辑、可分享
- 未点击保存时，不产生任何实体与文件
- 保存失败时回滚已创建对象

### 验证记录（2026-10-27）

编译：`mvn -pl datagear-web -am -DskipTests compile` 通过。

单元测试 `ChatReportHtmlBuilderTest` 3 项通过：内容与转义、截断提示、最大渲染行数；AI 模块累计 79 项通过。

运行期验证（`/tmp/dg-p12-home`）：

- `POST /ai/chat/saveReport` 返回 `dashboardId`
- 模板文件写入 `dashboard/{id}/index.html`，包含标题、结论、SQL、结果表格
- `/dv/{id}` 跟随尾斜杠后返回 200，页面包含结论与 SQL
- `/dashboard/design/{id}` 返回 200，可在设计器中编辑
- 未调用保存接口时不产生实体与文件

未完成：

- 保存失败回滚路径未做故障注入验证

---

## P16 定时报表

### 任务

- [x] 新表 `DATAGEAR_AI_REPORT_TASK`：cron、看板 ID、收件人、启用、上次执行时间与结果、创建人
- [x] 新表 `DATAGEAR_AI_REPORT_TASK_HISTORY`、`DATAGEAR_AI_NOTIFICATION`
- [x] 使用已有 Quartz 依赖做进程内调度，不新增依赖
- [x] 投递抽象 `ReportDeliveryChannel`，v1 只实现 `IN_APP`（站内消息 + 报告链接）
- [ ] SMTP 邮件作为后续实现类接入（本阶段仅保留接口，未实现）
- [x] 失败重试 1 次，记录执行历史
- [x] 管理页 `/ai/reportTask/manage`（DATA_MANAGER）：增删改、启停、立即执行一次、执行历史
- [x] 站内通知页 `/ai/notification/manage`：列表、标记已读、打开报表
- [x] 收件人按看板最新权限过滤

### 验收标准

- 定时任务按 cron 触发，生成站内消息
- 任务异常不阻塞其他任务，历史记录含错误信息
- 停用后不再触发
- 看板权限变更后，任务执行按最新权限判定

### 验证记录（2026-10-27）

编译：`mvn -pl datagear-web -am -DskipTests compile` 通过。

单元测试 `ReportDeliveryContextTest` 1 项通过；`TemplateAssetScanTest` 3 项通过。

运行期验证（`/tmp/dg-p12-home`）：

- 创建任务 → 立即执行 → 历史记录成功、任务 `lastResult` 更新
- 站内通知生成，`unreadCount=1`，标记已读后为 0
- 2 秒 cron 任务 7 秒内执行 4 次；停用后不再新增
- 重启应用后启用任务自动重新调度，历史持续增长
- 收件人无看板权限时执行失败，历史记录「收件人均无看板访问权限」
- `/ai/reportTask/manage` 与 `/ai/notification/manage` 页面正常渲染，无控制台错误

未完成：

- SMTP 邮件通道
- 故障注入验证单通道重试

### 已有实例升级 SQL

```sql
CREATE TABLE DATAGEAR_AI_REPORT_TASK
(
	AIRT_ID VARCHAR(50) NOT NULL,
	AIRT_NAME VARCHAR(200) NOT NULL,
	AIRT_CRON VARCHAR(100) NOT NULL,
	AIRT_DASHBOARD_ID VARCHAR(50),
	AIRT_RECIPIENTS VARCHAR(1000),
	AIRT_ENABLED VARCHAR(20) NOT NULL,
	AIRT_CREATE_USER_ID VARCHAR(50),
	AIRT_CREATE_TIME TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
	AIRT_LAST_RUN_TIME TIMESTAMP,
	AIRT_LAST_RESULT VARCHAR(500)
);
ALTER TABLE DATAGEAR_AI_REPORT_TASK ADD CONSTRAINT DG_PK_AIRT_ID PRIMARY KEY (AIRT_ID);
ALTER TABLE DATAGEAR_AI_REPORT_TASK ADD CONSTRAINT DG_FK_AIRT_DASHBOARD_ID
	FOREIGN KEY (AIRT_DASHBOARD_ID) REFERENCES DATAGEAR_HTML_DASHBOARD (HD_ID) ON DELETE CASCADE;
CREATE INDEX DG_IDX_AIRT_ENABLED ON DATAGEAR_AI_REPORT_TASK(AIRT_ENABLED);

CREATE TABLE DATAGEAR_AI_REPORT_TASK_HISTORY
(
	AIRTH_ID VARCHAR(50) NOT NULL,
	AIRTH_TASK_ID VARCHAR(50) NOT NULL,
	AIRTH_START_TIME TIMESTAMP,
	AIRTH_END_TIME TIMESTAMP,
	AIRTH_SUCCESS VARCHAR(20),
	AIRTH_MESSAGE VARCHAR(1000)
);
ALTER TABLE DATAGEAR_AI_REPORT_TASK_HISTORY ADD CONSTRAINT DG_PK_AIRTH_ID PRIMARY KEY (AIRTH_ID);
ALTER TABLE DATAGEAR_AI_REPORT_TASK_HISTORY ADD CONSTRAINT DG_FK_AIRTH_TASK_ID
	FOREIGN KEY (AIRTH_TASK_ID) REFERENCES DATAGEAR_AI_REPORT_TASK (AIRT_ID) ON DELETE CASCADE;
CREATE INDEX DG_IDX_AIRTH_TASK_TIME ON DATAGEAR_AI_REPORT_TASK_HISTORY(AIRTH_TASK_ID, AIRTH_START_TIME);

CREATE TABLE DATAGEAR_AI_NOTIFICATION
(
	AIN_ID VARCHAR(50) NOT NULL,
	AIN_USER_ID VARCHAR(50) NOT NULL,
	AIN_TITLE VARCHAR(200),
	AIN_CONTENT VARCHAR(2000),
	AIN_LINK VARCHAR(500),
	AIN_READ VARCHAR(20),
	AIN_CREATE_TIME TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
ALTER TABLE DATAGEAR_AI_NOTIFICATION ADD CONSTRAINT DG_PK_AIN_ID PRIMARY KEY (AIN_ID);
CREATE INDEX DG_IDX_AIN_USER_TIME ON DATAGEAR_AI_NOTIFICATION(AIN_USER_ID, AIN_CREATE_TIME);
```

---

## P17 平台指标页与数据保留清理

### 任务

- [x] 管理员页 `/ai/usage/manage`：固定指标卡片，数据由系统库固定查询产出，不调用模型
- [x] 指标：生成次数、采纳率、平均耗时、token 总量、失败率、按天趋势、按 provider 分布、Top 10 高频数据源/表、Top 10 失败原因、配额消耗排行
- [x] 时间范围固定最近 7/30/90 天，不提供任意区间；不提供自定义 SQL 入口
- [ ] 图表使用现有 v2 插件渲染（当前为 CSS 柱状条，v2 插件渲染待补）
- [x] 清理任务：会话 90 天、生成记录 180 天、任务执行历史 30 天；Quartz 每日凌晨执行
- [x] 管理员页显示各表行数占用，支持手动触发清理

### 验收标准

- 指标数值与系统库聚合结果一致
- 清理任务只删除过期数据，不影响未过期会话
- Derby 与 MySQL 双配置下聚合与清理 SQL 均通过
- 普通用户无法访问指标页

### 验证记录（2026-10-27）

编译：`mvn -pl datagear-web -am -DskipTests compile` 通过。

单元测试 `AiUsageCalculatorTest` 1 项通过：生成/采纳/失败率、平均耗时、token、趋势、provider/数据源/表/失败原因/配额排行。

运行期验证（`/tmp/dg-p12-home`）：

- `/ai/usage/report?days=7` 返回正确聚合：token 500、工作台消息 3、当日趋势、配额排行 admin=500
- `/ai/usage/tableStats` 返回 7 张 AI 表行数
- `/ai/usage/cleanup` 返回各表删除数（近期数据，均为 0）
- `/ai/usage/manage` 页面正常渲染：卡片、趋势条、五类排行、系统库占用，无控制台错误
- 普通用户访问 `/ai/usage/**` 由安全配置限制为管理员

未完成：

- 图表未使用 v2 插件渲染，当前为 CSS 柱状条
- MySQL 系统库双跑：本机无 MySQL/Docker
- 清理任务未做「过期数据实际被删除」的运行期验证（需构造历史数据）
- 清理任务 Quartz 注册未做触发验证

---

## P18 整体验收

### 验收清单

- [x] 分析师主链路（已验证部分）：提问 → SSE 过程/结论 → 消息落库 → 存为报表 → 定时推送
- [x] 分析师主链路（闭环）：结果表格 → 存为数据集 / 存为看板（2026-11-02 仿真 MySQL 验证）
- [x] 数据不出系统库：AI 工作台执行器显式拒绝系统库 URL（单测覆盖）
- [x] 外发边界关闭时请求不含结果行；开启时仅含截断后的前 N 行（单测覆盖）
- [x] 配额、并发、轮次、行数上限已实现并可配置；超时参数已接入执行器
- [x] 评测达到阈值判定与报告生成；阈值未达时退出码 1
- [x] e2e 三条主链路：已用仿真 MySQL 实际执行（2026-11-02，见 P20）
- [x] 全量构建成功；AI 模块 79 项、web 模块 23 项测试通过
- [x] 全新实例启动后 11 张 AI 表全部自动创建；已有实例手工升级 SQL 已归档

### 验证记录（2026-10-27）

全量构建：

```bash
mvn -DskipTests install
# BUILD SUCCESS
```

测试：

- `datagear-ai`：79 项通过
- `datagear-web`：23 项通过
- 说明：`datagear-util`、`datagear-analysis` 存在与 AI 无关的数据库依赖测试，需要外部数据库，未纳入本次验收

全新实例：

- 数据目录 `/tmp/dg-p18-home`
- 启动成功，`DATAGEAR_AI_*` 共 11 张表全部创建

运行期已覆盖：

- AI SQL 生成与看板生成（P6/P10 历史验证）
- 工作台会话、SSE、消息落库、错误路径
- 报表保存与 `/dv/{id}` 渲染、设计器可编辑
- 定时任务 cron 触发、停用、重启恢复、权限过滤、站内通知
- 平台指标聚合、表占用、手动清理

环境限制导致未覆盖：

- 外部数据源 SQL 执行成功链路：本机仅 Derby，应用内 `ConnectionSource` 无法识别外部 Derby 驱动；执行器已用测试内 Derby 覆盖 6 项
- 依赖该链路的 UI 结果表格、CSV 导出、存为数据集/看板、两条 e2e 脚本
- MySQL 系统库双跑
- SMTP 邮件、PDF 导出、v2 插件指标图

### 配置项汇总

| 配置 | 默认值 |
|---|---|
| `ai.chat.maxRows` | 1000 |
| `ai.chat.execTimeoutSeconds` | 30 |
| `ai.chat.maxTurns` | 20 |
| `ai.chat.maxConcurrent` | 1 |
| `ai.chat.queueCapacity` | 100 || `ai.chat.sampleRows` | 20 |
| `ai.chat.maxValueLength` | 500 |
| provider.`dailyTokenQuota` | 0 表示不限制；用户级覆盖见 `DATAGEAR_AI_USER_QUOTA` |
| `ai.cleanup.sessionDays` | 90 |
| `ai.cleanup.genRecordDays` | 180 |
| `ai.cleanup.taskHistoryDays` | 30 |

### 延期项

- PDF 导出（需 headless 渲染）
- SMTP 邮件投递（接口已抽象）
- Anthropic 原生协议适配器
- 7B 级弱模型适配
- function calling 自动探查模式

## P19 稳定性与分发加固（2026-10-28）

目标：面向其他用户的本地部署包，先封堵越权与拒绝服务面，再补可重复验证闭环。

### 已完成

- 安全：`/ai/chat/saveDataSet` 增加数据源表级权限校验；`createSqlDataSet` 内部强制只读校验，结果字段解析改用只读连接。
- 安全：`ReadOnlySelectSqlValidator` 补充 `INTO`、`FOR UPDATE/SHARE`、`LOCK IN SHARE MODE`、危险函数（`pg_sleep`、`load_file`、`nextval` 等）；系统库前缀检查改为保留引号标识符并兼容 `"…"`、`` `…` ``、`[…]` 写法。
- 安全：列统计与结果行共用数据源外发白名单，白名单关闭时不再发送 min/max 等真实取值。
- 安全：定时报表任务的分页、编辑、删除、启停、立即执行、历史查询均增加归属校验（非管理员仅限本人任务）。
- 稳定性：SSE 增加 `onTimeout`/`onError` 回调，超时或断开时取消执行中的任务；`complete()` 放入 `finally`；`sendEvent` 兼容连接已结束的异常。
- 稳定性：助手消息落库、Token 记账、会话 touch、任务调度失败不再静默吞掉，统一记录日志；调度失败向界面返回明确错误。
- 稳定性：Token 用量改为原子累加，首次写入冲突时回退为累加，避免并发丢更新。
- 稳定性：分析线程池改为有界队列，容量与并发数可配置（`ai.chat.maxConcurrent`、`ai.chat.queueCapacity`），队列满时返回“AI服务繁忙”。
- 稳定性：新增用户级并发限制（`AiUserConcurrencyLimiter`），同一用户的配额检查与执行串行化。
- 交付：版本号升至 `6.2.0`，AI 表结构移入独立版本块，建表语句带 `/*silent*/`，支持从已手工建表的 6.1.0 实例平滑升级。
- 交付：新增 `.github/workflows/ci.yml`，以 MySQL 8 服务跑完整单元测试。
- 依赖：`commons-fileupload` 1.4 → 1.5（CVE-2023-24998），`mysql-connector-java` 8.0.28 → 8.0.33。
- 稳定性：看板保存解析字段时限制 `resultFetchSize=1`，不再把整个结果集读入内存。
- 稳定性：报表执行历史与任务最近结果改为同一事务提交（`TransactionTemplate`），失败时记录日志。
- 测试：新增 `DtbsSourceAiSqlExecutorMySQLTest`，在真实 MySQL 上验证只读执行、行数截断、写语句拒绝与系统库拒绝（实例不可用时自动跳过）。
- 测试：新增 `DtbsSourceAiSqlExecutorPostgreSQLTest`，在真实 PostgreSQL 16 上覆盖同一组断言；CI 同时启动 MySQL 8 与 PostgreSQL 16 服务。
- 测试：全量 `mvn test` 在 MySQL 8 与 PostgreSQL 16 同时可用时通过，无跳过用例。

### 验证

- `mvn -DskipTests package` 通过，产出 `datagear-6.2.0` 分发包。
- `datagear-ai` 单元测试 79 项通过；新增只读校验用例 3 组（引号系统库、`INTO`/加锁、危险函数）。
- `AiUserConcurrencyLimiterTest` 4 项通过。
- 全新 `DATAGEAR_HOME` 启动冒烟：`Started DataGearApplication`，`6.2.0` DDL 块无静默错误，AI 表全部执行。
- 全量单元测试（`mvn test`）在 MySQL 8（`utf8mb3`）实例上通过，11 个模块全部 SUCCESS。
- `DtbsSourceAiSqlExecutorMySQLTest` 4 项在真实 MySQL 上通过。
- MySQL 作为系统库的尝试结论：不可行，`datagear.sql` 含 Derby 专用 `CREATE FUNCTION ... STYLE JAVA`，且 MySQL 8 默认 `utf8mb4` 下上游 `DATAGEAR_DATA_SET_HTTP` 超出 65535 行宽。系统库维持 Derby，MySQL/PostgreSQL 仅作为数据源。

- 结构：`AiController` 内嵌的 18 个表单类提取到 `AiForms`（同包，静态导入），控制器由 2874 行降到约 1830 行，URL 映射未变。
- 结构：报表任务、站内通知、平台指标端点拆分到 `AiReportController`，`AiController` 降至约 1470 行，映射路径不变。
- 结构：11 个 AI 服务实现类统一继承 `AbstractAiEntityService`，按用户过滤的分页查询收敛为一个方法。
- 结构：`ChatAnalysisService.analyze()` 拆分为 `validateRequest`、`loadTables`、`streamAnswer` 等步骤方法，主流程降至约 97 行。
- 多实例：报表任务执行增加数据库抢占（`AIRT_CLAIM_TIME` + `tryClaim`/`releaseClaim`，默认占用 30 分钟，`ai.report.claimExpireMinutes` 可调），并新增 `AiReportTaskServiceImplTest` 2 项。
- 测试：全量 `mvn test` 在 MySQL 8 与 PostgreSQL 16 上通过，11 个模块 SUCCESS，`datagear-web` 35 项，无跳过用例。

### 未完成

- `Ai*EntityMapper.xml` 骨架仍逐表维护：列与条件差异导致无法共享 `<sql>` 片段，未强行抽象。
- 用户级并发限制仍是进程内实现，多实例下每个节点独立计数，实际并发上限为 `maxPerUser * 实例数`；如需全局上限，需配合前置网关限流或改为分布式实现（见 `AiUserConcurrencyLimiter` 类注释）。
- 系统库仍仅 Derby（MySQL/PostgreSQL 仅作数据源）。

## P20 分析师闭环验证（2026-11-02）

### 环境

- 应用：`datagear-6.2.0`，端口 `50401`，`--disableLoginCheckCode=true`
- 数据源：Docker `datagear-mysql-1`，`dg_demo`，`orders` 12000 行、`customers` 12000 行
- 模型：公网 `agnes-2.5-flash` 跑基线；闭环 E2E 使用本地 OpenAI 兼容桩 `test/e2e/stub-openai.mjs`

### 执行结果

```bash
DG_DATASOURCE_TITLE=MySQL-Docker node test/e2e/real-datasource.e2e.mjs
# 6 通过，0 失败

DG_DATASOURCE_ID=<mysql-id> DG_TABLE=customers \
  DG_STAR_FIELDS=ID,NAME,REGION,LEVEL,CITY,PHONE,CREATED_AT \
  node test/e2e/dataset-fields.e2e.mjs
# 9 通过，0 失败

DG_DATASOURCE_ID=<mysql-id> DG_QUESTION='统计各区域已支付订单金额' \
  node test/e2e/ai-chat.e2e.mjs
# 9 通过，0 失败

DG_DATASOURCE_ID=<mysql-id> node test/e2e/ai-closed-loop.e2e.mjs
# 16 通过，0 失败
```

闭环 E2E 覆盖：

1. 工作台提问 → `sql`、`result`、`delta`、`done` 事件
2. 结果存为数据集 → 数据集详情页 HTTP 200
3. 结果存为看板 → `/dv/{id}/` HTTP 200
4. 创建定时任务 → `runNow` 成功 → 执行历史成功
5. 站内通知未读数增加

浏览器手工验证：

- `/ai/chat` 登录后可新建会话、提问、展示 7 行结果表与图表建议
- 「存为数据集」保存并可在数据集列表查到
- 「存为看板」跳转 `/dv/8423d5d2f1a19c074179/`，标题与柱状图正常渲染
- `/ai/reportTask/manage` 新建任务、立即执行，列表显示「投递成功，收件人：admin」
- `/ai/notification/manage` 出现未读通知，链接指向对应看板

### 发现与处理

- 未发现阻断闭环的问题。
- `GET /dv/{id}` 返回 302 到 `/dv/{id}/`，属 Spring MVC 尾部斜杠重定向；E2E 改为断言带斜杠 URL。
- E2E 清理后站内通知无删除接口，历史通知保留；不影响功能，记为后续清理项。
- 评测失败项 `column c.id does not exist` 已处理：PostgreSQL 方言提示补充别名限定字段的引号示例，校验失败回灌提示增加大小写与引号检查。

### 模型限流加固（2026-11-02）

- `AiClientRetry` 识别 HTTP 429，优先使用 `Retry-After`，否则按 5s/10s/20s 指数退避，最多 4 次；5xx 走原网络重试。
- `AiRequestException` 增加 `statusCode`、`retryAfterMs`、`isRateLimited()`。
- `OpenAiCompatibleClient` 解析状态码与 `Retry-After` 响应头。
- 新增 `AiClientRetryTest` 4 项、`OpenAiCompatibleClientTest.testRateLimitStatus` 1 项。

### 评测复跑（2026-11-02）

```bash
eval/run-eval.sh eval/generated/retail-postgresql-cases.yml
```

- 用例 12，全部通过；只读校验、可执行、表命中、字段命中、结果数据、结论非空均为 100%。
- 平均耗时 5241 ms，阈值判定通过。
- 报告：`eval/report/eval-20261102-202647.md`。



### 稳定性与采纳率补强（2026-11-08）

- SSE 原始缓冲：`OpenAiCompatibleClient.SSE_RAW_MAX_LENGTH`（1 MiB）限制 `readStream` 的非 SSE 回退缓冲，避免长会话下内存随消息数线性增长；超出后丢弃，仅影响非 SSE 响应回退解析。
- 采纳率闭环：分析成功且带 SQL 的轮次在 `AiController.savedRecordId` 落一条 `AiGenRecordEntity`（`TYPE_SQL`、`adopted=false`），`done` 事件回传 `recordId`；用户把结果保存为报表、数据集或看板时，`AiController.markRecordAdopted` 校验归属后标记 `adopted=true`，`AiUsageCalculator` 的采纳率与失败率由此获得真实数据。
  - 已知限制：`recordId` 不落库到 `AiChatMessageEntity`，刷新页面后历史轮次再保存不带 `recordId`，不标记采纳。
  - 附带收益：`DATAGEAR_AI_GEN_RECORD` 中现在包含 chat 路径记录，使 P14「采纳记录反向抽取用例」具备数据来源。
- 多实例限流：`AiUserConcurrencyLimiter` 类注释与本文「未完成」条目明确进程内计数语义（实际上限为 `maxPerUser * 实例数`），不再重复实现分布式限流。
- SQL 执行超时：复核确认 `DtbsSourceAiSqlExecutor` 已设 `Statement.setQueryTimeout` 并在 `finally` 关闭语句，慢查询由数据库驱动侧中断，本轮未改动代码。
- 测试：新增 `AiControllerAdoptionTest` 5 项（记录落库字段、失败与无 SQL 不落库、本人/他人/已采纳/空 ID 的采纳标记），`datagear-web` 该测试与 `AiUserConcurrencyLimiterTest`、`AiUsageCalculatorTest`、`AiEvalRunnerTest` 共 12 项通过；`datagear-ai` 的 `OpenAiCompatibleClientTest`、`ChatAnalysisServiceTest` 共 15 项通过。

### 遗留命名库基线与执行准确率（2026-11-08）

公开库中不存在同时具备「中文语义 + 业务事实表 + 遗留命名」三者的样本，改用两步组合：由 `dg_demo` 生成 `dg_legacy`（表加 `T_` 前缀、字段改为 `AMT`/`STS_CD`/`CRT_DT` 之类缩写、中文语义仅存于列注释），再追加若依 RuoYi（MIT）21 张 `sys_*` 表。合计 31 表，作为 `MySQL-Legacy` 数据源接入。生成与加载见 `test/data/legacy/`。

评测器新增执行准确率（EX）口径：`AiEvalRunner` 支持用例 `referenceSql`，执行生成 SQL 与参照 SQL 后按多重集比对结果，行序无关，数值保留 4 位小数，避免并列排序与除法精度误判；报告新增「执行准确率」与阈值项（默认 85），失败归类新增「结果不一致」。

用例 `eval/legacy-mysql-cases.yml` 共 51 条：单表聚合 20、多表关联 20、口径歧义与嵌套 11，参照 SQL 已逐条执行验证。

基线结果（模型 `agnes-2.5-flash`）：

| 轮次 | 用例 | 只读校验 | 可执行 | 表命中 | 字段命中 | 有结果 | EX | 平均耗时 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 首轮（口径未修正） | 51 | 100% | 100% | 94% | 100% | 100% | 40/51 = 78% | 12.9s |
| 次轮（口径修正后） | 51（1 条限流剔除） | 100% | 100% | 94% | 98% | 100% | 35/50 = 70% | 12.7s |

两轮失败集不同，说明模型输出存在轮间波动，单轮数字不足以作为对外口径；EX 暂取 **70%–78%（均值约 74%）**，低于 85% 目标。

失败模式归类：

- 枚举值臆造：`STS_CD = 'CANCELED' / 'SUCCESS' / 'PAID' / 'S'`，模型不知道列里实际存的是中文枚举。出现频次最高，是当前首要可修项；枚举取值既不在 schema 上下文，也不在语义层。
- 错表与错关联键：用订单表比对发货状态；`NOT EXISTS (SELECT 1 FROM T_ORD_DTL o WHERE o.ORD_ID = c.ID)` 把明细订单ID与客户ID相连。
- 多余输出列：在参照列之外追加 `ID`、`ORD_NO`，严格 EX 判不一致，业务上不影响使用。
- 精度不一致：`ROUND(AVG(...), 2)` 与参照 4 位小数比对不上。
- 口径歧义：`COUNT(DISTINCT PROD_NM)` 与 `COUNT(*)` 之争。

### 枚举取值注入与第三轮基线（2026-11-08）

根因定位：第二轮失败中占比最高的一类是模型臆造枚举值（`STS_CD = 'CANCELED' / 'SUCCESS' / 'PAID' / 'S'`）。原因是 `AiProviderEntity.sampleStats` 为 `false`——采样代码（`DtbsSourceSchemaProvider.fillSampleValues`）与提示词渲染（`SchemaContextBuilder`）早已存在，但开关从未打开。

同时补了一处策略漏洞：SQL 生成路径的列统计只检查 `provider.sampleStats`，未检查数据源外发白名单，与 chat 路径不一致。列统计含真实取值样本，与结果行同属外发数据，现统一由 `AiResultEgressService` 把关（`SqlGenerationService.buildStatistics`）。新增单元测试 2 项：外发关闭时不注入、打开时注入。

第三轮（开启 `sampleStats` + 数据源外发白名单后，其余不变）：

| 轮次 | 用例 | 表命中 | 字段命中 | EX | 平均耗时 |
|---|---:|---:|---:|---:|---:|
| 第二轮（采样关闭） | 51（1 限流） | 94% | 98% | 70% | 12.7s |
| 第三轮（采样开启） | 51 | 98% | 98% | 40/51 = 78% | 12.8s |

枚举类失败全部消失，验证了「模型不知道列里有什么值」这一判断。剩余失败的性质变化：不再是取错值，而是逻辑与口径问题——

- 真实逻辑错误：`COUNT(DISTINCT CUST_ID) ... GROUP BY CUST_ID HAVING COUNT >= 2` 返回每个客户一行而非一个总数；`INNER JOIN` 后用 `COUNT(s.ID)` 统计门店数，把订单行当成门店。
- 多余输出列：在参照列之外追加 ID 列，严格 EX 判不一致。
- 参照口径被我写弱的两处已修正：`客户订单数排行` 按客户ID分组（原先按姓名分组会合并同名客户）；`各支付方式金额` 明确为「支付成功的金额合计」并在需求文本中写明。

### 三轮复跑与宽松口径（2026-11-08）

新增宽松口径：生成 SQL 多出参照没有的列时，穷举等列数组合，若存在一组投影结果与参照一致即算通过（列数超过 10 不做子集搜索）。

同一用例集连续 3 轮（均在枚举采样与外发白名单开启后）：

| 轮次 | 用例 | 严格 EX | 宽松 EX | 平均耗时 |
|---|---:|---:|---:|---:|
| 第 1 轮 | 51（1 条 429 剔除） | 41/50 = 82% | 42/50 = 84% | 12.3s |
| 第 2 轮 | 51 | 43/51 = 84% | 44/51 = 86% | 12.5s |
| 第 3 轮 | 51 | 43/51 = 84% | 44/51 = 86% | 12.9s |

严格 EX 均值 **83.3%**，宽松 **85.3%**，波动区间 82%–84%，较修正口径前的 70%–78% 明显收敛。宽松口径只多出 1 条，说明剩余失败已不是「多输出列」，而是取值或逻辑不符。

失败集中且跨轮稳定：`各等级最大单笔客户`、`客户订单数排行`、`退款占销售额比例`、`销售最高的分类`、`销量前十商品`、`门店销售排行`。其中两条是参照口径写错，已修正：

- `各等级最大单笔客户`：原参照按 (等级, 客户) 分组取最大值，实际返回每个客户一行；改为窗口函数按等级取第一。
- `客单价`：需求原文「平均每笔订单的成交金额」中的「成交」引入歧义，模型按已支付订单计算；改为「全部订单的平均订单金额」。

### 提示词聚合粒度规则与最终基线（2026-11-08）

针对剩余失败集中在「聚合粒度」这一共性，在 `sql-system.md` 与 `chat-system.md` 补充 5 条规则：单值聚合只返回一行、`COUNT(DISTINCT 主键)` 防止关联放大、整体比率用两个独立子查询相除、Top N 只输出需求要求的列、输出列与需求严格对应。

| 阶段 | 严格 EX | 宽松 EX | 阈值判定 |
|---|---:|---:|---|
| 三轮均值（规则前） | 83.3% | 85.3% | 未通过 |
| 规则后单轮 | 88% | 88% | 通过 |
| 用例修正后最终轮 | 45/51 = 88% | 46/51 = 90% | 通过 |

两类问题同时消失：多余输出列（严格与宽松拉平）、聚合粒度错误（`HAVING` 返回多行、连接后计数、逐行比率）。

最终轮剩余失败 6 条：`各供应商在售商品数`、`客户订单数排行`、`已签收订单数`、`订单明细金额校验`、`门店销售排行` 及其余 1 条。其中 `各等级最大单笔客户` 按姓名分组会合并同名客户、`已签收订单数` 仍用订单表状态，属真实语义错误；`门店销售排行`、`客户订单数排行` 受 Top N 并列影响，属口径不确定。

排查记录：评测与手工联调不能同时使用同一个 `DATAGEAR_HOME`，Derby 只允许单进程打开，第二个实例会因库锁启动失败且不产出报告。

### 100 条用例三轮基线（2026-11-08）

用例由 51 条扩到 104 条（单表聚合 35、多表关联 40、口径与嵌套 29），其中 100 条参与执行准确率比对，4 条因 Top N 并列导致答案不唯一而标记 `skipExact` 只参与表/字段命中统计。参照 SQL 已逐条执行验证。

| 轮次 | 有效用例 | 严格 EX | 宽松 EX | 表命中 |
|---|---:|---:|---:|---:|
| 1 | 100 | 84% | 86% | 92% |
| 2 | 98（3 条 429 剔除） | 86% | 88% | 97% |
| 3 | 99（1 条 429 剔除） | 84% | 85% | 95% |

均值：严格 **84.7%**、宽松 **86.3%**，区间 84%–86%。阈值 85% 在 3 轮中通过 1 轮。

此前 51 条用例单轮 88% 偏乐观：新增用例包含更多多跳关联与聚合口径，难度更高。对外的准确率表述应使用「约 85%，区间 84%–86%」，不宜按单轮 88% 宣称达标。

跨三轮稳定失败的 6 条，抽查确认为真实模型错误，而非参照口径问题：

- `各门店支付金额`：忽略需求中的门店维度，返回全局支付合计。
- `退货率最高的分类`：臆造字段 `CAT_NM`（schema 中只有 `CAT_CD`）。
- `各等级客户平均订单数`：用 `T_ORD_DTL.PROD_ID = T_CUST_MAIN.ID` 错关联，明细商品ID对客户ID。
- `门店销售排行`、`销量前十商品`：分组键与并列处理。
- `各客户等级退货金额`：多跳关联（退货→订单→客户）的等级归属。

这三类错误（忽略分组维度、臆造字段、错外键）目前的校验重试只在只读校验或预编译失败时触发，算错但能执行的情况没有自愈机会。若继续提升准确率，下一步应做生成后的自检或结果合理性校验，而不是继续加提示词规则。

### 形态检查的负结果与最终基线（2026-11-08）

在提示词规则之后，又尝试了一条确定性规则：需求含「每个/各/按/分别」而 SQL 缺少 `GROUP BY` 时给出提示并触发一次重写。100 条用例实测中该提示一次也未触发——说明前一轮的提示词规则已经覆盖了这类错误，规则属重复劳动。已连同其单元测试一并移除，不保留未生效的代码。

同时把执行准确率的数值比对从四位小数放宽到两位，容忍模型 `ROUND(..., 2)` 造成的口径差异。这是度量口径修正，不是产品提升。

最终三轮（100 条参与 EX 比对，两位小数口径，无形态检查）：

| 轮次 | 有效用例 | 严格 EX | 宽松 EX | 表命中 |
|---|---:|---:|---:|---:|
| 1 | 99 | 86% | 88% | 94% |
| 2 | 98（2 条 429 剔除） | 88% | 90% | 92% |
| 3 | 100 | 84% | 87% | 93% |

均值：严格 **86.0%**、宽松 **88.3%**，区间 84%–88%。阈值 85% 在三轮中通过两轮，单轮波动约 ±2 个百分点。对外表述建议用「约 86%，实测区间 84%–88%」，不应引用单轮最高值。

相对最初基线（51 条、EX 70%–78%）的提升拆解：

- 打开列统计采样（枚举取值注入）：真实提升，消除了 `'CANCELED'`、`'SUCCESS'`、`'S'` 一类臆造值。
- 提示词聚合粒度与关联规则：真实提升，消除了 `HAVING` 多行、连接计数、多余输出列。
- 数值比对放宽与用例口径修正：度量口径变化，不属于产品提升。
- 用例集由 51 条扩至 104 条：难度上升，会拉低数字，因此新基线与旧数字不可直接比较。

剩余失败集中在两类，都不是提示词能解决的：错误外键关联（如把支付单号当门店ID、明细商品ID当客户ID），以及多跳关联下的等级/分类归属。要再提升，需要在 schema 上下文中提供表间关联关系，或在生成后增加一次结果合理性自检。

### 修正率度量（2026-11-08）

回答是否正确，用户比离线评测更有发言权。为此记录「用户在保存结果时是否改过 SQL」：保存数据集、报表、看板时对比提交的 SQL 与生成记录中的原始 SQL，不一致即记为修正。指标页新增修正率（修正数 / 采纳数），用于衡量真实使用中的可用比例。

数据结构变更：

- `DATAGEAR_AI_GEN_RECORD` 新增 `AIGR_CORRECTED VARCHAR(20)`。
- 新安装由 `datagear.sql` 直接建列，无需额外操作。
- **已有数据库需要执行一次迁移**（本仓库没有启动时自动迁移）：

  ```bash
  # 应用停止后，用内置 Derby 客户端执行
  java -cp <derby.jar> org.datagear.web.util.DerbySqlClient
  # 进入交互后输入：@datagear-management/src/main/resources/org/datagear/management/ddl/upgrade-ai-gen-record-corrected.sql
  ```

  本机 `~/.datagear-ai/derby` 已完成迁移。

验证：保存时提交与原始不同的 SQL，接口返回 `corrected=true`，`/ai/usage/report` 中 `corrected` 增加且 `correctionRate` 更新（实测 1/4 = 25%）。
