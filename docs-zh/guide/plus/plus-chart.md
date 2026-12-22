# PlusChart：原生图表

统一承载原有 17 类与新增 10 类图表。使用 JavaFX 形状、主题和焦点机制，不依赖浏览器。

## 实窗预览

![原生折线图展示本期和对照两条系列](../assets/components/plus/plus-chart.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

先定义类别顺序和计量单位，再构建 Series。点击或键盘选中的是可见数据项，而不是轴上的任意读数。导出 CSV 时列来源输入，不要把图中格式化标题当成业务主键；多图需要同步时由宿主组织选中和日期范围。


## 学习步骤

1. 按数据选择 Kind。
2. 构造一个或多个 Series 与 Datum。
3. 按需配置轴、图例、空态、选中事件和导出。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var chart = new PlusChart(PlusChart.Kind.LINE);
chart.setTitle("本周创建量");
chart.getSeries().setAll(new PlusChart.Series("订单", List.of(
    new PlusChart.Datum("周一", 32), new PlusChart.Datum("周二", 28)
)));
chart.setOnSelection(hit -> System.out.println(hit.datum().category()));
```

## 关键 API

`Kind`, `Datum`, `Series`, `AxisRange`, `ReferenceLine`, `setExtendedOptions`, `setCrosshairOptions`, `toCsv`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

散点、气泡、箱线等需要相应的数据工厂。图表 CSV 是文本，JSON/SVG 不在直接导出 API 内；大序列需业务预聚合。

## 下一步

[图表类型：基础类型与数据契约](chart-types.md) · [图表扩展：新增十类图形](chart-extended.md) · [折线分段配色和十字线](chart-crosshair.md) · [PlusChartAppearance 图表外观配置](plus-chart-appearance.md) · [PlusGauge 仪表盘](plus-gauge.md) · [PlusContributionHeatmap 贡献日历热力图](plus-contribution-heatmap.md) · [PlusStatisticCard 增强统计卡](plus-statistic-card.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PlusChart

```java
public PlusChart();
public PlusChart(PlusChart.Kind);
public PlusChart(PlusChart.Kind, PlusChartAppearance);
public PlusChart(PlusChart.Kind, List<PlusChart.Series>, PlusChartAppearance);
public PlusChartAppearance getAppearance();
public void setAppearance(PlusChartAppearance);
public ObservableList<PlusChart.Series> getSeries();
public String toCsv();
public ObservableList<PlusChart.ReferenceLine> getReferenceLines();
public PlusChart.ExtendedOptions getExtendedOptions();
public void setExtendedOptions(PlusChart.ExtendedOptions);
public PlusChart.Kind getKind();
public void setKind(PlusChart.Kind);
public String getTitle();
public void setTitle(String);
public String getSubtitle();
public void setSubtitle(String);
public String getXAxisLabel();
public void setXAxisLabel(String);
public String getYAxisLabel();
public void setYAxisLabel(String);
public void setEmptyText(String);
public String getEmptyText();
public boolean isLegendVisible();
public void setLegendVisible(boolean);
public boolean isLegendInteractive();
public void setLegendInteractive(boolean);
public boolean isGridVisible();
public void setGridVisible(boolean);
public boolean isValueLabelsVisible();
public void setValueLabelsVisible(boolean);
public boolean isTooltipsVisible();
public void setTooltipsVisible(boolean);
public boolean isStepped();
public void setStepped(boolean);
public double getTarget();
public void setTarget(double);
public double getHoleRatio();
public void setHoleRatio(double);
public PlusChart.AxisRange getYAxisRange();
public void setYAxisRange(PlusChart.AxisRange);
public PlusChart.AxisRange getXAxisRange();
public void setXAxisRange(PlusChart.AxisRange);
public DoubleFunction<String> getValueFormatter();
public void setValueFormatter(DoubleFunction<String>);
public DoubleFunction<String> getXAxisFormatter();
public void setXAxisFormatter(DoubleFunction<String>);
public Function<PlusChart.Selection, String> getTooltipFormatter();
public void setTooltipFormatter(Function<PlusChart.Selection, String>);
public Consumer<PlusChart.Selection> getOnSelection();
public void setOnSelection(Consumer<PlusChart.Selection>);
public PlusChart.Selection getSelection();
public ReadOnlyObjectProperty<PlusChart.Selection> selectionProperty();
public PlusChart.LineStyle getLineStyle();
public void setLineStyle(PlusChart.LineStyle);
public void setLineStyle(PlusChart.Series, PlusChart.LineStyle);
public PlusChart.LineStyle getLineStyle(PlusChart.Series);
public Function<PlusChart.LineSegment, Paint> getSegmentPaintResolver();
public void setSegmentPaintResolver(Function<PlusChart.LineSegment, Paint>);
public PlusChart.CrosshairOptions getCrosshairOptions();
public void setCrosshairOptions(PlusChart.CrosshairOptions);
public PlusChart.CrosshairPosition getCrosshairPosition();
public ReadOnlyObjectProperty<PlusChart.CrosshairPosition> crosshairPositionProperty();
public Consumer<PlusChart.CrosshairPosition> getOnCrosshairChanged();
public void setOnCrosshairChanged(Consumer<PlusChart.CrosshairPosition>);
public void clearSelection();
public boolean isSeriesVisible(PlusChart.Series);
public void setSeriesVisible(PlusChart.Series, boolean);
public void setGaugeConfigurator(Consumer<PlusGauge>);
public Consumer<PlusGauge> getGaugeConfigurator();
```

### PlusChart.AxisRange

```java
public PlusChart.AxisRange(double, double);
public double minimum();
public double maximum();
```

### PlusChart.Candle

```java
public PlusChart.Candle(double, double, double, double);
public double open();
public double high();
public double low();
public double close();
```

### PlusChart.CrosshairAxes

```java
public static final PlusChart.CrosshairAxes NONE;
public static final PlusChart.CrosshairAxes VERTICAL;
public static final PlusChart.CrosshairAxes HORIZONTAL;
public static final PlusChart.CrosshairAxes BOTH;
public static PlusChart.CrosshairAxes[] values();
public static PlusChart.CrosshairAxes valueOf(String);
```

### PlusChart.CrosshairOptions

```java
public PlusChart.CrosshairOptions(PlusChart.CrosshairAxes, PlusChart.CrosshairSnap, boolean, PlusChart.LineStyle);
public static PlusChart.CrosshairOptions defaults();
public static PlusChart.CrosshairOptions disabled();
public PlusChart.CrosshairOptions withAxes(PlusChart.CrosshairAxes);
public PlusChart.CrosshairOptions withSnap(PlusChart.CrosshairSnap);
public PlusChart.CrosshairOptions withReadouts(boolean);
public PlusChart.CrosshairOptions withLineStyle(PlusChart.LineStyle);
public PlusChart.CrosshairAxes axes();
public PlusChart.CrosshairSnap snap();
public boolean readouts();
public PlusChart.LineStyle lineStyle();
```

### PlusChart.CrosshairPosition

```java
public PlusChart.CrosshairPosition(double, double, String, String, PlusChart.Selection);
public double x();
public double y();
public String xLabel();
public String yLabel();
public PlusChart.Selection selection();
```

### PlusChart.CrosshairSnap

```java
public static final PlusChart.CrosshairSnap FREE;
public static final PlusChart.CrosshairSnap NEAREST_X;
public static final PlusChart.CrosshairSnap NEAREST_POINT;
public static PlusChart.CrosshairSnap[] values();
public static PlusChart.CrosshairSnap valueOf(String);
```

### PlusChart.Datum

```java
public PlusChart.Datum(String, double, double, double, List<Double>, PlusChart.Details);
public PlusChart.Datum(String, double, double, double, List<Double>);
public PlusChart.Datum(String, double);
public static PlusChart.Datum range(String, double, double);
public static PlusChart.Datum range(String, double, double, double);
public static PlusChart.Datum bullet(String, double, double);
public static PlusChart.Datum candle(String, double, double, double, double);
public static PlusChart.Datum pair(String, double, double);
public static PlusChart.Datum xy(String, double, double);
public static PlusChart.Datum bubble(String, double, double, double);
public static PlusChart.Datum box(String, double, double, double, double, double);
public String category();
public double value();
public double x();
public double weight();
public List<Double> quartiles();
public PlusChart.Details details();
```

### PlusChart.ExtendedOptions

```java
public PlusChart.ExtendedOptions(double, double, double, double, double, double, double, double, int, int, Paint, Paint, Paint, Paint);
public static PlusChart.ExtendedOptions defaults();
public PlusChart.ExtendedOptions withBand(double, double);
public PlusChart.ExtendedOptions withMarks(double, double, double);
public PlusChart.ExtendedOptions withRadial(double, double, double);
public PlusChart.ExtendedOptions withWaffle(int, int);
public PlusChart.ExtendedOptions withPaints(Paint, Paint, Paint, Paint);
public double bandFraction();
public double areaOpacity();
public double strokeWidth();
public double markerRadius();
public double gap();
public double radialBandFraction();
public double startAngle();
public double sweepAngle();
public int waffleColumns();
public int waffleRows();
public Paint upPaint();
public Paint downPaint();
public Paint flatPaint();
public Paint accentPaint();
```

### PlusChart.Interval

```java
public PlusChart.Interval(double, double);
public double low();
public double high();
```

### PlusChart.Kind

```java
public static final PlusChart.Kind LINE;
public static final PlusChart.Kind AREA;
public static final PlusChart.Kind BAR;
public static final PlusChart.Kind HORIZONTAL_BAR;
public static final PlusChart.Kind STACKED_BAR;
public static final PlusChart.Kind PIE;
public static final PlusChart.Kind DONUT;
public static final PlusChart.Kind SCATTER;
public static final PlusChart.Kind BUBBLE;
public static final PlusChart.Kind RADAR;
public static final PlusChart.Kind HEATMAP;
public static final PlusChart.Kind TREEMAP;
public static final PlusChart.Kind FUNNEL;
public static final PlusChart.Kind SANKEY;
public static final PlusChart.Kind GAUGE;
public static final PlusChart.Kind WATERFALL;
public static final PlusChart.Kind BOX_PLOT;
public static final PlusChart.Kind HISTOGRAM;
public static final PlusChart.Kind LOLLIPOP;
public static final PlusChart.Kind RANGE_BAND;
public static final PlusChart.Kind BULLET;
public static final PlusChart.Kind CANDLESTICK;
public static final PlusChart.Kind DUMBBELL;
public static final PlusChart.Kind PARETO;
public static final PlusChart.Kind STACKED_AREA;
public static final PlusChart.Kind RADIAL_BAR;
public static final PlusChart.Kind WAFFLE;
public static PlusChart.Kind[] values();
public static PlusChart.Kind valueOf(String);
```

### PlusChart.LineSegment

```java
public PlusChart.LineSegment(PlusChart.Series, PlusChart.Datum, PlusChart.Datum, int);
public PlusChart.Series series();
public PlusChart.Datum from();
public PlusChart.Datum to();
public int index();
```

### PlusChart.LineStyle

```java
public PlusChart.LineStyle(Paint, double, List<Double>, double, StrokeLineCap, StrokeLineJoin);
public PlusChart.LineStyle(Paint, double, List<Double>);
public static PlusChart.LineStyle solid(Paint, double);
public PlusChart.LineStyle withPaint(Paint);
public PlusChart.LineStyle withWidth(double);
public PlusChart.LineStyle withDashes(List<Double>);
public Paint paint();
public double width();
public List<Double> dashes();
public double dashOffset();
public StrokeLineCap lineCap();
public StrokeLineJoin lineJoin();
```

### PlusChart.Pair

```java
public PlusChart.Pair(double, double);
public double before();
public double after();
```

### PlusChart.ReferenceLine

```java
public PlusChart.ReferenceLine(double, String);
public double value();
public String label();
```

### PlusChart.Selection

```java
public PlusChart.Selection(PlusChart.Series, PlusChart.Datum);
public PlusChart.Series series();
public PlusChart.Datum datum();
```

### PlusChart.Series

```java
public PlusChart.Series(String, List<PlusChart.Datum>, Paint);
public PlusChart.Series(String, List<PlusChart.Datum>);
public String name();
public List<PlusChart.Datum> data();
public Paint paint();
```

### PlusChart.Target

```java
public PlusChart.Target(double);
public double value();
```
