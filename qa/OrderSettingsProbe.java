/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.ToggleLabel;
import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.OrderManagementApp;
import io.github.aevorineon.atlantafxplus.controls.Avatar;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * 对真实的订单入口执行三次独立进程验证：
 * 用相同的隔离 java.util.prefs.userRoot 和 plus.orders.file 参数，
 * 依次传入 write、read-reset、defaults。
 */
public final class OrderSettingsProbe {
    private static final String NAME = "测试操作员";
    private static final String TEAM = "测试仓库";
    private static final String THEME = "Nord Dark";
    private static Stage stage;
    private static Robot robot;

    public static void main(String[] args) throws Exception {
        check(System.getProperty("plus.orders.file") != null && System.getProperty("java.util.prefs.userRoot") != null,
            "须使用独立的订单文件和 Java Preferences 根目录");
        var mode = args.length == 0 ? "write" : args[0];
        var ready = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); ready.countDown(); });
        check(ready.await(25, TimeUnit.SECONDS), "JavaFX 未启动");
        try {
            fx(() -> {
                stage = new Stage();
                new OrderManagementApp().start(stage);
                stage.setWidth(860);
                stage.setHeight(610);
                stage.toFront();
                stage.requestFocus();
                robot = new Robot();
                return null;
            });
            if ("write".equals(mode)) writeSettings();
            else if ("read-reset".equals(mode)) readAndReset();
            else if ("defaults".equals(mode)) checkDefaults();
            else throw new IllegalArgumentException("未知验证模式：" + mode);
            System.out.println("ORDER_SETTINGS_PASS " + mode);
        } finally {
            fx(() -> { if (stage != null) stage.close(); return null; });
            Platform.exit();
        }
    }

    private static void writeSettings() throws Exception {
        waitFor(() -> active("overview"), "首次启动默认路由");
        Path workspace = Path.of(System.getProperty("plus.orders.file"));
        byte[] data = Files.readAllBytes(workspace);
        open();
        var baseline = fx(() -> ThemeManager.instance().getTheme().getName());
        fx(() -> {
            var chooser = themes();
            check(chooser.getItems().size() == 13, "主题数量");
            var resources = new HashSet<String>();
            for (var theme : chooser.getItems()) {
                chooser.setValue(theme);
                layout(stage.getScene().getRoot());
                check(ThemeManager.instance().getTheme() == theme, "实际主题未切换 " + theme.getName());
                check(theme.getUserAgentStylesheet().equals(Application.getUserAgentStylesheet()), "用户代理样式不一致");
                check(stage.getScene().getStylesheets().containsAll(PlusStyles.stylesheets()), "丢失 Plus 样式");
                resources.add(theme.getUserAgentStylesheet());
            }
            check(resources.size() == 13, "主题文件有重复");
            input("orders-profile-name").setText("不会保存");
            return null;
        });
        click("orders-nav-products");
        waitFor(() -> active("products") && ThemeManager.instance().getTheme().getName().equals(baseline),
            "离开设置未恢复已保存的主题");
        open();
        bringIntoView("orders-settings-theme-info");
        click("orders-settings-theme-info");
        waitFor(() -> textOutsideStage("13 套主题"), "主题说明未通过 Popover 显示");
        fx(() -> { robot.keyType(KeyCode.ESCAPE); return null; });
        waitFor(() -> !textOutsideStage("13 套主题"), "主题说明无法关闭");
        fx(() -> { input("orders-profile-name").setText("重读后丢弃"); return null; });
        bringIntoView("orders-settings-reload");
        click("orders-settings-reload");
        waitFor(() -> findPopupButton("读取") != null, "未提示重读会丢弃草稿");
        fx(() -> { clickNode(findPopupButton("读取")); return null; });
        waitFor(() -> input("orders-profile-name").getText().equals("本地操作员"), "重读没有丢弃草稿");
        fx(() -> { ((ScrollPane) require("orders-settings-scroll")).setVvalue(0); return null; });
        fx(() -> {
            check(input("orders-profile-name").getText().equals("本地操作员"), "未保存草稿泄露");
            input("orders-profile-name").setText("");
            return null;
        });
        click("orders-settings-save");
        waitFor(() -> label("orders-settings-status").getText().contains("不能为空"), "空名称未校验");
        fx(() -> {
            input("orders-profile-name").setText(NAME);
            input("orders-profile-team").setText(TEAM);
            check(((Avatar) require("orders-profile-avatar")).getInitials().equals("测试"), "头像未跟随资料更新");
            themes().setValue(themes().getItems().stream().filter(t -> t.getName().equals(THEME)).findFirst().orElseThrow());
            combo("orders-settings-home").getSelectionModel().select(2);
            return null;
        });

        click("orders-settings-help");
        waitFor(() -> node("ap-tour-mask") != null, "实际设置引导未显示");
        fx(() -> { robot.keyType(KeyCode.ESCAPE); return null; });
        waitFor(() -> node("ap-tour-mask") == null, "引导不能使用 Escape 关闭");

        bringIntoView("orders-settings-density-compact");
        click("orders-settings-density-compact");
        waitFor(() -> ((ToggleLabel) require("orders-settings-density-compact")).isSelected(), "分段密度未选中");
        bringIntoView("orders-settings-notification-test");
        click("orders-settings-notification-test");
        waitFor(() -> textInStage("应用内通知测试"), "关闭桌面通知时不显示应用内通知");
        bringIntoView("orders-settings-desktop");
        click("orders-settings-desktop");
        waitFor(() -> toggle("orders-settings-desktop").isSelected(), "桌面通知开关未选中");
        bringIntoView("orders-settings-notification-test");
        click("orders-settings-notification-test");
        waitFor(() -> Window.getWindows().stream().filter(Window::isShowing)
            .anyMatch(w -> w != stage && w.getScene() != null && textIn(w.getScene().getRoot(), "桌面通知测试")),
            "实际桌面提醒未显示");
        // 等提醒关闭后再点击，避免同一屏幕右上角浮层挡住实际的鼠标。
        waitFor(() -> Window.getWindows().stream().filter(Window::isShowing)
            .noneMatch(w -> w != stage && w.getScene() != null && textIn(w.getScene().getRoot(), "桌面通知测试")),
            "桌面提醒未按时关闭");
        click("orders-settings-save");
        waitFor(() -> label("orders-settings-status").getText().contains("个人设置已保存"), "没有保存成功反馈");
        waitFor(() -> textOutsideStage("个人设置已保存。"), "提交后没有显示独立的消息提示");
        waitFor(() -> dense(), "保存后导航未变为紧凑");
        check(Arrays.equals(data, Files.readAllBytes(workspace)), "个人设置改了订单文件");
        fx(() -> {
            stage.setWidth(1180);
            stage.setHeight(810);
            ((ScrollPane) require("orders-settings-scroll")).setVvalue(0);
            return null;
        });
        waitFor(() -> !textInStage("应用内通知测试") && !textInStage("工作区已刷新"), "应用内通知未按时关闭");
        screenshot();
    }

    private static void readAndReset() throws Exception {
        waitFor(() -> active("orders") && node("orders-table") != null, "独立进程没有打开设置的启动页");
        check(fx(() -> ThemeManager.instance().getTheme().getName().equals(THEME) && dense()), "外观未跨进程持久化");
        waitFor(() -> node("orders-personal-settings") == null && textInStage(NAME), "真实工作台未展示已保存名称");
        open();
        check(fx(() -> input("orders-profile-name").getText().equals(NAME) && input("orders-profile-team").getText().equals(TEAM)
            && ((ToggleLabel) require("orders-settings-density-compact")).isSelected()
            && toggle("orders-settings-desktop").isSelected() && combo("orders-settings-home").getSelectionModel().getSelectedIndex() == 2),
            "个人偏好未完整恢复");
        click("orders-settings-reset");
        waitFor(() -> findPopupButton("取消") != null, "恢复没有显示确认气泡");
        fx(() -> { clickNode(findPopupButton("取消")); return null; });
        waitFor(() -> findPopupButton("取消") == null, "取消不关闭恢复确认");
        check(fx(() -> input("orders-profile-name").getText().equals(NAME)), "取消时变更了设置");
        click("orders-settings-reset");
        waitFor(() -> findPopupButton("恢复") != null, "恢复确认按钮缺失");
        fx(() -> { clickNode(findPopupButton("恢复")); return null; });
        waitFor(() -> label("orders-settings-status").getText().contains("已恢复默认") && !dense(),
            "确认后没有恢复默认");
        check(fx(() -> !toggle("orders-settings-desktop").isSelected()
            && input("orders-profile-name").getText().equals("本地操作员")), "默认值不正确");
    }

    private static void checkDefaults() throws Exception {
        waitFor(() -> active("overview") && !dense(), "恢复默认后重启路由或密度不正确");
        open();
        check(fx(() -> input("orders-profile-name").getText().equals("本地操作员")
            && !toggle("orders-settings-desktop").isSelected()), "恢复默认未持久化");
    }

    private static void screenshot() throws Exception {
        var destination = System.getProperty("plus.qa.settings.screenshot");
        if (destination == null) return;
        Thread.sleep(300);
        var image = fx(() -> stage.getScene().snapshot(null));
        int width = (int) image.getWidth(), height = (int) image.getHeight();
        var png = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var pixels = image.getPixelReader();
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) png.setRGB(x, y, pixels.getArgb(x, y));
        javax.imageio.ImageIO.write(png, "png", Path.of(destination).toFile());
    }

    private static void bringIntoView(String id) throws Exception {
        fx(() -> {
            var scroll = (ScrollPane) require("orders-settings-scroll");
            var target = require(id);
            var content = scroll.getContent();
            Bounds targetOnScreen = target.localToScreen(target.getBoundsInLocal());
            var inContent = content.screenToLocal(targetOnScreen);
            double range = content.getBoundsInLocal().getHeight() - scroll.getViewportBounds().getHeight();
            if (range > 0) {
                var start = inContent.getCenterY() - scroll.getViewportBounds().getHeight() / 2;
                scroll.setVvalue(Math.clamp(start / range, 0.0, 1.0));
            }
            layout(stage.getScene().getRoot());
            return null;
        });
        Thread.sleep(100);
    }

    private static boolean textOutsideStage(String value) {
        return Window.getWindows().stream().filter(w -> w != stage && w.isShowing() && w.getScene() != null)
            .anyMatch(w -> textIn(w.getScene().getRoot(), value));
    }

    private static boolean textInStage(String value) { return textIn(stage.getScene().getRoot(), value); }

    private static boolean textIn(Node n, String value) {
        if (n instanceof Label label && label.getText() != null && label.getText().contains(value)) return true;
        return n instanceof Parent parent && parent.getChildrenUnmodifiable().stream().anyMatch(ch -> textIn(ch, value));
    }

    private static Button findPopupButton(String text) {
        return Window.getWindows().stream().filter(w -> w != stage && w.isShowing() && w.getScene() != null)
            .flatMap(w -> w.getScene().getRoot().lookupAll(".button").stream())
            .filter(n -> n instanceof Button b && text.equals(b.getText())).map(n -> (Button) n).findFirst().orElse(null);
    }

    private static void open() throws Exception {
        click("orders-nav-settings");
        waitFor(() -> node("orders-personal-settings") != null, "个人设置页面未打开");
    }
    private static void layout(Parent root) { root.applyCss(); root.layout(); }
    private static Node node(String id) { var r = stage.getScene().getRoot(); layout(r); return r.lookup("#" + id); }
    private static Node require(String id) {
        var n = node(id);
        if (n == null) throw new AssertionError("找不到节点 " + id);
        return n;
    }
    private static ToggleSwitch toggle(String id) { return (ToggleSwitch) require(id); }
    private static Label label(String id) { return (Label) require(id); }
    private static TextField input(String id) { return (TextField) require(id); }
    private static ComboBox<?> combo(String id) { return (ComboBox<?>) require(id); }
    @SuppressWarnings("unchecked")
    private static ComboBox<Theme> themes() { return (ComboBox<Theme>) require("orders-theme-select"); }
    private static boolean active(String id) {
        var n = node("orders-nav-" + id);
        return n != null && n.getPseudoClassStates().stream().anyMatch(p -> p.getPseudoClassName().equals("current"));
    }
    private static boolean dense() {
        return stage.getScene().getRoot().getPseudoClassStates().stream().anyMatch(p -> p.getPseudoClassName().equals("dense"));
    }
    private static void click(String id) throws Exception { fx(() -> { clickNode(require(id)); return null; }); }
    private static void clickNode(Node n) {
        var b = n.localToScreen(n.getBoundsInLocal());
        check(b != null && b.getWidth() > 4 && b.getHeight() > 4, "不可点击：" + n);
        robot.mouseMove(b.getCenterX(), b.getCenterY());
        robot.mouseClick(MouseButton.PRIMARY);
    }
    private static void waitFor(Callable<Boolean> condition, String message) throws Exception {
        for (int i = 0; i < 125; i++) {
            if (fx(condition)) return;
            Thread.sleep(60);
        }
        throw new AssertionError(message);
    }
    private static <T> T fx(Callable<T> action) throws Exception {
        var future = new FutureTask<>(action);
        Platform.runLater(future);
        return future.get(20, TimeUnit.SECONDS);
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
