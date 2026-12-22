# 折线分段配色和十字线

先设置线条外观，再按实际数据配置逐段颜色和十字线。

以下 API 在 JavaFX 线程使用。图表、数据点和十字线都由 JavaFX 节点绘制；查找与主题颜色由 CSS 接管，不使用 WebView 或全局事件过滤器。

```java
var chart = new PlusChart(PlusChart.Kind.LINE);
var actual = new PlusChart.Series("实际", List.of(
    new PlusChart.Datum("一月", 35),
    new PlusChart.Datum("二月", 59),
    new PlusChart.Datum("三月", 46)
));
chart.getSeries().setAll(actual);

// 线宽、颜色、虚线；null 颜色由系列的 Paint 或当前主题决定。
chart.setLineStyle(PlusChart.LineStyle.solid(null, 2.8));
chart.setLineStyle(actual, PlusChart.LineStyle.solid(Color.STEELBLUE, 3.5)
    .withDashes(List.of(7.0, 3.0)));
chart.setSegmentPaintResolver(segment -> segment.to().value() < segment.from().value()
    ? Color.CRIMSON : null);

chart.setCrosshairOptions(PlusChart.CrosshairOptions.defaults()
    .withAxes(PlusChart.CrosshairAxes.BOTH)
    .withSnap(PlusChart.CrosshairSnap.NEAREST_X));
chart.setOnCrosshairChanged(position -> {
    if (position != null) {
        System.out.println(position.xLabel() + " / " + position.yLabel());
    }
});
```

| API | 范围与行为 |
| --- | --- |
| `LineStyle(Paint, width, dashes, dashOffset, lineCap, lineJoin)` | 默认样式和单个系列均可配置；宽度为大于 0 且不超过 64 的像素值。未显式定制的默认线宽也可由 CSS 调整。 |
| `setLineStyle(style)` / `setLineStyle(series, style)` | 针对折线与面积轮廓配置；移除指定系列样式时传 `null`。段的显式颜色 > 系列样式颜色 > 图表共享样式（未被系列样式覆盖时） > 系列 Paint > 主题。面积底色和数据点保留系列自己的配色。 |
| `setSegmentPaintResolver(fn)` | `LineSegment` 含 `series`、`from`、`to` 和零起始 `index`。返回 `null` 让该段继承线条颜色；整个 resolver 传 `null` 则恢复一条连续路径。阶梯的水平、垂直两部分属于同一段。虚线相位跨段连续。 |
| `CrosshairOptions` | 默认不显示。可选择纵线、横线、双线或关闭；配置自由跟随、最近横坐标或最近点，轴读数开关及描边 Paint/宽度/虚线。 |
| `crosshairPositionProperty()` / `setOnCrosshairChanged(fn)` | 回调可获取映射轴坐标、按轴格式化的文本及吸附的数据。分类轴坐标为从零开始的类目索引；自由追踪时不携带已吸附数据；清除时为 `null`。悬停不会写入点击选中状态。 |

十字线适用于已有的笛卡尔坐标图：折线、面积、柱状、横条、堆叠柱、散点、气泡、瀑布和箱线。环图、雷达、热图、仪表及当前实现独立扩展渲染器不会绘制此覆盖层。柱条吸附到数值端点；堆叠和瀑布的坐标读数显示累计值，`selection().datum()` 仍保留原始增量。图例关闭系列会使它退出吸附候选。自由跟随的数值按轴范围反算；配置原有 `XAxisFormatter` / `ValueFormatter` 或以 CSS 的 `.plus-chart-crosshair-label` 自定义读数框。

布局需要重绘时清除当前悬停位置，下一次鼠标移动会重新显示。键盘用户可用 Tab 到图表标记再读十字线，按 Enter 或空格仍是选中实际数据；Esc 清除过渡层而不阻止宿主处理按键。订单工作台的「图表分析」默认在订单量和金额趋势开启十字线，工具栏可随时关闭，不修改台账。

## 实窗预览

![真实折线根据方向分色，鼠标定位后显示最近点十字线](../assets/components/plus/chart-crosshair.png)

Linux JavaFX 27、Primer Light 实窗配图。在 Sampler 的图表配置示例中先切换吸附，再移动指针查看读数；选择是独立动作。


## 继续阅读

[PLUS 组件总览](index.md)
