#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
repo="${MAVEN_REPOSITORY:-$HOME/.m2/repository}"
jfx_version="${JAVAFX_VERSION:-27}"
case "$(uname -s):$(uname -m)" in
  Linux:x86_64) classifier=linux;;
  Linux:aarch64) classifier=linux-aarch64;;
  Darwin:x86_64) classifier=mac;;
  Darwin:arm64) classifier=mac-aarch64;;
  *) printf '%s\n' 'This probe launcher supports Linux and macOS.' >&2; exit 2;;
esac
fx_modules=()
for name in base graphics controls; do
  jar="$repo/org/openjfx/javafx-$name/$jfx_version/javafx-$name-$jfx_version-$classifier.jar"
  [[ -f "$jar" ]] || { echo "Run the build first; missing $jar" >&2; exit 2; }
  fx_modules+=("$jar")
done
for target in base puls-controls sampler; do
  [[ -d "$target/target/classes" ]] || { echo "Run the full reactor Maven verify first." >&2; exit 2; }
done
fx="$(IFS=:; echo "${fx_modules[*]}")"
exec java --module-path "$fx" --add-modules javafx.controls,java.desktop \
  --enable-native-access=javafx.graphics -cp base/target/classes:puls-controls/target/classes:sampler/target/classes \
  qa/PulsDataControlsProbe.java
