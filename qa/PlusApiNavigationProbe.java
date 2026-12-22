/* SPDX-License-Identifier: MIT */
import atlantafx.sampler.Launcher;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.page.plus.PlusPages;
import atlantafx.sampler.theme.ThemeManager;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 在正式采样器里逐页打开右侧 API 入口并测量其真实可见布局。 */
public final class PlusApiNavigationProbe extends Application {
    private Stage stage;
    private Robot robot;
    private List<PlusPages.Entry> routes;
    private int count;
    private boolean dark;
    private boolean passed;

    @Override public void start(Stage stage) {
        this.stage = stage;
        new Launcher().start(stage);
        this.robot = new Robot();
        this.routes = PlusPages.entries();
        var themes = ThemeManager.getInstance();
        themes.setTheme(themes.getRepository().getAll().stream().filter(t -> !t.isDarkMode()).findFirst().orElseThrow());
        later(550, () -> open(0));
    }

    private void open(int index) {
        if (index == routes.size()) {
            if (!dark) {
                var themes = ThemeManager.getInstance();
                themes.setTheme(themes.getRepository().getAll().stream().filter(t -> t.isDarkMode()).findFirst().orElseThrow());
                dark = true;
                later(750, () -> open(0));
                return;
            }
            passed = true;
            System.out.println("PLUS_API_TOC_PASS: " + count + " 个实际右侧 API 点击（" + routes.size() + " 页，各验证亮暗主题）");
            Platform.exit();
            return;
        }
        var entry = routes.get(index);
        DefaultEventBus.getInstance().publish(new NavEvent(entry.pageClass()));
        later(270, () -> {
            var page = stage.getScene().lookup("#plus-page-" + entry.id());
            need(page != null, "加载正式路由 " + entry.id());
            var right = (ScrollPane)page.lookup("#plus-outline-scroll");
            need(right != null && right.isVisible(), "右侧原生可滚动目录 " + entry.id());
            var api = page.lookup("#plus-api-reference");
            need(api != null && api.lookupAll(".plus-api-signature").size() >= 4, "API 实际签名 " + entry.id());
            right.setVvalue(right.getVmax());
            later(110, () -> {
                var apiLink = right.lookupAll(".label").stream().filter(n -> n instanceof Label l && "API".equals(l.getText())).findFirst().orElseThrow();
                Bounds location = screen(apiLink);
                need(screen(right.lookup(".viewport")).contains(location.getCenterX(), location.getCenterY()), "目录末尾 API 仍能点击 " + entry.id());
                robot.mouseMove(location.getCenterX(), location.getCenterY());
                robot.mouseClick(MouseButton.PRIMARY);
                later(160, () -> {
                    var left = (ScrollPane)page.lookup("#plus-viewport-" + entry.id());
                    var visible = screen(left.lookup(".viewport"));
                    var first = api.lookupAll(".plus-api-heading").stream()
                        .filter(n -> screen(n).intersects(visible)).findFirst();
                    need(left.getVvalue() > 0 && first.isPresent(), "点击 API 后表头实际可见 " + entry.id());
                    need(api.getBoundsInParent().getWidth() <= visible.getWidth(), "API 不溢出 " + entry.id());
                    count++;
                    System.out.println((dark ? "暗色 " : "浅色 ") + entry.id() + " · " + api.lookupAll(".plus-api-signature").size() + " 项");
                    open(index + 1);
                });
            });
        });
    }

    private static Bounds screen(Node n) { return n.localToScreen(n.getBoundsInLocal()); }
    private static void need(boolean yes, String what) { if (!yes) throw new AssertionError(what); }
    private static void later(double ms, Runnable action) {
        var delay = new PauseTransition(Duration.millis(ms));
        delay.setOnFinished(e -> {
            try { action.run(); } catch (Throwable failed) { failed.printStackTrace(); Platform.exit(); }
        });
        delay.play();
    }
    public static void main(String[] args) { launch(args); }
    @Override public void stop() { if (!passed) System.exit(1); }
}
