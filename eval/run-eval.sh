#!/bin/sh
#
# AI 生成评测运行脚本。
#
# 用法：
#   eval/run-eval.sh [用例文件]
#
# 默认用例：eval/sqlite-cases.yml
# 可用环境变量：
#   APP_JAR   应用包路径，默认自动选取 datagear-webapp/target 下最新版本的应用包
#   DG_HOME   应用数据目录，默认 $HOME/.datagear-ai（需已配置数据源与模型）
#   JAVA      Java 命令，默认 java
#
# 退出码：
#   0  达到阈值
#   1  未达到阈值或执行失败
#   2  应用包不存在
#

set -e

APP_HOME=$(cd "$(dirname "$0")/.." >/dev/null; pwd)
CONFIG=${1:-"$APP_HOME/eval/sqlite-cases.yml"}
shift 2>/dev/null || true
DEFAULT_APP_JAR=$(ls -1 "$APP_HOME"/datagear-webapp/target/datagear-*-bin/datagear-*/datagear-*.jar 2>/dev/null | sort -V | tail -1 || true)
APP_JAR=${APP_JAR:-"$DEFAULT_APP_JAR"}
DG_HOME=${DG_HOME:-"$HOME/.datagear-ai"}
JAVA_BIN=${JAVA:-java}

if [ ! -f "$APP_JAR" ]; then
	echo "[eval] 应用包不存在：$APP_JAR" >&2
	echo "[eval] 先执行：mvn -DskipTests package" >&2
	exit 2
fi

if [ ! -f "$CONFIG" ]; then
	echo "[eval] 用例文件不存在：$CONFIG" >&2
	exit 1
fi

mkdir -p "$DG_HOME" "$APP_HOME/eval/report"

echo "[eval] 用例：$CONFIG"
echo "[eval] 数据目录：$DG_HOME"

cd "$APP_HOME"

exec "$JAVA_BIN" -jar "$APP_JAR" \
	--DATAGEAR_HOME="$DG_HOME" \
	--server.port=0 \
	--ai.eval="$CONFIG" \
	"$@"
