/* SPDX-License-Identifier: MIT */
import atlantafx.orders.OrderManagementApp;
import atlantafx.base.controls.ModalPane;
import atlantafx.orders.domain.OrderStore;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.DialogPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

/** 用真实业务窗口验证分层，不依赖实验室控件。 */
public final class OrderPopupSurfaceProbe {
    private static Stage window;
    private static Robot robot;
    private static Path output;
    private static String themeKey;

    public static void main(String[] args) throws Exception {
        var directory = Files.createTempDirectory("plus-popup-qa-");
        var workspace = directory.resolve("workspace.dat");
        OrderStore.open(workspace);
        System.setProperty("plus.orders.file", workspace.toString());
        var theme = args.length == 0 ? "Primer Light" : args[0];
        System.setProperty("plus.orders.theme", theme);
        themeKey = args.length < 2 ? "light" : args[1];
        output = System.getProperty("plus.qa.screens") == null ? null : Path.of(System.getProperty("plus.qa.screens"));
        var ready = new FutureTask<>(() -> { Platform.setImplicitExit(false); return null; });
        Platform.startup(ready);
        ready.get(20, TimeUnit.SECONDS);
        try {
            fx(() -> { window = new Stage(); new OrderManagementApp().start(window); window.toFront(); robot = new Robot(); return null; });
            click("#orders-nav-products");
            waitFor(() -> lookup("#products-table") != null, "商品页");
            var before = fx(() -> centerBackground(window.getScene().getRoot()));
            click("#products-new");
            waitFor(() -> lookup("#product-sku") != null && lookup(".orders-dialog-scrim") != null, "商品弹窗和遮罩");
            fx(() -> {
                var dialog = (DialogPane) lookup(".commerce-dialog");
                verifyDialog(dialog);
                check(separation(centerBackground(window.getScene().getRoot()), before) > .025, "正文底页没有被实际压暗");
                check(lookup(".orders-dialog-scrim").isMouseTransparent(), "遮罩不能替代窗口模态的输入行为");
                return null;
            });
            screenshot("product-dialog");
            key(KeyCode.ESCAPE);
            waitFor(() -> lookup("#product-sku") == null && lookup(".orders-dialog-scrim") == null, "Escape 没有移除商品弹窗与遮罩");
            check(fx(() -> separation(centerBackground(window.getScene().getRoot()), before) < .024), "遮罩关闭后没有恢复原背景");

            click("#products-stock-filter");
            waitFor(() -> lookup(".combo-box-popup > .list-view") instanceof Region, "没有真实库存下拉列表");
            fx(() -> { verifyFlyout((Region) lookup(".combo-box-popup > .list-view")); return null; });
            key(KeyCode.ESCAPE);
            waitFor(() -> lookup(".combo-box-popup > .list-view") == null, "Escape 没有关闭库存下拉");

            click("#orders-nav-orders");
            click("#orders-date-filter");
            waitFor(() -> lookup("#orders-created-calendar") != null, "创建日期菜单");
            fx(() -> {
                var calendar = lookup("#orders-created-calendar");
                var child = (Node) calendar;
                Region frame = null;
                while (child != null) {
                    if (child instanceof Region region && child.getStyleClass().contains("context-menu")
                        && region.getBackground() != null) {
                        frame = region;
                        break;
                    }
                    child = child.getParent();
                }
                verifyFlyout(frame);
                return null;
            });
            key(KeyCode.ESCAPE);
            waitFor(() -> lookup("#orders-created-calendar") == null, "Escape 没有关闭日期菜单");

            click("#orders-new");
            waitFor(() -> lookup("#order-customer") != null && lookup(".orders-dialog-scrim") != null, "真实订单弹窗");
            fx(() -> { verifyDialog((DialogPane) lookup(".commerce-dialog")); return null; });
            key(KeyCode.ESCAPE);
            waitFor(() -> lookup("#order-customer") == null && lookup(".orders-dialog-scrim") == null, "Escape 没有关闭订单弹窗");

            click("#orders-nav-reports");
            click("#orders-report-help");
            waitFor(() -> lookup(".popover > .border") instanceof javafx.scene.shape.Path, "报表锚点气泡");
            fx(() -> {
                var path = (javafx.scene.shape.Path) lookup(".popover > .border");
                check(path.getStrokeWidth() == 1 && opaque(path.getFill()) && opaque(path.getStroke()) &&
                    separation((Color) path.getFill(), (Color) path.getStroke()) > .09, "气泡填充和轮廓融在一起");
                check(path.getElements().size() > 8, "气泡未显示锚点");
                return null;
            });
            key(KeyCode.ESCAPE);
            waitFor(() -> lookup(".popover > .border") == null, "Escape 没有关闭库存说明");

            click("#orders-report-export");
            waitFor(() -> lookup("#orders-report-export-preview") instanceof Region &&
                ((ModalPane) lookup("#orders-report-export-modal")).isDisplay(), "报表真实导出确认");
            fx(() -> {
                var card = (Region) lookup("#orders-report-export-preview");
                var footer = (Region) card.lookup(".orders-modal-actions");
                check(opaque(fill(card)) && opaque(fill(footer)), "报表弹窗或页脚不透明");
                check(separation(fill(card), fill(footer)) > .022, "报表底部与弹窗主体颜色无差异");
                check(footer.getBorder().getStrokes().getFirst().getWidths().getTop() == 1, "报表底部没有分隔");
                return null;
            });
            waitFor(() -> lookup("#orders-report-export-cancel").isFocused(), "弹窗默认焦点不在取消");
            screenshot("report-confirm");
            key(KeyCode.ESCAPE);
            waitFor(() -> !((ModalPane) lookup("#orders-report-export-modal")).isDisplay(), "Escape 没有关闭导出确认");
            waitFor(() -> lookup("#orders-report-export").isFocused(), "取消后没有将焦点恢复到导出按钮");
            System.out.println("ORDER POPUP SURFACES PASS: " + theme + " product/order dialogs, actual owner scrim, footer, stock/date dropdown, report popover/confirm, Escape + focus");
        } finally {
            fx(() -> { List.copyOf(Window.getWindows()).forEach(Window::hide); return null; });
            Platform.exit();
            try (var files = Files.list(directory)) {
                for (var entry : files.toList()) Files.deleteIfExists(entry);
            }
            Files.deleteIfExists(directory);
        }
    }

