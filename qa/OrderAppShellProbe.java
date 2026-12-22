/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OrderStore;
import java.util.Map;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

/** 对实际订单应用的自绘窗口、菜单、换肤和快捷键发出真实键鼠事件。 */
public final class OrderAppShellProbe {
    private static Stage stage;
    private static Robot robot;

    public static void main(String[] args) throws Exception {
        var data = Files.createTempDirectory("plus-orders-shell-").resolve("workspace.dat");
        System.setProperty("plus.orders.file", data.toString());
        if (System.getProperty("plus.qa.screens") != null) {
            var seed = OrderStore.open(data);
            var sku = seed.products().stream().filter(p -> p.stock() > 4).findFirst().orElseThrow().sku();
            seed.createDraft("演示客户甲", "截图用本地示例", Map.of(sku, 1));
            var example = seed.createDraft("演示客户乙", "截图用本地示例", Map.of(sku, 2));
            seed.transition(example.id(), OrderStore.Status.CONFIRMED);
        }
        var ready = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); ready.countDown(); });
        check(ready.await(30, TimeUnit.SECONDS), "JavaFX 未启动");
        try {
            fx(() -> {
                stage = new Stage();
                new OrderManagementApp().start(stage);
                stage.toFront();
                stage.requestFocus();
                robot = new Robot();
                return null;
            });
            waitUntil(() -> stage.isShowing() && visible("orders-dashboard-title"), "未显示真实订单首页");
            check(Files.isRegularFile(data), "没有建立隔离工作区");
            check(fx(() -> visible("orders-titlebar") && visible("orders-window-close")), "没有自绘标题栏");
            screenshot("commerce-dashboard.png");
            click("orders-nav-products");
            waitUntil(() -> visible("products-table"), "商品页");
            screenshot("commerce-next-products.png");
            click("orders-nav-orders");
            waitUntil(() -> visible("orders-table"), "订单页");
            screenshot("commerce-orders.png");
            click("orders-nav-operations");
            waitUntil(() -> visible("operations-title"), "履约与售后页");
            screenshot("commerce-next-operations.png");
            click("orders-nav-reports");
            waitUntil(() -> visible("orders-report-title"), "经营报表页");
            screenshot("commerce-next-reports.png");
            fx(() -> {
                check(node("orders-sidebar") instanceof atlantafx.base.controls.Sidebar<?>,
                    "真实导航没有使用 AtlantaFX Sidebar");
                var deck = (atlantafx.base.layout.DeckPane) node("orders-route-deck");
                check(deck.getTopNode().getId().equals("orders-report-pane"),
                    "真实导航没有使用 AtlantaFX DeckPane");
                check(node("orders-breadcrumb") instanceof atlantafx.base.controls.Breadcrumbs<?>,
                    "真实导航没有使用 AtlantaFX Breadcrumbs");
                var tabs = (atlantafx.base.controls.TabLine) node("orders-tab-line");
                check(tabs.getTabs().size() == 5, "工作区没有保留五个打开的标签");
                check(tabs.getTabs().getFirst().isPinned(), "首页标签没有固定");
                check(node("orders-tabs-menu") instanceof atlantafx.base.controls.TabMenuButton,
                    "不存在工作区标签快速切换菜单");
                check(tabs.getTabs().getLast().getContextMenu() instanceof atlantafx.base.controls.TabContextMenu,
                    "真实标签没有关闭/返回首页菜单");
                return null;
            });
            click("orders-tabs-menu");
            waitUntil(() -> menuLabel("订单管理") != null, "标签下拉选择项不可用");
            clickMenu("订单管理");
            waitUntil(() -> visible("orders-table"), "标签菜单没有切回订单");
            click("reports", MouseButton.SECONDARY);
            waitUntil(() -> menuLabel("关闭此页面") != null, "报表标签右键菜单不可用");
            clickMenu("关闭此页面");
            waitUntil(() -> node("reports") == null, "报表标签未关闭");
            click("orders-nav-controls");
            waitUntil(() -> visible("orders-design-lab") && node("orders-nav-controls").getPseudoClassStates().stream()
                .anyMatch(p -> p.getPseudoClassName().equals("current")), "控件实验室");
            screenshot("commerce-design-lab.png");
            fx(() -> {
                check(node("orders-lab-input-group") instanceof atlantafx.base.layout.InputGroup, "原版组合输入");
                var deck = (atlantafx.base.layout.DeckPane) node("orders-lab-deck");
                var before = deck.getTopNode();
                ((Button)node("orders-lab-deck-express")).fire();
                check(deck.getTopNode() != null && deck.getTopNode() != before, "原版 DeckPane 切换图层");
                ((Button)node("orders-lab-modal-open")).fire();
                return null;
            });
            waitUntil(() -> node("orders-lab-modal-close") instanceof Button, "自定义关闭的 AtlantaFX ModalBox");
            fx(() -> { ((Button)node("orders-lab-modal-close")).fire(); return null; });
            click("orders-nav-settings");
            waitUntil(() -> visible("orders-theme-select"), "样式设置页");
            screenshot("commerce-next-settings.png");
            fx(() -> {
                @SuppressWarnings("unchecked")
                var chooser = (ComboBox<Theme>) node("orders-theme-select");
                check(chooser.getItems().size() == 13, "缺少主题");
                var resource = new HashSet<String>();
                for (var theme : chooser.getItems()) {
                    chooser.setValue(theme);
                    var scene = stage.getScene();
                    scene.getRoot().applyCss();
                    scene.getRoot().layout();
                    check(ThemeManager.instance().getTheme() == theme, "主题未切换 " + theme.getName());
                    check(theme.getUserAgentStylesheet().equals(Application.getUserAgentStylesheet()), "用户代理样式不一致");
                    check(new HashSet<>(scene.getStylesheets()).size() == scene.getStylesheets().size(), "作者 CSS 重复");
                    check(scene.getStylesheets().containsAll(PlusStyles.stylesheets()), "切换时丢了扩展样式");
                    resource.add(theme.getUserAgentStylesheet());
                }
                check(resource.size() == 13, "主题样式不是 13 个独立资源");
                stage.setWidth(860);
                stage.setHeight(610);
                return null;
            });
            click("orders-nav-orders");
            waitUntil(() -> visible("orders-table"), "窄窗内订单列表不可见");
            var startWidth = fx(stage::getWidth);
            key(KeyCode.F11);
            waitUntil(() -> stage.getWidth() > startWidth + 30, "F11 未最大化");
            key(KeyCode.F11);
            waitUntil(() -> Math.abs(stage.getWidth() - startWidth) <= 2, "F11 未还原初始大小");
            fx(() -> {
                var close = (Button) node("orders-window-close");
                check(close.getGraphic() != null && close.getText().isEmpty(), "窗口关闭不是图标按钮");
                var bounds = bounds(close);
                check(bounds.getMaxX() <= stage.getX() + stage.getWidth() + 1, "窄窗关闭控件越界");
                return null;
            });
            click("orders-window-close");
            waitUntil(() -> !stage.isShowing(), "实际关闭按钮未关闭应用");
            System.out.println("ORDER APP SHELL PASS: physical seven-route navigation, stock Sidebar/DeckPane/Breadcrumbs/TabLine and actual tab menus, 13 UA themes/unique CSS, 860px responsive, F11 restore and real custom close");
        } finally {
            if (stage != null) fx(() -> { stage.hide(); return null; });
            Platform.exit();
            Files.deleteIfExists(data);
            Files.deleteIfExists(data.resolveSibling(data.getFileName() + ".lck"));
            Files.deleteIfExists(data.resolveSibling(data.getFileName() + ".operations"));
            Files.deleteIfExists(data.resolveSibling(data.getFileName() + ".operations.lck"));
            Files.deleteIfExists(data.getParent());
        }
    }

    private static void screenshot(String name) throws Exception {
        var directory = System.getProperty("plus.qa.screens");
        if (directory == null) return;
        Thread.sleep(180);
        var image = fx(() -> stage.getScene().snapshot(null));
        int width=(int)image.getWidth(), height=(int)image.getHeight();
        var png = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var pixel = image.getPixelReader();
        for (int y=0; y<height; y++) for (int x=0; x<width; x++) png.setRGB(x,y,pixel.getArgb(x,y));
        javax.imageio.ImageIO.write(png, "png", java.nio.file.Path.of(directory,name).toFile());
    }

    private static void key(KeyCode key) throws Exception { fx(() -> { robot.keyType(key); return null; }); }
    private static void click(String id) throws Exception { click(id, MouseButton.PRIMARY); }
    private static void click(String id, MouseButton button) throws Exception {
        fx(() -> {
            press(node(id), id, button);
            return null;
        });
    }
    private static void press(Node target, String label, MouseButton button) {
        check(target != null, "找不到 " + label);
        var bounds = bounds(target);
        check(bounds != null, "无法点击 " + label);
        robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
        robot.mouseClick(button);
    }
    private static Label menuLabel(String text) {
        return Window.getWindows().stream()
            .filter(window -> window != stage && window.isShowing() && window.getScene() != null)
            .flatMap(window -> window.getScene().getRoot().lookupAll(".label").stream())
            .filter(n -> n instanceof Label l && text.equals(l.getText()))
            .map(Label.class::cast).findFirst().orElse(null);
    }
    private static void clickMenu(String label) throws Exception {
        fx(() -> {
            press(menuLabel(label), label, MouseButton.PRIMARY);
            return null;
        });
    }
    private static Bounds bounds(Node node) { return node.localToScreen(node.getBoundsInLocal()); }
    private static Node node(String id) {
        var root = stage.getScene().getRoot();
        root.applyCss();
        root.layout();
        return root.lookup("#" + id);
    }
    private static boolean visible(String id) {
        var n = node(id);
        if (n == null) return false;
        for (var ancestor = n; ancestor != null; ancestor = ancestor.getParent()) {
            if (!ancestor.isVisible()) return false;
        }
        var b = bounds(n);
        return b != null && b.getWidth() > 5 && b.getHeight() > 5;
    }
    private static void waitUntil(Callable<Boolean> check, String message) throws Exception {
        for (int i=0; i<90; i++) {
            if (fx(check)) return;
            Thread.sleep(60);
        }
        throw new AssertionError(message);
    }
    private static <T> T fx(Callable<T> task) throws Exception {
        var future = new FutureTask<>(task);
        Platform.runLater(future);
        return future.get(35, TimeUnit.SECONDS);
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
