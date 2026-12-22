# PulsChartAppearance：图表外观配置

可复用的不可变外观记录，负责标题/图例布局、坐标轴、数据标记与系列色。

## 实窗预览

![柱状图通过外观记录设置列宽、圆角与系列色](../assets/components/plus/puls-chart-appearance.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

先由 defaults() 获取可用配置，然后用 withMarks、withAxes 等生成派生版本；不可变记录可以安全复用到多个图。轴和轨道在不适用的图型中不会被硬画出来。若既有 CSS 主题也有显式 Paint，优先以实际图形核实覆盖结果。


## 学习步骤

1. 从 defaults 获取初值。
2. 只换需要定制的记录。
3. 设置到一张或多张图表，不改全局 CSS。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var appearance = PulsChartAppearance.defaults();
var chart = new PulsChart(PulsChart.Kind.BAR);
chart.setAppearance(appearance.withMarks(
    appearance.marks().withColumnFill(.63).withBarCorner(6)
));
```

## 关键 API

`withLayout`, `withLegend`, `withAxes`, `withMarks`, `withPalette`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

公开配置依类型生效，不适用于当前图形的轴或记号参数不会强行绘制。CSS 和类型化 API 可以并用；不要依赖包私有结构。

## 下一步

[PulsChart 原生图表](puls-chart.md) · [图表视觉参数和 CSS](chart-css.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsChartAppearance

```java
public PulsChartAppearance(PulsChartAppearance.Layout, PulsChartAppearance.Legend, PulsChartAppearance.Axes, PulsChartAppearance.Marks, List<Paint>);
public static PulsChartAppearance defaults();
public PulsChartAppearance withLayout(PulsChartAppearance.Layout);
public PulsChartAppearance withLegend(PulsChartAppearance.Legend);
public PulsChartAppearance withAxes(PulsChartAppearance.Axes);
public PulsChartAppearance withMarks(PulsChartAppearance.Marks);
public PulsChartAppearance withPalette(List<Paint>);
public final String toString();
public final int hashCode();
public final boolean equals(Object);
public PulsChartAppearance.Layout layout();
public PulsChartAppearance.Legend legend();
public PulsChartAppearance.Axes axes();
public PulsChartAppearance.Marks marks();
public List<Paint> palette();
```

### PulsChartAppearance.Axes

```java
public PulsChartAppearance.Axes(int, boolean, double, Paint, Paint, Paint);
public static PulsChartAppearance.Axes defaults();
public PulsChartAppearance.Axes withTickIntervals(int);
public PulsChartAppearance.Axes withLabelsVisible(boolean);
public PulsChartAppearance.Axes withCategoryLabelMinSpacing(double);
public PulsChartAppearance.Axes withPaints(Paint, Paint, Paint);
public int tickIntervals();
public boolean labelsVisible();
public double categoryLabelMinSpacing();
public Paint axisPaint();
public Paint gridPaint();
public Paint referencePaint();
```

### PulsChartAppearance.Layout

```java
public PulsChartAppearance.Layout(Insets, double, double, boolean, boolean);
public static PulsChartAppearance.Layout defaults();
public PulsChartAppearance.Layout withContentInsets(Insets);
public PulsChartAppearance.Layout withSpacing(double, double);
public PulsChartAppearance.Layout withHeadings(boolean, boolean);
public Insets contentInsets();
public double headingGap();
public double legendGap();
public boolean titleVisible();
public boolean subtitleVisible();
```

### PulsChartAppearance.Legend

```java
public PulsChartAppearance.Legend(Pos, double, double, double, double);
public static PulsChartAppearance.Legend defaults();
public PulsChartAppearance.Legend withAlignment(Pos);
public PulsChartAppearance.Legend withSpacing(double, double);
public PulsChartAppearance.Legend withSwatchRadius(double);
public PulsChartAppearance.Legend withMaxPlotFraction(double);
public Pos alignment();
public double horizontalGap();
public double verticalGap();
public double swatchRadius();
public double maxPlotFraction();
```

### PulsChartAppearance.Marks

```java
public PulsChartAppearance.Marks(double, double, double, double, double);
public static PulsChartAppearance.Marks defaults();
public PulsChartAppearance.Marks withPointRadius(double);
public PulsChartAppearance.Marks withBarCorner(double);
public PulsChartAppearance.Marks withColumnFill(double);
public PulsChartAppearance.Marks withAreaOpacity(double);
public PulsChartAppearance.Marks withBubbleOpacity(double);
public double pointRadius();
public double barCorner();
public double columnFill();
public double areaOpacity();
public double bubbleOpacity();
```
