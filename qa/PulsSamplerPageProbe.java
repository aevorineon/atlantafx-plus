/* SPDX-License-Identifier: MIT */
import atlantafx.sampler.Resources;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.layout.ApplicationWindow;
import atlantafx.sampler.layout.NavTree;
import atlantafx.sampler.page.Snippet;
import atlantafx.sampler.page.components.AccordionPage;
import atlantafx.sampler.page.puls.PulsChartPage;
import atlantafx.sampler.page.puls.PulsComponentPage;
import atlantafx.sampler.page.puls.PulsFeedbackPage;
import atlantafx.sampler.page.puls.PulsPage;
import atlantafx.sampler.page.puls.PulsPages;
import atlantafx.sampler.theme.ThemeManager;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TreeItem;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 在真实采样器窗口检查原版路由、新扩展页面、目录和可显示的 Java 示例。 */
public class PulsSamplerPageProbe extends Application {
    private boolean passed;
    private int sections;

    @Override public void start(Stage stage) {
        Thread.currentThread().setUncaughtExceptionHandler((t, error) -> fail(stage, error));
        System.out.println("打开原采样器 Stage……");
        try (var input = Resources.getResourceAsStream("application.properties")) {
            var metadata = new java.util.Properties();
            metadata.load(input);
            metadata.forEach((key, value) -> System.setProperty(key.toString(), value.toString()));
        } catch (java.io.IOException error) {
            fail(stage, error);
            return;
        }
        var root = new ApplicationWindow();
        var scene = new Scene(root, 1280, 768);
        var manager = ThemeManager.getInstance();
        manager.setScene(scene);
        manager.setTheme(manager.getDefaultTheme());
        scene.getStylesheets().add(Resources.resolve("assets/styles/index.css"));
        stage.setScene(scene);
        stage.show();
        System.out.println("原采样器 Stage 已显示");
        Platform.runLater(() -> {
            try {
                var tree = (NavTree) root.lookup(".tree-view");
                check(tree != null, "原版侧栏没有加载");
                var puls = tree.getRoot().getChildren().stream()
                    .filter(item -> item.getValue().title().equals("Puls")).findFirst().orElseThrow();
                check(find(puls, PulsPage.class) != null, "Puls 总览未纳入原版树");
                check(find(puls, PulsFeedbackPage.class) != null, "反馈效果示例未纳入原版树");
                check(PulsPages.entries().size() >= 25 && puls.getChildren().size() == PulsPages.Category.values().length + 2, "扩展分组注册不完整");
                check(find(puls, PulsChartPage.class) != null, "图表与统计未纳入原版树");
                var old = find(tree.getRoot(), AccordionPage.class);
                check(old != null, "原版 Accordion 路由丢失");
                tree.getSelectionModel().select(old);
                root.applyCss();
                root.layout();
                Platform.runLater(() -> {
                    try {
                        if (root.lookupAll(".outline-page").stream().noneMatch(AccordionPage.class::isInstance)) {
                            DefaultEventBus.getInstance().publish(new NavEvent(AccordionPage.class));
                            root.applyCss();
                            root.layout();
                        }
                        check(root.lookupAll(".outline-page").stream().anyMatch(AccordionPage.class::isInstance),
                            "原版 Accordion 不能打开");
                        openNext(stage, root, tree, puls, PulsPages.entries(), 0);
                    } catch (Throwable error) {
                        fail(stage, error);
                    }
                });
            } catch (Throwable error) {
                fail(stage, error);
            }
        });
    }

    private void openNext(Stage stage, ApplicationWindow root, NavTree tree,
                          TreeItem<?> puls, List<PulsPages.Entry> entries, int index) {
        try {
            if (index >= entries.size()) {
                passed = true;
                System.out.println("PASS 原采样器独立控件页面=" + index + "，可用 Java 源码章节=" + sections);
                stage.close();
                Platform.exit();
                return;
            }
            var entry = entries.get(index);
            var registered = find(puls, entry.pageClass());
            check(registered != null && registered.getValue().matches(entry.id()), "侧栏缺少可搜索的 " + entry.id());
            tree.getSelectionModel().select(registered);
            root.applyCss();
            root.layout();
            Platform.runLater(() -> verifyPage(stage, root, tree, puls, entries, index, entry));
        } catch (Throwable error) {
            fail(stage, error);
        }
    }

