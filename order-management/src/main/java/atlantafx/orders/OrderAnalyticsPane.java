/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.domain.OrderStore.Status;
import atlantafx.orders.scaffold.mvvm.UiState;
import atlantafx.orders.scaffold.mvvm.View;
import io.github.aevorineon.atlantafxplus.controls.PlusChart;
import io.github.aevorineon.atlantafxplus.controls.PlusStatisticCard;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** 经营分析展示本机台账快照，筛选不编辑订单，也不导出客户资料。 */
final class OrderAnalyticsPane implements View<OrderAnalyticsViewModel> {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("M/d");
    private final OrderAnalyticsViewModel model;
    private final ComboBox<Integer> days = new ComboBox<>();
    private final ComboBox<PlusChart.Kind> layout = new ComboBox<>();
    private final Label range = label("", "orders-muted");
    private final Label selected = label("", "orders-muted");
    private final Label stockSelection = label("", "orders-muted");
    private final Label noRate = label("没有订单，暂无法计算完成比例。", "orders-muted");
    private final PlusStatisticCard orders = statistic("创建订单数", "单", "orders-metric-count", OrderAnalyticsPane::integer);
    private final PlusStatisticCard booked = statistic("已确认订单额", "元", "orders-metric-booked", OrderAnalyticsPane::money);
    private final PlusStatisticCard rate = statistic("当前已完成占比", "%", "orders-metric-done", OrderAnalyticsPane::percent);
    private final PlusChart trends = chart(PlusChart.Kind.LINE, "创建订单趋势", "按创建日期统计；包含草稿及取消。分组时横轴显示组起始日。", "orders-trend-volume");
    private final PlusChart amounts = chart(PlusChart.Kind.AREA, "已确认订单额", "只计当前已确认、已发货、已完成订单；不是实收款。", "orders-trend-amount");
    private final PlusChart status = chart(PlusChart.Kind.DONUT, "订单状态分布", "范围内订单的当前状态；不是历史漏斗。", "orders-chart-status");
    private final PlusChart stock = chart(PlusChart.Kind.HORIZONTAL_BAR, "可售库存较低的商品", "最多 10 个 SKU，按可售库存升序选出；独立于日期范围。", "orders-chart-stock");
    private java.util.Map<String, String> bucketRanges = java.util.Map.of();
    private ScrollPane root;

    OrderAnalyticsPane(OrderAnalyticsViewModel model) {
        this.model = java.util.Objects.requireNonNull(model, "model");
        days.setId("orders-analysis-range");
        days.setAccessibleText("经营分析日期范围");
        days.setConverter(new StringConverter<>() {
            @Override public String toString(Integer value) { return value == null ? "" : "最近 " + value + " 天"; }
            @Override public Integer fromString(String text) { return null; }
        });
        days.getItems().setAll(OrderAnalyticsViewModel.RANGES);
        days.setValue(model.days());
        days.valueProperty().addListener((_, _, next) -> { if (next != null) model.selectDays(next); });
        layout.setId("orders-analysis-view-mode");
        layout.setAccessibleText("订单趋势图类型");
        layout.setConverter(new StringConverter<>() {
            @Override public String toString(PlusChart.Kind value) {
                return value == null ? "" : switch (value) {
                    case AREA -> "面积图";
                    case BAR -> "柱状图";
                    default -> "折线图";
                };
            }
            @Override public PlusChart.Kind fromString(String text) { return null; }
        });
        layout.getItems().setAll(PlusChart.Kind.LINE, PlusChart.Kind.AREA, PlusChart.Kind.BAR);
        layout.setValue(PlusChart.Kind.LINE);
        layout.valueProperty().addListener((_, _, kind) -> { if (kind != null) trends.setKind(kind); });
        applyTrendCrosshair(true);
        model.onResult(this::render);
    }

