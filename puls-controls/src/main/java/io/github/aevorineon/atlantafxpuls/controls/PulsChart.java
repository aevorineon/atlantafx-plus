/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcTo;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;

/** 清晰分析：使用 JavaFX 节点而非 WebView 的主题化图表。图表应在 FX 线程配置。 */
public final class PulsChart extends Region {
    public enum Kind {
        LINE, AREA, BAR, HORIZONTAL_BAR, STACKED_BAR, PIE, DONUT, SCATTER, BUBBLE,
        RADAR, HEATMAP, TREEMAP, FUNNEL, SANKEY, GAUGE, WATERFALL, BOX_PLOT,
        HISTOGRAM, LOLLIPOP, RANGE_BAND, BULLET, CANDLESTICK, DUMBBELL, PARETO, STACKED_AREA, RADIAL_BAR, WAFFLE
    }

    /** 专用图表的类型化附加维度。普通数值图表无需填写。 */
    public sealed interface Details permits Interval, Target, Candle, Pair {}
    public record Interval(double low,double high) implements Details {
        public Interval {
            if (checked(low)>checked(high)) throw new IllegalArgumentException("区间应从低到高");
        }
    }
    public record Target(double value) implements Details {
        public Target { if(checked(value)<=0) throw new IllegalArgumentException("目标必须大于 0"); }
    }
    public record Candle(double open,double high,double low,double close) implements Details {
        public Candle {
            checked(open); checked(high); checked(low); checked(close);
            if(low>Math.min(open,close)||high<Math.max(open,close))
                throw new IllegalArgumentException("最高/最低价应覆盖开盘价和收盘价");
        }
    }
    public record Pair(double before,double after) implements Details {
        public Pair { checked(before); checked(after); }
    }

    /** 10 种扩展图表的可配置绘制尺寸与语义颜色；null 使用主题色。角度单位为度。 */
    public record ExtendedOptions(double bandFraction,double areaOpacity,double strokeWidth,
                                  double markerRadius,double gap,double radialBandFraction,
                                  double startAngle,double sweepAngle,
                                  int waffleColumns,int waffleRows,
                                  Paint upPaint,Paint downPaint,Paint flatPaint,Paint accentPaint) {
        public static ExtendedOptions defaults() {
            return new ExtendedOptions(.62,.48,1.65,4,1,.60,20,300,10,10,null,null,null,null);
        }
        public ExtendedOptions {
            inRange(bandFraction,.05,1,"bandFraction");
            inRange(areaOpacity,0,1,"areaOpacity");
            inRange(strokeWidth,.25,30,"strokeWidth");
            inRange(markerRadius,1,30,"markerRadius");
            inRange(gap,0,30,"gap");
            inRange(radialBandFraction,.1,1,"radialBandFraction");
            inRange(startAngle,-360,360,"startAngle");
            inRange(sweepAngle,1,359,"sweepAngle");
            if(waffleRows<1||waffleRows>40||waffleColumns<1||waffleColumns>40)
                throw new IllegalArgumentException("矩格图行列数应为 1–40");
        }
        public ExtendedOptions withBand(double fraction,double opacity) {
            return new ExtendedOptions(fraction,opacity,strokeWidth,markerRadius,gap,radialBandFraction,startAngle,sweepAngle,
                waffleColumns,waffleRows,upPaint,downPaint,flatPaint,accentPaint);
        }
        public ExtendedOptions withMarks(double stroke,double radius,double gapSize) {
            return new ExtendedOptions(bandFraction,areaOpacity,stroke,radius,gapSize,radialBandFraction,startAngle,sweepAngle,
                waffleColumns,waffleRows,upPaint,downPaint,flatPaint,accentPaint);
        }
        public ExtendedOptions withRadial(double thickness,double initial,double sweep) {
            return new ExtendedOptions(bandFraction,areaOpacity,strokeWidth,markerRadius,gap,thickness,initial,sweep,
                waffleColumns,waffleRows,upPaint,downPaint,flatPaint,accentPaint);
        }
        public ExtendedOptions withWaffle(int columns,int rows) {
            return new ExtendedOptions(bandFraction,areaOpacity,strokeWidth,markerRadius,gap,radialBandFraction,startAngle,sweepAngle,
                columns,rows,upPaint,downPaint,flatPaint,accentPaint);
        }
        public ExtendedOptions withPaints(Paint up,Paint down,Paint flat,Paint accent) {
            return new ExtendedOptions(bandFraction,areaOpacity,strokeWidth,markerRadius,gap,radialBandFraction,startAngle,sweepAngle,
                waffleColumns,waffleRows,up,down,flat,accent);
        }
        private static void inRange(double v,double min,double max,String name) {
            if(!Double.isFinite(v)||v<min||v>max)throw new IllegalArgumentException(name+" out of range");
        }
    }

    /** 点的 category 可用于显示或按类别、格网列、桑基目标匹配。 */
    public record Datum(String category, double value, double x, double weight, List<Double> quartiles, Details details) {
        public Datum {
            category = Objects.requireNonNull(category, "category");
            checked(value);
            if (!Double.isNaN(x)) checked(x);
            if (!Double.isNaN(weight) && (checked(weight) < 0)) throw new IllegalArgumentException("weight < 0");
            quartiles = List.copyOf(Objects.requireNonNull(quartiles, "quartiles"));
            if (!quartiles.isEmpty()) {
                if (quartiles.size() != 5 || Double.compare(value, quartiles.get(2)) != 0)
                    throw new IllegalArgumentException("箱线图需要五个有序分位数；value 为中位数");
                double previous = -Double.MAX_VALUE;
                for (double q : quartiles) {
                    if (checked(q) < previous) throw new IllegalArgumentException("分位数应按升序排列");
                    previous = q;
                }
            }
        }
        public Datum(String category, double value, double x, double weight, List<Double> quartiles) {
            this(category,value,x,weight,quartiles,null);
        }
        public Datum(String category, double value) { this(category, value, Double.NaN, Double.NaN, List.of()); }
        public static Datum range(String label,double low,double high) {
            return range(label,low,high,(low+high)/2);
        }
        public static Datum range(String label,double low,double high,double value) {
            return new Datum(label,value,Double.NaN,Double.NaN,List.of(),new Interval(low,high));
        }
        public static Datum bullet(String label,double actual,double target) {
            if(checked(actual)<0) throw new IllegalArgumentException("实际值不得为负");
            return new Datum(label,actual,Double.NaN,Double.NaN,List.of(),new Target(target));
        }
        public static Datum candle(String label,double open,double high,double low,double close) {
            return new Datum(label,close,Double.NaN,Double.NaN,List.of(),new Candle(open,high,low,close));
        }
        public static Datum pair(String label,double before,double after) {
            return new Datum(label,after,Double.NaN,Double.NaN,List.of(),new Pair(before,after));
        }
        public static Datum xy(String label, double x, double y) { return new Datum(label, y, checked(x), Double.NaN, List.of()); }
        public static Datum bubble(String label, double x, double y, double weight) {
            return new Datum(label, y, checked(x), checked(weight), List.of());
        }
        public static Datum box(String category, double min, double q1, double median, double q3, double max) {
            return new Datum(category, median, Double.NaN, Double.NaN, List.of(min, q1, median, q3, max));
        }
    }

    /** 可指定 Paint；为空时沿用当前主题的序列配色。 */
    public record Series(String name, List<Datum> data, Paint paint) {
        public Series {
            name = Objects.requireNonNull(name, "name");
            data = List.copyOf(data);
        }
        public Series(String name, List<Datum> data) { this(name, data, null); }
    }

    public record Selection(Series series, Datum datum) { }
    public record AxisRange(double minimum, double maximum) {
        public AxisRange {
            if (checked(minimum) >= checked(maximum)) throw new IllegalArgumentException("minimum >= maximum");
        }
    }
    public record ReferenceLine(double value, String label) {
        public ReferenceLine {
            checked(value);
            label = Objects.requireNonNullElse(label, "");
        }
    }

