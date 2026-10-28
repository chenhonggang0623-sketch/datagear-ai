<p align="center">
	<a href="http://www.datagear.tech"><img src="datagear-web/src/main/resources/org/datagear/web/static/theme/blue/image/logo.png" alt="DataGear" /></a>
</p>
<h1 align="center">
	数据可视化分析平台
</h1>
<h2 align="center">
	自由制作任何数据看板
</h2>

# 简介

DataGear是一款开源免费的数据可视化分析平台，自由制作任何数据看板，支持接入SQL、CSV、Excel、HTTP接口、JSON等多种数据源。

系统主要功能包括：数据源管理、SQL工作台、数据导入/导出、项目管理、数据集管理、图表管理、看板管理、用户管理、角色管理、数据源驱动管理、图表插件管理等。

## AI 功能（本仓库新增）

在原有 BI 能力之上增加四块 AI 能力，全部可离线私有化部署：

- **AI 生成报表 SQL**：在数据集 SQL 编辑器中选择数据源、填写需求，自动选表并生成只读 SQL
- **AI 生成看板**：根据需求生成 SQL 与图表布局，预览确认后保存
- **AI 语义层**：为数据源维护表/字段别名、同义词、业务术语与问题-SQL 示例，提升生成准确率
- **AI 文件建模**：上传 CSV/Excel，自动推断类型、建表导入、创建数据集并生成语义草稿

模型支持任意 OpenAI 兼容接口（OpenAI、DeepSeek、通义、vLLM、Ollama 等），由管理员在页面配置。默认不发送任何业务数据行。

启动方式：

```bash
./start.sh      # 自动准备 JDK/Maven/应用包并启动
./end.sh        # 停止
```

详细说明见 [docs/AI使用说明.md](docs/AI使用说明.md)。

### 版本与升级

- 本仓库版本号为 `6.2.0`，AI 相关表结构位于 `datagear.sql` 的 `6.2.0` 版本块内，启动时由 `DbVersionManager` 自动创建。
- 从 `6.1.0` 手工执行过 AI 建表 SQL 的实例可直接升级：`6.2.0` 块的建表语句带 `/*silent*/` 标记，重复建表只记录告警，不中断启动。
- 定时报表任务通过数据库抢占（`AIRT_CLAIM_TIME`，默认占用 30 分钟，`ai.report.claimExpireMinutes` 可调）避免多实例重复执行；用户级并发限制仍为进程内实现。
- 系统库仍只支持内置 Derby。MySQL/PostgreSQL 可作为**数据源**接入，但不能作为系统库：`datagear.sql` 含 Derby 专用语法（`CREATE FUNCTION ... STYLE JAVA`），且 MySQL 8 默认 `utf8mb4` 下上游 `DATAGEAR_DATA_SET_HTTP` 的 `VARCHAR(10000)` 会超出 65535 行宽限制。
- AI 分析连接以只读方式执行 SQL，并受数据源表级权限与只读校验双重限制；外发结果行与列统计共用数据源级白名单开关。
- 离线环境使用 `./start.sh --offline --jdk-home <JDK17目录>`，脚本不会联网下载。

## [DataGear 6.1.0 已发布，欢迎官网下载使用！](http://www.datagear.tech)

## [DataGear企业版 1.5.0 正式发布，欢迎试用！](http://www.datagear.tech/pro/)

# 特点

- 安全稳定
<br>
数年持续开发迭代，稳定运行数千小时无异常，功能流畅不卡顿
<br>
私有化部署，单体应用，轻量架构，安装简单，运行环境和数据全掌控
<br>
基于角色的权限控制策略，数据默认私有，可分享共用，保护数据安全
<br>
越权访问校验、SQL防注入、数据源防护、敏感信息加密存储、日志脱敏处理

- 功能丰富
<br>
数据源管理支持数据增删改查、导入导出、SQL工作台
<br>
数据集支持SQL/HTTP/CSV/Excel/JSON/文件，支持定义参数和参数化语法
<br>
图表支持在一个内绑定多个不同来源的数据集，内置70+开箱即用的常用图表
<br>
数据看板支持导入HTML模板、可视/源码编辑模式、手机/平板/桌面/大屏多端响应式布局、分享密码、iframe嵌入
<br>
用户管理、角色管理、数据源驱动管理、图表插件管理等功能

- 易于扩展
<br>
支持运行时添加数据源驱动，接入任何提供JDBC驱动库的数据库，包括但不限于MySQL、PostgreSQL、Oracle、SQL Server、Elasticsearch、ClickHouse， 以及OceanBase、TiDB、人大金仓、达梦等众多国产数据库
<br>
支持编写和上传自定义图表插件，扩展系统图表类型，也支持重写和扩展内置图表插件、自定义图表选项，个性化图表展示效果

- 自由制作
<br>
数据看板采用原生的HTML网页作为模板，支持导入任意HTML/JavaScript/CSS，支持可视化设计，同时支持自由编辑源码
<br>
支持引入Vue、React、Bootstrap、Tailwind CSS等web前端框架，制作具有丰富交互效果、多端适配的数据看板
<br>
内置丰富的数据看板API，可制作图表联动、数据钻取、异步加载、交互表单等个性化数据看板

