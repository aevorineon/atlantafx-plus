/* SPDX-License-Identifier: MIT */

import atlantafx.base.controls.ModalPane;
import atlantafx.sampler.Launcher;
import atlantafx.sampler.layout.Nav;
import atlantafx.sampler.layout.NavTree;
import atlantafx.sampler.theme.ThemeManager;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;

/** 从默认窗口实点反馈画廊和目录，验证真实进度行为及图形，而非另建演示布局。 */
public final class PlusFeedbackProgressProbe extends Launcher {
    private static final List<String> THEMES = List.of("Primer Light", "Primer Dark", "雾蓝晨光", "石墨夜幕");
    private Stage stage;
    private Robot robot;
    private boolean passed;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        super.start(stage);
        later(800, this::openFeedback);
    }

    private void openFeedback() {
        robot = new Robot();
        layout();
        var tree = (NavTree) root().lookupAll(".tree-view").stream().filter(NavTree.class::isInstance)
            .findFirst().orElseThrow();
        var plus = child(tree.getRoot(), "Plus");
        var basic = child(plus, "Basic & Feedback");
        var gallery = child(basic, "Feedback Gallery");
        plus.setExpanded(true);
        basic.setExpanded(true);
        tree.scrollTo(tree.getRow(gallery));
        later(300, () -> {
            layout();
            var row = tree.lookupAll(".tree-cell").stream().filter(node -> node instanceof TreeCell<?> cell
                && cell.getTreeItem() == gallery).findFirst().orElseThrow();
            click(row);
            later(650, this::openProgress);
        });
    }

    private void openProgress() {
        var page = (Parent) root().lookup("#plus-feedback-page");
        require(page != null, "真实导航点击应打开反馈画廊");
        if (Boolean.getBoolean("plus.qa.modalOnly")) {
            verifyModalViewport();
            return;
        }
        var outline = page.lookup(".outline");
        if (outline != null && outline.isVisible()) {
            outline.lookupAll(".label").stream().filter(node -> node instanceof Label label
                && label.getText().contains("进度与加载动画")).findFirst().ifPresent(this::click);
        }
        later(400, () -> {
            layout();
            var example = root().lookup("#plus-feedback-example-progress");
            ensureInView(page, example);
            later(240, () -> {
                if (Boolean.getBoolean("plus.qa.baseline")) {
                    if (inViewport(page, example)) {
                        capture(example, "baseline-example");
                        finish("实际默认画廊的旧进度样式已记录");
                    } else {
                        capture(root(), "baseline-clipped-gallery");
                        finish("旧画廊未能在默认视窗显示目标，本次截图记录实际裁剪");
                    }
                } else {
                    require(inViewport(page, need("#plus-feedback-progress-card", Region.class)),
                        "默认窗口的实际进度卡片应可滚动到完全显示");
                    verifyTheme(0);
                }
            });
        });
    }

    private void verifyTheme(int index) {
        if (index >= THEMES.size()) {
            completeRemainingDemo();
            return;
        }
        var manager = ThemeManager.getInstance();
        var name = THEMES.get(index);
        var theme = manager.getRepository().getAll().stream().filter(value -> name.equals(value.getName()))
            .findFirst().orElseThrow();
        manager.setTheme(theme);
        later(1000, () -> {
            layout();
            var card = need("#plus-feedback-progress-card", Region.class);
            var bar = need("#plus-feedback-progress-bar", ProgressBar.class);
            var status = need("#plus-feedback-progress-status", Label.class);
            var percent = need("#plus-feedback-progress-percent", Label.class);
            var start = need("#plus-feedback-progress-start", Button.class);
            var stop = need("#plus-feedback-progress-stop", Button.class);
            var spinner = need("#plus-feedback-progress-spin", Region.class);
            require(bar.getAccessibleRole() == AccessibleRole.PROGRESS_INDICATOR, "原生进度辅助角色");
            require(!start.isDisabled() && stop.isDisabled() && !spinner.isVisible(), "未启动不显示动画");
            require(bar.getWidth() > 260 && bar.getWidth() <= card.getWidth(), "进度轨道随可用卡片宽度伸展");
            require(stage.getScene().getStylesheets().stream().filter(x -> x.endsWith("/assets/styles/index.css"))
                .count() == 1, "Sampler 样式只加载一次");
            click(start);
            await(() -> spinner.isVisible() && start.isDisabled() && bar.getProgress() >= .12 && bar.getProgress() < .9, 45,
                "实际进度须进入中间状态", () -> {
                layout();
                require(start.isDisabled() && !stop.isDisabled() && spinner.isVisible(), "运行时两个按钮和动画状态一致");
                require(status.getText().contains("正在加载") && status.getText().contains("只表示活动"),
                    "活动状态与百分比有独立的中文说明");
                require(bar.getProgress() > .02 && bar.getProgress() < .95, "要测量可见的中间进度");
                require(percent.getText().equals(Math.round(bar.getProgress() * 100) + "%"),
                    "可见百分比同步原生确定进度");
                require(bar.getAccessibleText().endsWith(percent.getText()), "辅助文本报告同一确切百分比");
                var track = (Region) bar.lookup(".track");
                var fill = (Region) bar.lookup(".bar");
                var ratio = contrast((Color) fill.getBackground().getFills().getLast().getFill(),
                    (Color) track.getBackground().getFills().getLast().getFill());
                require(ratio >= 3.0, "进度填色与轨道对比 " + name + " = " + ratio);
                require(contrast((Color) percent.getTextFill(),
                    (Color) percent.getBackground().getFills().getLast().getFill()) >= 4.5, "百分比文本可读");
                require(contrast((Color) status.getTextFill(),
                    (Color) card.getBackground().getFills().getLast().getFill()) >= 4.5, "活动文本可读");
                capture(card, "theme-" + index);
                click(stop);
                later(250, () -> {
                    require(!spinner.isVisible() && stop.isDisabled() && !start.isDisabled(), "停止后动画和停止按钮关闭");
                    require(status.getText().contains("已停止") && bar.getProgress() > 0 && bar.getProgress() < 1,
                        "主动停止保留完成量，不伪装为完成");
                    var value = bar.getProgress();
                    later(220, () -> {
                        require(Math.abs(value - bar.getProgress()) < .000001, "停止后后台进度不再变化");
                        System.out.printf("PASS %s scale %.2f, active %s, fill/track %.2f:1%n",
                            name, stage.getOutputScaleX(), percent.getText(), ratio);
                        verifyTheme(index + 1);
                    });
                });
            });
        });
    }

    private void completeRemainingDemo() {
        var start = need("#plus-feedback-progress-start", Button.class);
        var bar = need("#plus-feedback-progress-bar", ProgressBar.class);
        var spinner = need("#plus-feedback-progress-spin", Region.class);
        click(start);
        await(() -> bar.getProgress() == 1 && !spinner.isVisible(), 70,
            "重新运行可自然完成", () -> {
            var percent = need("#plus-feedback-progress-percent", Label.class);
            var status = need("#plus-feedback-progress-status", Label.class);
            require(bar.getProgress() == 1 && percent.getText().equals("100%") && !spinner.isVisible()
                && status.getText().contains("加载完成") && !start.isDisabled(), "自动完成正确恢复控制和辅助状态");
            capture(need("#plus-feedback-progress-card", Region.class), "completed");
            finish("实际反馈画廊：四主题颜色、进度、动画、停止及自动完成通过");
        });
    }

    private void verifyModalViewport() {
        var page = need("#plus-feedback-page", Parent.class);
        ensureInView(page, need("#plus-feedback-example-modal", Region.class));
        later(280, () -> {
            var open = need("#plus-feedback-modal-open", Button.class);
            var mask = need("#plus-feedback-modal", ModalPane.class);
            require(inViewport(page, open), "模态入口不被滚动视口遮挡");
            click(open);
            await(mask::isDisplay, 25, "物理点击未使模态层显示", () -> later(300, () -> {

                var viewport = contentPane(page).lookup(".viewport");
                var expected = viewport.localToScreen(viewport.getLayoutBounds());
                var actual = mask.localToScreen(mask.getLayoutBounds());
                System.out.printf("模态定位 native scale %.2f、期望视口 %s、实际遮罩 %s%n",
                    stage.getOutputScaleX(), expected, actual);
                require(mask.isDisplay() && Math.abs(actual.getWidth() - expected.getWidth()) <= 1
                    && Math.abs(actual.getHeight() - expected.getHeight()) <= 1
                    && Math.abs(actual.getMinX() - expected.getMinX()) <= 1
                    && Math.abs(actual.getMinY() - expected.getMinY()) <= 1,
                    "实际遮罩铺满正文视口，不只是小示例盒子");
                capture(page, "modal-viewport");
                robot.keyPress(KeyCode.ESCAPE);
                robot.keyRelease(KeyCode.ESCAPE);
                later(340, () -> {
                    require(!mask.isDisplay(), "真实 Esc 可关闭遮罩");
                    finish("遮罩覆盖正文并可按 Esc 返回");
                });
            }));
        });
    }

    private void ensureInView(Parent page, Node example) {
        require(example != null, "导航到真实进度示例");
        // 只在原 ScrollPane 内定位内容，不修改默认窗口或任何控件高度。
        var pane = contentPane(page);
        Bounds content = pane.getContent().sceneToLocal(example.localToScene(example.getBoundsInLocal()));
        double range = pane.getContent().getLayoutBounds().getHeight() - pane.getViewportBounds().getHeight();
        if (range > 0) {
            pane.setVvalue(Math.clamp((content.getMinY() - 40) / range, 0, 1));
        }
        System.out.printf("默认窗口 %.0fx%.0f；作品示例纵坐标 %.0f，实际滚动范围 %.0f；fitHeight=%s%n",
            stage.getWidth(), stage.getHeight(), content.getMinY(), range, pane.isFitToHeight());
    }

    private static ScrollPane contentPane(Parent page) {
        return (ScrollPane) page.lookupAll(".scroll-pane").stream().filter(node -> node instanceof ScrollPane sc
            && sc.getContent() != null && sc.getContent().getStyleClass().contains("user-content-area"))
            .findFirst().orElseThrow();
    }

    private static boolean inViewport(Parent page, Node node) {
        var viewport = contentPane(page).lookup(".viewport");
        require(viewport != null, "真实内容视口");
        Bounds visible = viewport.localToScreen(viewport.getBoundsInLocal());
        Bounds body = node.localToScreen(node.getBoundsInLocal());
        return visible != null && body != null && body.getMinY() >= visible.getMinY() - 1
            && body.getMaxY() <= visible.getMaxY() + 1;
    }

    private void capture(Node node, String name) {
        String output = System.getProperty("plus.qa.screens");
        if (output == null) {
            return;
        }
        Bounds bounds = node.localToScreen(node.getBoundsInLocal());
        require(bounds != null && bounds.getWidth() > 32 && bounds.getHeight() > 32, "可见的原生截图范围");
        try {
            Path folder = Files.createDirectories(Path.of(output));
            // XScreenshot 的局部区域可能滞后一帧；从已经渲染的真实节点快照，不另建示例。
            var image = node.snapshot(null, null);
            ImageIO.write(SwingFXUtils.fromFXImage(image, null), "png", folder.resolve(name + ".png").toFile());
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private static double contrast(Color first, Color second) {
        double a = luminance(first), b = luminance(second);
        return (Math.max(a, b) + .05) / (Math.min(a, b) + .05);
    }

    private static double luminance(Color color) {
        return .2126 * channel(color.getRed()) + .7152 * channel(color.getGreen()) + .0722 * channel(color.getBlue());
    }

    private static double channel(double value) {
        return value <= .04045 ? value / 12.92 : Math.pow((value + .055) / 1.055, 2.4);
    }

    private static TreeItem<Nav> child(TreeItem<Nav> parent, String title) {
        return parent.getChildren().stream().filter(row -> title.equals(row.getValue().title())).findFirst().orElseThrow();
    }

    private <T extends Node> T need(String selector, Class<T> type) {
        return type.cast(java.util.Objects.requireNonNull(root().lookup(selector), selector));
    }

    private void click(Node node) {
        Bounds bounds = node.localToScreen(node.getBoundsInLocal());
        require(bounds != null && bounds.getWidth() > 0 && bounds.getHeight() > 0, "实际点击目标可见");
        robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
        robot.mouseClick(MouseButton.PRIMARY);
    }

    private Parent root() {
        return stage.getScene().getRoot();
    }

    private void layout() {
        root().applyCss();
        root().layout();
    }

    private void finish(String message) {
        passed = true;
        System.out.println("PASS " + message);
        stage.close();
        Platform.exit();
    }

    private static void await(BooleanSupplier condition, int attempts, String failure, Runnable success) {
        if (condition.getAsBoolean()) {
            success.run();
        } else if (attempts > 0) {
            later(120, () -> await(condition, attempts - 1, failure, success));
        } else {
            throw new AssertionError(failure);
        }
    }

    private static void later(int millis, Runnable action) {
        var delay = new PauseTransition(Duration.millis(millis));
        delay.setOnFinished(_ -> {
            try {
                action.run();
            } catch (Throwable failure) {
                failure.printStackTrace();
                Platform.exit();
            }
        });
        delay.play();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    @Override
    public void stop() {
        if (!passed) {
            System.exit(1);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
