/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.ToggleLabel;
import atlantafx.base.theme.ThemeManager;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile;
import io.github.aevorineon.atlantafxpuls.controls.TableColumnFilter;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javax.imageio.ImageIO;

/** 在隔离台账的真实窗口验证履约与报表的窄窗、筛选、刷新故障恢复及单层确认弹窗。 */
public final class OrderOperationsReportPolishProbe {
    private static Stage window;
    private static OrderManagementApp app;
    private static final KeyCombination OPS = new KeyCodeCombination(KeyCode.DIGIT4, KeyCombination.SHORTCUT_DOWN);
    private static final KeyCombination REPORTS = new KeyCodeCombination(KeyCode.DIGIT5, KeyCombination.SHORTCUT_DOWN);

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("orders-ops-polish-");
        Path ledger = dir.resolve("workspace.dat");
        System.setProperty("puls.orders.file", ledger.toString());
        var store = OrderStore.open(ledger);
        store.createProduct("FLOW-QA", "虚构库存样品", BigDecimal.valueOf(12), 9);
        var order = store.createDraft("验收客户甲", "", Map.of("FLOW-QA", 1));
        store.transition(order.id(), OrderStore.Status.CONFIRMED);
        byte[] originals = Files.readAllBytes(ledger);

        var ready = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); ready.countDown(); });
        check(ready.await(50, TimeUnit.SECONDS), "JavaFX 启动失败");
        try {
            fx(() -> {
                window = new Stage();
                app = new OrderManagementApp();
                app.start(window);
                window.setWidth(820);
                window.setHeight(575);
                window.toFront();
                return null;
            });
            fx(() -> {
                window.getScene().getAccelerators().get(OPS).run();
                return null;
            });
            until(() -> shown("operations-queue", TableView.class).getItems().size() == 1, "显示真实履约单");
            fx(() -> {
                assertFrame("operations-queue");
                var matched = shown("operations-queue", TableView.class);
                matched.getSelectionModel().selectFirst();
                var worker = shown("operations-worker", TextField.class);
                worker.setText("未提交的负责人");
                var search = shown("operations-search", TextField.class);
                search.setText("验收");
                check(worker == shown("operations-worker", TextField.class)
                    && worker.getText().equals("未提交的负责人"), "筛选前后选中同单不清空未提交表单");
                shown("operations-filter-open", ToggleLabel.class).setSelected(true);
                search.setText("zzzeromatches");
                check(matched.getItems().isEmpty(), "无匹配队列");
                check(shown("operations-result-count", Label.class).getText().equals("显示 0 / 1 条"), "总量及匹配量");
                shown("operations-reset-filters", Button.class).fire();
                check(search.getText().isEmpty() && matched.getItems().size() == 1
                    && !shown("operations-filter-open", ToggleLabel.class).isSelected(), "重置联合履约筛选");
                return null;
            });
            snapshot("operations-narrow.png");
            fx(() -> {
                ThemeManager.instance().setTheme(new ScaffoldThemes.GraphiteNight());
                window.getScene().getAccelerators().get(REPORTS).run();
                return null;
            });
            until(() -> shown("orders-report-table", TableView.class).getItems().size() > 1, "实际报表已加载");
            int complete = fx(() -> shown("orders-report-table", TableView.class).getItems().size());
            fx(() -> {
                assertFrame("orders-report-table");
                var find = shown("orders-report-query", TextField.class);
                find.setText("FLOW-QA");
                var filter = shown("orders-report-stock-filter", TableColumnFilter.class);
                var none = (CheckMenuItem) filter.getItems().getFirst();
                none.setSelected(true);
                none.fire();
                check(shown("orders-report-table", TableView.class).getItems().isEmpty(), "库存与关键词筛选按 AND 合并");
                check(shown("orders-report-export", Button.class).isDisabled(), "无数据禁止导出");
                shown("orders-report-reset-filters", Button.class).fire();
                check(find.getText().isEmpty() && shown("orders-report-table", TableView.class).getItems().size() == complete,
                    "报表恢复完整数据与筛选前汇总");
                shown("orders-report-export", Button.class).fire();
                return null;
            });
            until(() -> lookup("orders-report-export-preview") != null, "打开统一弹窗");
            fx(() -> {
                var scene = window.getScene();
                var modal = shown("orders-report-export-preview", Region.class);
                var dimmer = shown("orders-report-export-modal", Region.class);
                check(Insets.EMPTY.equals(dimmer.getPadding()), "遮罩不应由于页面边距产生第二圈外框");
                scene.getRoot().applyCss();
                scene.getRoot().layout();
                check(scene.getRoot().lookupAll(".orders-modal-card").size() == 1
                    && !modal.lookupAll(".orders-modal-card").stream().anyMatch(other -> other != modal),
                    "应只有一层弹窗外框");
                check(modal.lookupAll(".orders-modal-actions").size() == 1, "只存在一个底部操作区");
                var close = shown("orders-report-modal-close", Button.class);
                var footer = shown("orders-report-export-choose", Button.class);
                var sceneBounds = bounds(window.getScene().getRoot());
                check(inside(bounds(close), sceneBounds) && inside(bounds(footer), sceneBounds), "最小窗中关闭与操作按钮完整可见");
                return null;
            });
            snapshot("report-modal-narrow.png");
            fx(() -> { shown("orders-report-modal-close", Button.class).fire(); return null; });
            until(() -> lookup("orders-report-export-preview") == null, "单层弹窗关闭");

            Files.writeString(ledger, "无效测试台账");
            fx(() -> { shown("orders-report-refresh", Button.class).fire(); return null; });
            until(() -> !shown("orders-report-refresh", Button.class).isDisabled()
                && shown("orders-report-result-count", Label.class).getText().startsWith("显示上次"), "异常刷新明确标识旧数据");
            fx(() -> {
                check(shown("orders-report-table", TableView.class).getItems().size() == complete, "异常时保留上次可读结果");
                check(shown("orders-report-export", Button.class).isDisabled(), "旧快照不允许导出");
                return null;
            });
            Files.write(ledger, originals);
            fx(() -> { shown("orders-report-refresh", Button.class).fire(); return null; });
            until(() -> !shown("orders-report-export", Button.class).isDisabled(), "成功重试恢复导出");
            snapshot("report-narrow.png");
            fx(() -> {
                @SuppressWarnings("unchecked")
                var role = (ComboBox<Profile>) shown("admin-demo-profile", ComboBox.class);
                role.getSelectionModel().select(Profile.DEMO_OPERATOR);
                window.getScene().getAccelerators().get(REPORTS).run();
                var export = shown("orders-report-export", Button.class);
                check(!export.isManaged() && !export.isVisible(), "业务员无报表导出能力");
                return null;
            });
            check(Arrays.equals(originals, Files.readAllBytes(ledger)), "仅浏览及错误恢复不写业务台账");
            System.out.println("ORDER_OPS_REPORT_POLISH_PASS: minimum light/dark page gutters, stable edit, combined filter resets, one modal frame, real refresh failure/retry, readonly export");
        } finally {
            if (window != null) fx(() -> { window.hide(); app.stop(); return null; });
            Platform.exit();
            try (var paths = Files.walk(dir)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static void snapshot(String name) throws Exception {
        String output = System.getProperty("puls.qa.screens");
        if (output == null) return;
        Thread.sleep(200);
        var image = fx(() -> window.getScene().snapshot(null));
        var png = new BufferedImage((int) image.getWidth(), (int) image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        var pixels = image.getPixelReader();
        for (int y = 0; y < png.getHeight(); y++) for (int x = 0; x < png.getWidth(); x++) png.setRGB(x, y, pixels.getArgb(x, y));
        Files.createDirectories(Path.of(output));
        ImageIO.write(png, "png", Path.of(output, name).toFile());
    }

    private static void assertFrame(String id) {
        var table = shown(id, Region.class);
        var deck = shown("orders-route-deck", Region.class);
        var frame = bounds(table);
        var surface = bounds(deck);
        check(table.getBorder() != null && !table.getBorder().isEmpty(), id + " 缺少主题轮廓");
        check(frame.getMinX() - surface.getMinX() >= 17 && surface.getMaxX() - frame.getMaxX() >= 17,
            id + " 与视口缺少留白：" + frame + " / " + surface);
    }

    private static boolean inside(Bounds a, Bounds b) {
        return a.getMinX() >= b.getMinX() && a.getMaxX() <= b.getMaxX()
            && a.getMinY() >= b.getMinY() && a.getMaxY() <= b.getMaxY();
    }

    private static Bounds bounds(Node node) { return node.localToScreen(node.getLayoutBounds()); }

    private static Node lookup(String id) {
        var root = window.getScene().getRoot();
        root.applyCss();
        root.layout();
        return root.lookup("#" + id);
    }

    private static <T> T shown(String id, Class<T> type) {
        return type.cast(java.util.Objects.requireNonNull(lookup(id), id));
    }

    private static void until(Callable<Boolean> condition, String error) throws Exception {
        for (int i = 0; i < 100; i++) {
            try {
                if (fx(condition)) return;
            } catch (java.util.concurrent.ExecutionException failure) {
                if (!(failure.getCause() instanceof NullPointerException)) throw failure;
            }
            Thread.sleep(60);
        }
        throw new AssertionError(error);
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        var event = new FutureTask<>(action);
        Platform.runLater(event);
        return event.get(75, TimeUnit.SECONDS);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
