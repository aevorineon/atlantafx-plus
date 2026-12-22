# 图表类型：基础类型与数据契约

从折线、柱形到桑基和箱线，查看每一类图表接收的数据、交互和真实边界。

这两个新增组件与原有 `Statistic` 并行，留在 `plus-controls` 模块，使用 JavaFX Region、Shape、Label、Tooltip 等节点，不嵌 WebView、不执行模板代码、无需脚本/图表依赖。它们复刻附件 A 版的卡片/坐标/语义图例以及 16 种图表和 3 种统计呈现；原版另有历史方向，当前实现没有把它们作为新的主题。Sampler 的 51 个例子使用附件导出的 51 组模拟数据。订单工作台报表则读取真实工作区的数据。

## 数据和类型

| 附件 id | `Kind` | 数据契约 |
| --- | --- | --- |
| line / area | LINE / AREA | 按输入中首次出现的类别排列；每系列每类别传一项。折线可设置阶梯。 |
| column / bar / stack | BAR / HORIZONTAL_BAR / STACKED_BAR | 多系列并列或分别按正负累计堆叠；按类别匹配。 |
| donut | DONUT / PIE（新增） | 丢弃非正数作为份额；默认显示总量；空值不会假装成 100%。 |
| scatter / bubble | SCATTER / BUBBLE | 使用 `Datum.xy`/`Datum.bubble`，后者面积随权重变化；极小半径设最低可视尺寸。 |
| radar | RADAR | 至少 3 个维度，使用同一范围，默认 0–100。可配置范围或目标上限。 |
| heat | HEATMAP | Series 名为行，Datum 类别为列，通过颜色深浅表达强度；鼠标、键盘和 CSV 可读取精确值。 |
| tree | TREEMAP | 以面积表达正数份额，递归划分矩形；非常小的块保留颜色且不硬塞文字。 |
| funnel | FUNNEL | 按输入顺序保留阶段，宽度相对最大值计算；并不强制阶段单调递减。 |
| sankey | SANKEY | Series 名是来源，Datum 类别是目标，非正数忽略；两侧总量来自同一组流。只支持左右两段，不是任意有向图。 |
| gauge | GAUGE | 第一条系列的第一项为现值；`setTarget` 默认 100。表针进度在 0–目标截断，原始文本不截断。 |
| waterfall | WATERFALL | 使用第一个系列，输入按顺序为期初及增减；无需传期末，控件自动合计。 |
| box | BOX_PLOT | 使用 `Datum.box` 传入最小值、Q1、中位、Q3、最大值；不推断离群点，也不替应用计算分位数。 |

所有名称按字符串显示，未传类别不会在另一系列中凭空补入非零值。用于数据看板与适度数据量；改用汇总/降采样为长时间序列准备输入。默认八色循环，配色也可以在某组 `Series` 指定 JavaFX `Paint`；颜色是附加信息，类别、数值、焦点和键盘均可判断状态。轴格式化、浮层文本和显示范围相互独立。

## 常见配置

```java
var chart = new PlusChart(PlusChart.Kind.LINE);
chart.setTitle("履约量");
chart.setSubtitle("最近三个月");
chart.setYAxisLabel("订单量");
chart.setValueFormatter(n -> "%.0f 单".formatted(n));
chart.setXAxisLabel("月份");
chart.getSeries().setAll(new PlusChart.Series("已出库", List.of(
    new PlusChart.Datum("1 月", 32),
    new PlusChart.Datum("2 月", 28),
    new PlusChart.Datum("3 月", 46)
)));
chart.getReferenceLines().setAll(new PlusChart.ReferenceLine(40, "月目标"));
chart.setLegendInteractive(true);
chart.setOnSelection(selection -> System.out.println(selection.datum().category()));
String report = chart.toCsv(); // 应用自行选择保存或复制
```

