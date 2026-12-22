# 案例：图表从模拟数据走到订单数据

## 浏览和调整原生示例

执行 `mvn javafx:run`，进入 **Plus → Charts & Statistics**。页内按类型展开原始模板、扩展图种与三种统计卡，并含十字线、分段色、仪表盘和日历热图配置。滚到某章后才构建附近的重图形节点；不需要选择图种下拉框。可以检查实时预览、Java 代码、API 签名和亮暗效果。

想从简单趋势开始，可在 [第一个窗口](../start/first-app.md) 的根布局中嵌入：

```java
var chart = new PlusChart(PlusChart.Kind.LINE);
chart.setTitle("创建订单");
chart.setYAxisLabel("单");
chart.getSeries().setAll(new PlusChart.Series("近三天", java.util.List.of(
    new PlusChart.Datum("周一", 12),
    new PlusChart.Datum("周二", 9),
    new PlusChart.Datum("周三", 15)
)));
chart.setCrosshairOptions(PlusChart.CrosshairOptions.defaults()
    .withAxes(PlusChart.CrosshairAxes.BOTH)
    .withSnap(PlusChart.CrosshairSnap.NEAREST_POINT));
chart.setSegmentPaintResolver(segment -> segment.to().value() < segment.from().value()
    ? javafx.scene.paint.Color.INDIANRED : null);
chart.setOnSelection(mark -> {
    if (mark != null) System.out.println(mark.datum().category());
});
chart.setPrefHeight(300);
root.getChildren().add(chart);
```

需导入 `io.github.aevorineon.atlantafxplus.controls.PlusChart`。回调返回 `null` 时该段沿用配置的系列描边或主题色。十字线适用原有笛卡尔图种，不是每个非坐标轴图的功能。贡献日历显示调用方提供的日期与计数，不连接 GitHub。

## 分析真实订单

执行 `mvn -Porders javafx:run`，进入 **运营 → 图表分析**，或按 **Ctrl+6**。选 7、30、90 天，在折线、面积、柱状之间切换并试用十字线；切换筛选不写回台账。创建时间按本机时区分组；7 天按日、30 天每 3 天、90 天每 7 天，末组可较短。对比期与当前期天数相同。

- **创建量**包含所有状态。**账面金额**使用已确认、已发货或已完成订单的历史行价，不计草稿和已取消订单，不表示已收款。
- 状态图是当前快照，不是历史转化漏斗。库存图显示可售件数最低的至多 10 个 SKU，不跟随日期筛选。
- 没有记录时显示空态，不人为写入示例订单；没有分母不应编造完成率。
- `PlusChart.toCsv()` 输出当前输入数据文本，应用自行决定复制或写文件。浏览器模板的原生 SVG/JSON 导出并不是 JavaFX 扩展的同名功能。

