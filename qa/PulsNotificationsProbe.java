/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxpuls.controls.*;
import io.github.aevorineon.atlantafxpuls.controls.PulsNotification.*;
import io.github.aevorineon.atlantafxpuls.samples.NotificationExamples;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.PrimerDark;
import javafx.animation.PauseTransition;
import javafx.application.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.util.Duration;
import java.util.ArrayList;
import java.util.List;

public class PulsNotificationsProbe extends Application {
    private static boolean passed;
    private final ArrayList<CloseReason> reasons = new ArrayList<>();
    private final StackPane host = new StackPane();
    private PulsNotification in;
    private Stage stage;
    private Handle timed;
    private PlusTrayNotification desktop;

    @Override public void start(Stage stage) {
        this.stage = stage;
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var root = new StackPane(host);
        stage.setScene(new Scene(root, 680, 470));
        stage.show();
        for (String id : List.of("notification", "tray-notification")) {
            var examples = NotificationExamples.examples(id);
            need(examples.size() == (id.equals("notification") ? 8 : 5), "正式示例数量");
            for (var ex : examples) {
                root.getChildren().setAll(ex.preview().get());
                root.applyCss(); root.layout();
                need(root.getChildren().getFirst().getLayoutBounds().getWidth() > 100, "预览挂接 " + ex.id());
            }
        }
        trayTypeExamples(root);
        root.getChildren().setAll(host);
        in = PulsNotification.install(host);
        need(in == PulsNotification.install(host), "同宿主复用");
        in.show(opts("上左", Position.TOP_LEFT, Duration.ZERO, true, false));
        in.show(opts("上右", Position.TOP_RIGHT, Duration.ZERO, true, false));
        in.show(opts("下左", Position.BOTTOM_LEFT, Duration.ZERO, true, false));
        in.show(opts("下右", Position.BOTTOM_RIGHT, Duration.ZERO, true, false));
        in.show(opts("堆叠", Position.TOP_RIGHT, Duration.ZERO, true, false));
        after(250, this::placement);
    }

    private void trayTypeExamples(StackPane root) {
        var types = NotificationExamples.examples("tray-notification").stream()
            .filter(example -> example.id().equals("desktop-types")).findFirst().orElseThrow();
        root.getChildren().setAll(types.preview().get());
        root.applyCss();
        root.layout();
        var colors = new java.util.HashSet<>();
        var symbols = new java.util.HashMap<>();
        for (var tone : Tone.values()) {
            String name = tone.name().toLowerCase(java.util.Locale.ROOT);
            ((Button)root.lookup("#puls-tray-type-" + name)).fire();
            var deck = Window.getWindows().stream().filter(w -> w instanceof Stage s && s.getOwner() == stage
                && name.equals(s.getTitle()) && s.isShowing()).findFirst().orElseThrow();
            var surface = deck.getScene().getRoot();
            surface.applyCss();
            colors.add(((javafx.scene.shape.Circle)surface.lookup(".puls-notification-icon-disk")).getFill());
            symbols.put(tone, ((javafx.scene.shape.SVGPath)surface.lookup(".puls-notification-icon-mark")).getContent());
        }
        need(colors.size() == 5 && symbols.get(Tone.PRIMARY).equals(symbols.get(Tone.INFO)), "五个真实桌面示例及共享信息图标");
        // 在正式的预览容器被切出时，最后一个桌面窗也应当关闭。
        root.getChildren().clear();
        need(Window.getWindows().stream().noneMatch(w -> w instanceof Stage s && s.getOwner() == stage), "离开示例清理独立通知");
    }

    private void placement() {
        need(in.getActiveCount() == 5, "四角与堆叠");
        var cards = in.lookupAll(".puls-notification-card");
        need(cards.size() == 5, "真实卡片");
        var right = cards.stream().filter(card -> card.lookupAll(".puls-notification-title").stream()
            .anyMatch(n -> n instanceof Label l && l.getText().equals("上右"))).findFirst().orElseThrow();
        var old = right.localToScreen(right.getBoundsInLocal());
        in.updateOffsets(Position.TOP_RIGHT, 44);
        after(180, () -> {
            need(right.localToScreen(right.getBoundsInLocal()).getMinY() > old.getMinY() + 20, "动态偏移");
            ((Button) right.lookup(".puls-notification-close")).fire();
            need(reasons.equals(List.of(CloseReason.USER)), "手动关闭回调");
            in.closeAll();
            need(in.getActiveCount() == 0 && reasons.size() == 5, "全部关闭无泄漏");
            setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
            timed = in.show(opts("定时", Position.TOP_RIGHT, Duration.millis(900), false, true));
            after(330, () -> {
                need(timed.isShowing() && in.lookup(".puls-notification-close") == null, "隐藏关闭按钮");
                var progress = (ProgressBar)in.lookup(".puls-notification-progress");
                need(progress != null && progress.getProgress() > 0 && progress.getProgress() < 1, "定时进度变化");
                after(750, this::desktop);
            });
        });
    }

    private void desktop() {
        need(!timed.isShowing() && reasons.getLast() == CloseReason.TIMEOUT, "定时关闭原因");
        desktop = new PlusTrayNotification(stage, "桌面提醒", "独立阶段", Tone.SUCCESS);
        desktop.setAnimation(PlusTrayNotification.Animation.POPUP);
        desktop.setOnDismissed(reasons::add);
        desktop.showPersistent();
        after(300, () -> {
            need(desktop.isShowing() && desktop.getWindow() instanceof Stage view && view.getOwner() == stage, "真实独立桌面窗口");
            var bounds = Screen.getPrimary().getVisualBounds();
            var view = desktop.getWindow();
            need(view.getX() >= bounds.getMinX() && view.getX() + view.getWidth() <= bounds.getMaxX() + 1, "通知在可用区");
            ((Button)view.getScene().lookup(".puls-notification-close")).fire();
            after(320, () -> {
                need(!desktop.isShowing() && reasons.getLast() == CloseReason.USER, "动画后关闭");
                desktop.setAnimation(PlusTrayNotification.Animation.FADE);
                desktop.showFor(Duration.millis(140));
                after(800, this::system);
            });
        });
    }

    private void system() {
        need(!desktop.isShowing() && reasons.getLast() == CloseReason.TIMEOUT, "桌面定时关闭");
        var tray = new SystemTrayNotifications("Puls QA");
        tray.show("QA", "测试平台能力", Tone.INFO).thenAccept(state -> Platform.runLater(() -> {
            tray.close();
            tray.show("QA", "已经回收", Tone.INFO).thenAccept(closed -> Platform.runLater(() -> {
                need(closed == SystemTrayNotifications.State.CLOSED, "系统图标释放后不能继续使用");
                in.close();
                need(in.getParent() == null, "通知层卸载");
                System.out.println("PULS_NOTIFICATIONS_PASS: 8+5 live examples; in-scene corners/stack/close/timer/progress; desktop Stage animation/timing; OS=" + state);
                passed = true;
                Platform.exit();
            }));
        }));
    }

    private Options opts(String title, Position position, Duration duration, boolean close, boolean progress) {
        return new Options(title, "正文", Tone.INFO, position, duration, 12, close, null, null, null,
            null, reasons::add, progress);
    }
    private static void need(boolean value, String reason) { if (!value) throw new AssertionError(reason); }
    private void after(double millis, Runnable action) {
        var timer = new PauseTransition(Duration.millis(millis));
        timer.setOnFinished(_ -> { try { action.run(); } catch (Throwable error) { error.printStackTrace(); Platform.exit(); } });
        timer.play();
    }
    public static void main(String[] args) { launch(args); if (!passed) System.exit(1); }
}
