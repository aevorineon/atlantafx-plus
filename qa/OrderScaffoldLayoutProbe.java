/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.Sidebar;
import atlantafx.base.controls.SidebarGroup;
import atlantafx.base.controls.SidebarItem;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OrderStore;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;
import javax.imageio.ImageIO;

/** 用真实 JavaFX 窗口比较后台各页面的留白及表格边界，检查业务弹窗不会多出一层壳。 */
public final class OrderScaffoldLayoutProbe {
    private static final List<Page> PAGES = List.of(
        new Page("overview", "#orders-dashboard-title", ""),
        new Page("products", "#products-table", "#products-table"),
        new Page("orders", "#orders-table", "#orders-table"),
        new Page("suppliers", "#suppliers-table", "#suppliers-table"),
        new Page("operations", "#operations-title", "#operations-queue"),
        new Page("reports", "#orders-report-title", "#orders-report-table"),
        new Page("analysis", "#orders-analysis-title", ""),
        new Page("settings", "#orders-personal-settings", ""),
        new Page("controls", "#orders-design-lab", "")
    );
    private record Page(String route, String signal, String table) {}
    private static Stage stage;
    private static Robot robot;

    public static void main(String[] args) throws Exception {
        Path work = Files.createTempDirectory("plus-order-scaffold-layout-");
        Path ledger = work.resolve("workspace.dat");
        var store = OrderStore.open(ledger);
        var product = store.products().getFirst();
        store.createDraft("布局检查客户", "仅用于界面验收的备注。".repeat(35), Map.of(product.sku(), 1));
        byte[] before = Files.readAllBytes(ledger);
        System.setProperty("plus.orders.file", ledger.toString());
        System.setProperty("plus.admin.config", Files.writeString(work.resolve("override.properties"), "").toString());
        System.setProperty("java.util.prefs.userRoot", Files.createDirectory(work.resolve("preferences")).toString());
        var init = new FutureTask<>(() -> { Platform.setImplicitExit(false); return null; });
        Platform.startup(init);
        init.get(25, TimeUnit.SECONDS);
        final String only = System.getProperty("plus.qa.layout.case", "");
        int checkedModes = 0;
        try {
            fx(() -> {
                stage = new Stage();
                new OrderManagementApp().start(stage);
                robot = new Robot();
                return null;
            });
            for (Theme theme : List.of(new PrimerLight(), new PrimerDark())) {
                for (int width : new int[]{1260, 820}) {
                    String mode = (theme instanceof PrimerDark ? "dark" : "light") + "-" + width;
                    if (!only.isBlank() && !only.equals(mode)) continue;
                    checkedModes++;
                    fx(() -> {
                        ThemeManager.instance().setTheme(theme);
                        stage.setWidth(width);
                        stage.setHeight(width == 820 ? 575 : 810);
                        stage.centerOnScreen();
                        stage.toFront();
                        stage.requestFocus();
                        return null;
                    });
                    await(() -> Math.abs(stage.getWidth() - width) < 2, "未应用窗口宽度 " + mode);
                    for (var page : PAGES) {
                        open(page);
                        fx(() -> {
                            ThemeManager.instance().setTheme(theme);
                            find(stage, "#orders-route-deck");
                            verifyPage(page, mode);
                            return null;
                        });
                        System.out.printf("ORDER_SCAFFOLD_PAGE_PASS %s %s%n", page.route(), mode);
                    }
                    verifySupplierQuery(mode);
                    verifyCommerce(mode);
                    verifyReport(mode);
                    System.out.println("ORDER_SCAFFOLD_LAYOUT_PASS " + mode);
                }
            }
            check(checkedModes > 0, "未知验收模式：" + only);
            check(Arrays.equals(before, Files.readAllBytes(ledger)), "只读布局验收不应修改订单台账");
        } finally {
            fx(() -> { for (var window : List.copyOf(Window.getWindows())) window.hide(); return null; });
            Platform.exit();
            try (var paths = Files.walk(work)) {
                for (var path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
        System.out.printf("ORDER_SCAFFOLD_LAYOUT_MATRIX_PASS 9 routes x %d theme/size cases; commerce and report popup geometry; unchanged ledger%n", checkedModes);
    }

    @SuppressWarnings("unchecked")
    private static void open(Page page) throws Exception {
        // Sidebar.lookup can find off-viewport nodes; scroll the actual menu surface before Robot clicks.
        fx(() -> {
            var sidebar = (Sidebar<String>) find(stage, "#orders-sidebar");
            SidebarItem<String> target = null;
            for (var item : sidebar.getItems()) {
                if (page.route().equals(item.getValue())) { target = item; break; }
                if (item instanceof SidebarGroup<String> group) {
                    for (var entry : group.getItems()) {
                        if (page.route().equals(entry.getValue())) { target = entry; break; }
                    }
                }
                if (target != null) break;
            }
            check(target != null, "缺少工作区菜单 " + page.route());
            sidebar.scrollTo(target);
            return null;
        });
        click(stage, "#orders-nav-" + page.route());
        await(() -> visible(find(stage, page.signal())), "未打开页面 " + page.route());
    }

    private static void verifyPage(Page page, String mode) {
        final var deck = (atlantafx.base.layout.DeckPane)find(stage, "#orders-route-deck");
        final var shown = deck.getTopNode();
        final var scope = page.route() + " " + mode;
        check(visible(shown), "未排版路由内容 " + scope);
        final var boundary = bounds(deck);
        final var pageNode = shown.getStyleClass().contains("admin-page") ? (Region) shown
            : shown.lookupAll(".admin-page").stream().filter(OrderScaffoldLayoutProbe::visible)
                .filter(Region.class::isInstance).map(Region.class::cast)
                .findFirst().orElseThrow(() -> new AssertionError("缺少页面留白语义 " + scope));
        check(pageNode.getInsets().getLeft() >= 16 && pageNode.getInsets().getRight() >= 16,
            "页面未保留左右边距 " + scope + ": " + pageNode.getInsets());
        var x = bounds(pageNode);
        check(x.getMinX() >= boundary.getMinX() - 2 && x.getMaxX() <= boundary.getMaxX() + 2,
            "页面宽度溢出 " + scope + ": " + x + " vs " + boundary);
        if (!page.table().isEmpty()) {
            var table = (Region)find(stage, page.table());
            check(visible(table), "关键业务表格不可见 " + scope);
            Bounds data = bounds(table);
            check(data.getWidth() > 230 && data.getHeight() >= 100, "业务表格太小 " + scope + ": " + data);
            check(data.getMinX() - boundary.getMinX() >= 14 && boundary.getMaxX() - data.getMaxX() >= 14,
                "业务表格贴边或横向溢出 " + scope + ": " + data);
            check(table.getStyleClass().contains("admin-table-boundary") && hasStroke(table),
                "业务表格缺少主题边界 " + scope);
        }
    }

    private static void verifySupplierQuery(String mode) throws Exception {
        open(PAGES.get(3));
        await(() -> ((TableView<?>) find(stage, "#suppliers-table")).getItems().size() >= 2,
            "未载入供应商示例数据 " + mode);
        final int before = fx(() -> ((TableView<?>) find(stage, "#suppliers-table")).getItems().size());
        var hint = "#admin-query-empty-reset";
        fx(() -> {
            var filter = (ComboBox<?>) find(stage, "#suppliers-status-filter");
            check(filter.getItems().size() >= 2, "供应商状态筛选无选项");
            filter.getSelectionModel().selectLast();
            ((TextInputControl) find(stage, "#suppliers-search")).setText("QA-NOT-A-SUPPLIER");
            return null;
        });
        await(() -> visible(find(stage, hint)), "没有匹配时缺少重置入口 " + mode);
        click(stage, hint);
        await(() -> ((TextInputControl) find(stage, "#suppliers-search")).getText().isEmpty()
            && ((ComboBox<?>)find(stage, "#suppliers-status-filter")).getSelectionModel().getSelectedIndex() == 0
            && ((TableView<?>)find(stage, "#suppliers-table")).getItems().size() == before,
            "未同时恢复搜索与状态 " + mode);
        capture(stage, "scaffold-supplier-table-" + mode);
    }

    private static void verifyCommerce(String mode) throws Exception {
        open(PAGES.get(1));
        click(stage, "#products-new");
        Window product = awaitDialog("#products-form");
        verifyDialog(product, "#products-form", mode, "商品表单");
        capture(product, "scaffold-product-form-" + mode);
        escape(product);
        selectFirst("#products-table");
        click(stage, "#products-details");
        Window productDetail = awaitDialog("#product-detail-summary");
        verifyDialog(productDetail, "#product-detail-summary", mode, "商品详情");
        escape(productDetail);

        open(PAGES.get(2));
        click(stage, "#orders-new");
        Window order = awaitDialog("#order-edit-form");
        verifyDialog(order, "#order-edit-form", mode, "订单表单");
        click(order, "#order-bulk-lines");
        Window picker = awaitDialog("#order-bulk-transfer");
        verifyDialog(picker, "#order-bulk-transfer", mode, "批量选品");
        escape(picker);
        check(fx(order::isShowing), "关闭选品不应关闭订单表单");
        escape(order);
        selectFirst("#orders-table");
        click(stage, "#orders-detail");
        Window orderDetail = awaitDialog("#order-record-summary");
        verifyDialog(orderDetail, "#order-record-summary", mode, "订单详情");
        escape(orderDetail);
    }

    private static void verifyReport(String mode) throws Exception {
        open(PAGES.get(5));
        click(stage, "#orders-report-export");
        await(() -> visible(find(stage, "#orders-report-export-preview")), "没有打开报表导出预览");
        fx(() -> {
            var dialog = (Region) find(stage, "#orders-report-export-preview");
            var inset = bounds(dialog);
            var scene = stage.getScene();
            check(inset.getMinX() >= 10 && inset.getMaxX() <= scene.getWidth() - 10
                && inset.getMinY() >= 10 && inset.getMaxY() <= scene.getHeight() - 10,
                "导出预览超出工作区 " + mode + ": " + inset);
            verifySingleFrame(dialog, ".orders-modal-card", mode + " 报表预览");
            var body = (Region)find(stage, ".admin-dialog-body");
            check(body != null && !hasStroke(body), "报表正文出现第二层边框 " + mode);
            var cancel = find(stage, "#orders-report-export-cancel");
            check(visible(cancel) && contains(inset, bounds(cancel), 1), "报表取消按钮被裁切 " + mode);
            return null;
        });
        capture(stage, "scaffold-report-preview-" + mode);
        click(stage, "#orders-report-export-cancel");
        await(() -> !visible(find(stage, "#orders-report-export-preview")), "取消后仍有导出面板");
    }

    private static void verifyDialog(Window window, String contentId, String mode, String context) throws Exception {
        fx(() -> {
            var scope = context + " " + mode;
            var pane = (DialogPane) find(window, ".commerce-dialog");
            check(pane != null && visible(pane), "缺少弹窗外观 " + scope);
            var frame = bounds(pane);
            var content = bounds(find(window, contentId));
            check(content.getMinX() - frame.getMinX() >= 14 && frame.getMaxX() - content.getMaxX() >= 14,
                "弹窗内容贴边 " + scope + ": " + content + " vs " + frame);
            verifySingleFrame(pane, ".commerce-dialog", scope);
            var body = (Region)pane.getContent();
            check(body != null && body.getStyleClass().contains("commerce-dialog-body") && !hasStroke(body),
                "弹窗正文有额外包装或边框 " + scope);
            var heading = find(window, ".commerce-dialog-heading");
            var actions = find(window, ".button-bar");
            check(visible(heading) && visible(actions) && bounds(actions).getHeight() >= 28
                && contains(frame, bounds(actions), 2), "标题或底部操作被裁切 " + scope);
            check(window.getWidth() <= stage.getWidth() + 1 && window.getHeight() <= stage.getHeight() + 1,
                "弹窗超出工作区 " + scope);
            return null;
        });
    }

    private static void verifySingleFrame(Region frame, String selector, String scope) {
        var nested = frame.lookupAll(selector).stream().filter(OrderScaffoldLayoutProbe::visible).toList();
        check(frame.getStyleClass().contains(selector.substring(1)) && nested.stream().allMatch(n -> n == frame),
            "弹窗语义外壳不是单层 " + scope + ": " + nested.size());
        check(hasStroke(frame), "外壳边界不可见 " + scope);
    }

    private static boolean hasStroke(Region region) {
        return region.getBorder() != null && region.getBorder().getStrokes().stream()
            .anyMatch(stroke -> stroke.getWidths().getLeft() > 0 && stroke.getWidths().getRight() > 0);
    }

    private static boolean contains(Bounds parent, Bounds child, double slack) {
        return child.getMinX() >= parent.getMinX() - slack && child.getMaxX() <= parent.getMaxX() + slack
            && child.getMinY() >= parent.getMinY() - slack && child.getMaxY() <= parent.getMaxY() + slack;
    }

    private static Bounds bounds(Node node) { return node.localToScene(node.getLayoutBounds()); }

    private static boolean visible(Node node) {
        if (node == null || node.getScene() == null || node.getScene().getWindow() == null
            || !node.getScene().getWindow().isShowing()) return false;
        for (Node current = node; current != null; current = current.getParent()) if (!current.isVisible()) return false;
        final var bounds = bounds(node);
        return bounds.getWidth() > 1 && bounds.getHeight() > 1;
    }

    private static Node find(Window window, String selector) {
        Parent root = window.getScene().getRoot();
        root.applyCss();
        root.layout();
        return root.lookup(selector);
    }

    private static void selectFirst(String table) throws Exception {
        fx(() -> { ((TableView<?>)find(stage, table)).getSelectionModel().selectFirst(); return null; });
    }

    private static void click(Window window, String selector) throws Exception {
        fx(() -> {
            var node = find(window, selector);
            check(visible(node), "不可点击 " + selector);
            var screen = node.localToScreen(node.getLayoutBounds());
            check(screen != null, "目标不在实际窗口 " + selector);
            robot.mouseMove(screen.getCenterX(), screen.getCenterY());
            robot.mouseClick(MouseButton.PRIMARY);
            return null;
        });
    }

    private static Window awaitDialog(String selector) throws Exception {
        Callable<Window> current = () -> List.copyOf(Window.getWindows()).stream()
            .filter(window -> window != stage && window.getScene() != null && window.isShowing())
            .filter(window -> visible(find(window, selector))).findFirst().orElse(null);
        await(() -> current.call() != null, "未能打开弹窗 " + selector);
        return fx(current);
    }

    private static void escape(Window window) throws Exception {
        await(window::isFocused, "弹窗未取得输入焦点");
        fx(() -> { robot.keyType(KeyCode.ESCAPE); return null; });
        await(() -> !window.isShowing(), "Esc 未关闭顶层弹窗");
    }

    private static void capture(Window window, String name) throws Exception {
        var target = System.getProperty("plus.qa.screens", "");
        if (target.isBlank()) return;
        var rendered = fx(() -> window.getScene().snapshot(null));
        var image = new BufferedImage((int)rendered.getWidth(), (int)rendered.getHeight(), BufferedImage.TYPE_INT_ARGB);
        var reader = rendered.getPixelReader();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) image.setRGB(x, y, reader.getArgb(x, y));
        }
        ImageIO.write(image, "png", Files.createDirectories(Path.of(target)).resolve(name + ".png").toFile());
    }

    private static <T> T fx(Callable<T> task) throws Exception {
        var future = new FutureTask<>(task);
        Platform.runLater(future);
        return future.get(75, TimeUnit.SECONDS);
    }

    private static void await(Callable<Boolean> check, String message) throws Exception {
        for (int count = 0; count < 90; count++) {
            if (fx(check)) return;
            Thread.sleep(50);
        }
        throw new AssertionError(message);
    }

    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