    /** 折线和面积图描边；paint 为 null 时沿用系列或主题色。 */
    public record LineStyle(Paint paint, double width, List<Double> dashes, double dashOffset,
                            StrokeLineCap lineCap, javafx.scene.shape.StrokeLineJoin lineJoin) {
        public LineStyle {
            if (!Double.isFinite(width) || width <= 0 || width > 64)
                throw new IllegalArgumentException("线宽应大于 0 且不超过 64");
            dashes = List.copyOf(dashes);
            if (dashes.size() > 64 || dashes.stream().anyMatch(v -> !Double.isFinite(v) || v <= 0 || v > 10000))
                throw new IllegalArgumentException("虚线长度应大于 0 且不超过 10000，最多 64 段");
            if (!Double.isFinite(dashOffset) || Math.abs(dashOffset) > 10000)
                throw new IllegalArgumentException("虚线偏移必须在 −10000 到 10000 内");
            Objects.requireNonNull(lineCap);
            Objects.requireNonNull(lineJoin);
        }
        public LineStyle(Paint paint, double width, List<Double> dashes) {
            this(paint, width, dashes, 0, StrokeLineCap.ROUND, javafx.scene.shape.StrokeLineJoin.ROUND);
        }
        public static LineStyle solid(Paint paint, double width) { return new LineStyle(paint, width, List.of()); }
        public LineStyle withPaint(Paint value) { return new LineStyle(value, width, dashes, dashOffset, lineCap, lineJoin); }
        public LineStyle withWidth(double value) { return new LineStyle(paint, value, dashes, dashOffset, lineCap, lineJoin); }
        public LineStyle withDashes(List<Double> values) { return new LineStyle(paint, width, values, dashOffset, lineCap, lineJoin); }
    }
    /** 折线中相邻两个实际绘制的数据项（阶梯模式同一段使用相同颜色）。 */
    public record LineSegment(Series series, Datum from, Datum to, int index) { }

    public enum CrosshairAxes { NONE, VERTICAL, HORIZONTAL, BOTH }
    public enum CrosshairSnap { FREE, NEAREST_X, NEAREST_POINT }

    public record CrosshairOptions(CrosshairAxes axes, CrosshairSnap snap, boolean readouts, LineStyle lineStyle) {
        public CrosshairOptions {
            Objects.requireNonNull(axes);
            Objects.requireNonNull(snap);
            Objects.requireNonNull(lineStyle);
        }
        public static CrosshairOptions defaults() {
            return new CrosshairOptions(CrosshairAxes.BOTH, CrosshairSnap.NEAREST_POINT, true,
                new LineStyle(null, 1, List.of(5.0, 4.0)));
        }
        public static CrosshairOptions disabled() { return defaults().withAxes(CrosshairAxes.NONE); }
        public CrosshairOptions withAxes(CrosshairAxes value) { return new CrosshairOptions(value, snap, readouts, lineStyle); }
        public CrosshairOptions withSnap(CrosshairSnap value) { return new CrosshairOptions(axes, value, readouts, lineStyle); }
        public CrosshairOptions withReadouts(boolean value) { return new CrosshairOptions(axes, snap, value, lineStyle); }
        public CrosshairOptions withLineStyle(LineStyle value) { return new CrosshairOptions(axes, snap, readouts, value); }
    }

    /**
     * 十字线的实际轴坐标；分类轴数值是零起始序号，labels 为格式化文本。
     * 自由跟随时 selection 为 null；读数与悬浮均不会修改图表的选中项。
     */
    public record CrosshairPosition(double x, double y, String xLabel, String yLabel, Selection selection) { }

    private record Sample(Series series, Datum datum, int color) { }
    private record Mark(Shape shape, Selection key) { }
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final double LIMIT = 1e90;
    private static final String CSS = Objects.requireNonNull(PulsChart.class.getResource("analysis-charts.css")).toExternalForm();
    private static final DoubleFunction<String> NUMBERS = number -> {
        if (Math.abs(number) >= 1e12 || Math.abs(number) > 0 && Math.abs(number) < .001)
            return String.format(java.util.Locale.ROOT, "%.2e", number);
        var fmt = NumberFormat.getNumberInstance();
        fmt.setMaximumFractionDigits(3);
        return fmt.format(number);
    };

    private final ObservableList<Series> series = FXCollections.observableArrayList();
    private final ObservableList<ReferenceLine> referenceLines = FXCollections.observableArrayList();
    private final ReadOnlyObjectWrapper<Selection> selection = new ReadOnlyObjectWrapper<>(this, "selection");
    private final Set<Series> hidden = new HashSet<>();
    private final List<Mark> marks = new ArrayList<>();
    private final Label heading = new Label();
    private final Label detail = new Label();
    private final FlowPane legend = new FlowPane(6, 4);
    private final Pane plot = new Pane();
    private final ChartCrosshair crosshair = new ChartCrosshair(plot, this::publishCrosshair);
    private final ReadOnlyObjectWrapper<CrosshairPosition> crosshairPosition =
        new ReadOnlyObjectWrapper<>(this, "crosshairPosition");
    private CrosshairOptions crosshairOptions = CrosshairOptions.disabled();
    private Consumer<CrosshairPosition> onCrosshairChanged;
    private LineStyle lineStyle = LineStyle.solid(null, 2.2);
    private final java.util.Map<Series, LineStyle> seriesLineStyles = new java.util.HashMap<>();
    private java.util.function.Function<LineSegment, Paint> segmentPaintResolver;
    private final Rectangle clip = new Rectangle();
    private Kind kind;
    private ExtendedOptions extendedOptions = ExtendedOptions.defaults();
    private PulsChartAppearance appearance = PulsChartAppearance.defaults();
    private String xLabel = "", yLabel = "", emptyText = "暂无图表数据";
    private boolean legendVisible = true, gridVisible = true, valueLabelsVisible, stepped, dirty = true;
    private boolean tooltipsVisible = true, legendInteractive = true;
    private double target = 100, holeRatio = .60, oldWidth = -1, oldHeight = -1;
    private AxisRange yRange, xRange;
    private DoubleFunction<String> formatter = NUMBERS, xFormatter = NUMBERS;
    private Consumer<Selection> onSelection;
    private java.util.function.Function<Selection, String> tooltipFormatter;

    public PulsChart() { this(Kind.LINE); }
    public PulsChart(Kind kind) {
        this.kind = Objects.requireNonNull(kind, "kind");
        getStyleClass().add("puls-analysis-chart");
        getStylesheets().add(CSS);
        heading.getStyleClass().add("puls-analysis-title");
        detail.getStyleClass().add("puls-analysis-subtitle");
        heading.setWrapText(true);
        detail.setWrapText(true);
        legend.getStyleClass().add("puls-chart-legend");
        plot.getStyleClass().add("puls-chart-plot");
        plot.setClip(clip);
        getChildren().addAll(heading, detail, legend, plot);
        setAccessibleRole(AccessibleRole.PARENT);
        series.addListener((ListChangeListener<Series>) change -> {
            hidden.retainAll(series);
            seriesLineStyles.keySet().retainAll(series);
            var selected = getSelection();
            if (selected != null && !series.contains(selected.series())) clearSelection();
            updateLegend();
            invalidate();
        });
        referenceLines.addListener((ListChangeListener<ReferenceLine>) change -> invalidate());
        invalidate();
    }

    public PulsChart(Kind kind, PulsChartAppearance appearance) {
        this(kind);
        setAppearance(appearance);
    }

    public PulsChart(Kind kind, List<Series> data, PulsChartAppearance appearance) {
        this(kind, appearance);
        getSeries().setAll(List.copyOf(data));
    }

    public PulsChartAppearance getAppearance() { return appearance; }

    /** 替换外观配置；保留系列、目标、数据可见性和选择。 */
    public void setAppearance(PulsChartAppearance value) {
        value = Objects.requireNonNull(value, "appearance");
        if (appearance.equals(value)) return;
        var previousLegend = appearance.legend();
        var previousPalette = appearance.palette();
        appearance = value;
        legend.setAlignment(value.legend().alignment());
        legend.setHgap(value.legend().horizontalGap());
        legend.setVgap(value.legend().verticalGap());
        if (!previousLegend.equals(value.legend()) || !previousPalette.equals(value.palette())) updateLegend();
        invalidate();
    }

    public ObservableList<Series> getSeries() { return series; }

