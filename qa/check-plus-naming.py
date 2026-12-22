"""校验正式模块坐标、JPMS 名称，以及仓库中新增的品牌拼写。"""
from pathlib import Path
import os
import re
from xml.etree import ElementTree

root = Path(__file__).resolve().parent.parent
group = "io.github.aevorineon.atlantafxplus"
namespace = {"m": "http://maven.apache.org/POM/4.0.0"}
pom = ElementTree.parse(root / "pom.xml")
def value(node, path):
    return node.findtext(path, namespaces=namespace)

version = value(pom, "m:version")
modules = {"styles", "base", "decorations", "plus-controls", "spins", "validation"}
extras = {"sampler", "order-management", "scene-builder"}
assert value(pom, "m:groupId") == group and value(pom, "m:artifactId") == "atlantafx-parent"
assert {m.text for m in pom.findall("m:modules/m:module", namespace)} == modules
for directory in sorted(modules | extras):
    child = ElementTree.parse(root / directory / "pom.xml")
    assert value(child, "m:parent/m:groupId") == group, directory
    assert value(child, "m:parent/m:version") == version, directory
    assert value(child, "m:artifactId") == "atlantafx-" + directory, directory
descriptor = root / "plus-controls/src/main/java/module-info.java"
assert f"module {group}.controls {{" in descriptor.read_text(encoding="utf-8")

# 上游的动画术语与 PulsatingDotsSpin 不属于品牌拼写。
typo = re.compile(r"puls(?!ating|e\b)", re.IGNORECASE)
legacy_app = "order-management/src/main/java/atlantafx/orders/OrderManagementApp.java"
legacy_test = "order-management/src/test/java/atlantafx/orders/WorkspacePathTest.java"
legacy_key = re.compile(r"puls\.(?:orders\.(?:theme|file)|admin\.config)|PULS_(?:ORDERS_FILE|ADMIN_CONFIG)|\.atlantafx-puls")
skip = {".git", "target", "__pycache__", ".idea", ".m2", ".gnupg", "node_modules"}
errors = []
for path, dirs, files in os.walk(root):
    dirs[:] = [d for d in dirs if d not in skip and not d.startswith(".docs-build-")]
    for name in sorted(dirs + files):
        file = Path(path) / name
        rel = file.relative_to(root).as_posix()
        if typo.search(rel):
            errors.append(rel)
        if not file.is_file() or file == Path(__file__).resolve():
            continue
        try:
            data = file.read_text(encoding="utf-8")
        except UnicodeError:
            continue
        if "\x00" in data:
            continue
        if rel in {legacy_app, legacy_test}:
            data = legacy_key.sub("", data)
        if typo.search(data):
            errors.append(rel)
if errors:
    raise SystemExit("发现旧拼写：" + "\n".join(sorted(set(errors))))
print(f"PLUS 命名检查通过：{group}，{version}，{len(modules) + 1} 个正式坐标。")
