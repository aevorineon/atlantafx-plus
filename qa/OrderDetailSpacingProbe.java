/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OrderStore;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;
import javax.imageio.ImageIO;

/** 窄屏工作台从真实列表进入订单与商品详情；核对留白、分组、滚动和键盘关闭。 */
public final class OrderDetailSpacingProbe {
    private static Stage stage;
    private static Robot robot;

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("puls-order-detail-layout-");
        Path ledger = directory.resolve("workspace.dat");
        OrderStore store = OrderStore.open(ledger);
        var lines = new LinkedHashMap<String, Integer>();
        store.products().forEach(product -> lines.put(product.sku(), 1));
        String note = "此处是用于核对详情布局的长订单备注。".repeat(38);
        store.createDraft("边距验收客户", note, lines);
        byte[] original = Files.readAllBytes(ledger);
        System.setProperty("puls.orders.file", ledger.toString());
        var init = new FutureTask<>(() -> { Platform.setImplicitExit(false); return null; });
        Platform.startup(init);
        init.get(20, TimeUnit.SECONDS);
        try {
            fx(() -> {
                stage = new Stage();
                new OrderManagementApp().start(stage);
                stage.setWidth(820);
                stage.setHeight(575);
                stage.centerOnScreen();
                stage.toFront();
                stage.requestFocus();
                robot = new Robot();
                return null;
            });
            var themes = new ArrayList<Theme>();
            themes.add(new PrimerLight());
            themes.add(new PrimerDark());
            for (var theme : themes) {
                fx(() -> { ThemeManager.instance().setTheme(theme); return null; });
                clickRoute("orders");
                selectRow("orders-table");
                click(stage, "orders-detail");
                await(() -> dialogWith("order-record-summary") != null, "没有显示订单详情");
                var order = fx(() -> dialogWith("order-record-summary"));
                fx(() -> {
                    var content = verify(order, "order-record-summary", true);
                    var scroll = (ScrollPane) find(order, ".order-dialog-scroll");
                    var viewport = bounds(find(order, ".viewport"));
                    check(viewport.getHeight() > 280, "窄窗订单详情视图区太短");
                    check(bounds(content).getHeight() > viewport.getHeight(), "长详情未检验滚动");
                    var noteLabel = (Label) find(order, "#order-record-note");
                    check(note.equals(noteLabel.getText()) && noteLabel.isWrapText() && bounds(noteLabel).getHeight() > 70,
                        "长备注未正确换行");
                    check(bounds(find(order, "#order-copy-reference").getParent()).getHeight() < 75,
                        "长备注挤高了单行订单编号");
                    capture(order, "order-details", theme);
                    scroll.setVvalue(1);
                    order.getScene().getRoot().layout();
                    var timeline = bounds(find(order, "#order-record-timeline"));
                    check(timeline.getMaxY() <= viewport.getMaxY() + 2
                        && timeline.getMinY() >= viewport.getMinY() - 2, "最后记录被裁切，滚动无法查看");
                    return null;
                });
                close(order);
                clickRoute("products");
                selectRow("products-table");
                click(stage, "products-details");
                await(() -> dialogWith("product-detail-summary") != null, "没有显示商品详情");
                var product = fx(() -> dialogWith("product-detail-summary"));
                fx(() -> {
                    verify(product, "product-detail-summary", false);
                    capture(product, "product-details", theme);
                    return null;
                });
                close(product);
            }
            check(java.util.Arrays.equals(original, Files.readAllBytes(ledger)), "查看详情写入了台账");
        } finally {
            fx(() -> { for (var w : List.copyOf(Window.getWindows())) w.hide(); return null; });
            Platform.exit();
            try (var files = Files.walk(directory)) {
                for (Path item : files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(item);
            }
        }
        System.out.println("ORDER DETAIL SPACING PASS: product and order, Primer Light/Dark, 820x575, real clicks and Escape, single frame, semantic detail borders, long-note scroll and reachable footer; unchanged data");
    }

