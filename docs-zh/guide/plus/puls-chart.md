# PulsChart：原生图表

统一承载原有 17 类与新增 10 类图表。使用 JavaFX 形状、主题和焦点机制，不依赖浏览器。

## 实窗预览

![原生折线图展示本期和对照两条系列](../assets/components/plus/puls-chart.png)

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
var chart = new PulsChart(PulsChart.Kind.LINE);
chart.setTitle("本周创建量");
chart.getSeries().setAll(new PulsChart.Series("订单", List.of(
    new PulsChart.Datum("周一", 32), new PulsChart.Datum("周二", 28)
)));
chart.setOnSelection(hit -> System.out.println(hit.datum().category()));
```

## 关键 API

`Kind`, `Datum`, `Series`, `AxisRange`, `ReferenceLine`, `setExtendedOptions`, `setCrosshairOptions`, `toCsv`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

散点、气泡、箱线等需要相应的数据工厂。图表 CSV 是文本，JSON/SVG 不在直接导出 API 内；大序列需业务预聚合。

## 下一步

[图表类型：基础类型与数据契约](chart-types.md) · [图表扩展：新增十类图形](chart-extended.md) · [折线分段配色和十字线](chart-crosshair.md) · [PulsChartAppearance 图表外观配置](puls-chart-appearance.md) · [PulsGauge 仪表盘](puls-gauge.md) · [PulsContributionHeatmap 贡献日历热力图](puls-contribution-heatmap.md) · [PulsStatisticCard 增强统计卡](puls-statistic-card.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsChart

```java
public PulsChart();
public PulsChart(PulsChart.Kind);
public PulsChart(PulsChart.Kind, PulsChartAppearance);
public PulsChart(PulsChart.Kind, List<PulsChart.Series>, PulsChartAppearance);
public PulsChartAppearance getAppearance();
public void setAppearance(PulsChartAppearance);
public ObservableList<PulsChart.Series> getSeries();
public String toCsv();
public ObservableList<PulsChart.ReferenceLine> getReferenceLines();
public PulsChart.ExtendedOptions getExtendedOptions();
public void setExtendedOptions(PulsChart.ExtendedOptions);
public PulsChart.Kind getKind();
public void setKind(PulsChart.Kind);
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
public PulsChart.AxisRange getYAxisRange();
public void setYAxisRange(PulsChart.AxisRange);
public PulsChart.AxisRange getXAxisRange();
public void setXAxisRange(PulsChart.AxisRange);
public DoubleFunction<String> getValueFormatter();
public void setValueFormatter(DoubleFunction<String>);
public DoubleFunction<String> getXAxisFormatter();
public void setXAxisFormatter(DoubleFunction<String>);
public Function<PulsChart.Selection, String> getTooltipFormatter();
public void setTooltipFormatter(Function<PulsChart.Selection, String>);
public Consumer<PulsChart.Selection> getOnSelection();
public void setOnSelection(Consumer<PulsChart.Selection>);
public PulsChart.Selection getSelection();
public ReadOnlyObjectProperty<PulsChart.Selection> selectionProperty();
public PulsChart.LineStyle getLineStyle();
public void setLineStyle(PulsChart.LineStyle);
public void setLineStyle(PulsChart.Series, PulsChart.LineStyle);
public PulsChart.LineStyle getLineStyle(PulsChart.Series);
public Function<PulsChart.LineSegment, Paint> getSegmentPaintResolver();
public void setSegmentPaintResolver(Function<PulsChart.LineSegment, Paint>);
public PulsChart.CrosshairOptions getCrosshairOptions();
public void setCrosshairOptions(PulsChart.CrosshairOptions);
public PulsChart.CrosshairPosition getCrosshairPosition();
public ReadOnlyObjectProperty<PulsChart.CrosshairPosition> crosshairPositionProperty();
public Consumer<PulsChart.CrosshairPosition> getOnCrosshairChanged();
public void setOnCrosshairChanged(Consumer<PulsChart.CrosshairPosition>);
public void clearSelection();
public boolean isSeriesVisible(PulsChart.Series);
public void setSeriesVisible(PulsChart.Series, boolean);
public void setGaugeConfigurator(Consumer<PulsGauge>);
public Consumer<PulsGauge> getGaugeConfigurator();
```

### PulsChart.AxisRange

```java
public PulsChart.AxisRange(double, double);
public double minimum();
public double maximum();
```

### PulsChart.Candle

```java
public PulsChart.Candle(double, double, double, double);
public double open();
public double high();
public double low();
public double close();
```

### PulsChart.CrosshairAxes

```java
public static final PulsChart.CrosshairAxes NONE;
public static final PulsChart.CrosshairAxes VERTICAL;
public static final PulsChart.CrosshairAxes HORIZONTAL;
public static final PulsChart.CrosshairAxes BOTH;
public static PulsChart.CrosshairAxes[] values();
public static PulsChart.CrosshairAxes valueOf(String);
```

### PulsChart.CrosshairOptions

```java
public PulsChart.CrosshairOptions(PulsChart.CrosshairAxes, PulsChart.CrosshairSnap, boolean, PulsChart.LineStyle);
public static PulsChart.CrosshairOptions defaults();
public static PulsChart.CrosshairOptions disabled();
public PulsChart.CrosshairOptions withAxes(PulsChart.CrosshairAxes);
public PulsChart.CrosshairOptions withSnap(PulsChart.CrosshairSnap);
public PulsChart.CrosshairOptions withReadouts(boolean);
public PulsChart.CrosshairOptions withLineStyle(PulsChart.LineStyle);
public PulsChart.CrosshairAxes axes();
public PulsChart.CrosshairSnap snap();
public boolean readouts();
public PulsChart.LineStyle lineStyle();
```

### PulsChart.CrosshairPosition

```java
public PulsChart.CrosshairPosition(double, double, String, String, PulsChart.Selection);
public double x();
public double y();
public String xLabel();
public String yLabel();
public PulsChart.Selection selection();
```

### PulsChart.CrosshairSnap

```java
public static final PulsChart.CrosshairSnap FREE;
public static final PulsChart.CrosshairSnap NEAREST_X;
public static final PulsChart.CrosshairSnap NEAREST_POINT;
public static PulsChart.CrosshairSnap[] values();
public static PulsChart.CrosshairSnap valueOf(String);
```

### PulsChart.Datum

```java
public PulsChart.Datum(String, double, double, double, List<Double>, PulsChart.Details);
public PulsChart.Datum(String, double, double, double, List<Double>);
public PulsChart.Datum(String, double);
public static PulsChart.Datum range(String, double, double);
public static PulsChart.Datum range(String, double, double, double);
public static PulsChart.Datum bullet(String, double, double);
public static PulsChart.Datum candle(String, double, double, double, double);
public static PulsChart.Datum pair(String, double, double);
public static PulsChart.Datum xy(String, double, double);
public static PulsChart.Datum bubble(String, double, double, double);
public static PulsChart.Datum box(String, double, double, double, double, double);
public String category();
public double value();
public double x();
public double weight();
public List<Double> quartiles();
public PulsChart.Details details();
```

### PulsChart.ExtendedOptions

```java
public PulsChart.ExtendedOptions(double, double, double, double, double, double, double, double, int, int, Paint, Paint, Paint, Paint);
public static PulsChart.ExtendedOptions defaults();
public PulsChart.ExtendedOptions withBand(double, double);
public PulsChart.ExtendedOptions withMarks(double, double, double);
public PulsChart.ExtendedOptions withRadial(double, double, double);
public PulsChart.ExtendedOptions withWaffle(int, int);
public PulsChart.ExtendedOptions withPaints(Paint, Paint, Paint, Paint);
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

