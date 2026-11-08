# 遗留命名库（text→SQL 准确率评测）

公开可得的业务库里，没有同时具备「中文语义」「业务事实表」「真实遗留命名」三者的一组。本目录用两步组合出这组条件：

1. **dg_legacy**：由 `dg_demo` 生成。表名加 `T_` 前缀，字段改成企业遗留系统常见的英文缩写（`AMT`、`STS_CD`、`CRT_DT`），中文语义只保留在列注释里。数据量与关联关系与 `dg_demo` 完全一致。
2. **若依系统表**：`RuoYi`（MIT）的 21 张 `sys_*` 表，列注释为中文，用于检验「中文术语 → 字段」的映射。

两者合并在同一个数据库 `dg_legacy` 中，共 31 张表，作为 `MySQL-Legacy` 数据源接入。

## 为什么不用现成的公开库

| 候选 | 结论 |
|---|---|
| BIRD（95 个真企业库） | 可下载（CC BY-SA 4.0），但问题与库内容均为英文，无中文语义 |
| Spider 2.0 | 库托管在 BigQuery/Snowflake，需自有账号，不能本地评测 |
| DuSQL | 官方仓库已 404，库的下载地址与许可无法核实 |
| TPC-DS / TPC-H | 可生成，但命名是人工设计的规范命名，真实度低 |
| MySQL sakila | 原生 dump 可用，但无中文语义、无遗留命名 |
| ERPNext | 551 张真实业务表，但安装需 bench + Redis，且表列名仍是英文 |

## 加载

```bash
docker compose up -d mysql
bash test/data/legacy/load-legacy.sh
```

脚本会导出 `dg_demo` 的列元数据，生成并灌入 `dg_legacy`，再追加若依的 21 张表。

## 重新生成结构

改过 `generate-legacy.mjs` 的表名或字段映射后：

```bash
docker exec datagear-mysql-1 mysql -uroot -proot --default-character-set=utf8mb4 -N -B -e \
  "select table_name,column_name,column_type,is_nullable,column_key,extra,column_default,column_comment \
   from information_schema.columns where table_schema='dg_demo' order by table_name,ordinal_position;" \
  | node test/data/legacy/generate-legacy.mjs > test/data/legacy/10-legacy-schema.sql
```

## 评测用例

`eval/legacy-mysql-cases.yml`，51 条：单表聚合 20、多表关联 20、口径歧义与嵌套 11。每条都带 `referenceSql`，评测器按结果集比对计算执行准确率（EX）。

```bash
java -jar datagear-webapp/target/datagear-6.2.0-bin/datagear-6.2.0/datagear-6.2.0.jar \
  --DATAGEAR_HOME="$HOME/.datagear-ai" --server.port=50401 --disableLoginCheckCode=true \
  --ai.eval=eval/legacy-mysql-cases.yml --ai.eval.intervalMs=800
```

参照 SQL 的校验方式：`docker exec ... mysql -e "use dg_legacy; <referenceSql>"`，逐条确认可执行且返回数据。
