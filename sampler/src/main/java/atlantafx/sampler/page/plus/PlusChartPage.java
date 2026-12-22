/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page.plus;

import atlantafx.base.theme.Styles;
import atlantafx.sampler.page.ExampleBox;
import atlantafx.sampler.page.OutlinePage;
import atlantafx.sampler.page.PlusApiReference;
import atlantafx.sampler.page.Snippet;
import io.github.aevorineon.atlantafxplus.controls.PlusChart;
import io.github.aevorineon.atlantafxplus.controls.PlusChartAppearance;
import io.github.aevorineon.atlantafxplus.controls.PlusChart.Datum;
import io.github.aevorineon.atlantafxplus.controls.PlusChart.Kind;
import io.github.aevorineon.atlantafxplus.controls.PlusChart.Series;
import io.github.aevorineon.atlantafxplus.controls.PlusContributionHeatmap;
import io.github.aevorineon.atlantafxplus.controls.PlusGauge;
import io.github.aevorineon.atlantafxplus.controls.PlusStatisticCard;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import java.net.URI;
import java.text.NumberFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.jspecify.annotations.Nullable;

/** 同页展开图表预览，使用原版 Sampler 的右侧目录与 Java 源码面板。 */
public final class PlusChartPage extends OutlinePage {
    public static final String NAME = "Charts & Statistics";
    private static final double CHART_HEIGHT = 292;
    private static final double MIN_TILE_WIDTH = 300;
    private final List<LivePreview> previews = new ArrayList<>();
    private boolean mountQueued;

    public PlusChartPage() {
        setId("plus-chart-gallery");
        enableResponsiveContent();
        scrollPane.setId("plus-chart-gallery-scroll");
        addPageHeader();
        addFormattedText("清晰分析 · 所有图例直接展开，不用切换下拉框。滚动或点击右侧目录浏览。"
            + "附件的 48 个图表和 3 张统计卡全部保留，另有饼图、10 类新图表、日历热力图与配置示例。");
        addSection("Statistic：数值、趋势和目标", example(statisticExamples(), 2,
            "三张模板统计卡来自同一份模拟数据；趋势与目标并不需要图表切换器。"));
        addSection("配置工作台：十字线与分段线色", example(configuredLine(), 3,
            "键盘或鼠标切换展示项；十字提示跟随真实标记。源码展示默认线、单条序列与单段覆盖。"));
        addSection("配置工作台：布局、配色、坐标与标记", example(appearanceWorkbench(), 7,
            "通过外观记录设置内边距、标题/图例间距、刻度、笔触、圆角与透明度。"));
        addSection("日历热力图", example(lazy("calendar", "每日活动", 256,
            () -> calendarExample()), 4, "周列和星期行构成贡献日历；可以点击或用键盘选择日期。"));
        addSection("仪表盘外观配置", example(lazy("gauge-custom", "处理时延 / 自定义区间", 314,
            () -> configuredGauge()), 5, "自定义角度、刻度、范围、状态区间、指针和单位。"));

        var groups = new LinkedHashMap<String,List<ClearAnalysisExamples.ChartExample>>();
        for (var data : ClearAnalysisExamples.charts()) groups.computeIfAbsent(data.family(), _ -> new ArrayList<>()).add(data);
        var extras = extendedExamples();
        for (var data : extras) groups.computeIfAbsent(data.family(), _ -> new ArrayList<>()).add(data);
        groups.forEach((name, cases) -> {
            var cards = responsiveTiles();
            for (var data : cases) {
                var key = data.kind().name().toLowerCase(Locale.ROOT).replace('_', '-') + "-" + data.example();
                cards.getChildren().add(lazy(key, data.title(), CHART_HEIGHT, () -> renderChart(data)));
            }
            boolean extension = extras.contains(cases.getFirst());
            addSection(name, example(cards, extension ? 6 : 1,
                extension ? "新增的常用图形；查看 Java 数据工厂及轴、图例等配置的调用方式。"
                          : "所有原始数据场景并列或逐行呈现，点击图形标记查看对应数据。"));
        });
        addSection("API", apiSection());
        scrollPane.vvalueProperty().addListener(_ -> scheduleMount());
        scrollPane.viewportBoundsProperty().addListener(_ -> scheduleMount());
        userContent.layoutBoundsProperty().addListener(_ -> scheduleMount());
        sceneProperty().addListener((_, _, next) -> {
            if (next != null) {
                PlusStyles.install(next);
                scheduleMount();
            }
        });
    }

