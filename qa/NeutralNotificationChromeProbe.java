/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.Notification;
import io.github.aevorineon.atlantafxplus.controls.MessageBox;
import io.github.aevorineon.atlantafxplus.controls.PlusTrayNotification;
import io.github.aevorineon.atlantafxplus.controls.PlusNotification;
import io.github.aevorineon.atlantafxplus.controls.PlusMessageToast;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

/** 使用真实 Popup 测试全套主题、已打开时切换主题和不依赖 AtlantaFX 的默认颜色。 */
public final class NeutralNotificationChromeProbe {
    private static final List<String> THEMES = List.of("primer-light", "primer-dark", "nord-light", "nord-dark",
        "cupertino-light", "cupertino-dark", "dracula", "scaffold-clear-day", "scaffold-focus-oasis",
        "scaffold-amber-review", "scaffold-midnight-blue", "scaffold-graphite-night", "scaffold-mist-blue");

    public static void main(String[] args) throws Exception {
        var ready = new CountDownLatch(1);
        Platform.startup(ready::countDown);
        require(ready.await(20, TimeUnit.SECONDS), "JavaFX 启动");
        var task = new FutureTask<Void>(() -> {
            var notification = new Notification("本地库存 CSV 已保存。");
            notification.getStyleClass().add("success");
            notification.setGraphic(new Label("✓"));
            notification.setMaxSize(340, 90);
            var root = new StackPane(notification);
            var scene = new Scene(root, 960, 700);
            var stage = new Stage();
            stage.setScene(scene);
            stage.show();
            try {
                for (var theme : THEMES) verify(scene, root, notification, theme);
                for (var theme : List.of("primer-light", "nord-dark", "scaffold-focus-oasis", "scaffold-amber-review")) {
                    scene.setUserAgentStylesheet(themeUrl(theme));
                    verifyPairSurfaces(stage, root);
                }
                scene.setUserAgentStylesheet(null);  // 不使用宿主专用样式表，回到默认 Modena。
                try (var toast = PlusMessageToast.show(root, "默认主题可用", PlusMessageToast.Tone.INFO,
                    PlusMessageToast.Position.CENTER, Duration.ZERO)) {
                    require(toast.isShowing(), "无 AtlantaFX 仍能打开");
                    verifyToast(popups().getFirst());
                }

                scene.setUserAgentStylesheet(themeUrl("primer-light"));
                try (var toast = PlusMessageToast.show(root, "切换宿主主题后仍保留此条消息", PlusMessageToast.Tone.SUCCESS,
                    PlusMessageToast.Position.CENTER_RIGHT, Duration.ZERO)) {
                    var popup = popups().getFirst();
                    var originalFill = paper(popup);
                    scene.setUserAgentStylesheet(themeUrl("scaffold-midnight-blue"));
                    popup.applyCss();
                    require(!paper(popup).equals(originalFill) && toast.isShowing(), "已打开的 Popup 跟随新主题");
                    verifyToast(popup);
                }
            } finally { stage.close(); }
            return null;
        });
        Platform.runLater(task);
        try {
            task.get(50, TimeUnit.SECONDS);
            System.out.println("NEUTRAL_NOTIFICATION_CHROME_PASS: 13 themes x all five toast tones; "
                + "neutral size/color and rendered pixels, Primary/Info color and matching glyph across all four surfaces, stock Notification, open-popup theme change and Modena.");
        } finally { Platform.exit(); }
    }

