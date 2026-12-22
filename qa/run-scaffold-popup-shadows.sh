#!/usr/bin/env bash
# SPDX-License-Identifier: MIT
# 在已有显示器的图形会话中核对真实弹层，不启动整套 Sampler。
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
for module in base plus-controls; do
    classes="$PWD/$module/target/classes"
    [[ -f "$classes/module-info.class" ]] || {
        echo "请先运行 mvn -pl styles,base,plus-controls -am compile。" >&2
        exit 2
    }
    modules+=("$classes")
done
for module in base graphics controls; do
    jar="$repo/org/openjfx/javafx-$module/$version/javafx-$module-$version-$classifier.jar"
    [[ -f "$jar" ]] || { echo "缺少 JavaFX 依赖：$jar" >&2; exit 2; }
    modules+=("$jar")
done
path="$(IFS=:; echo "${modules[*]}")"
exec java -Dprism.order=sw "-Dglass.gtk.uiScale=${PLUS_QA_SCALE:-1}" \
    --enable-native-access=javafx.graphics --module-path "$path" \
    --add-modules atlantafx.base,io.github.aevorineon.atlantafxplus.controls qa/ScaffoldPopupShadowProbe.java
