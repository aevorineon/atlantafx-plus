/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.ThemeManager;
import atlantafx.base.theme.PrimerDark;
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile;
import atlantafx.orders.scaffold.shell.AdminRoute;
import io.github.aevorineon.atlantafxplus.controls.MessageBox;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;

/** 实窗检查页面留白、统计筛选重置、查找页面的快捷键与当前身份隔离。 */
public class OrderShellPolishProbe extends Application {
    private Stage stage;
    private OrderManagementApp app;
    private Robot mouse;
    private Path shots;

    @Override public void start(Stage stage) throws Exception {
        this.stage = stage;
        if (!getParameters().getRaw().isEmpty()) shots = Path.of(getParameters().getRaw().getFirst());
        System.setProperty("plus.orders.file", Files.createTempDirectory("shell-polish-data-").resolve("work.dat").toString());
        app = new OrderManagementApp();
        app.start(stage);
        stage.toFront();
        stage.requestFocus();
        mouse = new Robot();
        new Thread(this::runProbe, "real-scene-polish").start();
    }

    private void runProbe() {
        try {
            until(() -> visible("orders-dashboard-title"), "首页");
            expectInset("orders-dashboard", 24);
            fx(() -> { stage.setWidth(820); stage.setHeight(575); return null; });
            until(() -> page("orders-dashboard").getPadding().getLeft() == 18, "窄窗页面 18 px 留白");
            photo("scaffold-overview-narrow.png");

            // 使用真实 Ctrl+K 和 Enter 事件，不绕开工作区的打开权限。
            fx(() -> { ((Button) node("admin-route-search-open")).fire(); return null; });
            until(() -> visible("admin-route-search-query")
                && scene().getFocusOwner() == node("admin-route-search-query"), "按钮打开后聚焦搜索框");
            fx(() -> { mouse.keyType(KeyCode.ESCAPE); return null; });
            until(() -> !visible("admin-route-search"), "关闭首个查找");
            fx(() -> { stage.toFront(); stage.requestFocus(); return null; });
            until(stage::isFocused, "X11 测试窗口未收到焦点");
            fx(() -> { pressShortcut(KeyCode.K); return null; });
            until(() -> visible("admin-route-search-query"), "快捷键打开搜索框");
            until(() -> scene().getFocusOwner() == node("admin-route-search-query"), "快捷键打开后聚焦搜索框");
            query("图表 分析");
            until(() -> searchResults().stream().anyMatch(r -> r.id().equals("analysis")), "按两个词匹配");
            fx(() -> { mouse.keyType(KeyCode.ENTER); return null; });
            until(() -> visible("orders-analysis-title") && !visible("admin-route-search"), "回车打开匹配页");
            fx(() -> {
                var reset = (Button) node("orders-analysis-reset");
                require(reset.isDisabled(), "默认筛选不能重置");
                var values = (CheckBox) node("orders-analysis-data-labels");
                var cross = (CheckBox) node("orders-analysis-crosshair");
                values.setSelected(true);
                cross.setSelected(false);
                require(!reset.isDisabled(), "应能重置已变化的筛选");
                reset.fire();
                require(reset.isDisabled() && cross.isSelected() && !values.isSelected(), "筛选未恢复默认");
                return null;
            });

            fx(() -> { pressShortcut(KeyCode.COMMA); return null; });
            until(() -> visible("orders-profile-name"), "打开个人设置");
            fx(() -> { node("orders-profile-name").requestFocus(); return null; });
            until(() -> scene().getFocusOwner() == node("orders-profile-name"), "先聚焦表单字段");
            fx(() -> { pressShortcut(KeyCode.K); return null; });
            until(() -> visible("admin-route-search-query"), "输入字段可直接打开查找");
            query("没有匹配");
            until(() -> searchResults().isEmpty() && visible("admin-route-search-empty"), "无结果说明");
            fx(() -> { mouse.keyType(KeyCode.ESCAPE); return null; });
            until(() -> !visible("admin-route-search") && scene().getFocusOwner() == node("orders-profile-name"), "退出恢复焦点");

            var overlay = fx(() -> MessageBox.confirm((StackPane) scene().getRoot(), "不可叠加", "工作流确认"));
            fx(() -> { pressShortcut(KeyCode.K); return null; });
            fx(() -> { require(overlay.isShowing() && !visible("admin-route-search"), "不能在业务弹窗上重复打开查找");
                overlay.close(); return null; });

            fx(() -> { pressShortcut(KeyCode.K); return null; });
            until(() -> visible("admin-route-search"), "准备切换权限");
            fx(() -> {
                @SuppressWarnings("unchecked") var roles = (ComboBox<Profile>) node("admin-demo-profile");
                roles.setValue(Profile.DEMO_VIEWER);
                return null;
            });
            until(() -> !visible("admin-route-search"), "角色切换关闭旧的结果列表");
            fx(() -> { ((Button) node("admin-route-search-open")).fire(); return null; });
            until(() -> visible("admin-route-search"), "按钮也可查找");
            query("operations");
            until(() -> searchResults().isEmpty(), "只读身份查找不包含履约页");
            query("");
            until(() -> !searchResults().isEmpty() && searchResults().stream().noneMatch(r -> r.id().equals("controls")), "不泄露其他受限页");
            fx(() -> { ThemeManager.instance().setTheme(new PrimerDark()); return null; });
            photo("scaffold-route-search-dark.png");
            fx(() -> { mouse.keyType(KeyCode.ESCAPE); return null; });
            until(() -> !visible("admin-route-search"), "退出查找");
            expectInset("orders-profile-body", 18);
            photo("scaffold-settings-narrow.png");
            System.out.println("ORDER_SHELL_POLISH_PASS: 24/18px responsive gutter, keyboard/mouse route search, focus/role/modal guards, empty state, analysis reset");
            fx(() -> { stage.close(); Platform.exit(); return null; });
        } catch (Throwable ex) {
            ex.printStackTrace();
            System.exit(1);
        }
    }

