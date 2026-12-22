/* SPDX-License-Identifier: MIT */
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.scaffold.access.AccessPrincipal;
import atlantafx.orders.scaffold.access.AccessRole;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.Capability;
import atlantafx.orders.scaffold.access.OrderDemoProfiles;
import atlantafx.orders.scaffold.mvvm.ViewModel;
import atlantafx.orders.scaffold.shell.AdminConfiguration;
import atlantafx.orders.scaffold.shell.AdminPage;
import atlantafx.orders.scaffold.shell.AdminRoute;
import atlantafx.orders.scaffold.shell.AdminShell;
import atlantafx.orders.scaffold.shell.RouteRegistry;
import atlantafx.orders.scaffold.ui.AdminFeedback;
import io.github.aevorineon.atlantafxplus.controls.PlusNotification;
import java.awt.image.BufferedImage;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;
import javax.imageio.ImageIO;

/** 实窗回归：订单脚手架、供应商 CRUD、只读身份和可独立复用的工作区外壳。 */
public final class ScaffoldIntegrationProbe {
    private static Stage stage;
    private static Robot robot;
    private static OrderManagementApp app;

    public static void main(String[] args) throws Exception {
        Path work = Files.createTempDirectory("plus-scaffold-poc-");
        Path ledger = work.resolve("workspace.dat");
        Path suppliers = work.resolve("workspace.dat.suppliers");
        System.setProperty("plus.orders.file", ledger.toString());
        var started = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); started.countDown(); });
        check(started.await(25, TimeUnit.SECONDS), "JavaFX 未启动");
        try {
            startOrders();
            waitFor(() -> visible("orders-dashboard-title"), "订单首页");
            byte[] previous = Files.readAllBytes(ledger);
            check(!Files.exists(suppliers), "默认样例不应该写入供应商文件");
            click("orders-nav-suppliers");
            waitFor(() -> visible("suppliers-table") && tableSize() == 3, "供应商初始列表");
            click("suppliers-add");
            waitFor(() -> visible("supplier-form-code"), "供应商创建表单");
            fill("supplier-form-code", "SUP-QA");
            fill("supplier-form-name", "质检供应商");
            fire("supplier-form-save");
            waitFor(() -> !visible("supplier-form-save") && tableSize() == 4, "供应商新增");
            check(Files.isRegularFile(suppliers), "未产生供应商独立文件");
            check(Arrays.equals(previous, Files.readAllBytes(ledger)), "供应商功能写入订单数据");
            fill("suppliers-search", "SUP-QA");
            waitFor(() -> tableSize() == 1, "按编号筛选");
            check(fx(() -> ((TableView<?>) find("suppliers-table")).getItems().getFirst().toString()
                .contains("SUP-QA")), "筛选后数据不等于新增记录");
            fill("suppliers-search", "");
            waitFor(() -> tableSize() == 4, "清空筛选后记录数");
            shot("starter-suppliers.png");

            click("orders-nav-operations");
            waitFor(() -> visible("operations-title"), "管理员可访问履约");
            profile(OrderDemoProfiles.Profile.DEMO_VIEWER);
            waitFor(() -> !visible("orders-nav-operations") && !visible("operations-title"), "切换身份后移除越权页");
            fx(() -> { robot.keyPress(KeyCode.CONTROL); robot.keyType(KeyCode.DIGIT4); robot.keyRelease(KeyCode.CONTROL); return null; });
            Thread.sleep(250);
            check(!fx(() -> visible("operations-title")), "只读身份可从快捷键进入受限页");
            click("orders-nav-suppliers");
            waitFor(() -> visible("suppliers-table") && (!visible("suppliers-add") || find("suppliers-add").isDisabled()),
                "只读身份应保留列表且禁止新增");
            check(Arrays.equals(previous, Files.readAllBytes(ledger)), "只读导航改写订单文件");
            shot("starter-viewer.png");
            stopOrders();

            startOrders();
            waitFor(() -> visible("orders-dashboard-title"), "重启后订单首页");
            click("orders-nav-suppliers");
            waitFor(() -> visible("suppliers-table") && tableSize() == 4, "重启后从供应商边车文件读取");
            check(fx(() -> visible("suppliers-add") && !find("suppliers-add").isDisabled()), "本地演示身份不应跨次启动保存");
            stopOrders();

            standaloneShell();
            check(Arrays.equals(previous, Files.readAllBytes(ledger)), "独立外壳污染订单台账");
            System.out.println("SCAFFOLD_INTEGRATION_PASS: persisted supplier, protected role/routes, reusable standalone workspace, lifecycle cleanup");
        } finally {
            stopOrders();
            Platform.exit();
            try (var paths = Files.walk(work)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static void standaloneShell() throws Exception {
        fx(() -> {
            var read = new Capability("library.read");
            var edit = new Capability("library.edit");
            var clerk = new AccessPrincipal("clerk", "片区管理员", Set.of(new AccessRole("clerk", "管理员", Set.of(read, edit))));
            var guest = new AccessPrincipal("guest", "借阅读者", Set.of(new AccessRole("guest", "访客", Set.of(read))));
            var session = new AccessSession(clerk);
            var config = AdminConfiguration.load(new StringReader(
                "app.name=社区借阅台\napp.badge=LIB\napp.workspace=社区服务\napp.home=catalog\nwindow.width=960\nwindow.height=660\n"));
            stage = new Stage();
            var shell = new AdminShell(stage, config, session);
            var installed = new AtomicInteger();
            var closed = new AtomicInteger();
            var live = new AtomicInteger();
            var registry = new RouteRegistry().include(routes -> routes
                .register(new AdminRoute("catalog", "借阅目录", "录", "", read, () ->
                    AdminPage.staticPage(new VBox(new Label("这里没有商品或订单组件")))))
                .register(new AdminRoute("receipt", "入库登记", "入", "馆藏", edit, false, () -> {
                    var model = new ViewModel() {
                        @Override protected void onMounted() { installed.incrementAndGet(); cleanup(closed::incrementAndGet); }
                        @Override protected void onActivate() { live.incrementAndGet(); }
                    };
                    return new AdminPage(new VBox(new Label("自定义业务页")), model);
                })));
            shell.mount(registry, null);
            stage.show();
            check("社区借阅台".equals(stage.getTitle()) && "catalog".equals(shell.currentRoute()), "自定义品牌与首页");
            check(shell.open("receipt"), "可授权的第三方业务页打不开");
            check(installed.get() == 1 && live.get() == 1, "ViewModel 激活与挂载");
            AdminFeedback.notify(shell.surface(), "入库完成", "独立工作区使用同一静态通知 API", PlusNotification.Tone.SUCCESS);
            session.install(guest);
            check("catalog".equals(shell.currentRoute()), "权限撤销后没有返回可用页");
            check(closed.get() == 1 && !shell.open("receipt"), "被撤销资源未销毁或路由可绕过");
            session.clear();
            check(shell.currentRoute() == null && !shell.open("catalog"), "未登录会话意外取得权限");
            shell.close();
            stage.hide();
            stage = null;
            return null;
        });
    }

    private static void startOrders() throws Exception {
        fx(() -> {
            stage = new Stage();
            app = new OrderManagementApp();
            app.start(stage);
            stage.toFront();
            stage.requestFocus();
            robot = new Robot();
            return null;
        });
    }

    private static void stopOrders() throws Exception {
        fx(() -> {
            if (stage != null) stage.hide();
            if (app != null) app.stop();
            stage = null;
            app = null;
            return null;
        });
    }

    @SuppressWarnings("unchecked")
    private static void profile(OrderDemoProfiles.Profile value) throws Exception {
        fx(() -> {
            var chooser = stage.getScene().getRoot().lookupAll(".combo-box").stream()
                .filter(n -> n instanceof ComboBox<?> c && c.getItems().contains(value))
                .map(n -> (ComboBox<OrderDemoProfiles.Profile>) n)
                .findFirst().orElseThrow(() -> new AssertionError("演示身份切换入口不存在"));
            chooser.getSelectionModel().select(value);
            return null;
        });
    }

    private static int tableSize() {
        var table = find("suppliers-table");
        return table instanceof TableView<?> t ? t.getItems().size() : -1;
    }

    private static void fill(String id, String value) throws Exception {
        fx(() -> {
            var control = find(id);
            check(control instanceof TextInputControl, "文本字段不存在 " + id);
            ((TextInputControl)control).setText(value);
            return null;
        });
    }

    private static void fire(String id) throws Exception {
        fx(() -> {
            var button = find(id);
            check(button instanceof ButtonBase && !button.isDisabled(), "操作控件不可用 " + id);
            ((ButtonBase)button).fire();
            return null;
        });
    }

    private static void click(String id) throws Exception {
        fx(() -> {
            var node = find(id);
            check(visible(id), "点击目标不可见 " + id);
            var bounds = node.localToScreen(node.getBoundsInLocal());
            robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
            robot.mouseClick(MouseButton.PRIMARY);
            return null;
        });
    }

    private static Node find(String id) {
        if (stage == null) return null;
        var windows = Window.getWindows().stream().filter(Window::isShowing).toList().reversed();
        for (Window window : windows) {
            if (window.getScene() == null) continue;
            var root = window.getScene().getRoot();
            root.applyCss();
            root.layout();
            Node node = root.lookup("#" + id);
            if (node != null) return node;
        }
        return null;
    }

    private static boolean visible(String id) {
        var node = find(id);
        if (node == null) return false;
        for (Node n = node; n != null; n = n.getParent()) if (!n.isVisible()) return false;
        var bounds = node.localToScreen(node.getBoundsInLocal());
        return bounds != null && bounds.getWidth() >= 4 && bounds.getHeight() >= 4;
    }

    private static void shot(String name) throws Exception {
        var directory = System.getProperty("plus.qa.screens");
        if (directory == null) return;
        Thread.sleep(240);
        var image = fx(() -> stage.getScene().snapshot(null));
        var png = new BufferedImage((int) image.getWidth(), (int) image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        var pixels = image.getPixelReader();
        for (int y = 0; y < png.getHeight(); y++) for (int x = 0; x < png.getWidth(); x++) png.setRGB(x, y, pixels.getArgb(x, y));
        Files.createDirectories(Path.of(directory));
        ImageIO.write(png, "png", Path.of(directory, name).toFile());
    }

    private static void waitFor(Callable<Boolean> assertion, String name) throws Exception {
        for (int i = 0; i < 150; i++) {
            if (fx(assertion)) return;
            Thread.sleep(60);
        }
        throw new AssertionError("超时: " + name);
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        var job = new FutureTask<>(action);
        Platform.runLater(job);
        return job.get(20, TimeUnit.SECONDS);
    }

    private static void check(boolean truth, String message) {
        if (!truth) throw new AssertionError(message);
    }
}
