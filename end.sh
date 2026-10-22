#!/bin/sh
#
# DataGear AI 停止脚本。
#
# 用法：
#   ./end.sh [--home ~/.datagear-ai] [--port 50401]
#

set -e

DG_HOME="$HOME/.datagear-ai"
PORT=50401

while [ $# -gt 0 ]; do
	case "$1" in
		--home) DG_HOME="$2"; shift 2 ;;
		--port) PORT="$2"; shift 2 ;;
		-h|--help)
			echo "usage: ./end.sh [--home DIR] [--port PORT]"
			exit 0 ;;
		*) echo "unknown option: $1"; exit 1 ;;
	esac
done

PID_FILE="$DG_HOME/datagear.pid"
PID=""

if [ -f "$PID_FILE" ]; then
	PID=$(cat "$PID_FILE" 2>/dev/null || true)
fi

if [ -z "$PID" ] || ! kill -0 "$PID" 2>/dev/null; then
	if command -v lsof >/dev/null 2>&1; then
		PID=$(lsof -ti "tcp:$PORT" 2>/dev/null | head -1 || true)
	fi
fi

if [ -z "$PID" ] || ! kill -0 "$PID" 2>/dev/null; then
	echo "[end] 应用未在运行"
	rm -f "$PID_FILE"
	exit 0
fi

echo "[end] 正在停止，PID=$PID"
kill "$PID" 2>/dev/null || true

i=0
while [ $i -lt 15 ]; do
	if ! kill -0 "$PID" 2>/dev/null; then
		break
	fi
	sleep 1
	i=$((i + 1))
done

if kill -0 "$PID" 2>/dev/null; then
	echo "[end] 进程未退出，强制结束"
	kill -9 "$PID" 2>/dev/null || true
	sleep 1
fi

rm -f "$PID_FILE"
echo "[end] 已停止"