    private ExampleBox example(Node preview, int snippet, String description) {
        return new ExampleBox(preview, new Snippet(PlusChartPage.class, snippet), wrap(description),
            "预览", "Java 源码", "复制 Java 源码");
    }

    /** 目录滚动以章节标题为锚，避免高示例组被定位到中间而看不见首张图。 */
    @Override protected Consumer<Heading> createOutlineHandler() {
        return heading -> {
            if (heading.anchor().getScene() == null) {
                scrollPane.setVvalue(scrollPane.getVmin());
                return;
            }
            var content = scrollPane.getContent();
            var title = heading.anchor();
            if (content != null) {
                var y = content.sceneToLocal(title.localToScene(title.getLayoutBounds())).getMinY();
                double travel = content.getLayoutBounds().getHeight() - scrollPane.getViewportBounds().getHeight();
                double fraction = travel <= 0 ? 0 : Math.clamp((y - 6) / travel, 0, 1);
                scrollPane.setVvalue(scrollPane.getVmin() + fraction * (scrollPane.getVmax() - scrollPane.getVmin()));
                scheduleMount();
            }
        };
    }

    private TilePane responsiveTiles() {
        var cards = new TilePane(12, 12);
        cards.setMinWidth(0);
        cards.setPrefColumns(1);
        cards.setPrefTileWidth(MIN_TILE_WIDTH);
        cards.widthProperty().addListener((_, _, value) -> {
            double width = value.doubleValue();
            int columns = width >= 3 * MIN_TILE_WIDTH + 24 ? 3 : width >= 2 * MIN_TILE_WIDTH + 12 ? 2 : 1;
            double tileWidth = Math.max(0, (width - (columns - 1) * cards.getHgap()) / columns - .5);
            if (width > 0 && Math.abs(cards.getPrefTileWidth() - tileWidth) > .25) {
                cards.setPrefTileWidth(tileWidth);
            }
        });
        return cards;
    }

    private LivePreview lazy(String key, String label, double height, Supplier<Node> renderer) {
        var preview = new LivePreview(key, label, height, renderer);
        previews.add(preview);
        return preview;
    }

    private void scheduleMount() {
        if (mountQueued || getScene() == null) return;
        mountQueued = true;
        Platform.runLater(() -> {
            mountQueued = false;
            if (getScene() != null) mountVisible();
        });
    }

    private void mountVisible() {
        var viewport = scrollPane.lookup(".viewport");
        if (viewport == null) return;
        var visible = viewport.localToScene(viewport.getLayoutBounds());
        if (visible == null || visible.getHeight() < 20) return;
        double ahead = 280;
        for (var preview : previews) {
            if (preview.getScene() != getScene() || !preview.isVisible()) continue;
            Bounds bounds = preview.localToScene(preview.getLayoutBounds());
            if (bounds != null && bounds.getHeight() > 0 && bounds.getMaxY() > visible.getMinY() - ahead
                && bounds.getMinY() < visible.getMaxY() + ahead) preview.mount();
        }
    }

    /** 先以固定高度保留所有示例位置，进入滚动视口或键盘焦点时挂上真正的控件。 */
    private static final class LivePreview extends StackPane {
        private Supplier<Node> renderer;
        LivePreview(String key, String title, double height, Supplier<Node> renderer) {
            this.renderer = renderer;
            setId("analysis-tile-" + key);
            getStyleClass().add("plus-analysis-gallery-tile");
            setMinWidth(0);
            setPrefWidth(1);
            setMaxWidth(Double.MAX_VALUE);
            setMinHeight(height);
            setPrefHeight(height);
            setMaxHeight(height);
            setAccessibleText(title + "，图表预览");
            setFocusTraversable(true);
            var label = wrap(title);
            label.getStyleClass().add(Styles.TEXT_MUTED);
            getChildren().setAll(label);
            focusedProperty().addListener((_, _, focused) -> {
                if (focused) {
                    mount();
                    // 固定位置保留 Tab 焦点；下一次 Tab 即可进入真实数据标记。
                    requestFocus();
                }
            });
        }

        void mount() {
            if (renderer == null) return;
            var node = renderer.get();
            renderer = null;
            node.setId(getId().replace("analysis-tile-", "analysis-chart-"));
            getChildren().setAll(node);
        }
    }