    private static Node verify(Window window, String id, boolean order) {
        var pane = (DialogPane) find(window, ".commerce-dialog");
        var padded = (Region) find(window, ".commerce-dialog-body");
        var groups = pane.lookupAll(".commerce-detail-section");
        check(padded != null && pane.getContent() == padded &&
            pane.lookupAll(".commerce-dialog-body").size() == 1 && groups.size() == 1,
            "应仅有一层正文留白和一个信息分区外框");
        check(padded.getInsets().getLeft() >= 18 && padded.getInsets().getLeft() == padded.getInsets().getRight(),
            "详情水平留白未应用");
        if (order) {
            var headings = pane.lookupAll(".commerce-detail-group");
            check(headings.size() == 3 && headings.stream().allMatch(node -> ((Region) node).getBorder() == null),
                "履约、成交商品或历史区块出现重复面板外框");
            var lines=(Region)find(window,"#order-record-lines");
            check(lines.getStyleClass().contains("admin-table-boundary") && lines.getBorder()!=null
                && !lines.getBorder().getStrokes().isEmpty(), "商品明细表缺少自身边框");
        }
        Bounds outer = bounds(pane);
        var description = (io.github.aevorineon.atlantafxpuls.controls.AtlantaDescriptions) find(window, "#" + id);
        check(!description.isBordered(), "已描边的信息组内部不应再套描述网格边框");
        Bounds content = bounds(description);
        check(content.getMinX() >= outer.getMinX() + 17 && outer.getMaxX() - content.getMaxX() >= 17,
            "详情数据贴住对话框边沿");
        for (var node : groups) {
            var region = (Region) node;
            var border = region.getBorder();
            check(border != null && !border.getStrokes().isEmpty() && region.getInsets().getLeft() >= 12,
                "详情分区边框或内间距缺失");
        }
        var header = bounds(find(window, ".commerce-dialog-heading"));
        var footer = bounds(find(window, ".button-bar"));
        var group = bounds(find(window, ".commerce-detail-section"));
        if (order) {
            var all = bounds(find(window, "#order-detail-sections"));
            check(all.getMinY() - header.getMaxY() >= 12, "内容贴住弹窗标题");
        } else {
            check(group.getMinY() - header.getMaxY() >= 12, "商品内容贴住弹窗标题");
        }
        check(footer.getHeight() > 32 && footer.getMaxY() <= outer.getMaxY() + 1, "操作区不可达");
        check(window.getHeight() <= stage.getHeight() && window.getWidth() <= stage.getWidth(), "详情超出窄屏宿主：" + window.getWidth() + "x" + window.getHeight() + " > " + stage.getWidth() + "x" + stage.getHeight());
        return order ? find(window, "#order-detail-sections") : find(window, ".commerce-detail-section");
    }

    private static void capture(Window w, String name, Theme theme) throws java.io.IOException {
        String output = System.getProperty("puls.qa.screens", "");
        if (output.isBlank()) return;
        Path folder = Files.createDirectories(Path.of(output));
        var view = w.getScene().snapshot(null);
        var pixels = view.getPixelReader();
        var image = new BufferedImage((int) view.getWidth(), (int) view.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) image.setRGB(x, y, pixels.getArgb(x, y));
        }
        ImageIO.write(image, "png", folder.resolve(name + (theme instanceof PrimerDark ? "-dark" : "-light") + ".png").toFile());
    }

    private static void clickRoute(String name) throws Exception {
        click(stage, "orders-nav-" + name);
        await(() -> find(stage, "#" + name + "-table") != null, "无法打开 " + name);
    }

    private static void selectRow(String tableId) throws Exception {
        fx(() -> { ((TableView<?>) find(stage, "#" + tableId)).getSelectionModel().selectFirst(); return null; });
    }

    private static void click(Window window, String id) throws Exception {
        fx(() -> {
            var button = find(window, "#" + id);
            check(button != null, "缺少 " + id);
            var b = button.localToScreen(button.getLayoutBounds());
            check(b != null, "点击目标不可见 " + id);
            robot.mouseMove(b.getCenterX(), b.getCenterY());
            robot.mouseClick(MouseButton.PRIMARY);
            return null;
        });
    }

    private static void close(Window window) throws Exception {
        await(window::isFocused, "弹窗没有焦点");
        fx(() -> { robot.keyType(KeyCode.ESCAPE); return null; });
        await(() -> !window.isShowing(), "Esc 没有关闭详情");
        await(() -> find(stage, ".orders-dialog-scrim") == null, "关闭后仍有遮罩");
    }

    private static Bounds bounds(Node node) {
        return node.localToScene(node.getLayoutBounds());
    }

    private static Window dialogWith(String id) {
        return List.copyOf(Window.getWindows()).stream().filter(w -> w != stage && w.isShowing()
            && w.getScene() != null && find(w, "#" + id) != null).findFirst().orElse(null);
    }

    private static Node find(Window w, String selector) {
        var root = w.getScene().getRoot();
        root.applyCss();
        root.layout();
        return root.lookup(selector);
    }

    private static <T> T fx(Callable<T> callback) throws Exception {
        var call = new FutureTask<>(callback);
        Platform.runLater(call);
        return call.get(25, TimeUnit.SECONDS);
    }

    private static void await(Callable<Boolean> visible, String message) throws Exception {
        for (int i = 0; i < 100; i++) {
            if (fx(visible)) return;
            Thread.sleep(50);
        }
        throw new AssertionError(message);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