    /** 导出当前数据的 RFC 4180 风格 CSV；不包括派生的期末合计。文本单元防止触发电子表格公式。 */
    public String toCsv() {
        boolean extended = series.stream().flatMap(s -> s.data().stream()).anyMatch(d -> d.details()!=null);
        var out = new StringBuilder("series,category,value,x,weight,min,q1,median,q3,max");
        if (extended) out.append(",low,high,target,open,close,before,after");
        out.append("\r\n");
        for (var group : series) for (var datum : group.data()) {
            out.append(csvField(group.name())).append(',').append(csvField(datum.category())).append(',')
                .append(datum.value()).append(',')
                .append(Double.isNaN(datum.x()) ? "" : datum.x()).append(',')
                .append(Double.isNaN(datum.weight()) ? "" : datum.weight());
            var quarters = datum.quartiles();
            for(int i=0;i<5;i++) {
                out.append(',');
                if(!quarters.isEmpty()) out.append(quarters.get(i));
            }
            if (extended) {
                var n = new String[]{"","","","","","",""};
                switch (datum.details()) {
                    case Interval i -> {n[0]=Double.toString(i.low());n[1]=Double.toString(i.high());}
                    case Target t -> n[2]=Double.toString(t.value());
                    case Candle c -> {n[0]=Double.toString(c.low());n[1]=Double.toString(c.high());
                        n[3]=Double.toString(c.open());n[4]=Double.toString(c.close());}
                    case Pair pair -> {n[5]=Double.toString(pair.before());n[6]=Double.toString(pair.after());}
                    case null -> { }
                }
                out.append(',').append(String.join(",",n));
            }
            out.append("\r\n");
        }
        return out.toString();
    }
    private static String csvField(String raw) {
        String leading=raw.stripLeading();
        if(!leading.isEmpty() && "=+-@".indexOf(leading.charAt(0))>=0 ||
            raw.startsWith("\t") || raw.startsWith("\r") || raw.startsWith("\n"))
            raw="'"+raw;
        return "\""+raw.replace("\"","\"\"")+"\"";
    }
    public ObservableList<ReferenceLine> getReferenceLines() { return referenceLines; }
    public ExtendedOptions getExtendedOptions() { return extendedOptions; }
    public void setExtendedOptions(ExtendedOptions value) { extendedOptions=Objects.requireNonNull(value); invalidate(); }
    public Kind getKind() { return kind; }
    public void setKind(Kind value) { kind = Objects.requireNonNull(value); updateLegend(); clearSelection(); invalidate(); }
    public String getTitle() { return heading.getText(); }
    public void setTitle(String value) { heading.setText(text(value)); setAccessibleText(heading.getText()); invalidate(); }
    public String getSubtitle() { return detail.getText(); }
    public void setSubtitle(String value) { detail.setText(text(value)); invalidate(); }
    public String getXAxisLabel() { return xLabel; }
    public void setXAxisLabel(String value) { xLabel = text(value); invalidate(); }
    public String getYAxisLabel() { return yLabel; }
    public void setYAxisLabel(String value) { yLabel = text(value); invalidate(); }
    public void setEmptyText(String value) { emptyText = text(value); invalidate(); }
    public String getEmptyText() { return emptyText; }
    public boolean isLegendVisible() { return legendVisible; }
    public void setLegendVisible(boolean value) { legendVisible = value; invalidate(); }
    public boolean isLegendInteractive() { return legendInteractive; }
    public void setLegendInteractive(boolean value) { legendInteractive = value; updateLegend(); invalidate(); }
    public boolean isGridVisible() { return gridVisible; }
    public void setGridVisible(boolean value) { gridVisible = value; invalidate(); }
    public boolean isValueLabelsVisible() { return valueLabelsVisible; }
    public void setValueLabelsVisible(boolean value) { valueLabelsVisible = value; invalidate(); }
    public boolean isTooltipsVisible() { return tooltipsVisible; }
    public void setTooltipsVisible(boolean value) { tooltipsVisible = value; invalidate(); }
    public boolean isStepped() { return stepped; }
    public void setStepped(boolean value) { stepped = value; invalidate(); }
    public double getTarget() { return target; }
    public void setTarget(double value) {
        if (checked(value) <= 0) throw new IllegalArgumentException("target <= 0");
        target = value;
        invalidate();
    }
    public double getHoleRatio() { return holeRatio; }
    public void setHoleRatio(double value) {
        if (!Double.isFinite(value) || value < 0 || value > .9) throw new IllegalArgumentException("holeRatio 要在 0 到 .9 之间");
        holeRatio = value;
        invalidate();
    }
    public AxisRange getYAxisRange() { return yRange; }
    public void setYAxisRange(AxisRange value) { yRange = value; invalidate(); }
    public AxisRange getXAxisRange() { return xRange; }
    public void setXAxisRange(AxisRange value) { xRange = value; invalidate(); }
    public DoubleFunction<String> getValueFormatter() { return formatter; }
    public void setValueFormatter(DoubleFunction<String> value) { formatter = value == null ? NUMBERS : value; invalidate(); }
    public DoubleFunction<String> getXAxisFormatter() { return xFormatter; }
    public void setXAxisFormatter(DoubleFunction<String> value) { xFormatter = value == null ? NUMBERS : value; invalidate(); }
    public java.util.function.Function<Selection, String> getTooltipFormatter() { return tooltipFormatter; }
    public void setTooltipFormatter(java.util.function.Function<Selection, String> value) { tooltipFormatter = value; invalidate(); }
    public Consumer<Selection> getOnSelection() { return onSelection; }
    public void setOnSelection(Consumer<Selection> value) { onSelection = value; }
    public Selection getSelection() { return selection.get(); }
    public ReadOnlyObjectProperty<Selection> selectionProperty() { return selection.getReadOnlyProperty(); }
    public LineStyle getLineStyle() { return lineStyle; }
    public void setLineStyle(LineStyle value) { lineStyle = Objects.requireNonNull(value); invalidate(); }
    /** 为已存在的系列单独设置描边，null 移除覆盖。 */
    public void setLineStyle(Series series, LineStyle value) {
        if (!getSeries().contains(Objects.requireNonNull(series)))
            throw new IllegalArgumentException("系列不在图表里");
        if (value == null) seriesLineStyles.remove(series); else seriesLineStyles.put(series, value);
        invalidate();
    }
    public LineStyle getLineStyle(Series series) { return seriesLineStyles.getOrDefault(series, lineStyle); }
    public java.util.function.Function<LineSegment, Paint> getSegmentPaintResolver() { return segmentPaintResolver; }
    /** null 关闭按段配置；返回 null 的段沿用系列描边。 */
    public void setSegmentPaintResolver(java.util.function.Function<LineSegment, Paint> value) {
        segmentPaintResolver = value; invalidate();
    }
    public CrosshairOptions getCrosshairOptions() { return crosshairOptions; }
    public void setCrosshairOptions(CrosshairOptions value) {
        crosshairOptions = Objects.requireNonNull(value); crosshair.options(value); invalidate();
    }
    public CrosshairPosition getCrosshairPosition() { return crosshairPosition.get(); }
    public ReadOnlyObjectProperty<CrosshairPosition> crosshairPositionProperty() { return crosshairPosition.getReadOnlyProperty(); }
    public Consumer<CrosshairPosition> getOnCrosshairChanged() { return onCrosshairChanged; }
    /** 离开绘图区、隐藏或重建时以 null 通知；纯悬停不会触发 setOnSelection。 */
    public void setOnCrosshairChanged(Consumer<CrosshairPosition> action) { onCrosshairChanged = action; }
    private void publishCrosshair(CrosshairPosition value) {
        if (Objects.equals(crosshairPosition.get(), value)) return;
        crosshairPosition.set(value);
        if (onCrosshairChanged != null) onCrosshairChanged.accept(value);
    }
    public void clearSelection() { selection.set(null); updateSelection(); }
    public boolean isSeriesVisible(Series value) { return series.contains(value) && !hidden.contains(value); }
    public void setSeriesVisible(Series value, boolean visible) {
        if (!series.contains(value)) throw new IllegalArgumentException("系列不在图表里");
        if (visible) hidden.remove(value); else hidden.add(value);
        if (!visible && getSelection() != null && getSelection().series().equals(value)) clearSelection();
        updateLegend();
        invalidate();
    }

    @Override protected double computeMinWidth(double height) {
        var extra = appearance.layout().contentInsets();
        return snappedLeftInset() + 140 + snappedRightInset() + extra.getLeft() + extra.getRight();
    }
    @Override protected double computeMinHeight(double width) {
        var extra = appearance.layout().contentInsets();
        return snappedTopInset() + 160 + snappedBottomInset() + extra.getTop() + extra.getBottom();
    }
    @Override protected double computePrefWidth(double height) { return 540; }
    @Override protected double computePrefHeight(double width) { return 320; }

    @Override protected void layoutChildren() {
        var settings = appearance.layout();
        var extra = settings.contentInsets();
        double left = Math.floor(snappedLeftInset() + extra.getLeft()), top = Math.floor(snappedTopInset() + extra.getTop());
        double width = Math.max(0, getWidth() - left - snappedRightInset() - extra.getRight());
        double height = Math.max(0, getHeight() - top - snappedBottomInset() - extra.getBottom());
        for (Label label : List.of(heading, detail)) {
            label.setVisible(!label.getText().isBlank() && (label == heading ? settings.titleVisible() : settings.subtitleVisible()));
            if (!label.isVisible()) continue;
            double h = Math.min(height, snapSizeY(label.prefHeight(width)));
            label.resizeRelocate(left, top, width, h);
            top += h + settings.headingGap();
            height = Math.max(0, height - h - settings.headingGap());
        }
        boolean show = legendVisible && !legend.getChildren().isEmpty();
        legend.setVisible(show);
        if (show) {
            double h = Math.min(height * appearance.legend().maxPlotFraction(), snapSizeY(legend.prefHeight(width)));
            legend.resizeRelocate(left, top, width, h);
            top += h + settings.legendGap();
            height = Math.max(0, height - h - settings.legendGap());
        }
        plot.resizeRelocate(left, top, width, height);
        clip.setWidth(width);
        clip.setHeight(height);
        if (dirty || width != oldWidth || height != oldHeight) {
            dirty = false;
            oldWidth = width;
            oldHeight = height;
            render(width, height);
        }
    }

