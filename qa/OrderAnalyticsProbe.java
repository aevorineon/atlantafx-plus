/* SPDX-License-Identifier: MIT */
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Status;
import io.github.aevorineon.atlantafxplus.controls.PlusChart;
import io.github.aevorineon.atlantafxplus.controls.PlusStatisticCard;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Map;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.control.CheckBox;
import javafx.scene.input.KeyCode;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 从真实工作台打开图表分析，验证空态以及账面、库存、范围与日期处理。 */
public final class OrderAnalyticsProbe extends Application {
    private boolean passed;

    @Override public void start(Stage stage) throws Exception {
        var data = Files.createTempDirectory("plus-order-analysis-").resolve("workspace.dat");
        System.setProperty("plus.orders.file", data.toString());
        new OrderManagementApp().start(stage);
        stage.requestFocus();
        later(500, () -> {
            var robot = new Robot();
            robot.keyPress(KeyCode.CONTROL);
            robot.keyType(KeyCode.DIGIT6);
            robot.keyRelease(KeyCode.CONTROL);
            later(450, () -> verifyEmpty(stage, data));
        });
    }

    private void verifyEmpty(Stage stage, java.nio.file.Path data) {
        var title = stage.getScene().lookup("#orders-analysis-title");
        var trend = (PlusChart) stage.getScene().lookup("#orders-trend-volume");
        var stock = (PlusChart) stage.getScene().lookup("#orders-chart-stock");
        need(title != null && title.isVisible(), "快捷键未打开分析页");
        need(trend.getSeries().isEmpty() && !stock.getSeries().isEmpty(), "空订单状态不假造趋势，但真实库存可读");
        need(!stage.getScene().lookup("#orders-metric-done").isVisible(), "零分母不展示百分比");
        try {
            var other = OrderStore.open(data);
            var item = other.products().stream().filter(p -> p.available() > 4).findFirst().orElseThrow();
            var draft = other.createDraft("测试草稿客户", "", Map.of(item.sku(), 1));
            var held = other.createDraft("测试已确认客户", "", Map.of(item.sku(), 2));
            var complete = other.createDraft("测试已完成客户", "", Map.of(item.sku(), 1));
            other.transition(held.id(), Status.CONFIRMED);
            other.transition(complete.id(), Status.CONFIRMED);
            other.transition(complete.id(), Status.SHIPPED);
            other.transition(complete.id(), Status.COMPLETED);
            var cancelled = other.createDraft("测试取消客户", "", Map.of(item.sku(), 1));
            other.transition(cancelled.id(), Status.CANCELLED);
            var saved = Files.readAllBytes(data);
            var robot = new Robot();
            robot.keyType(KeyCode.F5);
            later(430, () -> verifyCounts(stage, data, saved, item, draft));
        } catch (Exception problem) { throw new IllegalStateException(problem); }
    }