    @Override public OrderAnalyticsViewModel viewModel() { return model; }
    @Override public Node root() {
        if (root != null) return root;
        var title = label("图表分析", "orders-page-title");
        title.setId("orders-analysis-title");
        var intro = label("用订单台账观察订单量、当前状态与库存。筛选只影响本页，不修改订单。", "orders-muted");
        selected.setId("orders-analysis-selection");
        selected.managedProperty().bind(selected.textProperty().isNotEmpty());
        selected.visibleProperty().bind(selected.managedProperty());
        range.setId("orders-analysis-window");
        noRate.setId("orders-analysis-empty-rate");
        var values = new CheckBox("数据标注");
        values.setId("orders-analysis-data-labels");
        values.selectedProperty().addListener((_, _, next) -> { trends.setValueLabelsVisible(next); status.setValueLabelsVisible(next); });
        var crosshair = new CheckBox("十字线");
        crosshair.setId("orders-analysis-crosshair");
        crosshair.setSelected(true);
        crosshair.selectedProperty().addListener((_, _, next) -> applyTrendCrosshair(next));
        var reset = new Button("重置筛选");
        reset.setId("orders-analysis-reset");
        reset.disableProperty().bind(days.valueProperty().isEqualTo(30)
            .and(layout.valueProperty().isEqualTo(PlusChart.Kind.LINE))
            .and(values.selectedProperty().not()).and(crosshair.selectedProperty()));
        reset.setOnAction(_ -> {
            days.setValue(30);
            layout.setValue(PlusChart.Kind.LINE);
            values.setSelected(false);
            crosshair.setSelected(true);
        });
        var toolbar = AdminSurfaces.toolbar(new FlowPane(12, 8, filter("日期", days),
            filter("趋势样式", layout), values, crosshair, reset));
        toolbar.setMinWidth(0);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        var metrics = new FlowPane(12, 10, orders, booked, new VBox(6, rate, noRate));
        metrics.setMinWidth(0);
        metrics.setPrefWrapLength(760);
        trends.setYAxisLabel("单");
        trends.setOnSelection(mark -> selected.setText(mark == null ? "" :
            "趋势选中：" + boundsOf(mark.datum().category()) + " · " + integer(mark.datum().value()) + " 单"));
        trends.setTooltipFormatter(mark -> boundsOf(mark.datum().category()) + " · " + integer(mark.datum().value()) + " 单");
        amounts.setYAxisLabel("元");
        amounts.setValueFormatter(OrderAnalyticsPane::money);
        amounts.setTooltipFormatter(mark -> boundsOf(mark.datum().category()) + " · " + money(mark.datum().value()) + " 元");
        status.setLegendVisible(true);
        stock.setXAxisLabel("可售件数");
        stockSelection.managedProperty().bind(stockSelection.textProperty().isNotEmpty());
        stockSelection.visibleProperty().bind(stockSelection.managedProperty());
        stock.setOnSelection(mark -> stockSelection.setText(mark == null ? "" :
            "库存选中：" + mark.datum().category() + " · " + integer(mark.datum().value()) + " 件"));

        var canvas = AdminSurfaces.page(new VBox(14, new VBox(5, title, intro), toolbar, range, metrics,
            trends, selected, amounts, status, stock, stockSelection));
        canvas.setMinWidth(0);
        canvas.setFillWidth(true);
        root = AdminSurfaces.pageScroll(new ScrollPane(canvas));
        root.setId("orders-analysis-scroll");
        return root;
    }

    private static HBox filter(String title, Node control) {
        var label = new Label(title);
        label.setLabelFor(control);
        var pair = new HBox(7, label, control);
        pair.setAlignment(Pos.CENTER_LEFT);
        return pair;
    }

    private void applyTrendCrosshair(boolean enabled) {
        var options = enabled
            ? PlusChart.CrosshairOptions.defaults().withSnap(PlusChart.CrosshairSnap.NEAREST_X)
            : PlusChart.CrosshairOptions.disabled();
        trends.setCrosshairOptions(options);
        amounts.setCrosshairOptions(options);
    }

