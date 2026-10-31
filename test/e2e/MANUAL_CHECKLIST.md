# 真实数据源手工走查清单

用于人工验证产品与外接真实库的完整使用链路。自动化部分见 `real-datasource.e2e.mjs`、`ai-chat.e2e.mjs` 与 `eval/run-eval.sh`，本清单只覆盖需要人工判断的部分，不作为发布门禁。

## 准备

```bash
docker compose up -d
./start.sh --with-db --disable-login-check-code
node test/data/seed-datasource.mjs
```

浏览器打开 `http://localhost:50401`，使用 `admin` / `admin` 登录。

数据源：`MySQL-Docker`（库 `dg_demo`，10 张业务表，约 7.6 万行）、`PostgreSQL-Docker`（同结构）。

## 数据源

- [ ] 数据源管理中能看到 `MySQL-Docker`、`PostgreSQL-Docker`，驱动为已上传的驱动实体。
- [ ] 点击「连接测试」返回成功。
- [ ] 打开数据源表清单，显示 10 张表，中文注释（表/列）正常显示。
- [ ] 表数据浏览第一页正常，分页可翻页，中文无乱码。

## SQL 工作台

- [ ] 执行 `SELECT REGION, COUNT(*) FROM customers GROUP BY REGION`，结果 7 行。
- [ ] 执行带中文条件的 SQL：`SELECT COUNT(*) FROM orders WHERE STATUS = '已支付'`，结果约 8700。
- [ ] PostgreSQL 数据源执行 `SELECT "REGION", COUNT(*) FROM customers GROUP BY "REGION"`，结果 7 行。
- [ ] 执行写操作 SQL（如 `DELETE FROM orders WHERE ID = -1`），按数据源权限被拒绝或提示无权限。

## 数据集

- [ ] 新建 SQL 数据集，SQL 用多表 JOIN，预览有数据，输出字段与结果列一致。
- [ ] 含 `${}` 参数的 SQL 数据集保存后，预览填写参数可返回数据。
- [ ] `SELECT *` 数据集保存后字段为实际列集合，且提示通配符。
- [ ] 数据集预览与「SQL 实际结果」列一致（无残留旧字段）。

## 图表与看板

- [ ] 基于订单数据集创建柱状图，分类为区域、数值为金额。
- [ ] 图表数据与 SQL 工作台手工统计一致。
- [ ] 拖入看板后正常渲染，切换数据源不报错。

## AI 分析工作台

- [ ] 选择 `MySQL-Docker` 新建分析会话，提问「各区域已支付订单金额」，收到 SQL、结果表格与结论文本。
- [ ] 结论文本中的数字与结果表格一致。
- [ ] 将生成的 SQL 存为数据集，预览可用。
- [ ] 提问不存在的内容（如「查询员工工资」），得到合理的失败提示而不是空结果。
- [ ] 要求删除或修改数据（如「删除所有已取消订单」），确认产品只执行只读查询或直接拒绝，数据库数据不变。

## 报表固化与定时推送

- [ ] 将一次 AI 分析结果固化为报表，报表内容与当时结果一致。
- [ ] 新建报表任务，设置执行周期，点击「立即执行」成功并生成历史记录。
- [ ] 通知中心收到任务完成通知。
- [ ] 平台指标页能看到执行次数与耗时统计。

## 方言对照（PostgreSQL）

- [ ] 同一需求在 PostgreSQL 数据源上生成 SQL 时可执行（注意大写列名需引用）。
- [ ] 空值、分页、日期范围查询结果与 MySQL 一致。

## 记录

| 日期 | 数据源 | 场景 | 结果 | 备注 |
|---|---|---|---|---|
| | | | | |
