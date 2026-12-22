#!/usr/bin/env python3
"""Compile reviewed Java guide examples and capture real JavaFX widgets; local X/Wayland desktop required."""
import argparse
import json
import pathlib
import re
import subprocess
import tempfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
GUIDE = ROOT / "docs-zh/guide"
# For non-Node models, place them in the real control that renders them.
# Expressions are evaluated after the first Java code fence, before showing the actual Stage.
TYPES = {
"animations": ("status", "", ""),
"bbcode": ("layout", "", ""),
"breadcrumbs": ("view", "", ""),
"calendar": ("calendar", "calendar.setValue(java.time.LocalDate.of(2026, 12, 19));", ""),
"caption-menu-item": ("anchor", 'var anchor = new Button("订单操作"); var popup = new javafx.scene.control.ContextMenu(new CaptionMenuItem("状态操作"), new MenuItem("标记已发货"));', "popup.show(anchor, javafx.geometry.Side.BOTTOM, 0, 0);"),
"card": ("card", "", ""),
"custom-text-field": ("field", 'field.setText("SKU-1024");', ""),
"deck-pane": ("view", 'deck.setMinHeight(48);', "open.fire();"),
"input-group": ("input", 'code.setText("SKU-1024");', ""),
"mask-text-field": ("location", 'location.setPromptText("三位数－三位数"); location.setText("123-456");', ""),
"message": ("parent", "", ""),
"modal-box": ("root", 'root.setMinHeight(145);', "open.fire();"),
"modal-pane": ("root", 'root.setMinHeight(150); StackPane.setAlignment(open, javafx.geometry.Pos.TOP_LEFT);', "open.fire();"),
"notification": ("tray", "", ""),
"password-text-field": ("view", 'field.setText("demo-2026");', ""),
"popover": ("popHost", "var popHost = new VBox(about); popHost.setAlignment(javafx.geometry.Pos.TOP_CENTER);", "about.fire();"),
"progress-slider-skin": ("slider", 'slider.setShowTickMarks(true);', ""),
"ring-progress-indicator": ("ring", 'ring.setMaxSize(96,96);', ""),
"segmented-control": ("segments", "", ""),
"selectable-text-flow": ("flow", "", ""),
"sidebar-footer": ("sidebar", 'sidebar.getItems().add(new SidebarNav<String>("工作台")); sidebar.setMinHeight(165);', ""),
"sidebar-group": ("sidebar", "", ""),
"sidebar-header": ("sidebar", 'sidebar.getItems().add(new SidebarNav<String>("工作台"));', ""),
"sidebar-item": ("sidebar", 'var sidebar = new Sidebar<String>(); sidebar.getItems().add(item); sidebar.getSelectionModel().select(item);', ""),
"sidebar-nav": ("sidebar", 'sidebar.getSelectionModel().select(route);', ""),
"sidebar-section": ("sidebar", "", ""),
"sidebar": ("sidebar", 'sidebar.getItems().add(new SidebarNav<String>("库存")); sidebar.getSelectionModel().select(home);', ""),
"spacer": ("row", "", ""),
"spin": ("waiting", "waiting.setMaxSize(48,48);", "waiting.start();"),
"tab-context-menu": ("bar", "", "menu.show(bar, javafx.geometry.Side.BOTTOM, 0, 0);"),
"tab-line": ("view", "", ""),
"tab-menu-button": ("tabLine", "", ""),
"tab": ("tabLine", "", ""),
"themed-javafx": ("new VBox(8, save, new javafx.scene.control.CheckBox(\"本地提醒\"), inventory)", 'var col = new javafx.scene.control.TableColumn<String,String>("商品"); col.setCellValueFactory(k -> new javafx.beans.property.SimpleStringProperty(k.getValue())); inventory.getColumns().add(col); inventory.getItems().addAll("SKU-1024", "SKU-1025"); inventory.setPrefHeight(140);', ""),
"themes": ('new HBox(8, button, new Button("取消"), new javafx.scene.control.CheckBox("本机通知"))', "", ""),
"tile": ("tile", "density.setSelected(true);", ""),
"toggle-label": ("line", "", ""),
"toggle-switch": ("toggle", "toggle.setSelected(true);", ""),
"typography": ("view", "", ""),
"decoration": ("header", 'header.setLeft(new Label("库存报告 · 工具化标题主题")); header.setRight(new HBox(4, new HeaderButton(HeaderButtonType.ICONIFY), new HeaderButton(HeaderButtonType.CLOSE)));', ""),
"header-button-group": ("header", "header.getStylesheets().add(atlantafx.decorations.Decoration.FLUENT_LIGHT.getStylesheet());", ""),
"header-button": ("header", 'var header = new HeaderBar(); header.setLeft(new Label("库存报告")); header.setRight(new atlantafx.decorations.HeaderButtonGroup(close)); header.getStylesheets().add(atlantafx.decorations.Decoration.FLUENT_LIGHT.getStylesheet());', ""),
"rule": ('new VBox(7, new Label("商品 SKU"), sku, error)', "error.getStyleClass().add(Styles.DANGER);", ""),
"ruleset": ('new VBox(6, new Label("商品 SKU"), sku, new Label("品名"), title, result)', 'sku.setText("SKU-1024"); var result = new Label("校验结果：" + (form.revalidate().valid() ? "通过" : "未通过，无法提交"));', ""),
"validation-actions": ('new VBox(7, new Label("必填字段"), field, error)', "error.getStyleClass().add(Styles.DANGER);", ""),
"validation-checks": ('new VBox(7, new Label("至少三个字符"), field, result)', 'field.setText("AB"); var result = new Label(rule.revalidate().valid() ? "通过" : "未通过：AB 只有两个字符");', ""),
}
HEIGHT = {"calendar": 440, "card": 270, "modal-box": 260, "modal-pane": 260,
    "caption-menu-item": 215, "tab-context-menu": 245, "rule": 220,
    "validation-actions": 220, "validation-checks": 220,
    "themed-javafx": 290, "ruleset": 235, "popover": 200,
    "notification": 210, "sidebar": 230, "sidebar-header": 215, "sidebar-footer": 290,
    "sidebar-group": 215, "sidebar-nav": 185, "sidebar-item": 185, "sidebar-section": 185}