    @SuppressWarnings("unchecked")
    private void verifyCounts(Stage stage, java.nio.file.Path data, byte[] saved, OrderStore.Product item, OrderStore.Order draft) {
        var scene = stage.getScene();
        var trend = (PlusChart) scene.lookup("#orders-trend-volume");
        var amounts = (PlusChart) scene.lookup("#orders-trend-amount");
        var status = (PlusChart) scene.lookup("#orders-chart-status");
        var orders = (PlusStatisticCard) scene.lookup("#orders-metric-count");
        var rate = (PlusStatisticCard) scene.lookup("#orders-metric-done");
        var range = (ComboBox<Integer>) scene.lookup("#orders-analysis-range");
        var crosshair = (CheckBox) scene.lookup("#orders-analysis-crosshair");
        need(crosshair != null && crosshair.isSelected() &&
            trendsUse(trend, amounts, PlusChart.CrosshairAxes.BOTH), "两个实际趋势默认支持十字线");
        crosshair.fire();
        need(trendsUse(trend, amounts, PlusChart.CrosshairAxes.NONE), "业务开关同步关闭两个趋势");
        crosshair.fire();
        need(trendsUse(trend, amounts, PlusChart.CrosshairAxes.BOTH), "业务开关同步恢复两个趋势");
        need(trend.getSeries().getFirst().data().getLast().value() == 4 && orders.getValue() == 4, "四份真实订单");
        var amount = amounts.getSeries().getFirst().data().getLast().value();
        need(Math.abs(amount - item.price().doubleValue() * 3) < 0.001, "草稿、取消不计，订单价格快照");
        need(rate.isVisible() && rate.getValue() == 25, "完成数 / 创建数");
        need(status.getSeries().getFirst().data().stream().filter(d -> d.category().equals("已取消"))
            .findFirst().orElseThrow().value() == 1, "真实当前状态分桶");
        range.setValue(7);
        need(trend.getSeries().getFirst().data().size() == 7, "日期筛选后按日");
        range.setValue(90);
        need(trend.getSeries().getFirst().data().size() == 13, "长日期按周避开密集数据");
        ((ComboBox<PlusChart.Kind>) scene.lookup("#orders-analysis-view-mode")).setValue(PlusChart.Kind.BAR);
        need(trend.getKind() == PlusChart.Kind.BAR, "视图模式");
        try { need(Arrays.equals(saved, Files.readAllBytes(data)), "打开、切换和刷新图表均不修改台账"); }
        catch (Exception error) { throw new IllegalStateException(error); }
        need(draft.status() == Status.DRAFT, "草稿保留");
        var screenshots = System.getProperty("plus.qa.screens", "");
        if (!screenshots.isBlank()) {
            atlantafx.base.theme.ThemeManager.instance().setTheme(new atlantafx.base.theme.PrimerLight());
            later(220, () -> {
                screenshot(stage, screenshots, "commerce-analysis-light.png");
                atlantafx.base.theme.ThemeManager.instance().setTheme(new atlantafx.base.theme.PrimerDark());
                later(220, () -> {
                    screenshot(stage, screenshots, "commerce-analysis-dark.png");
                    finish();
                });
            });
        } else finish();
    }

    private boolean trendsUse(PlusChart volume, PlusChart amount, PlusChart.CrosshairAxes axes) {
        return volume.getCrosshairOptions().axes() == axes && amount.getCrosshairOptions().axes() == axes;
    }

    private static void screenshot(Stage stage, String directory, String name) {
        try {
            Files.createDirectories(java.nio.file.Path.of(directory));
            var image = stage.getScene().snapshot(null);
            var raw = new java.awt.image.BufferedImage((int) image.getWidth(), (int) image.getHeight(),
                java.awt.image.BufferedImage.TYPE_INT_ARGB);
            var reader = image.getPixelReader();
            for (int y = 0; y < raw.getHeight(); y++) for (int x = 0; x < raw.getWidth(); x++)
                raw.setRGB(x, y, reader.getArgb(x, y));
            javax.imageio.ImageIO.write(raw, "png", java.nio.file.Path.of(directory, name).toFile());
        } catch (Exception failure) {
            throw new IllegalStateException("未能生成隔离记录截图", failure);
        }
    }

    private void finish() {
        passed = true;
        System.out.println("ORDER ANALYTICS PASS: actual Ctrl+6 route, no fake orders, F5 snapshot, full ledger split, 7/90 ranges, chart type, crosshair switch and unchanged bytes");
        Platform.exit();
    }

    private static void later(double millis, Runnable action) {
        var delay = new PauseTransition(Duration.millis(millis));
        delay.setOnFinished(_ -> {
            try { action.run(); } catch (Throwable failed) { failed.printStackTrace(); Platform.exit(); }
        });
        delay.play();
    }

    private static void need(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @Override public void stop() { if (!passed) System.exit(1); }
    public static void main(String[] args) { launch(args); }
}
