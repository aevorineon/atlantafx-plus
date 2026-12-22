#!/usr/bin/env bash
# SPDX-License-Identifier: MIT
set -euo pipefail
cd "$(dirname "$0")/.."
: "${PLUS_MODULE_PATH:?请将已编译 sampler 的完整运行模块路径传给 PLUS_MODULE_PATH}"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/classes" "$work/prefs"
exports=(
  --add-exports atlantafx.sampler/atlantafx.sampler.page.plus=ALL-UNNAMED
  --add-exports atlantafx.sampler/io.github.aevorineon.atlantafxplus.samples=ALL-UNNAMED
)
javac --module-path "$PLUS_MODULE_PATH" --add-modules atlantafx.sampler "${exports[@]}" \
  -d "$work/classes" qa/PlusFormsDefaultLayoutProbe.java
java --module-path "$PLUS_MODULE_PATH" --add-modules atlantafx.sampler "${exports[@]}" \
  --enable-native-access=javafx.graphics,javafx.media,javafx.web -Djavafx.enablePreview=true \
  "-Djava.util.prefs.userRoot=$work/prefs" -cp "$work/classes" PlusFormsDefaultLayoutProbe "$@"
