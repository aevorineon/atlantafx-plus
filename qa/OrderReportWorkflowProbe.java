/* SPDX-License-Identifier: MIT */
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Status;
import io.github.aevorineon.atlantafxpuls.controls.AvatarGroup;
import io.github.aevorineon.atlantafxpuls.controls.OverflowTableCell;
import io.github.aevorineon.atlantafxpuls.controls.TableColumnFilter;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

/** 实窗验证业务报表数据、筛选汇总、复制、帮助及取消导出，不依赖本机工作区。 */
public class OrderReportWorkflowProbe {
    private static Stage stage;
    private static Robot robot;

    public static void main(String[] args) throws Exception {
        var dir = Files.createTempDirectory("order-report-workflow-");
        var file = dir.resolve("workspace.dat");
        System.setProperty("puls.orders.file", file.toString());
        System.setProperty("java.util.prefs.userRoot", dir.resolve("prefs").toString());
        var ledger = OrderStore.open(file);
        ledger.createProduct("QA-RPT-A", "长商品名称，用于验证完整复制和视觉截断", BigDecimal.TEN, 8);
        ledger.createProduct("QA-RPT-B", "仓库测试件乙", BigDecimal.TEN, 24);
        var shipped = ledger.createDraft("虚构客户甲", "", Map.of("QA-RPT-A", 2));
        ledger.transition(shipped.id(), Status.CONFIRMED);
        ledger.transition(shipped.id(), Status.SHIPPED);
        var reserve = ledger.createDraft("虚构客户乙", "", Map.of("QA-RPT-A", 2));
        ledger.transition(reserve.id(), Status.CONFIRMED);
        var snapshot = Files.readAllBytes(file);

        var ready = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); ready.countDown(); });
        check(ready.await(20, TimeUnit.SECONDS), "JavaFX 启动");
        try {
            fx(() -> {
                stage = new Stage();
                new OrderManagementApp().start(stage);
                stage.toFront();
                stage.requestFocus();
                robot = new Robot();
                return null;
            });
            until(() -> shown("orders-dashboard-title"), "订单应用首页");
            fx(() -> {
                robot.keyPress(KeyCode.CONTROL);
                robot.keyType(KeyCode.DIGIT5);
                robot.keyRelease(KeyCode.CONTROL);
                return null;
            });
            until(() -> shown("orders-report-title"), "快捷键打开经营报表");
            until(() -> find("orders-report-reorder-group", AvatarGroup.class).getAvatars().size() == 1,
                "补货缩略图只列真实待补货商品");
            click("orders-report-query");
            fx(() -> {
                robot.keyPress(KeyCode.SHIFT);
                robot.keyType(KeyCode.DIGIT3);
                robot.keyRelease(KeyCode.SHIFT);
                robot.keyType(KeyCode.Q);
                robot.keyType(KeyCode.A);
                return null;
            });
            until(() -> Window.getWindows().stream().anyMatch(w -> w != stage && w.isShowing()
                && w.getScene().getRoot().lookup(".list-view") != null), "#SKU 自动联想弹出");
            fx(() -> {
                robot.keyType(KeyCode.DOWN);
                robot.keyType(KeyCode.ENTER);
                return null;
            });
            until(() -> find("orders-report-query", TextField.class).getText().startsWith("#QA-RPT-"),
                "#SKU 候选写回过滤器");
            fx(() -> {
                var query = find("orders-report-query", TextField.class);
                query.setText("qa-rpt");
                return null;
            });
            check(fx(() -> count() == 2), "文本筛选只包含两个验收 SKU");
            check(fx(() -> sums().equals("筛选合计|2 项|30|2|28|2")), "两行汇总使用真实库存数和累计出库");
            click("orders-report-stock-filter");
            until(() -> find("orders-report-stock-filter", TableColumnFilter.class).isShowing(),
                "库存列筛选菜单显示");
            fx(() -> {
                var filter = find("orders-report-stock-filter", TableColumnFilter.class);
                var item = (CheckMenuItem) filter.getItems().get(1);
                item.setSelected(true);
                item.fire();
                filter.hide();
                return null;
            });
            check(fx(() -> count() == 1), "低库存筛选 AND 文本筛选");
            check(fx(() -> sums().equals("筛选合计|1 项|6|2|4|2")), "筛选汇总立即刷新");
            fx(() -> {
                var table = find("orders-report-table", TableView.class);
                var valid = table.lookupAll(".atp-overflow-table-cell").stream()
                    .filter(n -> n instanceof OverflowTableCell<?, ?> cell
                        && "长商品名称，用于验证完整复制和视觉截断".equals(cell.getText())).findFirst().orElseThrow();
                check(((OverflowTableCell<?, ?>) valid).copyDisplayedText(), "复制真实商品完整文本");
                check(Clipboard.getSystemClipboard().getString().contains("完整复制"), "剪贴板完整文本");
                return null;
            });
            click("orders-report-help");
            until(() -> Window.getWindows().stream().anyMatch(w -> w != stage && w.isShowing()
                && w.getScene().getRoot().lookupAll(".label").stream()
                    .anyMatch(n -> n instanceof Label l && "库存口径".equals(l.getText()))), "经营报表浮层显示真实指标口径");
            fx(() -> { robot.keyType(KeyCode.ESCAPE); return null; });
            until(() -> Window.getWindows().stream().noneMatch(w -> w != stage && w.isShowing()), "退出指标浮层");
            click("orders-report-export");
            until(() -> shown("orders-report-export-preview") && shown("orders-report-modal-close"), "导出真实范围确认窗");
            click("orders-report-export-cancel");
            until(() -> !shown("orders-report-export-preview"), "取消导出回到真实列表");
            check(java.util.Arrays.equals(snapshot, Files.readAllBytes(file)), "报表读取及取消确认都不会修改台账");
            if (Boolean.getBoolean("puls.qa.report.nativeFileChooser")) {
                verifyNativeExport(dir.resolve("filtered-stock.csv"));
                check(java.util.Arrays.equals(snapshot, Files.readAllBytes(file)), "成功导出也不修改订单台账");
            }
            fx(() -> { stage.setWidth(860); return null; });
            until(() -> shown("orders-report-summary"), "860px 窄窗可以显示汇总");
            System.out.println("ORDER REPORT REAL PASS: route, filter & visible totals, actual SKU Mention, actual low-stock AvatarGroup, spill-view clipboard, anchored Popover, cancellable modal and unchanged ledger");
        } finally {
            if (stage != null) fx(() -> { stage.hide(); return null; });
            Platform.exit();
        }
    }

    private static void verifyNativeExport(Path target) throws Exception {
        click("orders-report-export");
        until(() -> shown("orders-report-export-choose"), "打开实际保存确认");
        click("orders-report-export-choose");
        Thread.sleep(900);
        var path = new ClipboardContent();
        path.putString(target.toString());
        fx(() -> {
            Clipboard.getSystemClipboard().setContent(path);
            robot.keyPress(KeyCode.CONTROL);
            robot.keyType(KeyCode.A);
            robot.keyType(KeyCode.V);
            robot.keyRelease(KeyCode.CONTROL);
            robot.keyType(KeyCode.ENTER);
            return null;
        });
        try {
            until(() -> Files.isRegularFile(target), "实际目标 CSV 已保存");
            until(() -> shown("orders-report-export-notification"), "真实保存后的确认通知");
            var csv = Files.readString(target);
            check(csv.contains("QA-RPT-A") && !csv.contains("QA-RPT-B") && !csv.contains("虚构客户"),
                "导出匹配的筛选范围且不含客户");
            System.out.println("ORDER REPORT NATIVE SAVE PASS: real file chooser, background atomic CSV, successful feedback");
        } catch (Throwable t) {
            fx(() -> { robot.keyType(KeyCode.ESCAPE); return null; });
            throw t;
        }
    }

    private static int count() {
        return find("orders-report-table", TableView.class).getItems().size();
    }

    private static String sums() {
        return String.join("|", find("orders-report-summary", HBox.class).getChildren().stream()
            .map(Label.class::cast).map(Label::getText).toList());
    }

    private static void click(String id) throws Exception {
        fx(() -> {
            var node = find(id, Node.class);
            var bounds = node.localToScreen(node.getBoundsInLocal());
            check(bounds != null && bounds.getWidth() > 3 && bounds.getHeight() > 3, "无法点击 " + id);
            robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
            robot.mouseClick(MouseButton.PRIMARY);
            return null;
        });
        Thread.sleep(130);
    }

    private static <T> T find(String id, Class<T> type) {
        return type.cast(java.util.Objects.requireNonNull(stage.getScene().getRoot().lookup("#" + id), id));
    }

    private static boolean shown(String id) {
        var n = stage.getScene().getRoot().lookup("#" + id);
        if (n == null || n.getBoundsInLocal().getWidth() <= 1) return false;
        for (var node = n; node != null; node = node.getParent()) if (!node.isVisible()) return false;
        return true;
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    private static void until(Callable<Boolean> predicate, String reason) throws Exception {
        for (int attempt = 0; attempt < 40; attempt++) {
            if (fx(predicate)) return;
            Thread.sleep(100);
        }
        throw new AssertionError(reason);
    }

    private static <T> T fx(Callable<T> work) throws Exception {
        var task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }
}
