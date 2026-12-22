/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.CupertinoDark;
import atlantafx.base.theme.CupertinoLight;
import atlantafx.base.theme.Dracula;
import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OrderStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

/** 在真实独立订单窗口中核对 13 套主题下的订单表单与第二层批量选品。 */
public final class OrderNestedSurfacesProbe {
    private static Stage stage;
    private static Robot robot;
    private static final String OPEN_ORDERS = "#orders-nav-orders";
    private static final String OPEN_EDITOR = "#orders-new";
    private static final String OPEN_PICKER = "#order-bulk-lines";
    private static final String PICKER_CONTROL = "#order-bulk-transfer";

    public static void main(String[] args) throws Exception {
        Path folder = Files.createTempDirectory("puls-orders-nested-surfaces-");
        Path file = folder.resolve("workspace.dat");
        System.setProperty("puls.orders.file", file.toString());
        List<Theme> themes = new ArrayList<>(ScaffoldThemes.all());
        themes.addAll(List.of(new PrimerLight(), new PrimerDark(), new NordLight(), new NordDark(),
            new CupertinoLight(), new CupertinoDark(), new Dracula()));
        var ready = new FutureTask<>(() -> { Platform.setImplicitExit(false); return null; });
        Platform.startup(ready);
        ready.get(20, TimeUnit.SECONDS);
        try {
            fx(() -> {
                stage = new Stage();
                new OrderManagementApp().start(stage);
                stage.setWidth(860);
                stage.setHeight(610);
                stage.centerOnScreen();
                stage.toFront();
                stage.requestFocus();
                robot = new Robot();
                return null;
            });
            await(() -> find(stage.getScene(), OPEN_ORDERS) != null, "订单入口不可见");
            fx(() -> {
                var nav = find(stage.getScene(), OPEN_ORDERS);
                var bounds = nav.localToScreen(nav.getLayoutBounds());
                robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
                robot.mouseClick(MouseButton.PRIMARY);
                return null;
            });
            await(() -> find(stage.getScene(), OPEN_EDITOR) != null, "订单页不可见");
            byte[] unchanged = Files.readAllBytes(file);
            for (var theme : themes) {
                fx(() -> { ThemeManager.instance().setTheme(theme); return null; });
                await(() -> ThemeManager.instance().getTheme() == theme, "主题没有生效");
                final var ownerBefore = fx(() -> stage.getScene().snapshot(null));
                open(() -> find(stage.getScene(), OPEN_EDITOR));
                await(() -> dialogWith(OPEN_PICKER) != null, "订单编辑未显示 " + theme.getName());
                final var orderWindow = fx(() -> dialogWith(OPEN_PICKER));
                final var editorBefore = fx(() -> orderWindow.getScene().snapshot(null));
                final var editorEffect = fx(() -> orderWindow.getScene().getRoot().getEffect());
                final var ownerDuring = fx(() -> stage.getScene().snapshot(null));
                fx(() -> {
                    check(dimmed(ownerBefore, ownerDuring), "订单页没有可辨识的遮罩 " + theme.getName());
                    verifyDialog(orderWindow, theme);
                    return null;
                });
                open(() -> find(orderWindow.getScene(), OPEN_PICKER));
                await(() -> dialogWith(PICKER_CONTROL) != null, "真实批量选品未显示 " + theme.getName());
                final var pickerWindow = fx(() -> dialogWith(PICKER_CONTROL));
                fx(() -> {
                    check(dimmed(editorBefore, orderWindow.getScene().snapshot(null)),
                        "第二层弹窗没有将订单编辑与选品区分 " + theme.getName());
                    verifyDialog(pickerWindow, theme);
                    var picker = find(pickerWindow.getScene(), PICKER_CONTROL);
                    var bounds = picker.localToScreen(picker.getBoundsInLocal());
                    check(bounds.getWidth() > 365 && bounds.getHeight() > 145,
                        "窄窗穿梭选择区域不可用 " + theme.getName() + " " + bounds);
                    var close = (Button) find(pickerWindow.getScene(), "#commerce-dialog-close");
                    check(close.getAccessibleText() != null && !close.getAccessibleText().isBlank(),
                        "嵌套弹窗关闭没有可访问名称");
                    return null;
                });
                if (theme instanceof PrimerLight || theme instanceof PrimerDark) {
                    await(() -> pickerWindow.isFocused(), "选品弹窗未获得键盘输入 " + theme.getName());
                    fx(() -> { robot.keyType(KeyCode.TAB); return null; });
                    await(() -> pickerWindow.isFocused() && pickerWindow.getScene().getFocusOwner() != null,
                        "Tab 从选品弹窗泄漏到父窗 " + theme.getName());
                    fx(() -> { robot.keyType(KeyCode.ESCAPE); return null; });
                } else {
                    fx(() -> {
                        ((Button) find(pickerWindow.getScene(), "#commerce-dialog-close")).fire();
                        return null;
                    });
                }
                await(() -> !pickerWindow.isShowing() && orderWindow.isShowing(),
                    "取消选品不应关闭外层订单 " + theme.getName());
                await(() -> orderWindow.getScene().getRoot().getEffect() == editorEffect,
                    "嵌套弹窗关闭后不应残留调光 " + theme.getName());
                fx(() -> {
                    ((Button) find(orderWindow.getScene(), "#commerce-dialog-close")).fire();
                    return null;
                });
                await(() -> !orderWindow.isShowing() && stage.isShowing(),
                    "关闭订单不应关闭主窗口 " + theme.getName());
                await(() -> find(stage.getScene(), ".orders-dialog-scrim") == null,
                    "订单弹窗关闭后不应残留遮罩 " + theme.getName());
                System.out.println("NESTED_SURFACES " + theme.getName());
            }
            check(java.util.Arrays.equals(unchanged, Files.readAllBytes(file)) && OrderStore.open(file).orders().isEmpty(),
                "关闭或取消窗口不应写入订单");
        } finally {
            fx(() -> { for (var w : List.copyOf(Window.getWindows())) w.hide(); return null; });
            Platform.exit();
            try (var items = Files.list(folder)) {
                for (Path item : items.toList()) Files.deleteIfExists(item);
            }
            Files.deleteIfExists(folder);
        }
        System.out.println("ORDER NESTED SURFACES PASS: 13 real themes; owner and nested scrims; visible separated action footer; compact order editor and Transfer; Esc only closes top dialog; ledger unchanged");
    }

