#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
"""编译中文脚手架手册中的完整示例和入口片段，不依赖运行中的桌面。"""
import argparse
from pathlib import Path
import re
import subprocess
import tempfile

GUIDE = Path(__file__).resolve().parent / "guide"


def java_blocks(page, expected):
    source = (GUIDE / page).read_text(encoding="utf-8")
    result = re.findall(r"^```java\n(.*?)^```\s*$", source, re.MULTILINE | re.DOTALL)
    if len(result) != expected:
        raise ValueError(f"{page}: 预期 {expected} 个 Java 片段，实际 {len(result)} 个")
    return result


def method_body(code):
    return "\n".join(line for line in code.splitlines() if not line.startswith("import "))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("javac", help="JDK 25 javac 的绝对路径或命令名")
    parser.add_argument("classpath", help="已编译的订单、Base、PLUS 控件与 JavaFX 类路径")
    args = parser.parse_args()
    quick, route = java_blocks("recipes/new-order-page.md", 2)
    own_app, = java_blocks("scaffold/own-app.md", 1)
    dialogs, feedback, query, form = java_blocks("scaffold/ui.md", 4)
    access, _ = java_blocks("scaffold/access.md", 2)  # 领域写例需接入用户定义的仓库。
    mvvm, = java_blocks("scaffold/mvvm.md", 1)
    wrapper = """
package atlantafx.orders;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.scaffold.access.*;
import atlantafx.orders.scaffold.mvvm.*;
import atlantafx.orders.scaffold.shell.*;
import atlantafx.orders.scaffold.ui.*;
import io.github.aevorineon.atlantafxpuls.controls.*;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javafx.beans.value.ObservableBooleanValue;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

final class DocScaffoldExamples extends ViewModel {
    static void route(RouteRegistry routes, OrderStore store) {
""" + route + """
    }
    static void dialogs(javafx.stage.Stage owner, atlantafx.base.controls.ModalPane host) {
""" + dialogs + """
    }
    static void feedback(StackPane host) {
""" + method_body(feedback) + """
    }
    static void query() {
""" + method_body(query) + """
    }
    static void form() {
""" + form + """
    }
    static void access(Button saveButton) {
""" + access + """
    }
    void mvvm(ObservableBooleanValue condition, Button reloadButton) {
""" + mvvm + """
    }
    private void reload() {}
}
"""
    files = dict(OrderQuickView=quick, InventoryToolsApp=own_app, DocScaffoldExamples=wrapper)
    with tempfile.TemporaryDirectory(prefix="puls-scaffold-doc-") as raw_path:
        work = Path(raw_path)
        for name, code in files.items():
            (work / f"{name}.java").write_text(code, encoding="utf-8")
        subprocess.run(
            [args.javac, "-encoding", "UTF-8", "--release", "25", "-cp", args.classpath,
             "-d", str(work), *(str(work / f"{name}.java") for name in files)],
            check=True,
        )
    print("SCAFFOLD_DOC_JAVA_PASS: 两个完整示例、导航注册、弹窗、反馈、分页、表单、权限、命令")


if __name__ == "__main__":
    main()