    private static PlusChart renderChart(ClearAnalysisExamples.ChartExample item) {
        //snippet_1:start
        var chart = new PlusChart(item.kind());
        chart.setTitle(item.title());
        chart.setSubtitle("模拟数据 · " + item.unit());
        chart.setYAxisLabel(item.unit());
        chart.setTarget(item.target());
        chart.setValueFormatter(value -> NumberFormat.getNumberInstance(Locale.CHINA).format(value));
        chart.getSeries().setAll(item.series());
        chart.setStepped(item.kind() == Kind.LINE && item.example() == 3);
        chart.setOnSelection(selection -> chart.setAccessibleText(selection == null ? chart.getTitle()
            : selection.datum().category() + "：" + selection.datum().value()));
        //snippet_1:end
        chart.setMinWidth(0);
        chart.setMinHeight(0);
        return chart;
    }

    private static Node statisticExamples() {
        var cards = new TilePane(12, 12);
        cards.setMinWidth(0);
        cards.setPrefColumns(3);
        cards.setPrefTileWidth(190);
        for (var example : ClearAnalysisExamples.statistics()) {
            //snippet_2:start
            var card = new PlusStatisticCard(example.title(), example.value(), PlusStatisticCard.Appearance.defaults()
                .withSparkline(48, 2.4, .24, null, null).withSpacing(6, 7).withEmptyText("暂无统计")
                .withSections(true, true, true));
            card.setTitle(example.title());
            card.setValue(example.value());
            card.setUnit(example.unit());
            card.setPreviousValue(example.previous());
            card.setTargetValue(example.target());
            card.getTrend().setAll(example.trend());
            card.setValueFormatter(value -> NumberFormat.getNumberInstance(Locale.CHINA).format(value));
            card.setHigherIsBetter(true);
            //snippet_2:end
            card.setMinWidth(0);
            card.setMinHeight(146);
            card.setMaxWidth(Double.MAX_VALUE);
            card.setId("plus-stat-example-" + (cards.getChildren().size() + 1));
            var note = wrap(example.note());
            note.setMaxWidth(210);
            cards.getChildren().add(new VBox(6, card, note));
        }
        return cards;
    }

    private static Node configuredLine() {
        var legend = new CheckBox("图例");
        var grid = new CheckBox("网格");
        var labels = new CheckBox("数据标注");
        var crosshair = new CheckBox("十字线");
        var segments = new CheckBox("逐段配色");
        var status = wrap("移动指针，或用 Tab 和 Enter 选择数据。");
        legend.setSelected(true);
        grid.setSelected(true);
        crosshair.setSelected(true);
        segments.setSelected(true);
        //snippet_3:start
        var chart = new PlusChart(Kind.LINE);
        chart.setTitle("发货时效与服务目标");
        chart.setSubtitle("8 周样例 · 支持单线、逐段和十字线配置");
        chart.setXAxisLabel("周");
        chart.setYAxisLabel("小时");
        chart.setYAxisRange(new PlusChart.AxisRange(0, 40));
        chart.setValueFormatter(value -> "%.0f 小时".formatted(value));
        chart.setTooltipFormatter(mark -> mark.series().name() + " · " + mark.datum().category()
            + "：" + mark.datum().value() + " 小时");
        var actual = new Series("实际处理耗时", rows("第", 14, 18, 23, 15, 25, 17, 12, 26));
        var goal = new Series("目标线", rows("第", 20, 20, 20, 20, 20, 20, 20, 20));
        chart.getSeries().setAll(actual, goal);
        chart.getReferenceLines().setAll(new PlusChart.ReferenceLine(30, "超时观察线"));
        chart.setLineStyle(PlusChart.LineStyle.solid(Color.web("#3769d9"), 2.2));
        chart.setLineStyle(goal, PlusChart.LineStyle.solid(Color.web("#258362"), 1.8).withDashes(List.of(6.0, 4.0)));
        Runnable update = () -> {
            var options = PlusChart.CrosshairOptions.defaults().withAxes(PlusChart.CrosshairAxes.BOTH)
                .withSnap(PlusChart.CrosshairSnap.NEAREST_POINT)
                .withReadouts(true)
                .withLineStyle(PlusChart.LineStyle.solid(Color.web("#6b78a8"), 1.2));
            chart.setCrosshairOptions(crosshair.isSelected() ? options : PlusChart.CrosshairOptions.disabled());
            chart.setSegmentPaintResolver(segments.isSelected()
                ? segment -> !actual.equals(segment.series()) ? null
                    : segment.to().value() > 20 ? Color.web("#cf5624") : Color.web("#3769d9")
                : null);
            chart.setLegendVisible(legend.isSelected());
            chart.setGridVisible(grid.isSelected());
            chart.setValueLabelsVisible(labels.isSelected());
        };
        chart.setOnCrosshairChanged(position -> status.setText(position == null
            ? "移动指针，或用 Tab 和 Enter 选择数据。" : position.xLabel() + " · " + position.yLabel()));
        chart.setOnSelection(mark -> {
            if (mark != null) status.setText("已选：" + mark.datum().category() + " · " + mark.datum().value());
        });
        //snippet_3:end
        for (var box : List.of(legend, grid, labels, crosshair, segments)) {
            box.selectedProperty().addListener(_ -> update.run());
        }
        update.run();
        chart.setId("plus-chart-config-preview");
        chart.setMinWidth(0);
        chart.setPrefHeight(330);
        return new VBox(8, new FlowPane(12, 8, legend, grid, labels, crosshair, segments), chart, status);
    }

