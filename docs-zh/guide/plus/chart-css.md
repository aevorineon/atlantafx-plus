# 图表视觉参数和 CSS

用类型化配置与 CSS 两个层级分工，区分公开契约、主题和私有结构。

`PlusChart`、`PlusStatisticCard`、`PlusGauge`、`PlusContributionHeatmap` 在同一个 `plus-controls` Java 模块中；Sampler 和订单工作台都是调用方，不是控件运行时依赖。控件使用 JavaFX 原生 Region、Shape、Label、CSS 和键盘事件，不启动 WebView，也不要求额外图表依赖。主题变量沿用 AtlantaFX，可随宿主实时换肤。不在内部操作应用的全局主题，也不读取业务台账或外部服务。

## 实窗预览

![实际柱状图的列宽、圆角和系列颜色可独立设置](../assets/components/plus/plus-chart-appearance.png)

Linux JavaFX 27、Primer Light 实窗配图。用同一份输入只修改一个视觉维度，便于分辨轴、标记与主题 CSS 的责任。


## 公共配置

业务推荐把可复用的视觉设定保存在不可变 `PlusChartAppearance`，把不同数据传入不同实例。保留无参及单 `Kind` 构造函数；支持 `PlusChart(Kind, appearance)` 和 `PlusChart(Kind, List<Series>, appearance)`。传空调色板或换回 `defaults()` 恢复跟随主题。单独指定的 `Series.paint` 优先于公共调色板；设置每段线颜色时，分段回调优先。配置不主动更改数据或清除选中项。

```java
var layout = PlusChartAppearance.Layout.defaults()
    .withContentInsets(new Insets(3, 6, 3, 6)).withSpacing(4, 6)
    .withHeadings(true, true);
var legend = PlusChartAppearance.Legend.defaults()
    .withAlignment(Pos.CENTER_LEFT).withSpacing(8, 6)
    .withSwatchRadius(5).withMaxPlotFraction(.26);
var axes = PlusChartAppearance.Axes.defaults()
    .withTickIntervals(6).withLabelsVisible(true).withCategoryLabelMinSpacing(48)
    .withPaints(Color.SLATEGRAY, Color.LIGHTGRAY, Color.SLATEBLUE);
var marks = PlusChartAppearance.Marks.defaults()
    .withPointRadius(6).withBarCorner(5).withColumnFill(.8)
    .withAreaOpacity(.25).withBubbleOpacity(.72);
var skin = PlusChartAppearance.defaults()
    .withLayout(layout).withLegend(legend).withAxes(axes).withMarks(marks)
    .withPalette(List.of(Color.DODGERBLUE, Color.DARKORANGE));
var count = new PlusChart.Series("已发货", List.of(
    new PlusChart.Datum("周一", 24), new PlusChart.Datum("周二", 30)));
var chart = new PlusChart(PlusChart.Kind.LINE, List.of(count), skin);
chart.setTitle("日发货量");
chart.setYAxisLabel("件");
chart.setValueFormatter(value -> "%.0f".formatted(value));
chart.setYAxisRange(new PlusChart.AxisRange(0, 60));
chart.getReferenceLines().setAll(new PlusChart.ReferenceLine(35, "目标"));
chart.setLegendVisible(true);
chart.setGridVisible(true);
chart.setValueLabelsVisible(true);
chart.setTooltipsVisible(true);
chart.setOnSelection(selected -> System.out.println(selected.datum().category()));
```