    private static void verifyDialog(DialogPane dialog) {
        check(dialog != null, "未找到业务 DialogPane");
        var header = (Region) dialog.lookup(".commerce-dialog-heading");
        var footer = (Region) dialog.lookup(".button-bar");
        check(header != null && footer != null, "没有真实头尾: "+header+", "+footer);
        var edge = dialog.getBorder().getStrokes().getFirst();
        check(opaque(fill(dialog)) && separation(fill(dialog), (Color) edge.getTopStroke()) > .09, "弹窗体和边缘融在一起");
        check(edge.getWidths().getLeft() == 1 && edge.getWidths().getRight() == 1, "边缘宽度不对称");
        check(opaque(fill(footer)) && separation(fill(dialog), fill(footer)) > .022, "页脚与正文融在一起");
        check(header.getBorder().getStrokes().getFirst().getWidths().getBottom() == 1, "标题栏没有分隔");
        check(footer.getBorder().getStrokes().getFirst().getWidths().getTop() == 1, "页脚没有分隔");
    }

    private static void verifyFlyout(Region layer) {
        check(layer != null && layer.getBackground() != null && layer.getBackground().getFills().size() == 2, "菜单未应用双层表面");
        var paints = layer.getBackground().getFills();
        var edge = (Color) paints.getFirst().getFill();
        var fill = (Color) paints.getLast().getFill();
        check(opaque(edge) && opaque(fill) && separation(edge,fill) > .09, "菜单层边和正文融在一起");
    }

    private static boolean opaque(javafx.scene.paint.Paint paint) {
        return paint instanceof Color color && color.getOpacity() >= .999;
    }
    private static double separation(Color a, Color b) {
        return Math.max(Math.abs(a.getRed()-b.getRed()),
            Math.max(Math.abs(a.getGreen()-b.getGreen()), Math.abs(a.getBlue()-b.getBlue())));
    }
    private static Color fill(Region region) { return (Color) region.getBackground().getFills().getLast().getFill(); }
    private static Color centerBackground(Parent node) {
        var image = node.snapshot(null, null);
        return image.getPixelReader().getColor((int) image.getWidth()-18, 9);
    }

    private static Node lookup(String selector) {
        var windows = List.copyOf(Window.getWindows());
        for (int i = windows.size()-1; i >= 0; i--) {
            var stage = windows.get(i);
            if (stage.isShowing() && stage.getScene() != null) {
                var root = stage.getScene().getRoot();
                root.applyCss(); root.layout();
                var value = root.lookup(selector);
                if (value != null && value.isVisible()) return value;
            }
        }
        return null;
    }
    private static void click(String selector) throws Exception {
        waitFor(() -> lookup(selector) != null, selector);
        fx(() -> {
            var node = lookup(selector);
            Bounds b = node.localToScreen(node.getBoundsInLocal());
            check(b != null, selector + " 当前没有屏幕位置");
            robot.mouseMove(b.getCenterX(), b.getCenterY());
            robot.mouseClick(MouseButton.PRIMARY);
            return null;
        });
    }
    private static void key(KeyCode code) throws Exception {
        fx(() -> { robot.keyType(code); return null; });
    }
    private static void screenshot(String name) throws Exception {
        if (output == null) return;
        Files.createDirectories(output);
        Thread.sleep(160);
        var screenshot = fx(() -> robot.getScreenCapture(null,
            window.getX(), window.getY(), window.getWidth(), window.getHeight()));
        int w=(int)screenshot.getWidth(), h=(int)screenshot.getHeight();
        var png = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) png.setRGB(x,y,screenshot.getPixelReader().getArgb(x,y));
        ImageIO.write(png, "PNG", output.resolve("workbench-" + themeKey + "-" + name + ".png").toFile());
    }
    private static void waitFor(Callable<Boolean> predicate, String step) throws Exception {
        for (int attempt=0;attempt<90;attempt++) {
            if (fx(predicate)) return;
            Thread.sleep(45);
        }
        throw new AssertionError(step);
    }
    private static <T> T fx(Callable<T> task) throws Exception {
        var work = new FutureTask<>(task);
        Platform.runLater(work);
        return work.get(20, TimeUnit.SECONDS);
    }
    private static void check(boolean ok, String text) { if (!ok) throw new AssertionError(text); }
}
