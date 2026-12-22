/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.*;
import javafx.animation.PauseTransition;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.util.Duration;

public final class PlusCloseChromeProbe extends Application {
    private static boolean passed;
    private Robot robot;
    private Stage stage;
    private final StackPane root = new StackPane();
    private final Button previous = new Button("先前按钮");
    private Button close;
    private int clicks;

    @Override public void start(Stage stage) {
        this.stage = stage;
        close = PlusCloseButton.create("关闭测试");
        close.setOnAction(_ -> clicks++);
        PlusCloseButton.style(close);
        var toolbar = new HBox(12, previous, close);
        root.getChildren().add(toolbar);
        var scene = new Scene(root, 384, 352);
        scene.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        stage.setScene(scene);
        stage.show();
        robot = new Robot();
        stage.toFront();
        previous.requestFocus();
        after(450, () -> {
            verifyIdle(close, "关闭测试");
            var iconColor = glyph(close).getStroke();
            var location = close.localToScreen(close.getBoundsInLocal());
            robot.mouseMove(location.getCenterX(), location.getCenterY());
            after(140, () -> {
                need(close.isHover() && !isTransparent(close), "真实悬停绘制轻底");
                need(glyph(close).getStroke() != iconColor && close.getWidth() == 28, "悬停更清晰，尺寸不变");
                robot.mouseMove(location.getMaxX() + 100, location.getMaxY() + 50);
                robot.keyType(KeyCode.TAB);
                after(170, () -> {
                    need(close.isFocused() && close.isFocusVisible(), "Tab 进入真实键盘焦点");
                    need(close.getBorder().getStrokes().getFirst().getTopStroke() instanceof Color stroke
                        && stroke.getOpacity() > 0, "键盘焦点可见且不改变尺寸");
                    robot.keyType(KeyCode.SPACE);
                    after(120, () -> {
                        need(clicks == 1, "空格触发原生动作");
                        messageBox();
                    });
                });
            });
        });
    }

    private void messageBox() {
        var outcome = MessageBox.confirm(root, "这一段使用自然宽度，测试窄窗口的关闭按钮与卡片边界。", "消息对话框",
            options -> options.distinguishCancelAndClose(true));
        after(250, () -> {
            var control = (Button)root.lookup("#message-box-close");
            var card = (Region)root.lookup(".ap-message-box-card");
            verifyIdle(control, "关闭消息弹框");
            need(card.getEffect() instanceof DropShadow shadow && shadow.getRadius() <= 12, "消息弹框只保留轻阴影");
            var bounds = card.localToScene(card.getBoundsInLocal());
            need(bounds.getMinX() >= 0 && bounds.getMaxX() <= stage.getScene().getWidth(), "384px 窗口纵向内容布局未越界");
            control.fire();
            after(120, () -> {
                need(outcome.result().toCompletableFuture().join().reason() == MessageBox.Reason.CLOSE_BUTTON, "消息弹框关闭原因未丢失");
                notifications();
            });
        });
    }

    private void notifications() {
        stage.getScene().setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        var center = PlusNotification.install(root);
        var notice = center.show(new PlusNotification.Options("深色通知", "窄窗口", PlusNotification.Tone.INFO,
            PlusNotification.Position.TOP_RIGHT, Duration.ZERO));
        after(220, () -> {
            var close = (Button)root.lookup(".plus-notification-close");
            verifyIdle(close, "关闭通知");
            var tray = new PlusTrayNotification(stage, "深色桌面通知", "跟随宿主场景的主题", PlusNotification.Tone.INFO);
            tray.setAnimation(PlusTrayNotification.Animation.NONE);
            tray.showPersistent();
            after(180, () -> {
                var trayClose = (Button)tray.getWindow().getScene().lookup(".plus-notification-close");
                verifyIdle(trayClose, "关闭通知");
                var trayCard = tray.getWindow().getScene().lookup(".plus-tray-card");
                need(trayCard.getEffect() instanceof DropShadow shadow && shadow.getRadius() <= 12, "桌面通知采用克制的自定义阴影");
                var darkStroke = glyph(trayClose).getStroke();
                need(darkStroke.equals(glyph(close).getStroke()), "桌面和应用内关闭图标使用同主题");
                stage.getScene().setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
                after(170, () -> {
                    need(!darkStroke.equals(glyph(trayClose).getStroke()), "桌面通知即时收到场景的主题变更");
                    trayClose.fire();
                    close.fire();
                    need(!tray.isShowing() && !notice.isShowing(), "桌面与应用内按钮实际关闭");
                    center.close();
                    System.out.println("PLUS_CLOSE_CHROME_PASS: 384px light/dark, idle/hover/focus-visible, Tab+Space, Box and Tray live");
                    passed = true;
                    Platform.exit();
                });
            });
        });
    }

    private static SVGPath glyph(Button button) { return (SVGPath) button.getGraphic(); }
    private static boolean isTransparent(Button button) {
        return button.getBackground() == null || button.getBackground().getFills().stream()
            .allMatch(f -> f.getFill() instanceof Color c && c.getOpacity() == 0);
    }
    private static void verifyIdle(Button button, String label) {
        need(button != null && label.equals(button.getAccessibleText()) && button.getText().isEmpty()
            && button.getGraphic() instanceof SVGPath && isTransparent(button) && button.getEffect() == null
            && button.getWidth() == 28 && button.getHeight() == 28, "关闭按钮一致：" + label);
    }
    private static void need(boolean condition, String name) { if (!condition) throw new AssertionError(name); }
    private static void after(double millis, Runnable action) {
        var delay = new PauseTransition(Duration.millis(millis));
        delay.setOnFinished(_ -> {
            try { action.run(); } catch (Throwable error) { error.printStackTrace(); Platform.exit(); }
        });
        delay.play();
    }
    public static void main(String[] args) { launch(args); if (!passed) System.exit(1); }
}