SPECIAL = {"header-button-group"}

RUNNER = r'''
class AtlasBaseCapture {
    record Preview(String file, String title, Node node, Runnable activated, Window original, int height) {}
    static Stage stage;
    static Path destination;
    static java.util.List<java.util.function.Supplier<Preview>> cases;
    static int position;
    static final int W = 550;
    static KeyFrame timing(int millis, Runnable action) {
        return new KeyFrame(Duration.millis(millis), event -> {
            try { action.run(); } catch (Throwable e) { e.printStackTrace(); System.exit(2); }
        });
    }
    static void delay(int ms, Runnable action) {
        Timeline clock = new Timeline(timing(ms,action));
        clock.play();
    }
    static void next() {
        if (position == cases.size()) {
            System.out.println("ATLAS_BASE_CAPTURE_PASS " + position);
            Platform.exit();
            return;
        }
        ThemeManager.instance().setTheme(new PrimerLight());
        Preview p = cases.get(position++).get();
        if (p.original() != null) {
            delay(480, () -> {
                Window window = p.original();
                var b = p.node().localToScreen(p.node().getBoundsInLocal());
                if (b == null || b.getWidth() <= 5) throw new AssertionError(p.file() + " unavailable");
                save(p.file(), window.getX(), window.getY(), (int)Math.round(window.getWidth()),
                     Math.min(185, (int)Math.round(window.getHeight())));
                window.hide();
                next();
            });
            return;
        }
        var title = new Label(p.title());
        title.getStyleClass().add(Styles.TITLE_4);
        var divider = new Separator();
        if (p.node() instanceof Region region) region.setMaxWidth(Double.MAX_VALUE);
        var sheet = new VBox(10, title, divider, p.node());
        sheet.getStyleClass().add("root");
        sheet.setPadding(new Insets(14,24,16,24));
        sheet.setStyle("-fx-font-family: 'Noto Sans CJK SC'; -fx-font-size: 13px; -fx-background-color: -color-bg-default;");
        VBox.setVgrow(p.node(), Priority.ALWAYS);
        Scene scene = new Scene(sheet, W, p.height());
        stage.setScene(scene);
        stage.sizeToScene();
        stage.setX(100); stage.setY(100);
        stage.show();
        sheet.applyCss(); sheet.layout();
        delay(145, p.activated());
        delay(520, () -> {
            if (p.node().getBoundsInParent().getWidth() < 1) throw new AssertionError(p.file() + " absent");
            saveScene(p.file(), stage.getScene(), W, p.height());
            for (Window other : List.copyOf(Window.getWindows())) if (other != stage) other.hide();
            next();
        });
    }

    static java.awt.image.BufferedImage pixels(WritableImage shot) {
        int w = (int)shot.getWidth(), h = (int)shot.getHeight();
        var png = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        shot.getPixelReader().getPixels(0, 0, w, h, javafx.scene.image.PixelFormat.getIntArgbInstance(),
            ((java.awt.image.DataBufferInt)png.getRaster().getDataBuffer()).getData(), 0, w);
        return png;
    }
    static void saveScene(String file, Scene scene, int w, int h) {
        try {
            scene.getRoot().applyCss(); scene.getRoot().layout();
            var image = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
            var paint = image.createGraphics();
            paint.setColor(java.awt.Color.WHITE); paint.fillRect(0,0,w,h);
            paint.drawImage(pixels(scene.snapshot(null)), 0, 0, null);
            for (var other : List.copyOf(Window.getWindows())) {
                if (other instanceof javafx.stage.PopupWindow && other.isShowing() && other.getScene() != null
                    && other.getWidth()>1 && other.getHeight()>1) {
                    var root = other.getScene().getRoot();
                    root.applyCss(); root.layout();
                    var p = new javafx.scene.SnapshotParameters();
                    p.setFill(javafx.scene.paint.Color.TRANSPARENT);
                    paint.drawImage(pixels(root.snapshot(p, null)), (int)Math.round(other.getX()-stage.getX()),
                        (int)Math.round(other.getY()-stage.getY()), null);
                }
            }
            paint.dispose();
            ImageIO.write(image, "png", destination.resolve(file).toFile());
            System.out.printf("%s %dx%d%n", file,w,h);
        } catch (Exception e) { throw new IllegalStateException(file,e); }
    }
    static void save(String file, double x, double y, int w, int h) {
        try {
            WritableImage shot = new Robot().getScreenCapture(null, x, y, w, h, false);
            var b = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
            shot.getPixelReader().getPixels(0, 0, w, h, javafx.scene.image.PixelFormat.getIntArgbInstance(),
                ((java.awt.image.DataBufferInt)b.getRaster().getDataBuffer()).getData(), 0, w);
            ImageIO.write(b.getSubimage(0,0,w,h), "png", destination.resolve(file).toFile());
            System.out.printf("%s %dx%d%n", file,w,h);
        } catch (Exception e) { throw new IllegalStateException(file,e); }
    }
    public static void main(String[] a) {
        destination = Path.of(a[0]);
        cases = List.of(__METHOD_NAMES__);
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            stage = new Stage(StageStyle.UNDECORATED);
            next();
        });
    }
    __METHODS__
}
'''