| 层次 | 配置项 | 支持范围 |
| --- | --- | --- |
| 数据、标签和交互 | `Kind`、`Datum`、`Series`、轴范围/formatter、参考线、图例/网格/值标签/提示开关、提示 formatter、选择监听 | 已有 API 保持可用；圆环孔径、阶梯模式、目标值等仍由对应图形解释 |
| 公共外观 | `Layout` 留白、标题/副标题与间隔；`Legend` 对齐/间隔/色点/最大占比；`Axes` 刻度、标签密度、轴线、网格与参考线色；`Marks` 圆点、柱角、柱带宽、面积/气泡不透明度 | 普通笛卡尔轴有关的属性只在适用的坐标系生效；环形、仪表和日历不虚构笛卡尔轴 |
| 折线与十字游标 | `LineStyle` 颜色/线宽/虚线/端点线帽；`setLineStyle(series,…)`；`setSegmentPaintResolver`；`CrosshairOptions` 方向/吸附/读数/线型 | 折线、面积等支持轨迹；十字游标的适用类型见专用说明 |
| 十种扩展类型 | `setExtendedOptions` 配置带宽、线宽、面积透明度、间距、标记、极坐标角度、矩格行列及特殊语义颜色；`Datum.range/bullet/candle/pair` 配置相应数据结构 | 和公共调色板一起使用；特殊语义色优先 |
| 专用仪表和日历 | `PlusGauge` 的范围、值、颜色、指针、区间、刻度、扫角；`PlusContributionHeatmap` 的日期、每周起点、语言、单元尺寸、颜色等级、合计与提示 | 传统数值矩阵热力图 `Kind.HEATMAP` 仍然支持，不要求把非日期数据改造成日期 |
| 辅助样式 | JavaFX CSS 规则及查询色、`min/pref/max` 尺寸、可访问描述；详见下面的样式覆写 | 绘图自动避免重叠仍会留出安全空间。内部算法阈值、无障碍焦点策略和部分坐标文本锚点不是公共开关 |

统计卡可以组合数值、对比期、迷你趋势、目标；也可以单独隐藏某一区块。

```java
var cardStyle = PlusStatisticCard.Appearance.defaults()
    .withSpacing(8, 6).withEmptyText("暂无数据")
    .withSparkline(42, 2.5, .22, Color.DODGERBLUE, Color.DODGERBLUE)
    .withSections(true, true, true);
var card = new PlusStatisticCard("目标完成量", 76, cardStyle);
card.setUnit("项");
card.setPreviousValue(69d);
card.setTargetValue(100d);
card.getTrend().setAll(52d, 60d, 65d, 69d, 76d);
```

## 样式表覆盖

应用可在样式表中写自己的类名。颜色可以直接用 JavaFX 查询色，也可以由当前主题控制。例如：

```css
.plus-analysis-chart.operations-trend {
    -plus-analysis-surface: -color-bg-default;
    -plus-analysis-frame: -color-border-default;
    -plus-analysis-foreground: -color-fg-default;
    -plus-analysis-muted: -color-fg-muted;
    -plus-analysis-grid: -color-border-muted;
    -plus-analysis-legend-bg: -color-bg-subtle;
    -plus-analysis-series-0: #326ee8;
    -plus-analysis-series-1: #0c9b91;
    -fx-background-radius: 12;
    -fx-border-radius: 12;
}
.operations-trend .plus-analysis-title { -fx-font-size: 1.25em; }
.operations-trend .plus-chart-axis-label { -fx-font-size: .88em; }
```

样式类用 `chart.getStyleClass().add("operations-trend")` 挂到目标节点。常用样式类还有 `.plus-analysis-subtitle`、`.plus-chart-legend-toggle`、`.plus-chart-value`、`.plus-chart-crosshair`、`.plus-statistic-value` 与 `.plus-statistic-progress`。尽量不要用 `lookup()` 修改图形内部节点：更换数据、样式或尺寸会重建相应图形。大规模时间序列建议入口先汇总或降采样，不把每条日志直接建成独立可交互标记。

若旧调用对所有 `Kind` 用穷尽 `switch`，重新编译时应覆盖新增枚举值或加清晰的 `default`。既有 `Datum(category,value)`、`Datum(category,value,x,weight,quartiles)` 及工厂方法仍可用；反射调用或新增的 record pattern 需要留意现在有 `details()` 字段。

## 继续阅读

[PLUS 组件总览](index.md)