    private void invalidate() { dirty = true; requestLayout(); }
    private static String text(String input) { return Objects.requireNonNullElse(input, ""); }
    private static double checked(double value) {
        if (!Double.isFinite(value) || Math.abs(value) > LIMIT) throw new IllegalArgumentException("数值必须有限，绝对值不超过 1e90");
        return value;
    }

    private void updateLegend() {
        // 图例属于系列；即使该系列关闭仍可用同一按钮重新开启。
        legend.getChildren().clear();
        for (int i = 0; i < series.size(); i++) {
            var item = series.get(i);
            var swatch = new Circle(appearance.legend().swatchRadius());
            fill(swatch, kind == Kind.HEATMAP ? 0 : i, item.paint());
            if (series.size() == 1 && (kind == Kind.DONUT || kind == Kind.PIE || kind == Kind.TREEMAP
                || kind == Kind.RADIAL_BAR || kind == Kind.WAFFLE)) {
                var legendData = kind == Kind.RADIAL_BAR
                    ? item.data().stream().filter(d -> d.value() >= 0).toList()
                    : kind == Kind.WAFFLE ? item.data().stream().filter(d -> d.value() > 0).toList() : item.data();
                for (int j = 0; j < legendData.size(); j++) {
                    var dot = new Circle(appearance.legend().swatchRadius());
                    fill(dot, j, item.paint());
                    var label = new Label(legendData.get(j).category(), dot);
                    label.getStyleClass().add("puls-chart-legend-label");
                    legend.getChildren().add(label);
                }
            } else if (legendInteractive) {
                var button = new ToggleButton(item.name(), swatch);
                button.getStyleClass().add("puls-chart-legend-toggle");
                button.setSelected(!hidden.contains(item));
                button.setOnAction(event -> {
                    if (button.isSelected()) hidden.remove(item); else hidden.add(item);
                    if (getSelection() != null && hidden.contains(getSelection().series())) clearSelection();
                    invalidate();
                });
                legend.getChildren().add(button);
            } else {
                var label = new Label(item.name(), swatch);
                label.getStyleClass().add("puls-chart-legend-label");
                legend.getChildren().add(label);
            }
        }
    }

    private List<Series> visible() { return series.stream().filter(s -> !hidden.contains(s) && !s.data().isEmpty()).toList(); }
    private List<Sample> samples(List<Series> list, boolean categorical) {
        var result = new ArrayList<Sample>();
        for (var s : list) {
            for (var d : s.data()) result.add(new Sample(s, d, categorical ? result.size() : series.indexOf(s)));
        }
        return result;
    }

    private void render(double w, double h) {
        // 新几何发布前保留当前键盘焦点指向的可见数据项。
        setAccessibleHelp("");
        Selection focused = null;
        for (var item : marks) if (item.shape().isFocused() || (getScene() != null && getScene().getFocusOwner() == item.shape())) focused = item.key();
        crosshair.reset();
        plot.getChildren().clear();
        marks.clear();
        if (w <= 16 || h <= 14) return;
        var data = visible();
        if (data.isEmpty()) chartText(emptyText, w / 2, h / 2, w - 12, Pos.CENTER, "puls-chart-empty");
        else switch (kind) {
            case LINE, AREA, BAR, STACKED_BAR, HORIZONTAL_BAR, SCATTER, BUBBLE, WATERFALL, BOX_PLOT -> axisChart(data, w, h);
            case PIE, DONUT -> circular(data, w, h);
            case HISTOGRAM, LOLLIPOP, RANGE_BAND, BULLET, CANDLESTICK, DUMBBELL,
                 PARETO, STACKED_AREA, RADIAL_BAR, WAFFLE -> renderExtended(data, w, h);
            case RADAR -> radar(data, w, h);
            case HEATMAP -> heat(data, w, h);
            case TREEMAP -> treemap(data, w, h);
            case FUNNEL -> funnel(data, w, h);
            case SANKEY -> sankey(data, w, h);
            case GAUGE -> gauge(data, w, h);
        }
        updateSelection();
        if (focused != null) {
            for (var item : marks) if (focused.equals(item.key())) { item.shape().requestFocus(); break; }
        }
    }

    private void renderExtended(List<Series> data,double w,double h) {
        new ExtendedChartRenderer(this,new ExtendedChartRenderer.Surface() {
            public void add(Node node) { PulsChart.this.add(node); }
            public void fill(Shape shape,int index,Paint paint) { PulsChart.this.fill(shape,index,paint); }
            public void stroke(Shape shape,int index,Paint paint) { PulsChart.this.stroke(shape,index,paint); }
            public void mark(Shape shape,Series group,Datum datum,String message) {
                PulsChart.this.mark(shape,new Sample(group,datum,index(group)),message);
            }
            public void label(String text,double x,double cy,double width,Pos pos,String css) {
                PulsChart.this.chartText(text,x,cy,width,pos,css);
            }
            public void grid(double x1,double y1,double x2,double y2,boolean axis) {
                PulsChart.this.grid(x1,y1,x2,y2,axis);
            }
            public String value(double n) { return fmt(n); }
            public String number(double n) {return text(xFormatter.apply(n));}
            public void empty() {PulsChart.this.empty(w,h);}
            public int index(Series s) {return series.indexOf(s);}
        },data,w,h).render();
    }

    private void add(Node node) { node.setManaged(false); plot.getChildren().add(node); }
    private void chartText(String text, double x, double cy, double width, Pos pos, String style) {
        if (width < 1 || text.isEmpty() || (style.equals("puls-chart-axis-label") && !appearance.axes().labelsVisible())) return;
        var label = new Label(text);
        label.getStyleClass().add(style);
        label.setAlignment(pos);
        label.setTextOverrun(OverrunStyle.ELLIPSIS);
        label.setMouseTransparent(true);
        add(label);
        label.applyCss();
        double height = label.prefHeight(width);
        width = Math.max(1, Math.min(width, plot.getWidth()));
        label.resizeRelocate(Math.max(0, Math.min(plot.getWidth() - width, x - width / 2)), cy - height / 2, width, height);
    }

    private Paint palettePaint(int index, Paint preferred) {
        if (preferred != null || appearance.palette().isEmpty()) return preferred;
        return appearance.palette().get(Math.floorMod(index, appearance.palette().size()));
    }

