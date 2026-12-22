#!/usr/bin/env bash
# 独立实窗验收：先在源码根运行 mvn javafx:run 并关闭正式窗口。
# 参数为采样器实际运行时第三方模块路径，可从 Maven -X 启动日志的 --module-path 读取。
# 如果提供路径包含 reactor 的 target/classes，可以直接使用，不必重复拼装。
set -euo pipefail
cd "$(dirname "$0")/.."
paths=${1:-${PULS_QA_MODULE_PATH:-}}
if [[ -z "$paths" ]]; then
  echo '请传入采样器的运行时 module path（从 Maven 详细启动日志的 --module-path 读取）。' >&2
  exit 2
fi
if [[ "$paths" != *sampler/target/classes* && "$paths" != *'sampler\target\classes'* ]]; then
  reactor=base/target/classes:decorations/target/classes:spins/target/classes:puls-controls/target/classes:sampler/target/classes
  paths="$reactor:$paths"
fi
width=${PULS_QA_WIDTH:-1280}
screens=${PULS_QA_SCREENS:-target/puls-native-layout}
mkdir -p "$screens"
exec java --module-path "$paths" --add-modules atlantafx.sampler \
  --add-exports atlantafx.sampler/atlantafx.sampler.page.puls=ALL-UNNAMED \
  --add-exports atlantafx.sampler/io.github.aevorineon.atlantafxpuls.samples=ALL-UNNAMED \
  --enable-native-access=javafx.graphics,javafx.media,javafx.web \
  -Djavafx.enablePreview=true -Dpuls.qa.width="$width" -Dpuls.qa.screens="$screens" qa/PulsSamplerLayoutProbe.java