    private static void verify(Scene scene, StackPane root, Notification notification, String theme) {
        scene.setUserAgentStylesheet(themeUrl(theme));
        root.applyCss();
        root.layout();
        var container = (Region) notification.lookup(".container");
        var fills = container.getBackground().getFills();
        require(fills.size() == 2 && fills.get(1).getInsets().getLeft() == fills.get(1).getInsets().getRight(),
            theme + ": AtlantaFX Notification 不应绘制额外左侧色条");
        verifyPixels(container, "AtlantaFX Notification / " + theme);
        var colors = new java.util.HashSet<>();
        var screens = new java.util.ArrayList<PlusMessageToast.Handle>();
        try {
            var tones = PlusMessageToast.Tone.values();
            for (int index = 0; index < tones.length; index++) {
                var tone = tones[index];
                screens.add(PlusMessageToast.show(root, tone.name() + "：操作结果", tone,
                    PlusMessageToast.Position.values()[index], Duration.ZERO));
            }
            require(popups().size() == tones.length, theme + ": 五种消息");
            for (var card : popups()) {
                verifyToast(card);
                colors.add(((Label) card.lookup(".ap-message-toast-symbol")).getTextFill());
            }
            var primary = (Label) popups().stream().filter(p -> p.getStyleClass().contains("ap-message-toast-primary"))
                .findFirst().orElseThrow().lookup(".ap-message-toast-symbol");
            var info = (Label) popups().stream().filter(p -> p.getStyleClass().contains("ap-message-toast-info"))
                .findFirst().orElseThrow().lookup(".ap-message-toast-symbol");
            require(primary.getText().equals(info.getText()) && "i".equals(info.getText()), theme + "：同形信息字标");
            distinguish((Color) primary.getTextFill(), (Color) info.getTextFill(), theme + " Toast");
            require(colors.size() == tones.length, theme + ": 五种状态图标的颜色应当可区分 " + colors);
        } finally { screens.forEach(PlusMessageToast.Handle::close); }
    }

    private static void verifyPairSurfaces(Stage stage, StackPane root) {
        try (var center = PlusNotification.install(root)) {
            for (var tone : List.of(PlusNotification.Tone.PRIMARY, PlusNotification.Tone.INFO)) {
                center.show(new PlusNotification.Options(tone.name(), "状态", tone,
                    PlusNotification.Position.TOP_RIGHT, Duration.ZERO));
            }
            root.applyCss();
            root.layout();
            var primary = root.lookup(".plus-notification-symbol-primary");
            var info = root.lookup(".plus-notification-symbol-info");
            require(mark(primary).equals(mark(info)), "Notification 使用相同的信息图标");
            distinguish(disk(primary), disk(info), "Notification");
        }
        var primary = new PlusTrayNotification(stage, "Primary", "状态", PlusNotification.Tone.PRIMARY);
        var info = new PlusTrayNotification(stage, "Info", "状态", PlusNotification.Tone.INFO);
        primary.setAnimation(PlusTrayNotification.Animation.NONE);
        info.setAnimation(PlusTrayNotification.Animation.NONE);
        try {
            primary.showPersistent();
            info.showPersistent();
            var p = primary.getWindow().getScene().getRoot();
            var i = info.getWindow().getScene().getRoot();
            p.applyCss();
            i.applyCss();
            require(mark(p).equals(mark(i)), "桌面通知使用相同的信息图标");
            distinguish(disk(p), disk(i), "Tray");
        } finally {
            info.close();
            primary.close();
        }
        var p = boxTone(root, MessageBox.Tone.PRIMARY);
        var i = boxTone(root, MessageBox.Tone.INFO);
        require(p.glyph.equals(i.glyph) && "i".equals(i.glyph), "MessageBox 使用相同的字标");
        distinguish(p.fill, i.fill, "MessageBox");
    }

    private record Mark(String glyph, Color fill) { }

    private static Mark boxTone(StackPane root, MessageBox.Tone tone) {
        var active = MessageBox.alert(root, "风格测试", "状态", options -> options.type(tone));
        try {
            root.applyCss();
            root.layout();
            var icon = (Label) root.lookup(".ap-message-box-icon");
            var fill = (Color) icon.getBackground().getFills().getFirst().getFill();
            require(contrast((Color) icon.getTextFill(), fill) >= 4.5, "MessageBox 信息图标文字对比");
            return new Mark(icon.getText(), fill);
        } finally { active.close(); }
    }