    private static void verifyDialog(Window dialog, Theme theme) {
        var scene = dialog.getScene();
        var pane = (DialogPane) find(scene, ".commerce-dialog");
        check(pane != null, "没有订单台独立弹窗卡片");
        var pixels = scene.snapshot(null);
        var footer = find(scene, ".button-bar");
        var submit = find(scene, "#commerce-save");
        check(footer != null && submit != null, "缺少可见操作栏");
        var bounds = pane.localToScene(pane.getLayoutBounds());
        var action = footer.localToScene(footer.getLayoutBounds());
        var button = submit.localToScreen(submit.getLayoutBounds());
        check(action.getHeight() > 30 && button.getWidth() >= 50
            && inside(dialog, button, 3), "底部按钮被截断 " + theme.getName());
        double x = Math.max(bounds.getMinX() + 28, action.getMinX() + 20);
        Color bodyPixel = pixel(pixels, x, action.getMinY() - 6);
        Color footerPixel = pixel(pixels, x, action.getMaxY() - 12);
        check(footerPixel.getOpacity() >= .98 && bodyPixel.getOpacity() >= .98
            && distance(bodyPixel, footerPixel) >= .018,
            "弹窗底部操作区没有独立视觉表面 " + theme.getName() + " " + bodyPixel + "/" + footerPixel);
    }

    private static boolean inside(Window window, Bounds b, double tolerance) {
        return b.getMinX() >= window.getX() - tolerance && b.getMinY() >= window.getY() - tolerance
            && b.getMaxX() <= window.getX() + window.getWidth() + tolerance
            && b.getMaxY() <= window.getY() + window.getHeight() + tolerance;
    }

    private static boolean dimmed(WritableImage unmasked, WritableImage masked) {
        // 取远离文字、焦点描边与边缘圆角的两条稳定竖线，不因子窗口遮挡而误判。
        int width = (int) Math.min(unmasked.getWidth(), masked.getWidth());
        int height = (int) Math.min(unmasked.getHeight(), masked.getHeight());
        int matches = 0;
        for (int x : new int[] { 12, width - 15 }) {
            for (int y : new int[] { height / 4, height / 2, height * 3 / 4 }) {
                if (distance(pixel(unmasked, x, y), pixel(masked, x, y)) >= .018) matches++;
            }
        }
        return matches >= 4;
    }

    private static double distance(Color a, Color b) {
        return Math.max(Math.abs(a.getRed() - b.getRed()),
            Math.max(Math.abs(a.getGreen() - b.getGreen()), Math.abs(a.getBlue() - b.getBlue())));
    }

    private static Color pixel(WritableImage image, double x, double y) {
        return image.getPixelReader().getColor(Math.clamp((int) x, 0, (int) image.getWidth() - 1),
            Math.clamp((int) y, 0, (int) image.getHeight() - 1));
    }

    private static Window dialogWith(String selector) {
        return List.copyOf(Window.getWindows()).stream().filter(w -> w != stage && w.isShowing()
            && w.getScene() != null && find(w.getScene(), selector) != null).findFirst().orElse(null);
    }

    private static Node find(Scene scene, String selector) {
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        return scene.getRoot().lookup(selector);
    }

    private static void open(Callable<Node> source) {
        Platform.runLater(() -> {
            try { ((Button) source.call()).fire(); } // showAndWait 需要嵌套事件循环。
            catch (Exception e) { throw new RuntimeException(e); }
        });
    }

    private static <T> T fx(Callable<T> task) throws Exception {
        var call = new FutureTask<>(task);
        Platform.runLater(call);
        return call.get(25, TimeUnit.SECONDS);
    }

    private static void await(Callable<Boolean> condition, String error) throws Exception {
        for (int i = 0; i < 90; i++) {
            if (fx(condition)) return;
            Thread.sleep(50);
        }
        throw new AssertionError(error);
    }

    private static void check(boolean condition, String error) {
        if (!condition) throw new AssertionError(error);
    }
}