# 功能

![screenshot/architecture.png](screenshot/architecture.png)

# 官网

[http://www.datagear.tech](http://www.datagear.tech)

# 界面

数据源管理

![screenshot/datasource-manage.png](screenshot/datasource-manage.png)

SQL数据集

![screenshot/add-sql-dataset.png](screenshot/add-sql-dataset.png)

看板编辑

![screenshot/dashboard-visual-mode.gif](screenshot/dashboard-visual-mode.gif)

看板展示

![screenshot/template-006-dg.png](screenshot/template-006-dg.png)

看板展示-图表联动

![screenshot/dashboard-map-chart-link.gif](screenshot/dashboard-map-chart-link.gif)

看板展示-实时图表

![screenshot/dashboard-time-series-chart.gif](screenshot/dashboard-time-series-chart.gif)

看板展示-钻取

![screenshot/dashboard-map-chart-hierarchy.gif](screenshot/dashboard-map-chart-hierarchy.gif)

看板展示-表单

![screenshot/dashboard-form.gif](screenshot/dashboard-form.gif)

看板展示-联动异步加载图表

![screenshot/dashboard-link-load-chart.gif](screenshot/dashboard-link-load-chart.gif)


# 技术栈（前后端一体）

- 后端
  <br>
  Spring Boot、Mybatis、Freemarker、Derby、Jackson、Caffeine、Spring Security

- 前端
  <br>
  jQuery、Vue3、PrimeVue、CodeMirror、ECharts、DataTables

# 模块介绍

- datagear-analysis
  <br>数据分析底层模块，定义数据集、图表、看板API

- datagear-connection
  <br>数据库连接支持模块，定义可从指定目录加载JDBC驱动、新建连接的API

- datagear-dataexchange
  <br>数据导入/导出底层模块，定义导入/导出指定数据源数据的API

- datagear-management
  <br>系统业务服务模块，定义数据源、数据分析等功能的服务层API

- datagear-meta
  <br>数据源元信息底层模块，定义解析指定数据源表结构的API

- datagear-persistence
  <br>数据源数据管理底层模块，定义读取、编辑、查询数据源表数据的API

- datagear-util
  <br>系统常用工具集模块

- datagear-web
  <br>系统web模块，定义web控制器、操作页面

- datagear-webapp
  <br>系统web应用模块，定义程序启动类

# 依赖

	Java 8+
	Servlet 3.1+

# 编译

## 准备单元测试环境

1. 安装`MySQL-8.0`数据库，并将`root`用户的密码设置为：`root`（或者修改`test/config/test.properties`配置）

2. 新建测试数据库，名称取为：`dg_test`

3. 使用`test/sql/test-mysql.sql`脚本初始化`dg_test`库

## 执行编译命令

	mvn clean package

或者，也可不准备单元测试环境，直接执行如下编译命令：

	mvn clean package -DskipTests

编译完成后，将在`datagear-webapp/target/datagear-[version]-packages/`内生成程序包。

# 调试
	
1. 将`datagear`以maven工程导入至IDE工具

2. 以调试模式运行`datagear-webapp`模块的启动类`org.datagear.webapp.DataGearApplication`

3. 打开浏览器，输入：`http://localhost:50401`
	
## 调试注意

在调试开发分支前（`dev-*`），建议先备份DataGear工作目录（`[用户主目录]/.datagear`），
因为开发分支程序启动时会修改DataGear工作目录，可能会导致先前使用的正式版程序、以及后续发布的正式版程序无法正常启动。

系统启动时会根据当前版本号自动升级内置数据库（Derby数据库，位于`[用户主目录]/.datagear/derby`目录下），且成功后下次启动时不再自动执行，如果调试时遇到数据库异常，需要查看

	datagear-management/src/main/resources/org/datagear/management/ddl/datagear.sql

文件，从中查找需要更新的SQL语句，手动执行。

然后，手动执行下面更新系统版本号的SQL语句：

	UPDATE DATAGEAR_VERSION SET VERSION_VALUE='当前版本号'
	
例如，对于`4.6.0`版本，应执行：

	UPDATE DATAGEAR_VERSION SET VERSION_VALUE='4.6.0'

系统自带了一个可用于为内置数据库执行SQL语句的简单工具类`org.datagear.web.util.DerbySqlClient`，可以在IDE中直接运行。注意：运行前需要先停止DataGear程序。

# 版权和许可

Copyright 2018-2026 datagear.tech

DataGear is free software: you can redistribute it and/or modify it under the terms of
the GNU Lesser General Public License as published by the Free Software Foundation,
either version 3 of the License, or (at your option) any later version.

DataGear is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
See the GNU Lesser General Public License for more details.

You should have received a copy of the GNU Lesser General Public License along with DataGear.
If not, see <https://www.gnu.org/licenses/>.