    private void verifyPage(Stage stage, ApplicationWindow root, NavTree tree, TreeItem<?> puls,
                            List<PulsPages.Entry> entries, int index, PulsPages.Entry entry) {
        try {
            var selector = "#puls-page-" + entry.id();
            var page = (PulsComponentPage) root.lookup(selector);
            if (page == null) {
                DefaultEventBus.getInstance().publish(new NavEvent(entry.pageClass()));
                root.applyCss();
                root.layout();
                page = (PulsComponentPage) root.lookup(selector);
            }
            check(page != null && page.getClass() == entry.pageClass(), "页面未独立打开：" + entry.id());
            check(page.examples().size() >= 2, "只有一段示例：" + entry.id());
            check(page.lookup(".outline") != null, "缺少原生目录：" + entry.id());
            for (var example : page.examples()) {
                check(page.lookup("#puls-example-" + example.id()) != null, "导航未登记章节：" + example.id());
                String text = new Snippet(example.sourceClass(), example.snippetId()).getSourceCode();
                check(!text.isBlank() && text.contains(";"), "没有实际代码：" + entry.id() + "/" + example.id());
                sections++;
            }
            String screenshot = System.getProperty("puls.qa.screenshot", "");
            if (entry.id().equals("form") && !screenshot.isBlank()) {
                var delay = new PauseTransition(Duration.millis(380));
                var capturePage = page;
                delay.setOnFinished(_ -> {
                    try {
                        var image = root.getScene().snapshot(null);
                        javax.imageio.ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(image, null),
                            "png", new java.io.File(screenshot));
                        System.out.println("原采样器 Form 截图：" + screenshot);
                    } catch (java.io.IOException error) {
                        fail(stage, error);
                        return;
                    }
                    exerciseSection(stage, root, tree, puls, entries, index, entry, capturePage, 0, 0);
                });
                delay.play();
            } else {
                exerciseSection(stage, root, tree, puls, entries, index, entry, page, 0, 0);
            }
        } catch (Throwable error) {
            fail(stage, error);
        }
    }

    private void exerciseSection(Stage stage, ApplicationWindow root, NavTree tree, TreeItem<?> puls,
                                 List<PulsPages.Entry> entries, int index, PulsPages.Entry entry,
                                 PulsComponentPage page, int section, int retry) {
        try {
            if (section >= page.examples().size()) {
                System.out.println("PASS " + entry.id() + ": " + section + " 节");
                Platform.runLater(() -> openNext(stage, root, tree, puls, entries, index + 1));
                return;
            }
            var example = page.examples().get(section);
            var prefix = entry.id() + "/" + example.id();
            var scroll = (ScrollPane) page.lookup("#puls-viewport-" + entry.id());
            var box = page.lookup("#puls-example-" + example.id());
            var preview = (StackPane) box.lookup("#puls-preview-" + example.id());
            if (preview == null || preview.getChildren().isEmpty()) {
                check(retry < 8, "滚动后未加载预览：" + prefix);
                var content = scroll.getContent();
                var localBounds = content.sceneToLocal(box.localToScene(box.getBoundsInLocal()));
                var extent = content.getLayoutBounds().getHeight() - scroll.getViewportBounds().getHeight();
                if (extent > 0) {
                    scroll.setVvalue(Math.clamp((localBounds.getMinY() - 20) / extent, 0d, 1d));
                }
                page.applyCss();
                page.layout();
                Platform.runLater(() -> exerciseSection(stage, root, tree, puls, entries, index, entry,
                    page, section, retry + 1));
                return;
            }
            var code = box.lookupAll(".label").stream()
                .filter(node -> node instanceof Label label && label.getText().equals("Java 源码"))
                .map(Label.class::cast).findFirst().orElseThrow();
            code.getOnMouseClicked().handle(null);
            page.applyCss();
            page.layout();
            check(box.lookup(".snippet") != null, "不能打开内联源码：" + prefix);
            var live = box.lookupAll(".label").stream()
                .filter(node -> node instanceof Label label && label.getText().equals("预览"))
                .map(Label.class::cast).findFirst().orElseThrow();
            live.getOnMouseClicked().handle(null);
            Platform.runLater(() -> exerciseSection(stage, root, tree, puls, entries, index, entry,
                page, section + 1, 0));
        } catch (Throwable error) {
            fail(stage, error);
        }
    }

    private static NavTree.Item find(TreeItem<?> item, Class<?> page) {
        if (item instanceof NavTree.Item nav && nav.pageClass() == page) {
            return nav;
        }
        for (var child : item.getChildren()) {
            var result = find(child, page);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    private static void check(boolean result, String description) {
        if (!result) {
            throw new AssertionError(description);
        }
    }

    private static void fail(Stage stage, Throwable failure) {
        failure.printStackTrace();
        stage.close();
        Platform.exit();
    }

    @Override public void stop() {
        if (!passed) {
            System.exit(1);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
