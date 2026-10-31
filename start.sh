#!/bin/sh
#
# DataGear AI 启动脚本。
#
# 自动检测并准备：JDK 17、Maven、应用包，然后启动应用。
# 用法：
#   ./start.sh [--port 50401] [--home ~/.datagear-ai] [--jdk-home DIR]
#              [--with-db] [--with-mysql] [--disable-login-check-code]
#              [--build] [--offline]
#

set -e

APP_HOME=$(cd "$(dirname "$0")" >/dev/null; pwd)
RUNTIME_DIR="$APP_HOME/.runtime"
DG_HOME="$HOME/.datagear-ai"
PORT=50401
JDK_HOME_OPT=""
WITH_DB=0
WITH_MYSQL=0
DISABLE_LOGIN_CHECK_CODE=0
FORCE_BUILD=0
OFFLINE=0

while [ $# -gt 0 ]; do
	case "$1" in
		--port) PORT="$2"; shift 2 ;;
		--home) DG_HOME="$2"; shift 2 ;;
		--jdk-home) JDK_HOME_OPT="$2"; shift 2 ;;
		--with-db) WITH_DB=1; shift ;;
		--with-mysql) WITH_MYSQL=1; shift ;;
		--disable-login-check-code) DISABLE_LOGIN_CHECK_CODE=1; shift ;;
		--build) FORCE_BUILD=1; shift ;;
		--offline) OFFLINE=1; shift ;;
		-h|--help)
			echo "usage: ./start.sh [--port PORT] [--home DIR] [--jdk-home DIR] [--with-db] [--with-mysql] [--disable-login-check-code] [--build] [--offline]"
			exit 0 ;;
		*) echo "unknown option: $1"; exit 1 ;;
	esac
done

mkdir -p "$DG_HOME" "$DG_HOME/logs"
LOG_FILE="$DG_HOME/logs/start.log"
PID_FILE="$DG_HOME/datagear.pid"

echo "[start] DataGear AI"
echo "[start] app home : $APP_HOME"
echo "[start] data home: $DG_HOME"
echo "[start] port     : $PORT"

#--------------------------------------------------------------- JDK

java_major() {
	"$1" -version 2>&1 | head -1 | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p'
}

find_jdk() {
	if [ -n "$JDK_HOME_OPT" ] && [ -x "$JDK_HOME_OPT/bin/java" ]; then
		echo "$JDK_HOME_OPT"; return 0
	fi

	for home in "$RUNTIME_DIR/jdk-17" "$JAVA_HOME"; do
		if [ -n "$home" ] && [ -x "$home/bin/java" ]; then
			major=$(java_major "$home/bin/java")
			if [ -n "$major" ] && [ "$major" -ge 17 ] && [ "$major" -le 21 ]; then
				echo "$home"; return 0
			fi
		fi
	done

	if command -v java >/dev/null 2>&1; then
		major=$(java_major java)
		if [ -n "$major" ] && [ "$major" -ge 17 ] && [ "$major" -le 21 ]; then
			echo "system"; return 0
		fi
	fi

	return 1
}

download() {
	url="$1"; output="$2"
	if command -v curl >/dev/null 2>&1; then
		curl -fsSL --http1.1 --retry 3 --retry-delay 2 "$url" -o "$output"
	elif command -v wget >/dev/null 2>&1; then
		wget -q --tries=3 "$url" -O "$output"
	else
		echo "[start] 需要 curl 或 wget 才能下载依赖"; exit 1
	fi
}