### PulsChart.Interval

```java
public PulsChart.Interval(double, double);
public double low();
public double high();
```

### PulsChart.Kind

```java
public static final PulsChart.Kind LINE;
public static final PulsChart.Kind AREA;
public static final PulsChart.Kind BAR;
public static final PulsChart.Kind HORIZONTAL_BAR;
public static final PulsChart.Kind STACKED_BAR;
public static final PulsChart.Kind PIE;
public static final PulsChart.Kind DONUT;
public static final PulsChart.Kind SCATTER;
public static final PulsChart.Kind BUBBLE;
public static final PulsChart.Kind RADAR;
public static final PulsChart.Kind HEATMAP;
public static final PulsChart.Kind TREEMAP;
public static final PulsChart.Kind FUNNEL;
public static final PulsChart.Kind SANKEY;
public static final PulsChart.Kind GAUGE;
public static final PulsChart.Kind WATERFALL;
public static final PulsChart.Kind BOX_PLOT;
public static final PulsChart.Kind HISTOGRAM;
public static final PulsChart.Kind LOLLIPOP;
public static final PulsChart.Kind RANGE_BAND;
public static final PulsChart.Kind BULLET;
public static final PulsChart.Kind CANDLESTICK;
public static final PulsChart.Kind DUMBBELL;
public static final PulsChart.Kind PARETO;
public static final PulsChart.Kind STACKED_AREA;
public static final PulsChart.Kind RADIAL_BAR;
public static final PulsChart.Kind WAFFLE;
public static PulsChart.Kind[] values();
public static PulsChart.Kind valueOf(String);
```

### PulsChart.LineSegment

```java
public PulsChart.LineSegment(PulsChart.Series, PulsChart.Datum, PulsChart.Datum, int);
public PulsChart.Series series();
public PulsChart.Datum from();
public PulsChart.Datum to();
public int index();
```

### PulsChart.LineStyle

```java
public PulsChart.LineStyle(Paint, double, List<Double>, double, StrokeLineCap, StrokeLineJoin);
public PulsChart.LineStyle(Paint, double, List<Double>);
public static PulsChart.LineStyle solid(Paint, double);
public PulsChart.LineStyle withPaint(Paint);
public PulsChart.LineStyle withWidth(double);
public PulsChart.LineStyle withDashes(List<Double>);
public Paint paint();
public double width();
public List<Double> dashes();
public double dashOffset();
public StrokeLineCap lineCap();
public StrokeLineJoin lineJoin();
```

### PulsChart.Pair

```java
public PulsChart.Pair(double, double);
public double before();
public double after();
```

### PulsChart.ReferenceLine

```java
public PulsChart.ReferenceLine(double, String);
public double value();
public String label();
```

### PulsChart.Selection

```java
public PulsChart.Selection(PulsChart.Series, PulsChart.Datum);
public PulsChart.Series series();
public PulsChart.Datum datum();
```

### PulsChart.Series

```java
public PulsChart.Series(String, List<PulsChart.Datum>, Paint);
public PulsChart.Series(String, List<PulsChart.Datum>);
public String name();
public List<PulsChart.Datum> data();
public Paint paint();
```

### PulsChart.Target

```java
public PulsChart.Target(double);
public double value();
```
