#!/usr/bin/env sh
# SPDX-License-Identifier: MIT
# 从任何目录启动脚手架。优先使用已安装的 Maven，避免额外下载 Maven 本身。
set -eu
cd "$(dirname "$0")"
if [ -n "${JAVA_HOME:-}" ]; then
    java_cmd="$JAVA_HOME/bin/java"
else
    java_cmd=java
fi
if ! "$java_cmd" -version >/dev/null 2>&1; then
    printf '%s\n' '找不到 Java。请安装 JDK 25 并设置 JAVA_HOME，或将 JDK 的 bin 加到 PATH。' >&2
    exit 1
fi
if command -v mvn >/dev/null 2>&1; then
    exec mvn -Porders javafx:run "$@"
fi
exec sh ./mvnw -Porders javafx:run "$@"