    private void query(String value) throws Exception {
        fx(() -> { ((TextField) node("admin-route-search-query")).setText(value); return null; });
    }

    @SuppressWarnings("unchecked") private List<AdminRoute> searchResults() {
        return ((ListView<AdminRoute>) node("admin-route-search-results")).getItems();
    }

    private void pressShortcut(KeyCode key) {
        mouse.keyPress(KeyCode.CONTROL);
        mouse.keyType(key);
        mouse.keyRelease(KeyCode.CONTROL);
    }

    private void expectInset(String page, int correct) throws Exception {
        until(() -> page(page).getPadding().getLeft() == correct && page(page).getPadding().getRight() == correct, page);
    }

    private Region page(String style) { return (Region) scene().getRoot().lookup("." + style); }
    private Scene scene() { return stage.getScene(); }
    private Node node(String id) { return scene().lookup("#" + id); }

    private boolean visible(String id) {
        Node item = node(id);
        if (item == null) return false;
        while (item != null) {
            if (!item.isVisible()) return false;
            item = item.getParent();
        }
        return true;
    }

    private void photo(String name) throws Exception {
        if (shots == null) return;
        Thread.sleep(350);
        var image = fx(() -> scene().snapshot(null));
        Files.createDirectories(shots);
        var pixels = new java.awt.image.BufferedImage((int) image.getWidth(), (int) image.getHeight(),
            java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < pixels.getHeight(); y++) for (int x = 0; x < pixels.getWidth(); x++)
            pixels.setRGB(x, y, image.getPixelReader().getArgb(x, y));
        javax.imageio.ImageIO.write(pixels, "PNG", shots.resolve(name).toFile());
    }

    private static void until(Callable<Boolean> condition, String description) throws Exception {
        for (int i = 0; i < 130; i++) {
            if (fx(condition)) return;
            Thread.sleep(35);
        }
        throw new AssertionError(description);
    }

    private static <T> T fx(Callable<T> call) throws Exception {
        var task = new FutureTask<>(call);
        Platform.runLater(task);
        return task.get(12, TimeUnit.SECONDS);
    }

    private static void require(boolean ok, String note) { if (!ok) throw new AssertionError(note); }
    @Override public void stop() { if (app != null) app.stop(); }
    public static void main(String[] args) { launch(args); }
}
