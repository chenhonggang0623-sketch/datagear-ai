#!/usr/bin/env bash
#
# 把「遗留命名库」装入本地 MySQL 容器，用于 text→SQL 准确率评测。
#
# 做什么：
# 1. 由 dg_demo 生成 dg_legacy：表名加 T_ 前缀、字段改成英文缩写，保留中文列注释。
# 2. 追加若依（RuoYi，MIT）的 21 张系统表，提供真实的「中文列注释 + 中文业务术语」样本。
#
# 前置条件：
#   docker compose up -d mysql        # dg_demo 已初始化（含 10 张零售表）
#
# 用法：
#   bash test/data/legacy/load-legacy.sh
#
# 环境变量：
#   MYSQL_CONTAINER   默认 datagear-mysql-1

set -euo pipefail

CONTAINER="${MYSQL_CONTAINER:-datagear-mysql-1}"
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
RUOYI_COMMIT="9cd770d2ac839999d6a425f70f3bd2cf3a0ee5cd"
RUOYI_URL="https://raw.githubusercontent.com/yangzongzhuan/RuoYi/${RUOYI_COMMIT}/sql/ry_20260319.sql"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

echo "[legacy] 导出 dg_demo 列元数据"
docker exec "$CONTAINER" mysql -uroot -proot --default-character-set=utf8mb4 -N -B -e \
	"select table_name,column_name,column_type,is_nullable,column_key,extra,column_default,column_comment \
	 from information_schema.columns where table_schema='dg_demo' order by table_name,ordinal_position;" \
	> "$TMP_DIR/cols.tsv"

echo "[legacy] 生成 dg_legacy 结构"
node "$HERE/generate-legacy.mjs" < "$TMP_DIR/cols.tsv" > "$TMP_DIR/10-legacy-schema.sql"

echo "[legacy] 灌入 dg_legacy"
docker exec -i "$CONTAINER" mysql -uroot -proot --default-character-set=utf8mb4 < "$TMP_DIR/10-legacy-schema.sql"

echo "[legacy] 下载若依表结构（$RUOYI_COMMIT）"
curl -sSL "$RUOYI_URL" -o "$TMP_DIR/ruoyi.sql"

echo "[legacy] 灌入若依 21 张表"
docker exec -i "$CONTAINER" mysql -uroot -proot --default-character-set=utf8mb4 dg_legacy < "$TMP_DIR/ruoyi.sql"

echo "[legacy] 完成，表数量："
docker exec "$CONTAINER" mysql -uroot -proot -N -e \
	"select count(*) from information_schema.tables where table_schema='dg_legacy';"