    private static Node calendarExample() {
        var start = LocalDate.of(2026, 1, 1);
        var end = start.plusDays(364);
        var counts = new LinkedHashMap<LocalDate, Double>();
        for (int i = 0; i < 365; i++) {
            int count = (i * 19 + i / 7 * 5) % 17;
            counts.put(start.plusDays(i), i % 9 < 2 || count < 5 ? 0.0 : (double) count);
        }
        var selected = wrap("选择日期查看模拟活动数。");
        //snippet_4:start
        var heatmap = new PlusContributionHeatmap(start, end);
        heatmap.setTitle("每日贡献");
        heatmap.setSubtitle("周列 · 星期行 · 365 天模拟记录");
        heatmap.setLocale(Locale.CHINA);
        heatmap.setFirstDayOfWeek(DayOfWeek.MONDAY);
        heatmap.setCellSize(11);
        heatmap.setCellGap(3);
        heatmap.setCornerRadius(2);
        heatmap.setDayLabelWidth(34);
        heatmap.setWeekdayLabelInterval(2);
        heatmap.setMonthLabelsVisible(true);
        heatmap.setDayLabelsVisible(true);
        heatmap.setLegendVisible(true);
        heatmap.setLevels(List.of(1.0, 5.0, 10.0, 15.0), List.of(
            Color.web("#e7edf0"), Color.web("#b5dfbd"), Color.web("#6fc88a"),
            Color.web("#329c57"), Color.web("#1f6e42")));
        heatmap.setTotalVisible(true);
        heatmap.setLegendCaptions("少", "多");
        heatmap.setUnit("次");
        heatmap.setTooltipFormatter(day -> day.date() + "：" + day.value() + " 次");
        heatmap.setValues(counts);
        heatmap.setOnDaySelected(day -> selected.setText(day.date() + " · " + day.value() + " 次"));
        //snippet_4:end
        heatmap.setMinWidth(0);
        var content = new VBox(8, heatmap, selected);
        content.setMinWidth(0);
        return content;
    }

    private static Node configuredGauge() {
        //snippet_5:start
        var gauge = new PlusGauge();
        gauge.setTitle("处理时延");
        gauge.setSubtitle("自动化队列 · 样例快照");
        gauge.setUnit("毫秒");
        gauge.setRange(0, 120);
        gauge.setValue(64);
        gauge.setSweepAngle(262);
        gauge.setRotation(0);
        gauge.setTrackThicknessRatio(.13);
        gauge.setBandThicknessRatio(.07);
        gauge.setMajorTickCount(7);
        gauge.setMinorTickCount(3);
        gauge.setLabelsVisible(true);
        gauge.setNeedleVisible(true);
        gauge.setBandsVisible(true);
        gauge.setValuePaint(Color.web("#477ae3"));
        gauge.setTrackPaint(Color.web("#8293a755"));
        gauge.setNeedlePaint(Color.web("#385cac"));
        gauge.setTickPaint(Color.web("#7988a0"));
        gauge.setBandLabelsVisible(true);
        gauge.setValueFormatter(value -> "%.0f".formatted(value));
        gauge.getBands().setAll(
            new PlusGauge.Band(0, 70, Color.web("#38a169"), "正常"),
            new PlusGauge.Band(70, 94, Color.web("#dc9c24"), "注意"),
            new PlusGauge.Band(94, 120, Color.web("#d65652"), "超时"));
        //snippet_5:end
        return gauge;
    }

