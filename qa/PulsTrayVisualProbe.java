/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.*;
import io.github.aevorineon.atlantafxpuls.controls.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.*;
import javax.imageio.ImageIO;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 对实际桌面角落窗口量测几何、语义色和内容可读性，并检测旧色条是否回归。 */
public final class PulsTrayVisualProbe extends Application {
    private static boolean passed;
    private final List<Theme> themes = new ArrayList<>(List.of(new PrimerLight(), new PrimerDark(),
        new NordLight(), new NordDark(), new CupertinoLight(), new CupertinoDark(), new Dracula()));
    private final List<PulsNotification.CloseReason> outcomes = new ArrayList<>();
    private final List<PaintSample> samples = new ArrayList<>();
    private Stage owner;
    private PlusTrayNotification tray;
    private int index;

    @Override public void start(Stage stage) {
        owner = stage;
        themes.addAll(ScaffoldThemes.all());
        stage.setScene(new Scene(new StackPane(new Label("宿主工作台")), 840, 570));
        stage.show();
        tray = new PlusTrayNotification(owner, "交接复核已保存", "订单标签末四位核对成功，发货状态未变更。",
            PulsNotification.Tone.SUCCESS);
        tray.setAnimation(PlusTrayNotification.Animation.NONE);
        tray.setOnDismissed(outcomes::add);
        tray.showPersistent();
        nextTheme();
    }

    private void nextTheme() {
        if (index == themes.size()) {
            need(samples.stream().distinct().count() >= 10, "期望主题切换后出现不同的实绘令牌： " + samples);
            resetAccentAndClose();
            return;
        }
        var theme = themes.get(index++);
        owner.getScene().setUserAgentStylesheet(theme.getUserAgentStylesheet());
        after(80, () -> {
            var scene = tray.getWindow().getScene();
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            var card = (Region)scene.lookup(".puls-tray-card");
            var icon = (Region)scene.lookup(".puls-tray-icon-slot");
            var body = (Region)scene.lookup(".puls-tray-body");
            var close = (Button)scene.lookup(".puls-notification-close");
            var title = (Label)scene.lookup(".puls-notification-title");
            var label = (Label)scene.lookup(".puls-notification-text");
            var halo = (Circle)scene.lookup(".puls-tray-semantic-halo");
            var disk = (Circle)scene.lookup(".puls-notification-icon-disk");
            var mark = (SVGPath)scene.lookup(".puls-notification-icon-mark");
            var surface = (Color)card.getBackground().getFills().getFirst().getFill();
            var haloColor = (Color)halo.getFill();
            var titleColor = (Color)title.getTextFill();
            var bodyColor = (Color)label.getTextFill();
            var haloComposite = surface.interpolate(haloColor, halo.getOpacity());
            var fg = (Color)mark.getStroke();
            var bg = (Color)disk.getFill();
            var name = theme.getName();

            need(surface.isOpaque(), name + " 背景不能透出下面的窗口");
            need(contrast(titleColor, surface) >= 4.5 && contrast(bodyColor, surface) >= 4.5,
                name + " 标题与正文对比度 " + contrast(titleColor, surface) + " / " + contrast(bodyColor, surface));
            need(contrast(fg, bg) >= 3, name + " 状态符号可辨认：" + contrast(fg, bg));
            need(contrast(haloComposite, surface) < 1.45, name + " 徽标底色足够克制");
            need(halo.isVisible() && halo.getRadius() == 18 && icon.getWidth() == 36 && icon.getHeight() == 36,
                name + " 状态色必须局部化");
            need(scene.lookup(".puls-tray-accent") == null, name + " 没有全高彩条");
            Bounds cardBounds = card.localToScene(card.getLayoutBounds());
            Bounds iconBounds = icon.localToScene(icon.getLayoutBounds());
            Bounds bodyBounds = body.localToScene(body.getLayoutBounds());
            Bounds closeBounds = close.localToScene(close.getLayoutBounds());
            need(bodyBounds.getMinX() - iconBounds.getMaxX() >= 9
                && closeBounds.getMinX() - bodyBounds.getMaxX() >= 6, name + " 图形、正文和关闭按钮不能相交");
            need(cardBounds.getWidth() > 375 && cardBounds.getWidth() <= 392 && cardBounds.getHeight() >= 72,
                name + " 卡片几何");
            need(card.getEffect() instanceof DropShadow shadow && shadow.getRadius() == 10
                && shadow.getColor().getOpacity() <= .25,
                name + " 不超过轻量阴影");
            need(Objects.equals(close.getAccessibleText(), "关闭通知") && close.getText().isEmpty(),
                name + " 关闭动作可访问");
            var visual = Screen.getPrimary().getVisualBounds();
            var window = tray.getWindow();
            need(window.getX() + window.getWidth() <= visual.getMaxX() + 1
                && window.getY() + window.getHeight() <= visual.getMaxY() + 1, "通知保持在屏幕可视范围");
            samples.add(new PaintSample(surface, titleColor, bodyColor, haloColor));
            if (index <= 2) snapshot(scene, index == 1 ? "desktop-tray-light.png" : "desktop-tray-dark.png");
            nextTheme();
        });
    }

