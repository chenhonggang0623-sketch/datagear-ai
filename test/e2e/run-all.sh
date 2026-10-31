#!/bin/sh
#
# 真实数据源 E2E 汇总脚本。
#
# 前置条件：
#   docker compose up -d
#   ./start.sh --with-db --disable-login-check-code
#   node test/data/seed-datasource.mjs
#
# 依次验证 MySQL 与 PostgreSQL 数据源，任一用例失败即退出非零。
# AI 评测单独执行：eval/run-eval.sh eval/generated/retail-mysql-cases.yml（需先停止应用）。
#
# 用法：
#   test/e2e/run-all.sh

set -e

APP_HOME=$(cd "$(dirname "$0")/../.." >/dev/null; pwd)
BASE_URL=${BASE_URL:-http://localhost:50401}
MYSQL_TITLE=${MYSQL_TITLE:-MySQL-Docker}
POSTGRESQL_TITLE=${POSTGRESQL_TITLE:-PostgreSQL-Docker}
MYSQL_TABLE_FIELDS=${MYSQL_TABLE_FIELDS:-ID,NAME,REGION,LEVEL,CITY,PHONE,CREATED_AT}

cd "$APP_HOME"

MYSQL_ID=${DG_DATASOURCE_ID:-$(node -e "try{console.log(JSON.parse(require('fs').readFileSync('test/data/.datasources.json','utf8')).mysql.id)}catch(e){}")}

if [ -z "$MYSQL_ID" ]; then
	echo "[e2e] 未找到 MySQL 数据源 ID，请先执行 node test/data/seed-datasource.mjs" >&2
	exit 1
fi

echo "[e2e] MySQL：表选择、预览、数据集"
DG_DATASOURCE_TITLE="$MYSQL_TITLE" node test/e2e/real-datasource.e2e.mjs

echo "[e2e] MySQL：数据集字段同步"
DG_DATASOURCE_ID="$MYSQL_ID" DG_TABLE=customers DG_STAR_FIELDS="$MYSQL_TABLE_FIELDS" \
	node test/e2e/dataset-fields.e2e.mjs

echo "[e2e] PostgreSQL：表选择、预览、数据集"
DG_DATASOURCE_TITLE="$POSTGRESQL_TITLE" node test/e2e/real-datasource.e2e.mjs

echo "[e2e] AI 分析工作台（MySQL）"
DG_DATASOURCE_ID="$MYSQL_ID" DG_QUESTION="${DG_QUESTION:-统计各区域已支付订单金额}" \
	node test/e2e/ai-chat.e2e.mjs

echo "[e2e] 全部通过"