    private static List<Datum> rows(String prefix, double... values) {
        var result = new ArrayList<Datum>();
        for (int i = 0; i < values.length; i++) result.add(new Datum(prefix + (i + 1), values[i]));
        return result;
    }

    private static ClearAnalysisExamples.ChartExample extra(String name, Kind kind, String title, String unit, Series... groups) {
        return new ClearAnalysisExamples.ChartExample(name, kind, 1, title, unit, 100, List.of(groups));
    }

    private static List<ClearAnalysisExamples.ChartExample> extendedExamples() {
        //snippet_6:start
        return List.of(
            extra("直方图", Kind.HISTOGRAM, "出库用时分布", "单", new Series("处理时长", List.of(
                Datum.range("0–10", 0, 10, 5), Datum.range("10–20", 10, 20, 14),
                Datum.range("20–30", 20, 30, 23), Datum.range("30–40", 30, 40, 12),
                Datum.range("40–50", 40, 50, 4)))),
            extra("棒棒糖图", Kind.LOLLIPOP, "区域补货数", "件", new Series("待补货", List.of(
                new Datum("华东", 39), new Datum("华中", 27), new Datum("华南", 43), new Datum("北区", 21)))),
            extra("区间带图", Kind.RANGE_BAND, "周度库存范围", "件", new Series("最低至最高", List.of(
                Datum.range("周一", 18, 29), Datum.range("周二", 16, 31), Datum.range("周三", 20, 38),
                Datum.range("周四", 24, 34), Datum.range("周五", 19, 28)))),
            extra("子弹图", Kind.BULLET, "周目标完成", "件", new Series("实际与目标", List.of(
                Datum.bullet("收货", 38, 40), Datum.bullet("打包", 66, 60), Datum.bullet("发运", 43, 55)))),
            extra("K 线图", Kind.CANDLESTICK, "示例市场日价格", "元", new Series("开高低收", List.of(
                Datum.candle("一", 31, 37, 29, 35), Datum.candle("二", 36, 39, 31, 34),
                Datum.candle("三", 33, 43, 32, 40), Datum.candle("四", 41, 45, 36, 38),
                Datum.candle("五", 38, 49, 37, 47)))),
            extra("哑铃图", Kind.DUMBBELL, "补货前后安全库存", "件", new Series("前后对比", List.of(
                Datum.range("配件", 18, 31), Datum.range("打包材料", 27, 40), Datum.range("耗材", 14, 24)))),
            extra("帕累托图", Kind.PARETO, "延误原因及累计占比", "单", new Series("延误原因", List.of(
                new Datum("缺货", 21), new Datum("复核", 7), new Datum("地址", 4), new Datum("运力", 13)))),
            extra("堆叠面积图", Kind.STACKED_AREA, "履约分渠道趋势", "单",
                new Series("仓库", rows("周", 19, 23, 25, 18, 25)), new Series("自提", rows("周", 11, 9, 16, 17, 20))),
            extra("径向条形图", Kind.RADIAL_BAR, "服务达标率", "%", new Series("达标", List.of(
                new Datum("签收", 97), new Datum("发运", 85), new Datum("补货", 64)))),
            extra("华夫图", Kind.WAFFLE, "业务渠道占比", "%", new Series("订单", List.of(
                new Datum("桌面", 52), new Datum("移动端", 33), new Datum("其他", 15)))));
        //snippet_6:end
    }

