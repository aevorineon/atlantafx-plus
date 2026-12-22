#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

case "${1:-}" in
    ""|--palette-only) ;;
    *) echo "Usage: $0 [--palette-only]" >&2; exit 2 ;;
esac

repo="${MAVEN_REPOSITORY:-$HOME/.m2/repository}"
version="${JAVAFX_VERSION:-27}"
case "$(uname -s):$(uname -m)" in
    Linux:x86_64) classifier=linux ;;
    Linux:aarch64) classifier=linux-aarch64 ;;
    Darwin:x86_64) classifier=mac ;;
    Darwin:arm64) classifier=mac-aarch64 ;;
    *) echo "Linux/macOS Bash required; run the Java sources directly on Windows." >&2; exit 2 ;;
esac
[[ -f base/target/classes/atlantafx/base/theme/scaffold-mist-blue.css ]] || {
    echo "Build styles,base before running either probe." >&2
    exit 2
}

base="${PWD}/base/target/classes"
fx=()
for module in base graphics controls; do
    jar="$repo/org/openjfx/javafx-$module/$version/javafx-$module-$version-$classifier.jar"
    [[ -f "$jar" ]] || { echo "Missing $jar" >&2; exit 2; }
    fx+=("$jar")
done
fx_path="$(IFS=:; echo "${fx[*]}")"

java -Dprism.order=sw --enable-native-access=javafx.graphics \
    --module-path "$base:$fx_path" --add-modules atlantafx.base,javafx.controls \
    qa/ScaffoldPaletteProbe.java

[[ "${1:-}" == --palette-only ]] && exit 0
[[ -d sampler/target/dependencies && -d sampler/target/platform-modules ]] || {
    echo "Package styles,sampler reactor before running the chooser probe." >&2
    exit 2
}
jars=()
for jar in sampler/target/platform-modules/*-"$classifier".jar; do
    [[ -f "$jar" ]] || continue
    # JDK 25 already provides this module; OpenJFX includes an optional stub.
    [[ "${jar##*/}" == jdk-jsobject-* ]] && continue
    jars+=("$jar")
done
[[ "${#jars[@]}" -ge 3 ]] || { echo "Packaged JavaFX modules are missing." >&2; exit 2; }
platform_path="$(IFS=:; echo "${jars[*]}")"

java -Dprism.order=sw -Djavafx.enablePreview=true --enable-native-access=javafx.graphics,javafx.media,javafx.web \
    --module-path "$platform_path" --add-modules ALL-MODULE-PATH \
    --class-path 'sampler/target/dependencies/*' qa/ScaffoldThemeChooserProbe.java
