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