EXTRA_IMPORTS = """
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;
import javax.imageio.ImageIO;
import java.nio.file.Path;
import java.util.List;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.ThemeManager;
import atlantafx.decorations.HeaderButton;
import javafx.scene.layout.HeaderButtonType;
import javafx.scene.layout.HeaderBar;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import atlantafx.base.controls.Sidebar;
import atlantafx.base.controls.SidebarNav;
"""

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("java_home", type=pathlib.Path)
    parser.add_argument("classpath", help="Base + Spins + Decorations + Validation + JavaFX JAR/classes")
    parser.add_argument("--pick", action="append", help="Optional per-title slug")
    opts = parser.parse_args()
    imports = set(EXTRA_IMPORTS.splitlines())
    codes, names = [], []
    output = GUIDE / "assets/components/base"
    output.mkdir(parents=True, exist_ok=True)
    for slug, (target, before, after) in TYPES.items():
        if opts.pick and slug not in opts.pick:
            continue
        filename = next(p for p in (GUIDE/'base'/f'{slug}.md', GUIDE/'extras'/f'{slug}.md') if p.is_file())
        text = filename.read_text(encoding="utf-8")
        title = re.match(r"# (.*)", text)[1]
        code = re.search(r"^\x60{3}java\n(.*?)^\x60{3}", text, re.M | re.S)[1]
        imports.update(re.findall(r"^import .*?;", code, re.M))
        code = re.sub(r"^import .*?;\n", "", code, flags=re.M).strip()
        method = slug.replace('-', '_')
        names.append(f"AtlasBaseCapture::{method}")
        window = "window" if slug in SPECIAL else "null"
        txt = json.dumps(title, ensure_ascii=False)
        codes.append(f"""static Preview {method}() {{
        {code}
        {before}
        return new Preview("{slug}.png", {txt}, {target}, () -> {{ {after} }}, {window}, {HEIGHT.get(slug,165)});
        }}""")
    with tempfile.TemporaryDirectory(prefix="atl-doc-base-capture.") as tmp:
        entry = pathlib.Path(tmp) / "AtlasBaseCapture.java"
        entry.write_text("\n".join(sorted(imports)) + RUNNER.replace("__METHOD_NAMES__", ",".join(names)).replace("__METHODS__", "\n".join(codes)), encoding="utf-8")
        subprocess.run([str(opts.java_home/'bin/javac'), '-encoding', 'UTF-8', '-cp', opts.classpath,
                        '-d', tmp, str(entry)], check=True)
        subprocess.run([str(opts.java_home/'bin/java'), '--enable-native-access=ALL-UNNAMED',
                        '-Djavafx.enablePreview=true', '-Djavafx.suppressPreviewWarning=true',
                        '-cp', tmp + __import__('os').pathsep + opts.classpath,
                        'AtlasBaseCapture', str(output)], check=True,timeout=135)

if __name__ == "__main__":
    main()
