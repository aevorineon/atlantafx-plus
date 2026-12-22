#!/usr/bin/env bash
# 先在项目根目录完成 mvn javafx:run，再在有图形桌面的 Linux/macOS 上执行。
set -euo pipefail
cd "$(dirname "$0")/.."
repo="${MAVEN_REPOSITORY:-$HOME/.m2/repository}"
version="${JAVAFX_VERSION:-27}"
case "$(uname -s):$(uname -m)" in
    Linux:x86_64) classifier=linux;;
    Linux:aarch64) classifier=linux-aarch64;;
    Darwin:x86_64) classifier=mac;;
    Darwin:arm64) classifier=mac-aarch64;;
    *) echo '此验收脚本目前仅支持 Linux/macOS。' >&2; exit 2;;
esac
fx=()
for part in base graphics controls swing; do
    jar="$repo/org/openjfx/javafx-$part/$version/javafx-$part-$version-$classifier.jar"
    [[ -f "$jar" ]] || { echo "找不到 $jar，请先构建项目。" >&2; exit 2; }
    fx+=("$jar")
done
mp="$(IFS=:; echo "${fx[*]}")"
cp=base/target/classes:puls-controls/target/classes:sampler/target/classes
screens=${PULS_QA_SCREENSHOTS:-target/puls-qa-screens}
mkdir -p "$screens"
for probe in PulsDataDocsProbe PulsDataControlsProbe PulsFormDocsProbe TableDescriptionsProbe TableDocExamplesProbe DescriptionsReflowProbe TransferFilterProbe CascaderReviewProbe PulsMentionAreaProbe PulsSpanReportProbe ImageCropProbe FileLightboxProbe MediaOverlayRobotProbe BubblePointerProbe ExtendedMediaProbe; do
    java "-Dpuls.qa.screenshots=$screens" --module-path "$mp" --add-modules javafx.controls,javafx.swing,java.desktop --enable-native-access=javafx.graphics -cp "$cp" "qa/$probe.java"
done