    private void resetAccentAndClose() {
        var scene = tray.getWindow().getScene();
        var custom = (Circle)scene.lookup(".puls-tray-custom-halo");
        var halo = (Circle)scene.lookup(".puls-tray-semantic-halo");
        tray.setAccent(Color.MEDIUMPURPLE);
        need(custom.isVisible() && custom.getRadius() == 18 && custom.getOpacity() < .25 && !halo.isVisible(),
            "自定义强调色仅覆盖小徽标");
        tray.setAccent(null);
        need(!custom.isVisible() && halo.isVisible(), "清除自定义后恢复语义徽标");
        ((Button)scene.lookup(".puls-notification-close")).fire();
        need(outcomes.equals(List.of(PulsNotification.CloseReason.USER)), "手动关闭回调一次");
        tray.setAnimation(PlusTrayNotification.Animation.FADE);
        tray.showFor(Duration.millis(180));
        after(800, () -> {
            need(!tray.isShowing() && outcomes.equals(List.of(PulsNotification.CloseReason.USER,
                PulsNotification.CloseReason.TIMEOUT)), "动画结束后计时且仅回调一次");
            checkLongCard();
        });
    }

    private void checkLongCard() {
        var custom = new javafx.scene.shape.Rectangle(140, 140, Color.web("#a36aea"));
        try (var longTray = new PlusTrayNotification(owner, "仓库订单对账结果待处理",
            "拣货结束后请先逐项核对订单台账和实物库位，确认商品与数量一致，再到履约工作台完成交接记录。".repeat(3),
            PulsNotification.Tone.WARNING, custom)) {
            longTray.setAnimation(PlusTrayNotification.Animation.NONE);
            longTray.showPersistent();
            var scene = longTray.getWindow().getScene();
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            var card = (Region)scene.lookup(".puls-tray-card");
            var slot = (Region)scene.lookup(".puls-tray-icon-slot");
            var body = (Region)scene.lookup(".puls-tray-body");
            var clip = slot.getClip();
            var label = (Label)scene.lookup(".puls-notification-text");
            need(slot.getWidth() == 36 && slot.getHeight() == 36 && clip.getLayoutBounds().getWidth() <= 36,
                "自定义图标即使超出，也不会扩大独立槽");
            need(body.localToScene(body.getLayoutBounds()).getMinX() > slot.localToScene(slot.getLayoutBounds()).getMaxX()
                && card.getHeight() > 95 && label.getHeight() > 40, "长文计入卡片高度，不与大图标相叠");
        }
        System.out.println("PULS_TRAY_VISUAL_PASS: 13 live themes, badge geometry, contrast, custom accent and graphic, user/time-out");
        passed = true;
        Platform.exit();
    }

    private record PaintSample(Color surface, Color title, Color body, Color accent) {}

    private static void snapshot(Scene scene, String name) {
        var dir = System.getProperty("puls.qa.screens");
        if (dir == null) return;
        try {
            var args = new SnapshotParameters();
            args.setFill(Color.TRANSPARENT);
            var image = scene.getRoot().snapshot(args, null);
            var writer = new BufferedImage((int)image.getWidth(), (int)image.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < writer.getHeight(); y++) for (int x = 0; x < writer.getWidth(); x++)
                writer.setRGB(x, y, image.getPixelReader().getArgb(x, y));
            ImageIO.write(writer, "PNG", Path.of(dir, name).toFile());
        } catch (Exception e) { throw new AssertionError(e); }
    }

    private static double contrast(Color a, Color b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }

    private static double luminance(Color c) {
        return .2126 * channel(c.getRed()) + .7152 * channel(c.getGreen()) + .0722 * channel(c.getBlue());
    }

    private static double channel(double n) {
        return n <= .04045 ? n / 12.92 : Math.pow((n + .055) / 1.055, 2.4);
    }

    private static void need(boolean ok, String label) { if (!ok) throw new AssertionError(label); }
    private static void after(double millis, Runnable action) {
        var delay = new PauseTransition(Duration.millis(millis));
        delay.setOnFinished(_ -> {
            try { action.run(); } catch (Throwable ex) { ex.printStackTrace(); Platform.exit(); }
        });
        delay.play();
    }
    public static void main(String[] args) { launch(args); if (!passed) System.exit(1); }
}