- `getSeries()`、`getReferenceLines()` 是可观察列表。数据记录和传入的列表快照不可变，可用 `setAll` 重新计算并刷新。变更应在 JavaFX 线程执行。
- `setLegendVisible`、`setLegendInteractive`、`setSeriesVisible`、`setGridVisible`、`setValueLabelsVisible`、`setTooltipsVisible` 控制展示行为。图例默认可切换多系列；饼/环/树图单系列图例列出分类，供对照，分类图例不隐藏对应单项。
- `setXAxisRange` 用于数值 X（散点、气泡）；`setYAxisRange` 用于度量，包括条形的横向数值轴及热图颜色范围。传 `null` 恢复自动范围。在固定轴上，超出范围的笔划可能在边界截断。
- `setXAxisFormatter`、`setValueFormatter`、`setTooltipFormatter`、`setEmptyText` 可配置本地化文本。`setHoleRatio` 和 `setStepped` 对应环图和线/面积图。参考线适用于使用竖直 Y 轴的笛卡尔系图表。
- 点击数据点或聚焦后按 Enter / Space 触发 `setOnSelection`；也可用 `selectionProperty()`、`getSelection()` 和 `clearSelection()`。箭头或 Tab 顺序由宿主界面安排，图表不会强制占键。
- `toCsv()` 返回数据而不强制写文件或访问剪贴板；CSV 文本字段转义并隔离会被表格软件当作公式的前缀。它导出全部输入系列（包括隐藏的数据）；不会误把派生项写成来源数据。JavaFX 可按标准 Node.snapshot 输出本地图像，当前实现没有直接实现 SVG 渲染或 JSON 输入 API。

`PlusStatisticCard`：使用 `setTitle`、`setValue`、`setUnit`、`setValueFormatter` 显示主指标；可分别使用 `setPreviousValue`（环比）、`getTrend().setAll(...)`（迷你走势）、`setTargetValue`（目标进度）。`setHigherIsBetter(false)` 适用于耗时、缺货等下降为好的指标；可为空的比较值/目标传 `null` 隐藏；无数据用 `Double.NaN` 表示，而不误写成零。上一期为零时显示绝对变化。不依赖历史监听或模拟实时数据。

## 各图型的实窗预览

每张图由该 Kind 的原生 JavaFX 控件在真实图形会话渲染。使用可复现合成数据和 Primer Light，不执行业务请求。

### 折线图 · LINE

![折线图：原生节点、实际系列标记与标签](../assets/components/plus/kind-line.png)

### 面积图 · AREA

![面积图：原生节点、实际系列标记与标签](../assets/components/plus/kind-area.png)

### 柱状图 · BAR

![柱状图：原生节点、实际系列标记与标签](../assets/components/plus/kind-bar.png)

### 条形图 · HORIZONTAL_BAR

![条形图：原生节点、实际系列标记与标签](../assets/components/plus/kind-horizontal-bar.png)

### 堆叠柱状图 · STACKED_BAR

![堆叠柱状图：原生节点、实际系列标记与标签](../assets/components/plus/kind-stacked-bar.png)

### 饼图 · PIE

![饼图：原生节点、实际系列标记与标签](../assets/components/plus/kind-pie.png)

### 环形图 · DONUT

![环形图：原生节点、实际系列标记与标签](../assets/components/plus/kind-donut.png)

### 散点图 · SCATTER

![散点图：原生节点、实际系列标记与标签](../assets/components/plus/kind-scatter.png)

### 气泡图 · BUBBLE

![气泡图：原生节点、实际系列标记与标签](../assets/components/plus/kind-bubble.png)

### 雷达图 · RADAR

![雷达图：原生节点、实际系列标记与标签](../assets/components/plus/kind-radar.png)

### 矩阵热力图 · HEATMAP

![矩阵热力图：原生节点、实际系列标记与标签](../assets/components/plus/kind-heatmap.png)

### 矩形树图 · TREEMAP

![矩形树图：原生节点、实际系列标记与标签](../assets/components/plus/kind-treemap.png)

### 漏斗图 · FUNNEL

![漏斗图：原生节点、实际系列标记与标签](../assets/components/plus/kind-funnel.png)

### 桑基图 · SANKEY

![桑基图：原生节点、实际系列标记与标签](../assets/components/plus/kind-sankey.png)

### 仪表盘 · GAUGE

![仪表盘：原生节点、实际系列标记与标签](../assets/components/plus/kind-gauge.png)

### 瀑布图 · WATERFALL

![瀑布图：原生节点、实际系列标记与标签](../assets/components/plus/kind-waterfall.png)

### 箱线图 · BOX_PLOT

![箱线图：原生节点、实际系列标记与标签](../assets/components/plus/kind-box-plot.png)

## 继续阅读

[PLUS 组件总览](index.md)
