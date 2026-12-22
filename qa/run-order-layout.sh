#!/usr/bin/env bash
# SPDX-License-Identifier: MIT
set -euo pipefail
cd "$(dirname "$0")/.."
repo="${MAVEN_REPOSITORY:-$HOME/.m2/repository}"
jfx_version="${JAVAFX_VERSION:-27}"
case "$(uname -s):$(uname -m)" in
    Linux:x86_64) classifier=linux;;
    Linux:aarch64) classifier=linux-aarch64;;
    Darwin:x86_64) classifier=mac;;
    Darwin:arm64) classifier=mac-aarch64;;
    *) printf '%s\n' 'This GUI probe supports Linux and macOS.' >&2; exit 2;;
esac
fx_modules=()
for name in base graphics controls; do
    jar="$repo/org/openjfx/javafx-$name/$jfx_version/javafx-$name-$jfx_version-$classifier.jar"
    [[ -f "$jar" ]] || { echo "Run mvn -Porders -DskipTests compile first; missing $jar" >&2; exit 2; }
    fx_modules+=("$jar")
done
for mod in base puls-controls spins order-management; do
    [[ -d "$mod/target/classes" ]] || { echo "Run mvn -Porders -DskipTests compile first." >&2; exit 2; }
done
fx="$(IFS=:; echo "${fx_modules[*]}")"
cp=base/target/classes:puls-controls/target/classes:spins/target/classes:order-management/target/classes
options=()
if [[ -n "${PULS_QA_SCREENS:-}" ]]; then options+=("-Dpuls.qa.screens=$PULS_QA_SCREENS"); fi
exec java "${options[@]}" --module-path "$fx" --add-modules javafx.controls,java.desktop \
    --enable-native-access=javafx.graphics -cp "$cp" qa/OrderScaffoldLayoutProbe.java