    private static Node appearanceWorkbench() {
        //snippet_7:start
        var style = PlusChartAppearance.defaults()
            .withPalette(List.of(Color.web("#4e74cf"), Color.web("#36a18b")))
            .withLayout(PlusChartAppearance.Layout.defaults()
                .withContentInsets(new Insets(14)).withSpacing(9, 12).withHeadings(true, true))
            .withLegend(PlusChartAppearance.Legend.defaults()
                .withAlignment(Pos.CENTER).withSpacing(10, 5).withSwatchRadius(5).withMaxPlotFraction(.32))
            .withAxes(PlusChartAppearance.Axes.defaults().withTickIntervals(6).withLabelsVisible(true)
                .withCategoryLabelMinSpacing(48).withPaints(Color.web("#78889a"), null, Color.web("#cc822d")))
            .withMarks(PlusChartAppearance.Marks.defaults()
                .withPointRadius(5).withBarCorner(7).withColumnFill(.76).withAreaOpacity(.26).withBubbleOpacity(.64));
        var chart = new PlusChart(Kind.BAR, List.of(
            new Series("线上", rows("周 ", 12, 17, 24, 31)),
            new Series("门店", rows("周 ", 15, 22, 20, 29))), style);
        chart.setTitle("各渠道周出库量");
        chart.setSubtitle("同一个外观记录可用于不同图形");
        chart.setXAxisLabel("周");
        chart.setYAxisLabel("件");
        chart.setYAxisRange(new PlusChart.AxisRange(0, 36));
        chart.getReferenceLines().setAll(new PlusChart.ReferenceLine(24, "安全线"));
        chart.setEmptyText("当前没有出库数据");
        chart.setTooltipsVisible(true);
        var themed = new CheckBox("页面默认外观");
        themed.selectedProperty().addListener((_, _, value) ->
            chart.setAppearance(value ? PlusChartAppearance.defaults() : style));
        // 扩展专用参数独立于通用外观；这里显示涨跌色，径向与矩格参数在相应类型生效。
        var candle = new PlusChart(Kind.CANDLESTICK, List.of(
            new Series("开高低收", List.of(Datum.candle("周一", 32, 40, 28, 38),
                Datum.candle("周二", 38, 45, 32, 34), Datum.candle("周三", 34, 38, 30, 34)))), style);
        candle.setTitle("涨、跌与不变用色");
        candle.setYAxisLabel("元");
        candle.setExtendedOptions(new PlusChart.ExtendedOptions(
            .66, .47, 1.9, 4.5, 2, .60, 20, 300, 10, 10,
            Color.web("#3b9a73"), Color.web("#d1554f"), Color.web("#778493"), Color.web("#527ce0")));
        //snippet_7:end
        chart.setMinWidth(0);
        chart.setPrefHeight(315);
        candle.setMinWidth(0);
        candle.setPrefHeight(275);
        return new VBox(8, themed, chart, candle);
    }

    private static Node apiSection() {
        var content = new VBox(8);
        content.setMinWidth(0);
        content.getChildren().addAll(List.of(
            wrap("通用：new PlusChart(Kind)、Series(name, data, paint)、数据和参考线观察列表、标题与副标题、坐标轴上下限及格式、图例/网格/数据标签/提示/空态、自定义配色、数据选择与 CSV。点击各组「Java 源码」即可复制。"),
            wrap("趋势：setCrosshairOptions、setOnCrosshairChanged、setLineStyle、setSegmentPaintResolver。十字轴、吸附、标签、线条样式独立配置，面积、散点等相关图形可用。"),
            wrap("统计：new PlusStatisticCard()；基础值、比较期、迷你趋势、目标、单位、数值格式、增减意义。"),
            wrap("仪表盘：new PlusGauge()；数值区间、单位、扫角、大小刻度、标签、表针、配色和分区。"),
            wrap("日历：new PlusContributionHeatmap(start, end)；日期区间、一周起始日、本地化、方格尺寸、间距、图例、级别/配色、按日事件。"),
            wrap("完整的构造器、方法、嵌套数据类型和枚举签名直接从打包类生成。"),
            wrap("扩展：HISTOGRAM、LOLLIPOP、RANGE_BAND、BULLET、CANDLESTICK、DUMBBELL、PARETO、STACKED_AREA、RADIAL_BAR、WAFFLE；查看新增各节的强类型数据示例。")
        ));
        var expand = new Button("展开完整 API 签名");
        expand.setId("plus-chart-api-expand");
        expand.setOnAction(_ -> {
            int index = content.getChildren().indexOf(expand);
            var actual = PlusApiReference.create("charts");
            content.getChildren().set(index, actual);
            actual.setFocusTraversable(true);
            actual.requestFocus();
        });
        content.getChildren().add(expand);
        return content;
    }

    private static Label wrap(String text) {
        var label = new Label(text);
        label.setWrapText(true);
        label.setMinWidth(0);
        return label;
    }

    @Override public String getName() { return NAME; }
    @Override public @Nullable URI getJavadocUri() { return null; }
    @Override public Class<?> getSourceClass() { return PlusChartPage.class; }
}

