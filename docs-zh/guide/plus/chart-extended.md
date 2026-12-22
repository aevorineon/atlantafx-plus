# 图表扩展：新增十类图形

为新图型选择匹配的工厂和样式选项，不把不同统计口径混用。

原有 AtlantaFX Puls 图表构造器、主题、选中监听、可访问名称和图例保留。新增类型以 JavaFX Shape 绘制，无 WebView、Canvas 像素命中测试和额外运行库。它们复用 `PulsChart` 的舞台尺寸、轴/图例、系列绘画、数值格式、空态、选择与 CSV。详见 [通用图表 API](chart-types.md)。

| Kind | 输入 | 读图方式 |
| --- | --- | --- |
| `HISTOGRAM` | `Datum.range(label, low, high, count)`，区间不能倒置或为零宽，计数非负 | 横轴为数值轴，柱宽和分箱区间宽度成比例，样本频数为高度。调用方先分箱；不是按类别绘制的普通柱状图。 |
| `LOLLIPOP` | 普通 Datum，允许正负 | 以零线起点、细杆和端点表达各类别。多个系列并置。 |
| `RANGE_BAND` | `Datum.range(label, low, high)` | 上下边界组成半透明带；数据项的数值默认是中点。中间缺类时不跨接。 |
| `BULLET` | `Datum.bullet(label, actual, target)`，实际非负，目标大于零 | 共同数值比例尺，短竖线标每一项目标，细横条是实际。背景三档是视觉刻度，不代表自动推断的业务等级。 |
| `CANDLESTICK` | `Datum.candle(label, open, high, low, close)` | 影线为最高最低，实体为开盘收盘，涨跌色可配；盘平显示短实体，可见颜色之外同时提供四项数值。 |
| `DUMBBELL` | `Datum.pair(label, before, after)`，允许升降 | 空心起点与实心终点表示前后值；焦点可获取完整配对值。 |
| `PARETO` | 普通 Datum，只绘制正值 | 各项按量由大到小排列，右轴累计占比 0–100%。不是原来的累计绝对量瀑布图。 |
| `STACKED_AREA` | 普通 Datum，多个系列、正负分开向上/下累加 | 提供分类构成随时间变化的面积与单项/累计值。缺失点不跨接，不冒充历史样本。 |
| `RADIAL_BAR` | 普通 Datum，只绘制非负值，`setTarget` 给定公共上限基准 | 各环彼此独立，角长表示数值比例，不是各份额加总为 100% 的饼图。基准小于最大输入时自动扩大。 |
| `WAFFLE` | 普通 Datum，只使用正值 | 独立分类以矩形格数显示构成，并用最大余数分配整数格、保持总数。分辨率低时很小的份额可能得到 0 格，CSV 仍保留。 |

```java
var chart = new PulsChart(PulsChart.Kind.CANDLESTICK);
chart.setTitle("近期价格区间");
chart.getSeries().setAll(new PulsChart.Series("SKU-A", List.of(
    PulsChart.Datum.candle("周一", 20, 32, 10, 27),
    PulsChart.Datum.candle("周二", 28, 36, 17, 19)
)));
chart.setExtendedOptions(new PulsChart.ExtendedOptions(
    .62, .48, 1.65, 4, 1, .60, 20, 300, 10, 10,
    Color.SEAGREEN, Color.INDIANRED, Color.GRAY, Color.PURPLE
));
chart.setOnSelection(pick -> System.out.println(pick.datum().details()));
```

`ExtendedOptions.defaults()` 可恢复默认。按序配置实体宽度占分类尺寸比例、面积透明度、线宽、记号半径、间隔、径向环带总厚度比例、起始与扫过角、华夫格列/行、蜡烛上涨/下跌/持平和 Pareto 累计样式；不指定 Paint 时继承主题。通用属性按其几何适用范围使用；例如环图没有 Cartesian 坐标，直方图可用 X 轴范围或格式化器，横向 Bullet/Dumbbell 使用 Y 度量范围（与同库 HORIZONTAL_BAR 一致）。

`Details` 是专用维度；已有 2 参数、5 参数构造器保持兼容。普通系列的原 CSV 表头不变，有专用维度时扩展列 `low,high,target,open,close,before,after`，未用列留空。极大输入依照原组件建议，在应用侧预先分箱、汇总或降采样。

## 各图型的实窗预览

每张图由该 Kind 的原生 JavaFX 控件在真实图形会话渲染。使用可复现合成数据和 Primer Light，不执行业务请求。

### 直方图 · HISTOGRAM

![直方图：原生节点、实际系列标记与标签](../assets/components/plus/kind-histogram.png)

### 棒棒糖图 · LOLLIPOP

![棒棒糖图：原生节点、实际系列标记与标签](../assets/components/plus/kind-lollipop.png)

### 区间带 · RANGE_BAND

![区间带：原生节点、实际系列标记与标签](../assets/components/plus/kind-range-band.png)

### 子弹图 · BULLET

![子弹图：原生节点、实际系列标记与标签](../assets/components/plus/kind-bullet.png)

### 蜡烛图 · CANDLESTICK

![蜡烛图：原生节点、实际系列标记与标签](../assets/components/plus/kind-candlestick.png)

### 哑铃图 · DUMBBELL

![哑铃图：原生节点、实际系列标记与标签](../assets/components/plus/kind-dumbbell.png)

### 帕累托图 · PARETO

![帕累托图：原生节点、实际系列标记与标签](../assets/components/plus/kind-pareto.png)

### 堆叠面积图 · STACKED_AREA

![堆叠面积图：原生节点、实际系列标记与标签](../assets/components/plus/kind-stacked-area.png)

### 径向条形图 · RADIAL_BAR

![径向条形图：原生节点、实际系列标记与标签](../assets/components/plus/kind-radial-bar.png)

### 华夫格 · WAFFLE

![华夫格：原生节点、实际系列标记与标签](../assets/components/plus/kind-waffle.png)

## 继续阅读

[PLUS 组件总览](index.md)