install_jdk() {
	if [ "$OFFLINE" -eq 1 ]; then
		echo "[start] 未找到 JDK 17，且处于离线模式。请用 --jdk-home 指定 JDK 17 目录"; exit 1
	fi

	os=$(uname -s)
	arch=$(uname -m)

	case "$os" in
		Darwin) os_name="mac" ;;
		Linux) os_name="linux" ;;
		*) echo "[start] 不支持的系统：$os"; exit 1 ;;
	esac

	case "$arch" in
		arm64|aarch64) os_arch="aarch64" ;;
		x86_64|amd64) os_arch="x64" ;;
		*) echo "[start] 不支持的架构：$arch"; exit 1 ;;
	esac

	url="https://api.adoptium.net/v3/binary/latest/17/ga/$os_name/$os_arch/jdk/hotspot/normal/eclipse"
	archive="$RUNTIME_DIR/jdk17.tar.gz"
	mirror_base="https://mirrors.tuna.tsinghua.edu.cn/Adoptium/17/jdk/$os_arch/$os_name"

	echo "[start] 未找到 JDK 17，正在下载 Temurin 17（约 180MB）..."
	mkdir -p "$RUNTIME_DIR"

	if ! curl -fsSL --http1.1 --connect-timeout 8 --retry 1 "$url" -o "$archive" 2>/dev/null; then
		echo "[start] 官方源不可用，改用清华镜像..."
		curl -fsSL --http1.1 --connect-timeout 8 --max-time 60 "$mirror_base/" -o "$RUNTIME_DIR/jdk-index.html"

		file=$(grep -o "OpenJDK17U-jdk_${os_arch}_${os_name}_hotspot_[0-9._]*tar.gz" \
			"$RUNTIME_DIR/jdk-index.html" | sort -u | tail -1)
		rm -f "$RUNTIME_DIR/jdk-index.html"

		if [ -z "$file" ]; then
			echo "[start] 未找到可用的 JDK 下载地址"; exit 1
		fi

		download "$mirror_base/$file" "$archive"
	fi

	mkdir -p "$RUNTIME_DIR/jdk-tmp"
	tar -xzf "$archive" -C "$RUNTIME_DIR/jdk-tmp"

	java_bin=$(find "$RUNTIME_DIR/jdk-tmp" -maxdepth 5 -type f -name java -path "*/bin/java" | head -1)

	if [ -z "$java_bin" ]; then
		echo "[start] JDK 解压失败"; exit 1
	fi

	extracted=$(dirname "$(dirname "$java_bin")")

	rm -rf "$RUNTIME_DIR/jdk-17"
	mv "$extracted" "$RUNTIME_DIR/jdk-17"
	rm -rf "$RUNTIME_DIR/jdk-tmp" "$archive"

	echo "[start] JDK 已安装到 $RUNTIME_DIR/jdk-17"
}

JDK_HOME=$(find_jdk || true)

if [ -z "$JDK_HOME" ]; then
	install_jdk
	JDK_HOME="$RUNTIME_DIR/jdk-17"
fi

if [ "$JDK_HOME" = "system" ]; then
	JAVA_CMD="java"
	export JAVA_HOME="${JAVA_HOME:-}"
else
	JAVA_CMD="$JDK_HOME/bin/java"
	export JAVA_HOME="$JDK_HOME"
fi

echo "[start] java     : $($JAVA_CMD -version 2>&1 | head -1)"

#--------------------------------------------------------------- Maven

find_mvn() {
	if command -v mvn >/dev/null 2>&1; then
		command -v mvn; return 0
	fi

	for path in "$RUNTIME_DIR/maven/bin/mvn" \
		"/Applications/IntelliJ IDEA.app/Contents/plugins/maven/lib/maven3/bin/mvn"; do
		if [ -x "$path" ]; then
			echo "$path"; return 0
		fi
	done

	return 1
}

install_maven() {
	if [ "$OFFLINE" -eq 1 ]; then
		echo "[start] 未找到 Maven，且处于离线模式。请先安装 Maven 或放置应用包"; exit 1
	fi

	version="3.9.9"
	for base in "https://dlcdn.apache.org/maven/maven-3/$version/binaries" \
		"https://archive.apache.org/dist/maven/maven-3/$version/binaries"; do
		url="$base/apache-maven-$version-bin.tar.gz"
		echo "[start] 正在下载 Maven $version..."
		mkdir -p "$RUNTIME_DIR"
		if download "$url" "$RUNTIME_DIR/maven.tar.gz" 2>/dev/null; then
			break
		fi
	done

	if [ ! -f "$RUNTIME_DIR/maven.tar.gz" ]; then
		echo "[start] Maven 下载失败"; exit 1
	fi

	tar -xzf "$RUNTIME_DIR/maven.tar.gz" -C "$RUNTIME_DIR"
	rm -rf "$RUNTIME_DIR/maven"
	mv "$RUNTIME_DIR/apache-maven-$version" "$RUNTIME_DIR/maven"
	rm -f "$RUNTIME_DIR/maven.tar.gz"
}

JAR_PATH=$(ls -1 "$APP_HOME"/datagear-webapp/target/datagear-*-bin/datagear-*/datagear-*.jar 2>/dev/null | sort -V | tail -1)

