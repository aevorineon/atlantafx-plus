/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxplus.controls.PlusTrayNotification;
import io.github.aevorineon.atlantafxplus.controls.PlusNotification;
import io.github.aevorineon.atlantafxplus.samples.MessageBoxDocExamples;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

/** 原生桌面角落窗、语义图标和提交后提示的一体化回归。 */
public final class PlusCommerceFeedbackProbe extends Application {
    private static boolean passed;
    private final StackPane root = new StackPane();
    private Stage stage;

    public static void main(String[] args) { launch(args); if (!passed) System.exit(1); }

    @Override public void start(Stage stage) {
        this.stage = stage;
        String theme = System.getProperty("plus.qa.theme", "light");
        if (!"modena".equals(theme)) {
            Application.setUserAgentStylesheet("/atlantafx/base/theme/primer-" + theme + ".css");
        }
        stage.setScene(new Scene(root, 444, 420));
        stage.show();
        var host = PlusNotification.install(root);
        for (var tone : PlusNotification.Tone.values()) host.show(new PlusNotification.Options(
            tone.name(), "圆形语义图标", tone, PlusNotification.Position.TOP_RIGHT, Duration.ZERO));
        after(200, () -> {
            var disks = root.lookupAll(".plus-notification-icon-disk");
            need(disks.size() == 5 && disks.stream().allMatch(n -> n instanceof Circle c && c.getRadius() > 0
                && c.getFill() instanceof Color color && color.getOpacity() == 1), "五种实心圆形状态图标");
            need(disks.stream().map(n -> ((Circle)n).getFill()).distinct().count() == 5, "实际着色区分五种状态");
            host.close();
            tray();
        });
    }

    private void tray() {
        var tray = new PlusTrayNotification(stage, "保存完成", "这是一条桌面通知。", PlusNotification.Tone.SUCCESS);
        tray.setAccent(Color.DARKVIOLET);
        tray.setAnimation(PlusTrayNotification.Animation.NONE);
        tray.showPersistent();
        after(190, () -> {
            var window = tray.getWindow();
            var card = (Region) window.getScene().lookup(".plus-tray-card");
            var icon = (Region)window.getScene().lookup(".plus-tray-icon-slot");
            var body = window.getScene().lookup(".plus-tray-body");
            var close = (Button)window.getScene().lookup(".plus-notification-close");
            need(window.getWidth() <= 417 && card.getHeight() >= 71 && card.getHeight() < 105,
                "桌面通知紧凑且内容可伸展");
            need(window.getScene().lookup(".plus-tray-accent") == null, "不再有全高色条");
            need(icon.getWidth() == 36 && icon.getHeight() == 36 && icon.localToScene(icon.getBoundsInLocal()).getMaxX() <
                body.localToScene(body.getBoundsInLocal()).getMinX(), "图标与正文独立布局");
            need(icon.lookupAll(".plus-tray-custom-halo").stream().anyMatch(n -> n instanceof Circle c &&
                c.isVisible() && c.getOpacity() < .3 && Color.DARKVIOLET.equals(c.getFill())), "自定义色仅用于徽标浅底");
            need(close.localToScene(close.getBoundsInLocal()).getMaxX() > 375 && close.getText().isEmpty(), "右上角无文字关闭");
            close.fire();
            need(!tray.isShowing(), "独立窗口关闭");
            demo("confirm");
            after(180, () -> {
                button("#message-box-confirm").fire();
                after(160, () -> {
                    need(visibleToast("演示记录已移除"), "确认后在宿主真实显示成功提示");
                    dismissToast();
                    demo("prompt");
                    after(150, this::prompt);
                });
            });
        });
    }

    private void prompt() {
        button("#message-box-confirm").fire();
        need(root.lookup("#message-box-overlay") != null && !visibleToast("已记录"), "无效提交不退出、不提示成功");
        ((TextField)root.lookup("#message-box-input")).setText("reader@example.com");
        button("#message-box-confirm").fire();
        after(160, () -> {
            need(visibleToast("已记录：reader@example.com"), "提交后提示具有实际输入");
            dismissToast();
            demo("distinguishable-close-cancel");
            after(160, () -> {
                button("#message-box-close").fire();
                after(160, () -> {
                    need(visibleToast("留在当前页面。"), "关闭和取消仍是不同反馈");
                    dismissToast();
                    passed = true;
                    System.out.println("PLUS_COMMERCE_FEEDBACK_PASS: 5 circles; compact desktop card / 36px local status badge; confirm, invalid/valid prompt and close toasts");
                    Platform.exit();
                });
            });
        });
    }

    private void demo(String id) {
        var example = MessageBoxDocExamples.examples().stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow();
        root.getChildren().setAll(example.preview().get());
        button("#message-box-example-trigger").fire();
    }

    private boolean visibleToast(String text) {
        return popupWindows().stream().map(w -> w.getScene().lookup(".ap-message-toast-text"))
            .anyMatch(n -> n instanceof Label label && label.getText().contains(text));
    }

    private List<Popup> popupWindows() {
        return Window.getWindows().stream().filter(w -> w instanceof Popup p && p.getOwnerWindow() == stage &&
            p.isShowing() && p.getScene().lookup("#plus-message-toast") != null).map(Popup.class::cast).toList();
    }

    private void dismissToast() { popupWindows().forEach(Popup::hide); }
    private Button button(String selector) { return (Button)root.lookup(selector); }
    private static void need(boolean yes, String reason) { if (!yes) throw new AssertionError(reason); }
    private static void after(double millis, Runnable action) {
        var delay = new PauseTransition(Duration.millis(millis));
        delay.setOnFinished(_ -> { try { action.run(); } catch (Throwable error) { error.printStackTrace(); Platform.exit(); } });
        delay.play();
    }
}