    private static String mark(javafx.scene.Node parent) {
        return ((SVGPath) parent.lookup(".plus-notification-icon-mark")).getContent();
    }
    private static Color disk(javafx.scene.Node parent) {
        return (Color) ((Circle) parent.lookup(".plus-notification-icon-disk")).getFill();
    }
    private static void distinguish(Color blue, Color gray, String where) {
        require(blue.getBlue() - blue.getRed() > .18 && gray.getSaturation() < .01,
            where + "：Primary 应为蓝色，Info 应为灰色：" + blue + " / " + gray);
    }

    private static String themeUrl(String name) { return "/atlantafx/base/theme/" + name + ".css"; }

    private static List<Region> popups() {
        return Window.getWindows().stream().filter(w -> w instanceof Popup && w.isShowing())
            .map(w -> w.getScene().lookup("#plus-message-toast")).filter(Region.class::isInstance)
            .map(Region.class::cast).toList();
    }

    private static Color paper(Region card) {
        card.applyCss();
        return (Color) card.getBackground().getFills().getFirst().getFill();
    }

    static void verifyToast(Region card) {
        card.applyCss();
        var stroke = card.getBorder().getStrokes().getFirst();
        var width = stroke.getWidths();
        require(stroke.getTopStroke().equals(stroke.getLeftStroke()) && stroke.getTopStroke().equals(stroke.getBottomStroke())
            && stroke.getTopStroke().equals(stroke.getRightStroke()) && width.getTop() == 1 && width.getLeft() == 1
            && width.getBottom() == 1 && width.getRight() == 1, "消息四边相同的中性色和 1 px 宽度");
        verifyPixels(card, "消息");
        var label = (Label) card.lookup(".ap-message-toast-text");
        require(contrast((Color) label.getTextFill(), paper(card)) >= 4.5, "消息正文 WCAG AA 最低对比");
        var icon = (Label) card.lookup(".ap-message-toast-symbol");
        var tint = (Color) icon.getBackground().getFills().getFirst().getFill();
        require(contrast((Color) icon.getTextFill(), tint) >= 4.5,
            "状态符号在徽章底上的最低对比：" + icon.getTextFill() + " / " + tint);
    }

    private static void verifyPixels(Region node, String description) {
        var settings = new SnapshotParameters();
        settings.setFill(Color.TRANSPARENT);
        // 只比较远离圆角与内部文字的中点像素，避免 DPI 和抗锯齿对边角的影响。
        var image = node.snapshot(settings, null);
        var pixels = image.getPixelReader();
        int width = (int) image.getWidth(), height = (int) image.getHeight();
        var upper = pixels.getColor(width / 2, 0);
        var left = pixels.getColor(0, height / 2);
        var lower = pixels.getColor(width / 2, height - 1);
        var right = pixels.getColor(width - 1, height / 2);
        require(delta(upper, left) <= .095 && delta(upper, lower) <= .095 && delta(upper, right) <= .095,
            description + "：四边的真实渲染不同：" + List.of(upper, left, lower, right));
    }

    private static double delta(Color a, Color b) {
        return Math.max(Math.max(Math.abs(a.getRed() - b.getRed()), Math.abs(a.getGreen() - b.getGreen())),
            Math.max(Math.abs(a.getBlue() - b.getBlue()), Math.abs(a.getOpacity() - b.getOpacity())));
    }

    private static double contrast(Color a, Color b) {
        var x = luminance(a);
        var y = luminance(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }

    private static double luminance(Color c) {
        return .2126 * linear(c.getRed()) + .7152 * linear(c.getGreen()) + .0722 * linear(c.getBlue());
    }

    private static double linear(double value) {
        return value <= .04045 ? value / 12.92 : Math.pow((value + .055) / 1.055, 2.4);
    }

    private static void require(boolean ok, String explanation) {
        if (!ok) throw new AssertionError(explanation);
    }
}