if [ "$FORCE_BUILD" -eq 1 ] || [ -z "$JAR_PATH" ] || [ ! -f "$JAR_PATH" ]; then
	MVN_CMD=$(find_mvn || true)

	if [ -z "$MVN_CMD" ]; then
		install_maven
		MVN_CMD="$RUNTIME_DIR/maven/bin/mvn"
	fi

	echo "[start] 正在构建应用..."
	cd "$APP_HOME"
	if [ -z "$JAVA_HOME" ]; then
		JAVA_HOME="$("$JAVA_CMD" -XshowSettings:properties -version 2>&1 | sed -n 's/.*java.home = //p' | head -1)"
		export JAVA_HOME
	fi
	"$MVN_CMD" -q -DskipTests package
	cd - >/dev/null

	JAR_PATH=$(ls -1 "$APP_HOME"/datagear-webapp/target/datagear-*-bin/datagear-*/datagear-*.jar 2>/dev/null | sort -V | tail -1)
fi

if [ ! -f "$JAR_PATH" ]; then
	echo "[start] 应用包不存在：$JAR_PATH"; exit 1
fi

#--------------------------------------------------------------- 测试数据库（可选）

if [ "$WITH_DB" -eq 1 ]; then
	if ! command -v docker >/dev/null 2>&1; then
		echo "[start] 未检测到 docker，跳过测试数据库"
	elif ! docker compose version >/dev/null 2>&1; then
		echo "[start] 未检测到 docker compose，跳过测试数据库"
	else
		echo "[start] 启动测试数据库（MySQL + PostgreSQL）..."
		docker compose -f "$APP_HOME/docker-compose.yml" --project-directory "$APP_HOME" up -d

		i=0
		while [ $i -lt 60 ]; do
			healthy=$(docker compose -f "$APP_HOME/docker-compose.yml" --project-directory "$APP_HOME" \
				ps --format '{{.Health}}' 2>/dev/null | grep -c '^healthy$' || true)
			if [ "$healthy" -ge 2 ]; then
				echo "[start] 测试数据库已就绪"
				break
			fi
			sleep 3
			i=$((i + 1))
		done

		if [ "$i" -ge 60 ]; then
			echo "[start] 测试数据库未在 3 分钟内就绪，请执行 docker compose logs 查看"
		fi
	fi
elif [ "$WITH_MYSQL" -eq 1 ]; then
	if ! command -v docker >/dev/null 2>&1; then
		echo "[start] 未检测到 docker，跳过 MySQL"
	elif docker ps -a --format '{{.Names}}' | grep -q '^dg-mysql$'; then
		docker start dg-mysql >/dev/null 2>&1 && echo "[start] 已启动 MySQL 容器 dg-mysql"
	else
		docker run -d --name dg-mysql -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=dg_demo \
			-p 3306:3306 mysql:8.0 >/dev/null && echo "[start] 已创建并启动 MySQL 容器 dg-mysql"
	fi
fi

#--------------------------------------------------------------- 启动

if [ -f "$PID_FILE" ]; then
	OLD_PID=$(cat "$PID_FILE" 2>/dev/null || true)
	if [ -n "$OLD_PID" ] && kill -0 "$OLD_PID" 2>/dev/null; then
		echo "[start] 应用已在运行，PID=$OLD_PID"
		echo "[start] 地址：http://localhost:$PORT"
		exit 0
	fi
	rm -f "$PID_FILE"
fi

echo "[start] 正在启动..."
EXTRA_ARGS=""
if [ "$DISABLE_LOGIN_CHECK_CODE" -eq 1 ]; then
	EXTRA_ARGS="--disableLoginCheckCode=true"
fi

nohup "$JAVA_CMD" -jar "$JAR_PATH" --DATAGEAR_HOME="$DG_HOME" --server.port="$PORT" $EXTRA_ARGS \
	>"$LOG_FILE" 2>&1 &
APP_PID=$!
echo "$APP_PID" > "$PID_FILE"

i=0
while [ $i -lt 60 ]; do
	if command -v nc >/dev/null 2>&1; then
		if nc -z 127.0.0.1 "$PORT" >/dev/null 2>&1; then
			break
		fi
	else
		sleep 2
		break
	fi
	sleep 2
	i=$((i + 1))
done

if kill -0 "$APP_PID" 2>/dev/null; then
	echo "[start] 启动成功，PID=$APP_PID"
	echo "[start] 地址：http://localhost:$PORT"
	echo "[start] 日志：$LOG_FILE"
	echo "[start] 停止：./end.sh"
else
	echo "[start] 启动失败，请查看日志：$LOG_FILE"
	tail -20 "$LOG_FILE" 2>/dev/null || true
	exit 1
fi