    private void fill(Shape shape, int i, Paint color) {
        color = palettePaint(i, color);
        shape.getStyleClass().add("puls-chart-fill-" + Math.floorMod(i, 8));
        shape.setFill(color == null ? Color.STEELBLUE : color);
        if (color == null) shape.getStyleClass().add("puls-chart-color-fill");
    }
    private void stroke(Shape shape, int i, Paint color) {
        color = palettePaint(i, color);
        shape.getStyleClass().add("puls-chart-fill-" + Math.floorMod(i, 8));
        shape.setStroke(color == null ? Color.STEELBLUE : color);
        if (color == null) shape.getStyleClass().add("puls-chart-color-stroke");
    }
    private void grid(double x1, double y1, double x2, double y2, boolean major) {
        var line = new Line(x1, y1, x2, y2);
        Paint color = major ? appearance.axes().axisPaint() : appearance.axes().gridPaint();
        String styleClass = major ? "puls-chart-axis" : "puls-chart-grid";
        line.getStyleClass().add(color == null ? styleClass : styleClass + "-custom");
        if (color != null) line.setStroke(color);
        line.setMouseTransparent(true);
        add(line);
    }
    private void mark(Shape shape, Sample sample, String message) {
        var key = new Selection(sample.series(), sample.datum());
        shape.getStyleClass().add("puls-chart-mark");
        shape.setAccessibleRole(AccessibleRole.BUTTON);
        String spoken = tooltipFormatter == null ? message : Objects.requireNonNullElse(tooltipFormatter.apply(key), message);
        shape.setAccessibleText(spoken);
        shape.setFocusTraversable(true);
        shape.setOnMouseClicked(e -> { if (e.getButton() == MouseButton.PRIMARY) { shape.requestFocus(); select(key); } });
        shape.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.SPACE || e.getCode() == KeyCode.ENTER) { select(key); e.consume(); } });
        if (tooltipsVisible) Tooltip.install(shape, new Tooltip(spoken));
        marks.add(new Mark(shape, key));
        add(shape);
    }
    private void select(Selection key) { selection.set(key); updateSelection(); if (onSelection != null) onSelection.accept(key); }
    private void updateSelection() {
        var key = getSelection();
        for (var mark : marks) mark.shape().pseudoClassStateChanged(SELECTED, mark.key().equals(key));
    }
    private void dataMark(Shape shape, Sample sample, String message) {
        fill(shape, sample.color(), sample.series().paint());
        mark(shape, sample, message);
    }
    private String fmt(double value) { return text(formatter.apply(value)); }
    private String tip(Sample s) { return s.series().name() + " · " + s.datum().category() + "： " + fmt(s.datum().value()); }
    private void empty(double w, double h) { chartText(emptyText, w / 2, h / 2, w - 12, Pos.CENTER, "puls-chart-empty"); }

    private record Bounds(double x, double y, double w, double h) {
        double right() { return x + w; }
        double bottom() { return y + h; }
    }
    private Rectangle bar(double x, double y, double w, double h) {
        var rect = new Rectangle(x, y, Math.max(.75, w), Math.max(.75, h));
        rect.setArcWidth(appearance.marks().barCorner());
        rect.setArcHeight(appearance.marks().barCorner());
        return rect;
    }
    private static double ratio(double value, AxisRange r) { return (value - r.minimum()) / (r.maximum() - r.minimum()); }
    private static double mapped(double value, AxisRange r) { return Math.max(0, Math.min(1, ratio(value, r))); }
    private static AxisRange range(double min, double max) {
        if (min == max) {
            if (min == 0) return new AxisRange(0, 1);
            double delta = Math.max(Math.ulp(min), Math.abs(min) * .12);
            return new AxisRange(Math.max(-LIMIT, min - delta), Math.min(LIMIT, max + delta));
        }
        return new AxisRange(Math.max(-LIMIT, min), Math.min(LIMIT, max));
    }
    private static double cx(Bounds box, AxisRange range, double v) { return box.x() + mapped(v, range) * box.w(); }
    private static double cy(Bounds box, AxisRange range, double v) { return box.y() + (1 - mapped(v, range)) * box.h(); }

    private void axisChart(List<Series> data, double w, double h) {
        var all = samples(data, false);
        boolean numeric = kind == Kind.SCATTER || kind == Kind.BUBBLE;
        boolean horizontal = kind == Kind.HORIZONTAL_BAR;
        boolean waterfall = kind == Kind.WATERFALL;
        boolean box = kind == Kind.BOX_PLOT;
        var catSet = new LinkedHashSet<String>();
        var ordered = new ArrayList<Sample>();
        if (waterfall) {
            data.getFirst().data().forEach(d -> ordered.add(new Sample(data.getFirst(), d, d.value() < 0 ? 3 : 0)));
            ordered.forEach(s -> catSet.add(s.datum().category()));
        } else data.forEach(s -> s.data().forEach(d -> catSet.add(d.category())));
        var labels = new ArrayList<>(catSet);
        if (waterfall) labels.add("期末");
        double labelWidth = horizontal ? Math.min(w * .30, 132) : Math.min(w * .28, 62);
        if (numeric || !horizontal) {
            double longest = all.stream().mapToInt(s -> fmt(s.datum().value()).codePointCount(0, fmt(s.datum().value()).length())).max().orElse(4);
            labelWidth = Math.min(w * .29, Math.max(labelWidth, Math.min(108, longest * 7 + 11)));
        }
        double bottom = xLabel.isBlank() ? 23 : 42;
        double top = yLabel.isBlank() ? 9 : 24;
        if (w < labelWidth + 24 || h < bottom + top + 12) { empty(w, h); return; }
        Bounds plotBox = new Bounds(labelWidth, top, Math.max(1, w - labelWidth - 12), h - bottom - top);
        double min = numeric ? Double.POSITIVE_INFINITY : 0;
        double max = numeric ? Double.NEGATIVE_INFINITY : 0;
        double xmin = Double.POSITIVE_INFINITY, xmax = Double.NEGATIVE_INFINITY;
        if (waterfall) {
            double total = 0;
            for (var item : ordered) {
                total = limited(total + item.datum().value());
                min = Math.min(min, total); max = Math.max(max, total);
            }
        } else if (kind == Kind.STACKED_BAR) {
            for (String name : labels) {
                double neg = 0, pos = 0;
                for (var s : data) for (var d : s.data()) if (name.equals(d.category())) {
                    if (d.value() < 0) neg = limited(neg + d.value()); else pos = limited(pos + d.value());
                }
                min = Math.min(min, neg); max = Math.max(max, pos);
            }
        } else {
            for (var item : all) {
                var d = item.datum();
                double lo = box && !d.quartiles().isEmpty() ? d.quartiles().getFirst() : d.value();
                double hi = box && !d.quartiles().isEmpty() ? d.quartiles().getLast() : d.value();
                min = Math.min(min, lo); max = Math.max(max, hi);
                if (numeric && Double.isFinite(d.x())) { xmin = Math.min(xmin, d.x()); xmax = Math.max(xmax, d.x()); }
            }
        }
        if (!horizontal) for (var ref : referenceLines) { min = Math.min(min, ref.value()); max = Math.max(max, ref.value()); }
        AxisRange amount = yRange == null ? range(min, max) : yRange;
        AxisRange numbers = xRange == null ? range(xmin == Double.POSITIVE_INFINITY ? 0 : xmin, xmax == Double.NEGATIVE_INFINITY ? 1 : xmax) : xRange;
        if (!yLabel.isBlank()) chartText(yLabel, labelWidth + 49, 10, Math.min(98, plotBox.w()), Pos.CENTER_LEFT, "puls-chart-unit");
        if (!xLabel.isBlank()) chartText(xLabel, plotBox.x() + plotBox.w()/2, h - 11, plotBox.w(), Pos.CENTER, "puls-chart-unit");
        int ticks = appearance.axes().tickIntervals();
        for (int i = 0; i <= ticks; i++) {
            double p = i / (double) ticks;
            if (horizontal) {
                double x = plotBox.x() + p * plotBox.w();
                if (gridVisible) grid(x, plotBox.y(), x, plotBox.bottom(), i == 0);
                chartText(fmt(amount.minimum() + p * (amount.maximum() - amount.minimum())), x,
                    plotBox.bottom() + 11, Math.min(72, plotBox.w()/ticks), Pos.CENTER, "puls-chart-axis-label");
            } else {
                double y = plotBox.bottom() - p * plotBox.h();
                if (gridVisible) grid(plotBox.x(), y, plotBox.right(), y, i == 0);
                chartText(fmt(amount.minimum() + p * (amount.maximum() - amount.minimum())), labelWidth / 2 - 2,
                    y, labelWidth - 6, Pos.CENTER_RIGHT, "puls-chart-axis-label");
                if (numeric) {
                    double x = plotBox.x() + p * plotBox.w();
                    if (gridVisible) grid(x, plotBox.y(), x, plotBox.bottom(), false);
                    chartText(text(xFormatter.apply(numbers.minimum() + p * (numbers.maximum() - numbers.minimum()))),
                        x, plotBox.bottom() + 11, Math.min(68, plotBox.w()/ticks), Pos.CENTER, "puls-chart-axis-label");
                }
            }
        }
        if (!horizontal) for (var ref : referenceLines) {
            if (ratio(ref.value(), amount) < 0 || ratio(ref.value(), amount) > 1) continue;
            double y = cy(plotBox, amount, ref.value());
            var guide = new Line(plotBox.x(), y, plotBox.right(), y);
            Paint color = appearance.axes().referencePaint();
            guide.getStyleClass().add(color == null ? "puls-chart-reference" : "puls-chart-reference-custom");
            if (color != null) {
                guide.setStroke(color);
                guide.getStrokeDashArray().setAll(4d, 4d);
            }
            guide.setMouseTransparent(true);
            add(guide);
            chartText(ref.label(), plotBox.right() - 51, y - 8, Math.min(102, plotBox.w()), Pos.CENTER_RIGHT, "puls-chart-unit");
        }
        if (!numeric && !horizontal && !waterfall) {
            double slot = plotBox.w() / Math.max(1, labels.size());
            int stride = Math.max(1, (int)Math.ceil(appearance.axes().categoryLabelMinSpacing() / slot));
            for (int i = 0; i < labels.size(); i += stride)
                chartText(labels.get(i), plotBox.x() + (i + .5) * slot, plotBox.bottom() + 11,
                    Math.max(4, Math.min(plotBox.w(), slot * stride - 2)), Pos.CENTER, "puls-chart-axis-label");
        }
        switch (kind) {
            case LINE, AREA -> traces(data, labels, plotBox, amount);
            case BAR, HORIZONTAL_BAR, STACKED_BAR -> columns(data, labels, plotBox, amount, horizontal);
            case SCATTER, BUBBLE -> scatter(all, plotBox, amount, numbers);
            case WATERFALL -> waterfall(ordered, plotBox, amount);
            case BOX_PLOT -> boxes(all, labels, plotBox, amount);
            default -> throw new IllegalStateException("Unexpected category");
        }
        if (crosshairOptions.axes() != CrosshairAxes.NONE && !marks.isEmpty()) {
            var points = new ArrayList<ChartCrosshair.Point>();
            for (var mark : marks) {
                var shape = mark.shape();
                var datum = mark.key().datum();
                var bounds = shape.getBoundsInParent();
                double px = bounds.getCenterX(), py = bounds.getCenterY();
                if (shape instanceof Circle circle) {
                    px = circle.getCenterX(); py = circle.getCenterY();
                } else if (horizontal) {
                    px = cx(plotBox, amount, datum.value());
                } else if (kind == Kind.STACKED_BAR || waterfall) {
                    py = datum.value() >= 0 ? bounds.getMinY() : bounds.getMaxY();
                } else {
                    py = cy(plotBox, amount, datum.value());
                }
                points.add(new ChartCrosshair.Point(shape, mark.key(), px, py));
            }
            crosshair.attach(new ChartCrosshair.Frame(plotBox.x(), plotBox.y(), plotBox.w(), plotBox.h(),
                horizontal ? amount : numeric ? numbers : null, horizontal ? null : amount, labels,
                horizontal ? formatter : xFormatter, formatter), points);
        }
    }

    private static double limited(double value) { return Math.max(-LIMIT, Math.min(LIMIT, value)); }
    private static double category(Bounds b, int index, int count) { return b.x() + (index + .5) * b.w() / Math.max(1, count); }

    private void traces(List<Series> data, List<String> labels, Bounds b, AxisRange range) {
        for (var s : data) {
            int si = series.indexOf(s);
            var path = new Path();
            var area = new Path();
            double lastY = 0, firstX = 0, lastX = 0;
            boolean first = true;
            var dots = new ArrayList<Sample>();
            var segments = new ArrayList<Path>();
            var style = getLineStyle(s);
            Datum previous = null;
            double phase = 0;
            for (int i = 0; i < labels.size(); i++) {
                final String name = labels.get(i);
                var d = s.data().stream().filter(p -> name.equals(p.category())).findFirst().orElse(null);
                if (d == null) continue;
                double x = category(b, i, labels.size()), y = cy(b, range, d.value());
                if (first) {
                    path.getElements().add(new MoveTo(x, y));
                    area.getElements().add(new MoveTo(x, y));
                    firstX = x;
                } else {
                    if (stepped) {
                        path.getElements().add(new LineTo(x, lastY));
                        area.getElements().add(new LineTo(x, lastY));
                    }
                    path.getElements().add(new LineTo(x, y));
                    area.getElements().add(new LineTo(x, y));
                    if (segmentPaintResolver != null) {
                        var segment = new Path(new MoveTo(lastX, lastY));
                        if (stepped) segment.getElements().add(new LineTo(x, lastY));
                        segment.getElements().add(new LineTo(x, y));
                        var paint = segmentPaintResolver.apply(new LineSegment(s, previous, d, dots.size() - 1));
                        configureTrace(segment, si, s, style, paint, phase);
                        segment.getStyleClass().add("puls-chart-segment");
                        segments.add(segment);
                        phase += stepped ? Math.abs(x - lastX) + Math.abs(y - lastY) : Math.hypot(x - lastX, y - lastY);
                    }
                }
                first = false;
                lastX = x; lastY = y;
                previous = d;
                dots.add(new Sample(s, d, si));
            }
            if (kind == Kind.AREA && !first) {
                double baseline = cy(b, range, 0);
                area.getElements().addAll(new LineTo(lastX, baseline), new LineTo(firstX, baseline), new ClosePath());
                fill(area, si, s.paint());
                area.setStroke(null);
                area.setOpacity(appearance.marks().areaOpacity());
                area.setMouseTransparent(true);
                add(area);
            }
            if (segments.isEmpty()) {
                configureTrace(path, si, s, style, null, 0);
                add(path);
            } else segments.forEach(this::add);
            for (var sample : dots) {
                double x = category(b, labels.indexOf(sample.datum().category()), labels.size());
                double y = cy(b, range, sample.datum().value());
                dataMark(new Circle(x, y, appearance.marks().pointRadius()), sample, tip(sample));
                if (valueLabelsVisible) chartText(fmt(sample.datum().value()), x, Math.max(8, y - 12),
                    Math.min(76, b.w() / Math.max(1, labels.size())), Pos.CENTER, "puls-chart-value");
            }
        }
    }

    private void configureTrace(Path path, int color, Series series, LineStyle style, Paint paint, double phase) {
        path.setFill(null);
        stroke(path, color, paint != null ? paint : style.paint() != null ? style.paint() : series.paint());
        path.getStyleClass().add("puls-chart-trace");
        // 默认线宽可在 CSS 中覆写；显式 API 的不同线宽优先于主题。
        if (style.width() != 2.2) path.setStyle("-fx-stroke-width: " + style.width() + "px;");
        path.setStrokeLineCap(style.lineCap());
        path.setStrokeLineJoin(style.lineJoin());
        path.getStrokeDashArray().setAll(style.dashes());
        double cycle = style.dashes().stream().mapToDouble(Double::doubleValue).sum();
        if (style.dashes().size() % 2 == 1) cycle *= 2;
        path.setStrokeDashOffset(cycle > 0 ? (style.dashOffset() + phase) % cycle : 0);
        path.setMouseTransparent(true);
    }

    private void columns(List<Series> data, List<String> labels, Bounds b, AxisRange range, boolean horizontal) {
        boolean stack = kind == Kind.STACKED_BAR;
        int n = Math.max(1, labels.size()), seriesCount = data.size();
        for (int i = 0; i < labels.size(); i++) {
            String name = labels.get(i);
            double vertical = b.y() + (i + .5) * b.h() / n;
            double middle = category(b, i, n);
            double slot = (horizontal ? b.h() : b.w()) / n;
            double total = Math.min(slot * appearance.marks().columnFill(), (stack ? 38 : 26 * seriesCount));
            double column = total / (stack ? 1 : seriesCount);
            double neg = 0, pos = 0;
            if (horizontal && i % Math.max(1, (int)Math.ceil(15 / slot)) == 0)
                chartText(name, b.x()/2 - 2, vertical, b.x() - 8, Pos.CENTER_RIGHT, "puls-chart-axis-label");
            for (int j = 0; j < seriesCount; j++) {
                var s = data.get(j);
                var d = s.data().stream().filter(p -> name.equals(p.category())).findFirst().orElse(null);
                if (d == null) continue;
                var sample = new Sample(s, d, series.indexOf(s));
                double start = 0, end = d.value();
                if (stack && d.value() < 0) { start = neg; end = neg = limited(neg + end); }
                if (stack && d.value() >= 0) { start = pos; end = pos = limited(pos + end); }
                double ob = (stack ? 0 : j * column) - total / 2;
                if (horizontal) {
                    double x1 = cx(b, range, start), x2 = cx(b, range, end);
                    dataMark(bar(Math.min(x1, x2), vertical + ob, Math.abs(x2 - x1), column - 1), sample, tip(sample));
                    if (valueLabelsVisible) chartText(fmt(d.value()), Math.max(b.x() + 25, Math.min(b.right() - 25, x2 - 26)),
                        vertical + ob + column/2, 52, Pos.CENTER, "puls-chart-value");
                } else {
                    double y1 = cy(b, range, start), y2 = cy(b, range, end);
                    dataMark(bar(middle + ob, Math.min(y1, y2), column - 1, Math.abs(y2-y1)), sample, tip(sample));
                    if (valueLabelsVisible && !stack) chartText(fmt(d.value()), middle + ob + column/2,
                        Math.max(7, Math.min(y1, y2) - 11), Math.min(62, Math.max(16, column)), Pos.CENTER, "puls-chart-value");
                }
            }
        }
    }

    private void scatter(List<Sample> list, Bounds b, AxisRange y, AxisRange x) {
        double max = list.stream().mapToDouble(item -> item.datum().weight()).filter(Double::isFinite).max().orElse(1);
        double maxRadius = Math.min(26, Math.min(b.w(), b.h()) * .12);
        for (int i = 0; i < list.size(); i++) {
            var sample = list.get(i);
            var d = sample.datum();
            if (!Double.isFinite(d.x()) || ratio(d.x(), x) < 0 || ratio(d.x(), x) > 1 || ratio(d.value(), y) < 0 || ratio(d.value(), y) > 1)
                continue;
            boolean bubble = kind == Kind.BUBBLE && Double.isFinite(d.weight());
            if (bubble && d.weight() == 0) continue;
            double r = bubble ? Math.max(1, Math.sqrt(d.weight() / max) * maxRadius) : appearance.marks().pointRadius();
            var circle = new Circle(cx(b, x, d.x()), cy(b, y, d.value()), r);
            if (bubble) circle.setOpacity(appearance.marks().bubbleOpacity());
            dataMark(circle, sample, tip(sample) + " / X " + text(xFormatter.apply(d.x())) + (bubble ? " / 规模 " + NUMBERS.apply(d.weight()) : ""));
        }
    }

    private void waterfall(List<Sample> items, Bounds b, AxisRange amount) {
        double sum = 0, slot = b.w() / (items.size() + 1);
        double width = Math.min(40, slot * .66);
        int stride = Math.max(1, (int)Math.ceil(appearance.axes().categoryLabelMinSpacing() / slot));
        for (int i = 0; i < items.size(); i++) {
            var sample = items.get(i);
            double next = limited(sum + sample.datum().value());
            double x = category(b, i, items.size() + 1);
            double from = cy(b, amount, sum), to = cy(b, amount, next);
            dataMark(bar(x - width/2, Math.min(from,to), width, Math.abs(from-to)), sample, tip(sample));
            if (valueLabelsVisible) chartText(fmt(sample.datum().value()), x, Math.max(8, Math.min(from,to)-11), slot,
                Pos.CENTER, "puls-chart-value");
            grid(x + width/2, to, x + slot - width/2, to, false);
            if(i % stride == 0 && i < items.size() - stride + 1)
                chartText(sample.datum().category(), x, b.bottom() + 11, slot*stride-2, Pos.CENTER, "puls-chart-axis-label");
            sum = next;
        }
        double x = category(b, items.size(), items.size() + 1);
        double y = cy(b, amount, sum), baseline = cy(b, amount, 0);
        var last = new Sample(items.getFirst().series(), new Datum("期末", sum), 1);
        dataMark(bar(x - width/2, Math.min(y,baseline), width, Math.abs(baseline-y)), last, tip(last));
        if (valueLabelsVisible) chartText(fmt(sum), x, Math.max(8, Math.min(y,baseline)-11), slot, Pos.CENTER, "puls-chart-value");
        chartText(last.datum().category(), x, b.bottom()+11, Math.max(slot, 36), Pos.CENTER, "puls-chart-axis-label");
    }

    private void boxes(List<Sample> items, List<String> labels, Bounds b, AxisRange amount) {
        int n = Math.max(1, labels.size());
        double width = Math.min(32, b.w() / n * .60);
        for (var s : items) {
            var values = s.datum().quartiles();
            if (values.isEmpty()) continue;
            double x = category(b, labels.indexOf(s.datum().category()), n);
            double lo = cy(b, amount, values.get(0)), q1 = cy(b, amount, values.get(1)),
                mid = cy(b, amount, values.get(2)), q3 = cy(b, amount, values.get(3)), hi = cy(b, amount, values.get(4));
            grid(x, lo, x, hi, true);
            grid(x-width/4, lo, x+width/4, lo, true);
            grid(x-width/4, hi, x+width/4, hi, true);
            var r = bar(x-width/2, q3, width, q1-q3);
            r.setOpacity(.67);
            dataMark(r, s, s.datum().category() + " · 最小 " + fmt(values.get(0)) + " / Q1 " + fmt(values.get(1))
                + " / 中位 " + fmt(values.get(2)) + " / Q3 " + fmt(values.get(3)) + " / 最大 " + fmt(values.get(4)));
            grid(x-width/2, mid, x+width/2, mid, true);
        }
    }

    private List<Sample> positive(List<Series> list) {
        return samples(list, true).stream().filter(s -> s.datum().value() > 0).toList();
    }
    private void circular(List<Series> data, double w, double h) {
        var values = positive(data);
        double sum = values.stream().mapToDouble(s -> s.datum().value()).sum();
        if (values.isEmpty()) { empty(w, h); return; }
        double cX = w/2, cY = h/2, r = Math.max(3, Math.min(w,h)/2 - 10);
        double hole = kind == Kind.DONUT ? r * holeRatio : 0;
        double angle = -Math.PI / 2;
        for (var s : values) {
            double part = s.datum().value()/sum;
            double span = Math.PI * 2 * part;
            double gap = values.size() == 1 ? 0 : Math.min(.035, span * .16);
            double start = angle + gap/2, end = angle + span - gap/2;
            var p = ring(cX, cY, r, hole, start, Math.min(start + Math.PI*2 - 1e-6, end));
            dataMark(p, s, tip(s) + " · " + NUMBERS.apply(part * 100) + "%");
            if (valueLabelsVisible && span > .45) {
                double mid = (start+end)/2, rr = (r + hole)/2;
                chartText(NUMBERS.apply(part * 100) + "%", px(cX,rr,mid), py(cY,rr,mid), 52, Pos.CENTER, "puls-chart-badge-label");
            }
            angle += span;
        }
        if (kind == Kind.DONUT && hole > 20) {
            chartText(fmt(sum), cX, cY - 7, hole*1.85, Pos.CENTER, "puls-chart-feature-value");
            chartText("总计", cX, cY + 14, hole*1.85, Pos.CENTER, "puls-chart-axis-label");
        }
    }

    private static double px(double center, double radius, double angle) { return center + radius * Math.cos(angle); }
    private static double py(double center, double radius, double angle) { return center + radius * Math.sin(angle); }
    private static Path ring(double x, double y, double r, double hole, double start, double end) {
        Path path = new Path(new MoveTo(px(x,r,start), py(y,r,start)));
        boolean big = end-start > Math.PI;
        path.getElements().add(new ArcTo(r,r,0,px(x,r,end),py(y,r,end),big,true));
        if (hole <= 0) path.getElements().add(new LineTo(x,y));
        else path.getElements().addAll(new LineTo(px(x,hole,end),py(y,hole,end)),
            new ArcTo(hole,hole,0,px(x,hole,start),py(y,hole,start),big,false));
        path.getElements().add(new ClosePath());
        path.setStroke(null);
        return path;
    }

    private void radar(List<Series> data, double w, double h) {
        var set = new LinkedHashSet<String>();
        data.forEach(s -> s.data().forEach(d -> set.add(d.category())));
        var labels = List.copyOf(set);
        int n = labels.size();
        if (n < 3) { empty(w,h); return; }
        double x = w/2, y = h/2, r = Math.max(4, Math.min((w-80)/2,(h-40)/2));
        AxisRange range = yRange == null ? new AxisRange(0,target) : yRange;
        for (int i = 0; i < n; i++) {
            double angle = i * Math.PI*2/n-Math.PI/2, next = (i+1) * Math.PI*2/n-Math.PI/2;
            if (gridVisible) {
                grid(x,y,px(x,r,angle),py(y,r,angle),false);
                for (int s = 1; s <= 4; s++) {
                    double rr = r*s/4;
                    grid(px(x,rr,angle),py(y,rr,angle),px(x,rr,next),py(y,rr,next),s==4);
                }
            }
            chartText(labels.get(i),px(x,r+18,angle),py(y,r+11,angle),Math.min(w * .28,72),Pos.CENTER,"puls-chart-axis-label");
        }
        for (var s : data) {
            int tone = series.indexOf(s);
            var area = new Path();
            var outline = new Path();
            var marksAfter = new ArrayList<Runnable>();
            for (int i=0;i<n;i++) {
                String label=labels.get(i);
                var d=s.data().stream().filter(item->label.equals(item.category())).findFirst().orElse(null);
                double a=i*Math.PI*2/n-Math.PI/2, rr=d==null?0:r*mapped(d.value(),range);
                double xx=px(x,rr,a), yy=py(y,rr,a);
                area.getElements().add(i==0?new MoveTo(xx,yy):new LineTo(xx,yy));
                outline.getElements().add(i==0?new MoveTo(xx,yy):new LineTo(xx,yy));
                if (d!=null) marksAfter.add(()->{
                    var sample=new Sample(s,d,tone);
                    dataMark(new Circle(xx, yy, appearance.marks().pointRadius()),sample,tip(sample));
                });
            }
            area.getElements().add(new ClosePath()); outline.getElements().add(new ClosePath());
            fill(area,tone,s.paint()); area.setStroke(null); area.setOpacity(appearance.marks().areaOpacity()); area.setMouseTransparent(true); add(area);
            stroke(outline,tone,s.paint()); outline.getStyleClass().add("puls-chart-trace");
            outline.setFill(null); outline.setMouseTransparent(true); add(outline);
            marksAfter.forEach(Runnable::run);
        }
    }

    private void heat(List<Series> data, double w, double h) {
        var columns = new LinkedHashSet<String>();
        data.forEach(s -> s.data().forEach(d -> columns.add(d.category())));
        var cols=List.copyOf(columns);
        if (cols.isEmpty()) { empty(w,h); return; }
        var flat=samples(data,false);
        double low=flat.stream().mapToDouble(v->v.datum().value()).min().orElse(0);
        double high=flat.stream().mapToDouble(v->v.datum().value()).max().orElse(1);
        var range=yRange==null?range(low,high):yRange;
        double x=Math.min(110,w*.24), cw=(w-x-8)/cols.size(), ch=(h-28)/data.size();
        if (cw <= 0 || ch <= 0) { empty(w,h); return; }
        for (int i=0;i<data.size();i++) {
            var s=data.get(i); double yy=4+i*ch;
            if (i%Math.max(1,(int)Math.ceil(15/ch))==0)
                chartText(s.name(),x/2-3,yy+ch/2,x-8,Pos.CENTER_RIGHT,"puls-chart-axis-label");
            for (var d:s.data()) {
                int k=cols.indexOf(d.category());
                var shape=bar(x+k*cw,yy,Math.max(.75,cw-2),Math.max(.75,ch-2));
                shape.setOpacity(.19+.81*mapped(d.value(),range));
                var sample=new Sample(s,d,0);
                dataMark(shape,sample,tip(sample));
                if (valueLabelsVisible && cw>34 && ch>16)
                    chartText(fmt(d.value()),x+(k+.5)*cw,yy+ch/2,cw-3,Pos.CENTER,"puls-chart-badge-label");
            }
        }
        int stride=Math.max(1,(int)Math.ceil(33/cw));
        for (int k=0;k<cols.size();k+=stride)
            chartText(cols.get(k),x+(k+.5)*cw,h-12,cw*stride-2,Pos.CENTER,"puls-chart-axis-label");
        setAccessibleHelp("色彩强度表示数值，范围 " + fmt(range.minimum()) + " 到 " + fmt(range.maximum()));
    }

    private void treemap(List<Series> data,double w,double h) {
        var values=new ArrayList<>(positive(data));
        if(values.isEmpty()) { empty(w,h); return; }
        values.sort(java.util.Comparator.comparingDouble((Sample s)->s.datum().value()).reversed());
        treeBoxes(values,0,values.size(),new Bounds(4,4,w-8,h-8));
    }
    private void treeBoxes(List<Sample> values,int from,int to,Bounds b) {
        if (b.w()<1 || b.h()<1) return;
        if (to-from==1) {
            var s=values.get(from);
            dataMark(bar(b.x()+1,b.y()+1,b.w()-2,b.h()-2),s,tip(s));
            if(b.w()>28 && b.h()>18) chartText(s.datum().category(),b.x()+b.w()/2,b.y()+b.h()/2-(b.h()>37?8:0),
                b.w()-7,Pos.CENTER,"puls-chart-badge-label");
            if(b.w()>28 && b.h()>37) chartText(fmt(s.datum().value()),b.x()+b.w()/2,b.y()+b.h()/2+10,
                b.w()-7,Pos.CENTER,"puls-chart-badge-label");
            return;
        }
        double total=0; for(int i=from;i<to;i++) total+=values.get(i).datum().value();
        double left=0; int pivot=from;
        do { left+=values.get(pivot++).datum().value(); } while(pivot<to-1 && left<total/2);
        double share=left/total;
        if (b.w()>=b.h()) {
            double split=b.w()*share;
            treeBoxes(values,from,pivot,new Bounds(b.x(),b.y(),split,b.h()));
            treeBoxes(values,pivot,to,new Bounds(b.x()+split,b.y(),b.w()-split,b.h()));
        } else {
            double split=b.h()*share;
            treeBoxes(values,from,pivot,new Bounds(b.x(),b.y(),b.w(),split));
            treeBoxes(values,pivot,to,new Bounds(b.x(),b.y()+split,b.w(),b.h()-split));
        }
    }

    private void funnel(List<Series> data,double w,double h) {
        // 以最大阶段而不是第一阶段缩放；允许现实数据有回流或计数反弹。
        var values=samples(data,true).stream().filter(s->s.datum().value()>=0).toList();
        double max=values.stream().mapToDouble(s->s.datum().value()).max().orElse(0);
        if(max<=0) { empty(w,h); return; }
        double labels=Math.min(172,w*.35), space=w-labels-8, row=h/values.size();
        for(int i=0;i<values.size();i++) {
            var s=values.get(i); double width=space*s.datum().value()/max;
            double y=(i+.5)*row;
            if(width>0) dataMark(bar((space-width)/2,y-row*.34,width,row*.68),s,tip(s));
            chartText(s.datum().category()+"  "+fmt(s.datum().value()),space+labels/2+4,y,labels-3,
                Pos.CENTER_LEFT,"puls-chart-value");
        }
    }

    private void sankey(List<Series> data,double w,double h) {
        var groups=data.stream().filter(s->s.data().stream().anyMatch(d->d.value()>0)).toList();
        var targets=new java.util.LinkedHashMap<String,Double>();
        for(var s:groups) for(var d:s.data()) if(d.value()>0) targets.merge(d.category(),d.value(),Double::sum);
        if(targets.isEmpty()) { empty(w,h); return; }
        double total=targets.values().stream().mapToDouble(Double::doubleValue).sum();
        double x1=Math.min(94,w*.24),x2=w-x1-8,gap=Math.min(12, (h-6)/Math.max(groups.size(),targets.size())*.24);
        double scale=Math.max(1,h-10-gap*(Math.max(groups.size(),targets.size())-1))/total;
        var offsets=new java.util.LinkedHashMap<String,Double>();
        var destStarts=new java.util.LinkedHashMap<String,Double>();
        double at=5;
        for(var entry:targets.entrySet()) { offsets.put(entry.getKey(),at); destStarts.put(entry.getKey(),at); at+=entry.getValue()*scale+gap; }
        double left=5;
        for(var s:groups) {
            int tone=series.indexOf(s);
            double start=left;
            for(var d:s.data()) {
                if(d.value()<=0) continue;
                double size=d.value()*scale, dest=offsets.get(d.category());
                double a=left+size/2,b=dest+size/2,m=(x1+x2)/2;
                var ribbon = new Path(new MoveTo(x1+7,a),new CubicCurveTo(m,a,m,b,x2,b));
                ribbon.setFill(null); ribbon.setStrokeWidth(Math.max(.65,size)); ribbon.setOpacity(.58);
                stroke(ribbon,tone,s.paint());
                var sample=new Sample(s,d,tone);
                mark(ribbon,sample,s.name()+" → "+d.category()+" · "+fmt(d.value()));
                left+=size; offsets.put(d.category(),dest+size);
            }
            var source=bar(x1,start,7,left-start);
            fill(source,tone,s.paint()); source.setMouseTransparent(true); add(source);
            chartText(s.name(),(x1-3)/2,(left+start)/2,x1-5,Pos.CENTER_RIGHT,"puls-chart-axis-label");
            left+=gap;
        }
        int i=0;
        for(var entry:targets.entrySet()) {
            var name=entry.getKey(); double begin=destStarts.get(name);
            var target=bar(x2,begin,7,entry.getValue()*scale);
            fill(target,i++,null); target.setMouseTransparent(true); add(target);
            chartText(name,(w+x2+7)/2,begin+entry.getValue()*scale/2,w-x2-12,Pos.CENTER_LEFT,"puls-chart-axis-label");
        }
    }

    /**
     * 为 GAUGE 渲染的原生仪表设置角度、阈值带、颜色和刻度等。
     * 回调在每次重建仪表时执行；null 恢复主题默认。
     */
    public void setGaugeConfigurator(Consumer<PulsGauge> value) { gaugeConfigurator = value; invalidate(); }
    public Consumer<PulsGauge> getGaugeConfigurator() { return gaugeConfigurator; }
    private Consumer<PulsGauge> gaugeConfigurator;

    private void gauge(List<Series> data,double w,double h) {
        var s=data.getFirst();
        var d=s.data().getFirst();
        double low=yRange==null?0:yRange.minimum(), high=yRange==null?target:yRange.maximum();
        var gauge=new PulsGauge(low,high,d.value());
        gauge.setEmbedded(true);
        gauge.setUnit(d.category());
        gauge.setValueFormatter(this::fmt);
        gauge.setValuePaint(palettePaint(series.indexOf(s),s.paint()));
        if (gaugeConfigurator!=null) gaugeConfigurator.accept(gauge);
        // 保持旧 GAUGE 的选中、键盘和 tooltip 语义，由仪表盘定位同一个进度节点。
        var arc=gauge.progressShape();
        mark(arc,new Sample(s,d,series.indexOf(s)),s.name()+" · "+fmt(d.value())+" / "+fmt(high));
        plot.getChildren().remove(arc);
        add(gauge); gauge.resizeRelocate(0,0,w,h);
        gauge.requestLayout(); gauge.layout();
    }
}
