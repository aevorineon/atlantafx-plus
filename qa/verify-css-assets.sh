#!/usr/bin/env bash
# SPDX-License-Identifier: MIT
# Optional maintainer check only. The normal build does not load this script.
set -euo pipefail
cd "$(dirname "$0")/.."
compiler="${SASS_BIN:-sass}"
case "$("$compiler" --version)" in
    1.54.5|1.54.5\ *) ;;
    *) echo "Use the official Dart Sass 1.54.5 binary (set SASS_BIN)." >&2; exit 2 ;;
esac
temp="$(mktemp -d "${TMPDIR:-/tmp}/puls-css.XXXXXXXX")"
trap 'rm -rf -- "$temp"' EXIT

names=(
    primer-light primer-dark nord-light nord-dark cupertino-light cupertino-dark dracula
    scaffold-clear-day scaffold-focus-oasis scaffold-amber-review
    scaffold-midnight-blue scaffold-graphite-night scaffold-mist-blue
)
assets=(styles/dist/*.css)
test -f "${assets[0]}" && test "${#assets[@]}" -eq "${#names[@]}"
args=()
for name in "${names[@]}"; do args+=("styles/src/$name.scss:$temp/$name.css"); done
sampler=sampler/src/main/resources/atlantafx/sampler/assets/styles
args+=("$sampler/scss/index.scss:$temp/index.css")
"$compiler" --no-source-map "${args[@]}"
for name in "${names[@]}"; do cmp "$temp/$name.css" "styles/dist/$name.css"; done
cmp "$temp/index.css" "$sampler/index.css"
echo "PASS Dart Sass 1.54.5, 13 AtlantaFX themes + sampler index.css, exact bytes"
