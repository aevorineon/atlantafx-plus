/* SPDX-License-Identifier: MIT */
import atlantafx.sampler.Launcher;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.layout.Nav;
import atlantafx.sampler.page.Snippet;
import atlantafx.sampler.page.puls.PulsFeedbackPage;
import atlantafx.sampler.theme.ThemeManager;
import java.io.File;
import java.util.List;
import java.util.function.BooleanSupplier;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TreeCell;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.robot.Robot;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;
import javax.imageio.ImageIO;

/** 启动普通 Launcher，以鼠标与滚轮验证源码布局及覆盖完整反馈视口的模态层。 */
public class PulsNativeLayoutActionsProbe extends Application {
    private Stage stage;
    private Robot robot;
    private boolean passed;

    @Override public void start(Stage stage) {
        this.stage = stage;
        new Launcher().start(stage);
        robot = new Robot();
        later(700, () -> {
            need(stage.getScene().getWidth() >= 1279, "默认启动 1280px 内宽");
            stage.toFront();
            stage.requestFocus();
            later(160, () -> {
                if (stage.getScene().getRoot().lookupAll(".tree-cell").stream()
                    .noneMatch(node -> node instanceof TreeCell<?> cell && cell.getItem() instanceof Nav nav
                        && nav.title().equals("Form"))) {
                    clickNav("Form Controls");
                }
                later(350, () -> openForm(0));
            });
        });
    }

    private void openForm(int tries) {
        if (stage.getScene().lookup("#puls-example-basic-form") != null) {
            form();
            return;
        }
        need(tries < 3, "鼠标点击未进入 Form 路由");
        clickNav("Form");
        later(620, () -> openForm(tries + 1));
    }

    private void form() {
        var box = find("#puls-example-basic-form");
        var preview = (Region) find("#puls-preview-basic-form");
        await(() -> preview.getHeight() >= 250 && !preview.getChildrenUnmodifiable().isEmpty(), 35,
            "第一节预览应经自然脉冲加载真实 Form", () -> {
                capture("form-preview-1280");
                tab(box, "Java 源码");
                await(() -> box.lookup(".snippet") instanceof Region source && source.getHeight() >= 120, 30,
                    "首次源码自然布局后应有实际可阅读高度", () -> {
                        var source = source(box, "默认 Form");
                        capture("form-source-1280");
                        clipboard(source, () -> checkWidth(box, 980, () -> checkWidth(box, 800, this::feedback)));
                    });
            });
    }

    private void clipboard(Snippet.SourcePane source, Runnable then) {
        var vp = screen(source.lookup(".viewport"));
        robot.mouseMove(vp.getMinX() + 70, vp.getMinY() + 24);
        robot.mouseClick(MouseButton.PRIMARY);
        robot.keyPress(KeyCode.CONTROL);
        robot.keyType(KeyCode.A);
        robot.keyType(KeyCode.C);
        robot.keyRelease(KeyCode.CONTROL);
        later(260, () -> {
            need(source.getSourceText().equals(Clipboard.getSystemClipboard().getString()), "实际键盘选择并复制源码");
            then.run();
        });
    }

    private void checkWidth(Node box, double width, Runnable next) {
        stage.setWidth(width);
        later(430, () -> {
            var source = source(box, "Form resize " + (int) width);
            need(Math.abs(stage.getScene().getWidth() - width) < 6, "窗口已真实缩小：" + width);
            need(!find(".outline").isVisible(), "窄窗口右侧目录让出正文空间");
            need(screen(source).getMaxX() <= screen(box).getMaxX() + 2, "源码不能回到原来的横向越界");
            capture("form-source-" + (int) width);
            if (width == 980) {
                var tm = ThemeManager.getInstance();
                tm.setTheme(tm.getRepository().getAll().stream().filter(theme -> theme.isDarkMode()).findFirst().orElseThrow());
                later(1000, () -> {
                    source(box, "Dark resize 980");
                    capture("form-source-dark-980");
                    next.run();
                });
            } else {
                var viewport = (ScrollPane) find("#puls-viewport-form");
                double old = viewport.getVvalue();
                var bounds = screen(viewport.lookup(".viewport"));
                robot.mouseMove(bounds.getMinX() + 8, bounds.getMinY() + 200);
                robot.mouseWheel(5);
                later(340, () -> {
                    need(viewport.getVvalue() > old, "实际鼠标滚轮滚动外层正文");
                    next.run();
                });
            }
        });
    }

    private void feedback() {
        stage.setWidth(1280);
        DefaultEventBus.getInstance().publish(new NavEvent(PulsFeedbackPage.class));
        later(620, () -> scrollTo(find("#puls-feedback-modal-open"), 0));
    }

