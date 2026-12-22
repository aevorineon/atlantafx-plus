/* SPDX-License-Identifier: MIT */

import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.feature.suppliers.FileSupplierRepository;
import atlantafx.orders.feature.suppliers.Supplier;
import atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javax.imageio.ImageIO;

/** 用真实订单应用的窗口检查新供应商模块；不读取或写入真实业务目录。 */
public final class SupplierScaffoldProbe {
    private static Stage stage;
    private static OrderManagementApp app;
    private static Robot robot;

    public static void main(String[] args) throws Exception {
        var ledger = Files.createTempDirectory("qa-supplier-workbench-").resolve("workspace.dat");
        var supplierFile = ledger.resolveSibling(ledger.getFileName() + ".suppliers");
        System.setProperty("plus.orders.file", ledger.toString());
        if (args.length > 0) System.setProperty("plus.orders.theme", args[0]);
        var ready = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); ready.countDown(); });
        check(ready.await(15, TimeUnit.SECONDS), "JavaFX 未启动");
        try {
            fx(() -> {
                app = new OrderManagementApp();
                stage = new Stage();
                app.start(stage);
                if (args.length > 1) {
                    stage.setWidth(stage.getMinWidth());
                    stage.setHeight(stage.getMinHeight());
                }
                stage.toFront();
                stage.requestFocus();
                robot = new Robot();
                return null;
            });
            waitFor(() -> node("orders-nav-suppliers") != null, "没有注册供应商路由");
            if (args.length > 0) {
                check(fx(() -> ThemeManager.instance().getTheme().getName().equals(args[0])), "没有应用指定主题");
            }
            var originalLedger = Files.readAllBytes(ledger);
            click("orders-nav-suppliers");
            waitFor(() -> table() != null && table().getItems().size() == 3, "缺初始供应商样例");
            check(!Files.exists(supplierFile), "只读浏览不能创建文件");
            fx(() -> {
                var frame = node("suppliers-page").localToScreen(node("suppliers-page").getLayoutBounds());
                var button = node("suppliers-refresh").localToScreen(node("suppliers-refresh").getLayoutBounds());
                check(button.getMinX() >= frame.getMinX() + 18 && button.getMaxX() <= frame.getMaxX() - 16,
                    "工具栏超出页面边界");
                return null;
            });
            screenshot("suppliers-list");
            fx(() -> {
                var filter = (ComboBox<?>) node("suppliers-status-filter");
                filter.getSelectionModel().select(2);
                ((TextField) node("suppliers-search")).setText("云帆");
                return null;
            });
            waitFor(() -> shown("admin-query-empty-reset") && table().getItems().isEmpty(), "组合筛选状态错误");
            click("admin-query-empty-reset");
            waitFor(() -> table().getItems().size() == 3
                && ((ComboBox<?>) node("suppliers-status-filter")).getSelectionModel().getSelectedIndex() == 0,
                "清空未重置所有条件");
            click("suppliers-add");
            waitFor(() -> shown("supplier-form-save"), "表单未出现");
            screenshot("suppliers-editor");
            click("supplier-form-save");
            waitFor(() -> node("supplier-form-code").getPseudoClassStates().stream()
                .anyMatch(state -> state.getPseudoClassName().equals("invalid")), "空数据未校验");
            check(!Files.exists(supplierFile), "未通过校验不应保存");
            fx(() -> {
                ((TextField) node("supplier-form-code")).setText("qa-004");
                ((TextField) node("supplier-form-name")).setText("新供应商（质检）");
                return null;
            });
            click("supplier-form-save");
            waitFor(() -> !shown("supplier-form-save") && table().getItems().size() == 4, "保存未更新页面");
            check(new FileSupplierRepository(supplierFile).load().stream().anyMatch(row -> row.code().equals("QA-004")),
                "重新打开仓库没有新增档案");
            fx(() -> { ((TextField) node("suppliers-search")).setText(" QA-004 "); return null; });
            waitFor(() -> table().getItems().size() == 1, "搜索未归一化");
            fx(() -> { table().getSelectionModel().select(0); return null; });
            click("suppliers-toggle");
            waitFor(() -> table().getItems().getFirst().status() == Supplier.Status.PAUSED, "停用未保存");
            fx(() -> { table().getSelectionModel().select(0); return null; });
            click("suppliers-delete");
            waitFor(() -> shown("message-box-cancel"), "确认弹窗未出现");
            click("message-box-cancel");
            waitFor(() -> node("message-box-cancel") == null && table().getItems().size() == 1, "取消时不应删除");
            click("suppliers-delete");
            waitFor(() -> shown("message-box-confirm"), "再次确认未出现");
            click("message-box-confirm");
            waitFor(() -> table().getItems().isEmpty(), "确定后未删除供应商");
            click("admin-query-clear");
            waitFor(() -> table().getItems().size() == 3, "清空搜索后未恢复原有记录");
            var savedSuppliers = Files.readAllBytes(supplierFile);
            var corrupted = new byte[]{0, 1, 2, 3};
            Files.write(supplierFile, corrupted);
            click("suppliers-refresh");
            waitFor(() -> shown("admin-query-empty-reset") && node("suppliers-add").isDisabled()
                && ((Button) node("admin-query-empty-reset")).getText().equals("重试"), "未显示可恢复的读取失败");
            check(java.util.Arrays.equals(corrupted, Files.readAllBytes(supplierFile)), "读取失败不改写原文件");
            Files.write(supplierFile, savedSuppliers);
            click("admin-query-empty-reset");
            waitFor(() -> table().getItems().size() == 3 && !node("suppliers-add").isDisabled(), "恢复后重试未正常读取");
            fx(() -> {
                @SuppressWarnings("unchecked")
                var roles = (ComboBox<Profile>) node("admin-demo-profile");
                roles.getSelectionModel().select(Profile.DEMO_VIEWER);
                return null;
            });
            if (!fx(() -> shown("suppliers-page"))) click("orders-nav-suppliers");
            waitFor(() -> shown("suppliers-readonly") && ((Button) node("suppliers-add")).isDisabled(), "只读身份未禁用新增");
            fx(() -> {
                table().getSelectionModel().select(0);
                check(node("suppliers-edit").isDisabled() && node("suppliers-toggle").isDisabled()
                    && node("suppliers-delete").isDisabled(), "只读身份未禁用选中记录的操作");
                return null;
            });
            check(java.util.Arrays.equals(originalLedger, Files.readAllBytes(ledger)), "供应商操作改变了原订单台账");
            System.out.println("SUPPLIER_SCAFFOLD_GUI_PASS: routes, validation, search + reset, paused, cancel/delete, recoverable read error, viewer, ledger isolated");
        } finally {
            fx(() -> { if (app != null) app.stop(); if (stage != null) stage.hide(); return null; });
            Platform.exit();
        }
    }

    private static boolean shown(String id) {
        var node = node(id);
        for (Node current = node; current != null; current = current.getParent()) {
            if (!current.isVisible() || current.getOpacity() < .9) return false;
        }
        return node != null && node.localToScreen(node.getBoundsInLocal()) != null;
    }

    private static void click(String id) throws Exception {
        waitFor(() -> shown(id), "无法点击 " + id);
        fx(() -> {
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            var target = node(id);
            var bounds = target.localToScreen(target.getBoundsInLocal());
            check(bounds.getCenterX() >= stage.getX() && bounds.getCenterX() <= stage.getX() + stage.getWidth()
                && bounds.getCenterY() >= stage.getY() && bounds.getCenterY() <= stage.getY() + stage.getHeight(),
                id + " 被窗口裁切：" + bounds);
            robot.mouseMove(new Point2D(bounds.getCenterX(), bounds.getCenterY()));
            robot.mouseClick(MouseButton.PRIMARY);
            return null;
        });
    }

    private static void screenshot(String name) throws Exception {
        var output = System.getProperty("plus.qa.supplier-screens");
        if (output == null) return;
        fx(() -> {
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            // 实际 Stage 的 Scene 像素；不依赖 Xorg 合成器是否已画到最新脉冲。
            var image = stage.getScene().snapshot(null);
            var width = (int) image.getWidth();
            var height = (int) image.getHeight();
            var bitmap = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) bitmap.setRGB(x, y, image.getPixelReader().getArgb(x, y));
            }
            var directory = Path.of(output);
            Files.createDirectories(directory);
            ImageIO.write(bitmap, "png", directory.resolve(name + ".png").toFile());
            return null;
        });
    }

    @SuppressWarnings("unchecked")
    private static TableView<Supplier> table() {
        return (TableView<Supplier>) node("suppliers-table");
    }

    private static Node node(String id) {
        return stage.getScene().lookup("#" + id);
    }

    private static void waitFor(Callable<Boolean> state, String note) throws Exception {
        for (int i = 0; i < 120; i++) {
            if (fx(state)) return;
            Thread.sleep(50);
        }
        throw new AssertionError(note);
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        var task = new FutureTask<T>(action);
        Platform.runLater(task);
        return task.get(30, TimeUnit.SECONDS);
    }

    private static void check(boolean value, String note) {
        if (!value) throw new AssertionError(note);
    }
}
