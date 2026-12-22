#!/usr/bin/env bash
# SPDX-License-Identifier: MIT
# 在已有显示器的 Linux/macOS 上运行 JavaFX 原生几何探针。
set -euo pipefail
cd "$(dirname "$0")/.."
repo="${MAVEN_REPOSITORY:-$HOME/.m2/repository}"
version="${JAVAFX_VERSION:-27}"
case "$(uname -s):$(uname -m)" in
    Linux:x86_64) classifier=linux ;;
    Linux:aarch64) classifier=linux-aarch64 ;;
    Darwin:x86_64) classifier=mac ;;
    Darwin:arm64) classifier=mac-aarch64 ;;
    *) echo "请在 Linux 或 macOS 运行此脚本；Windows 可直接运行 Java 探针。" >&2; exit 2 ;;
esac
modules=()
for name in base puls-controls; do
    built="$PWD/$name/target/classes"
    [[ -f "$built/module-info.class" ]] || {
        echo "请先运行 mvn -pl styles,base,puls-controls -am compile。" >&2
        exit 2
    }
    modules+=("$built")
done
for name in base graphics controls; do
    jar="$repo/org/openjfx/javafx-$name/$version/javafx-$name-$version-$classifier.jar"
    [[ -f "$jar" ]] || { echo "缺少 JavaFX 依赖：$jar" >&2; exit 2; }
    modules+=("$jar")
done
path="$(IFS=:; echo "${modules[*]}")"
exec java -Dprism.order=sw "-Dglass.gtk.uiScale=${PULS_QA_SCALE:-1}" \
    --enable-native-access=javafx.graphics --module-path "$path" \
    --add-modules atlantafx.base,io.github.aevorineon.atlantafxpuls.controls qa/ScaffoldGeometryProbe.java
