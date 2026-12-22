/* SPDX-License-Identifier: MIT */
import atlantafx.sampler.Launcher;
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
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.text.Text;
import javafx.geometry.Bounds;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TreeItem;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 在真实采样器窗口检查原版路由、新扩展页面、目录和可显示的 Java 示例。 */
public class PulsSamplerLayoutProbe extends Application {
    private boolean passed;
    private int sections;
    private final boolean baseline = Boolean.getBoolean("puls.qa.baseline");
    private int badPreviews, badSource;
    private double minPreview = Double.MAX_VALUE, minSource = Double.MAX_VALUE;

    @Override public void start(Stage stage) {
        System.out.println("打开真实 Launcher Stage……");
        new Launcher().start(stage);
        Thread.currentThread().setUncaughtExceptionHandler((t, error) -> fail(stage, error));
        var root = (ApplicationWindow) stage.getScene().getRoot();
        Platform.runLater(() -> {
            if (System.getProperty("puls.qa.width") != null) {
                stage.setWidth(Double.parseDouble(System.getProperty("puls.qa.width")));
            }
            System.out.println("真实 Launcher Stage 已显示 " + stage.getWidth() + "×" + stage.getHeight());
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
                verifyFeedback(stage, root, tree, puls);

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
            var box = boxFor(page, "puls-example-" + example.id());
            var preview = box.lookup("#puls-preview-" + example.id());
            visit(stage, root, scroll, box, preview, prefix, retry, () ->
                Platform.runLater(() -> exerciseSection(stage, root, tree, puls, entries, index, entry,
                    page, section + 1, 0)));
        } catch (Throwable error) {
            fail(stage, error);
        }
    }

    private void verifyFeedback(Stage stage, ApplicationWindow root, NavTree tree, TreeItem<?> puls) {
        tree.getSelectionModel().select(find(puls, PulsFeedbackPage.class));
        Platform.runLater(() -> {
            try {
                root.applyCss();
                root.layout();
                var page = root.lookup("#puls-feedback-page");
                if (page == null) {
                    DefaultEventBus.getInstance().publish(new NavEvent(PulsFeedbackPage.class));
                    root.applyCss();
                    root.layout();
                    page = root.lookup("#puls-feedback-page");
                }
                check(page != null, "原采样器反馈页未显示");
                var found = descendants(page)
                    .filter(n -> n.getId() != null && n.getId().startsWith("puls-feedback-example-"))
                    .sorted(java.util.Comparator.comparingDouble(n -> n.localToScene(0, 0).getY()))
                    .toList();
                check(found.size() >= 13, "反馈示例数：" + found.size());
                var scroller = (ScrollPane) page.lookup(".scroll-pane");
                feedback(stage, root, scroller, found, 0);
            } catch (Throwable error) { fail(stage, error); }
        });
    }

    private void feedback(Stage stage, ApplicationWindow root, ScrollPane scroller, List<Node> boxes, int i) {
        try {
            if (i == boxes.size()) {
                System.out.println("LAYOUT all component chapters=" + sections + " feedback=" + i
                    + " minVisiblePreview=" + minPreview + " minVisibleSource=" + minSource
                    + " badPreview=" + badPreviews + " badSource=" + badSource);
                check(baseline || (badPreviews == 0 && badSource == 0), "可见区域回归：请查阅上文 BOUNDS");
                passed = true;
                stage.close();
                Platform.exit();
                return;
            }
            var box = boxes.get(i);
            visit(stage, root, scroller, box, ((Parent)box).getChildrenUnmodifiable().getLast(), box.getId(), 0,
                () -> Platform.runLater(() -> feedback(stage, root, scroller, boxes, i + 1)));
        } catch (Throwable error) { fail(stage, error); }
    }

    private static Node boxFor(Parent page, String id) {
        return java.util.Objects.requireNonNull(page.lookup("#" + id), "缺少章节 " + id);
    }

    private void visit(Stage stage, ApplicationWindow root, ScrollPane scroll, Node box, Node preview,
                       String name, int retry, Runnable next) {
        try {
            check(preview != null, "缺少预览容器：" + name);
            move(root, scroll, preview);
            if (name.contains("/") && preview instanceof Parent content && content.getChildrenUnmodifiable().isEmpty()) {
                check(retry < 10, "滚动后没有真实预览：" + name);
                Platform.runLater(() -> visit(stage, root, scroll, box, preview, name, retry + 1, next));
                return;
            }
            double height = visibleHeight(scroll, preview);
            minPreview = Math.min(minPreview, height);
            if (height < 16 || preview.getLayoutBounds().getWidth() < 24) {
                badPreviews++;
                System.out.println("BOUNDS preview " + name + " visibleHeight=" + height
                    + " layout=" + preview.getLayoutBounds());
            }
            capture(stage, "view-" + name);
            tab(box, "Java 源码").getOnMouseClicked().handle(null);
            root.applyCss(); root.layout();
            var code = box.lookup(".snippet");
            check(code != null, "源码未挂载：" + name);
            move(root, scroll, code);
            Platform.runLater(() -> {
                try {
                    root.applyCss(); root.layout();
                    double paneHeight = visibleHeight(scroll, code);
                    var viewport = scroll.lookup(".viewport");
                    Bounds intersection = viewport.localToScene(viewport.getLayoutBounds());
                    Bounds codePane = code.localToScene(code.getLayoutBounds());
                    long glyphs = descendants(code).filter(n -> n instanceof Text)
                        .map(Text.class::cast).filter(t -> t.getText() != null && !t.getText().isBlank()
                            && t.getText().chars().anyMatch(Character::isLetter)).filter(t -> t.isVisible()).filter(t -> {
                                Bounds b=t.localToScene(t.getBoundsInLocal());
                                return b.getWidth() > 2 && b.getHeight() > 5
                                    && intersection.intersects(b) && codePane.intersects(b);
                            }).limit(2).count();
                    minSource = Math.min(minSource, paneHeight);
                    if (paneHeight < 42 || glyphs == 0) {
                        badSource++;
                        System.out.println("BOUNDS source " + name + " visibleHeight=" + paneHeight
                            + " glyphs=" + glyphs + " layout=" + code.getLayoutBounds());
                    }
                    capture(stage, "code-" + name);
                    tab(box, "预览").getOnMouseClicked().handle(null);
                    next.run();
                } catch (Throwable error) { fail(stage, error); }
            });
        } catch (Throwable error) { fail(stage, error); }
    }

    private static java.util.stream.Stream<Node> descendants(Node node) {
        return node instanceof Parent parent
            ? java.util.stream.Stream.concat(java.util.stream.Stream.of(node),
                parent.getChildrenUnmodifiable().stream().flatMap(PulsSamplerLayoutProbe::descendants))
            : java.util.stream.Stream.of(node);
    }

    private static Label tab(Node box, String text) {
        return descendants(box).filter(Label.class::isInstance).map(Label.class::cast)
            .filter(label -> text.equals(label.getText())).findFirst().orElseThrow();
    }

    private static void move(ApplicationWindow root, ScrollPane scroll, Node target) {
        root.applyCss();
        root.layout();
        var content=scroll.getContent();
        var own=content.sceneToLocal(target.localToScene(target.getLayoutBounds()));
        double extent=content.getLayoutBounds().getHeight()-scroll.getViewportBounds().getHeight();
        if (extent>0) scroll.setVvalue(Math.clamp((own.getMinY()-26)/extent,0d,1d));
        root.applyCss();
        root.layout();
    }

    private static double visibleHeight(ScrollPane scroll, Node n) {
        var view=scroll.lookup(".viewport");
        check(view != null, "滚动视口不存在");
        Bounds shell=view.localToScene(view.getLayoutBounds());
        Bounds item=n.localToScene(n.getLayoutBounds());
        if (!n.isVisible() || shell.getMinX()>=item.getMaxX() || item.getMinX()>=shell.getMaxX()) return 0;
        return Math.max(0, Math.min(shell.getMaxY(),item.getMaxY())-Math.max(shell.getMinY(),item.getMinY()));
    }

    private static void capture(Stage stage, String name) throws java.io.IOException {
        String folder=System.getProperty("puls.qa.screens", "");
        if (folder.isBlank() || !(name.contains("/basic")
              && (name.contains("transfer/") || name.contains("descriptions/") || name.contains("form/"))
              || name.contains("feedback-example-modal"))) return;
        var image=stage.getScene().snapshot(null);
        var file=new java.io.File(folder, name.replace('/', '-') + ".png");
        javax.imageio.ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(image,null), "png",file);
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