    private void render(UiState<OrderAnalytics> state) {
        if (state.data() == null) return;
        var report = state.data();
        var bounds = new java.util.HashMap<String, String>();
        for (var bucket : report.buckets()) {
            bounds.put(bucketLabel(bucket), bucket.firstDay().equals(bucket.lastDay())
                ? bucket.firstDay().toString() : bucket.firstDay() + " 至 " + bucket.lastDay());
        }
        bucketRanges = java.util.Map.copyOf(bounds);
        range.setText("创建日期 " + report.firstDay() + " 至 " + report.lastDay() + "（本机时区）；环比是同长度的上一时段。");
        selected.setText("");
        stockSelection.setText("");
        orders.setValue(report.total());
        orders.setPreviousValue((double) report.previousTotal());
        orders.getTrend().setAll(report.total() == 0 ? List.of() : report.buckets().stream().map(b -> (double) b.orders()).toList());
        booked.setValue(report.booked().doubleValue());
        booked.setPreviousValue(report.previousBooked().doubleValue());
        rate.setValue(report.completionRate());
        rate.setPreviousValue(report.priorCompletionRate());
        rate.setVisible(report.completed() != null);
        rate.setManaged(report.completed() != null);
        noRate.setVisible(report.completed() == null);
        noRate.setManaged(report.completed() == null);

        if (report.total() == 0) {
            trends.getSeries().clear();
            amounts.getSeries().clear();
            status.getSeries().clear();
        } else {
            trends.getSeries().setAll(List.of(new PlusChart.Series("订单数", report.buckets().stream()
                .map(b -> new PlusChart.Datum(bucketLabel(b), b.orders())).toList())));
            amounts.getSeries().setAll(List.of(new PlusChart.Series("订单金额", report.buckets().stream()
                .map(b -> new PlusChart.Datum(bucketLabel(b), b.booked().doubleValue())).toList())));
            status.getSeries().setAll(List.of(new PlusChart.Series("状态", Arrays.stream(Status.values())
                .map(value -> new PlusChart.Datum(caption(value), report.counts().get(value))).toList())));
        }
        if (report.inventory().isEmpty()) {
            stock.getSeries().clear();
        } else {
            stock.getSeries().setAll(List.of(new PlusChart.Series("可售库存", report.inventory().stream()
                .map(p -> new PlusChart.Datum(p.sku(), p.available())).toList())));
        }
    }

    private static String bucketLabel(OrderAnalytics.Bucket bucket) {
        return DAY.format(bucket.firstDay());
    }

    private String boundsOf(String category) { return bucketRanges.getOrDefault(category, category); }

    private static String caption(Status status) {
        return switch (status) {
            case DRAFT -> "草稿";
            case CONFIRMED -> "待发货";
            case SHIPPED -> "已发货";
            case COMPLETED -> "已完成";
            case CANCELLED -> "已取消";
        };
    }

    private static Label label(String text, String style) {
        var result = new Label(text);
        result.getStyleClass().add(style);
        result.setWrapText(true);
        result.setMinWidth(0);
        return result;
    }

    private static PlusStatisticCard statistic(String title, String unit, String id,
                                                java.util.function.DoubleFunction<String> formatter) {
        var result = new PlusStatisticCard();
        result.setId(id);
        result.setTitle(title);
        result.setUnit(unit);
        result.setValueFormatter(formatter);
        result.setPrefWidth(205);
        result.setMinWidth(146);
        result.setMinHeight(148);
        return result;
    }

    private static PlusChart chart(PlusChart.Kind kind, String title, String subtitle, String id) {
        var chart = new PlusChart(kind);
        chart.setId(id);
        chart.setTitle(title);
        chart.setSubtitle(subtitle);
        chart.setMinWidth(0);
        chart.setPrefHeight(320);
        chart.setValueFormatter(OrderAnalyticsPane::integer);
        return chart;
    }

    private static String integer(double value) { return NumberFormat.getIntegerInstance(Locale.CHINA).format(value); }
    private static String money(double value) {
        var format = NumberFormat.getNumberInstance(Locale.CHINA);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(value);
    }
    private static String percent(double value) {
        var format = NumberFormat.getNumberInstance(Locale.CHINA);
        format.setMaximumFractionDigits(1);
        return format.format(value);
    }
}