    private void scrollTo(Node open, int tries) {
        var pane = (ScrollPane) find("#puls-feedback-page .body > .scroll-pane");
        var viewport = pane.lookup(".viewport");
        var visible = screen(viewport);
        var btn = screen(open);
        if (btn.getCenterY() > visible.getMaxY() - 22 || btn.getCenterY() < visible.getMinY() + 22) {
            need(tries < 18, "无法用真实滚轮定位模态示例按钮");
            robot.mouseMove(visible.getMinX() + 10, visible.getMinY() + 220);
            robot.mouseWheel(btn.getCenterY() > visible.getMaxY() - 22 ? 2 : -2);
            later(210, () -> scrollTo(open, tries + 1));
            return;
        }
        double position = pane.getVvalue();
        capture("feedback-before-modal");
        click(open);
        later(450, () -> {
            var modal = (atlantafx.base.controls.ModalPane) find("#puls-feedback-modal");
            need(modal.isDisplay(), "物理点击实际打开模态层");
            var layer = screen(modal);
            var view = screen(viewport);
            need(Math.abs(layer.getWidth() - view.getWidth()) < 3
                && Math.abs(layer.getHeight() - view.getHeight()) < 3
                && Math.abs(layer.getMinX() - view.getMinX()) < 3
                && Math.abs(layer.getMinY() - view.getMinY()) < 3, "整个正文视口与遮罩几何一致：" + layer + " vs " + view);
            var dialog = screen(modal.getContent());
            need(Math.abs(dialog.getCenterY() - view.getCenterY()) < 12
                && Math.abs(dialog.getCenterX() - view.getCenterX()) < 12, "对话框居中于视口");
            capture("feedback-modal-full-viewport");
            robot.keyType(KeyCode.ESCAPE);
            later(350, () -> {
                need(!modal.isDisplay() && Math.abs(pane.getVvalue() - position) < .01, "实际 Esc 关闭且保留滚动位置");
                System.out.printf("PULS_NATIVE_LAYOUT_ACTIONS_PASS: overlay %.0f×%.0f; retained outer vvalue %.4f%n",
                    view.getWidth(), view.getHeight(), pane.getVvalue());
                passed = true;
                stage.close();
                Platform.exit();
            });
        });
    }

    private Snippet.SourcePane source(Node box, String context) {
        var source = (Snippet.SourcePane) box.lookup(".snippet");
        need(source != null && source.getHeight() >= 120, context + " 源码应有可阅读高度，实际 "
            + (source == null ? -1 : source.getHeight()));
        var viewport = source.lookup(".viewport");
        need(viewport != null, context + " 具备原生滚动区域");
        var bounds = screen(viewport);
        need(source.isFitToWidth() && source.getContent().getLayoutBounds().getWidth() <= bounds.getWidth() + 1,
            context + " 源码在普通与缩窄窗口均保持可读换行");
        need(texts(source.getContent()).stream().anyMatch(text -> {
            Bounds glyph = text.localToScreen(text.getBoundsInLocal());
            return glyph != null && glyph.getHeight() > 7 && bounds.intersects(glyph);
        }), context + " 没有实际可见字形");
        System.out.printf("%s: scene %.0fx%.0f, source %.0fx%.0f; clipped viewport %.0fx%.0f%n",
            context, stage.getScene().getWidth(), stage.getScene().getHeight(), source.getWidth(),
            source.getHeight(), bounds.getWidth(), bounds.getHeight());
        return source;
    }

    private static List<Text> texts(Node node) {
        if (node instanceof Text text) return List.of(text);
        if (node instanceof Parent parent) {
            return parent.getChildrenUnmodifiable().stream().flatMap(child -> texts(child).stream()).toList();
        }
        return List.of();
    }

    private void tab(Node box, String title) {
        var tab = box.lookupAll(".label").stream()
            .filter(node -> node instanceof Label label && label.getText().equals(title)).findFirst().orElseThrow();
        click(tab);
    }

    private void clickNav(String title) {
        var node = stage.getScene().getRoot().lookupAll(".tree-cell").stream()
            .filter(item -> item instanceof TreeCell<?> cell && cell.getItem() instanceof Nav nav && nav.title().equals(title))
            .findFirst().orElseThrow();
        click(node.lookup(".title"));
    }

    private Node find(String selector) {
        var node = stage.getScene().lookup(selector);
        if (node == null) throw new AssertionError("实际场景找不到 " + selector);
        return node;
    }

    private void click(Node node) {
        var bounds = screen(node);
        robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
        robot.mouseClick(MouseButton.PRIMARY);
    }

    private static Bounds screen(Node node) {
        return node.localToScreen(node.getBoundsInLocal());
    }

    private void capture(String name) {
        String path = System.getProperty("puls.layout.qa.output", "");
        if (path.isBlank()) return;
        try {
            ImageIO.write(SwingFXUtils.fromFXImage(stage.getScene().snapshot(null), null), "png", new File(path, name + ".png"));
        } catch (Exception failure) {
            throw new AssertionError("无法保存验证截图", failure);
        }
    }

    private void later(int delay, Runnable task) {
        var timer = new PauseTransition(Duration.millis(delay));
        timer.setOnFinished(_ -> {
            try {
                task.run();
            } catch (Throwable failure) {
                failure.printStackTrace();
                stage.close();
                Platform.exit();
            }
        });
        timer.play();
    }

    private void await(BooleanSupplier condition, int remaining, String failure, Runnable ready) {
        if (condition.getAsBoolean()) {
            ready.run();
        } else {
            need(remaining > 0, failure);
            later(160, () -> await(condition, remaining - 1, failure, ready));
        }
    }

    private static void need(boolean actual, String requirement) {
        if (!actual) throw new AssertionError(requirement);
    }

    @Override public void stop() {
        if (!passed) System.exit(1);
    }

    public static void main(String[] args) { launch(args); }
}
