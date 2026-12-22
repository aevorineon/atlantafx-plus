# PulsStatisticCard：增强统计卡

同时组合主数值、同期变化、迷你趋势或目标进度，适合经营概览。

## 实窗预览

![拣货数量和破损率统计卡展示趋势、环比和目标](../assets/components/plus/puls-statistic-card.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

单位与精度要与数据来源对应；百分比传 1.7 表示 1.7%，组件不是自动把小数放大到百分比。上期为零时保留绝对变化，缺数据与真实零应区别。业务需要下降才有利时设置 setHigherIsBetter(false)。


## 学习步骤

1. 为指标明确单位和统计口径。
2. 设置同期值、趋势或目标之一。
3. 配置格式化和正负变化方向。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var card = new PulsStatisticCard("已拣选", 76);
card.setUnit("单");
card.setTargetValue(100.0);
card.getTrend().setAll(24.0, 42.0, 63.0, 76.0);
```

## 关键 API

`setValue`, `setPreviousValue`, `getTrend`, `setTargetValue`, `setHigherIsBetter`, `setAppearance`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不要把未知当零。没有分母的统计不显示进度；同比、环比要说明分母和日期范围。

## 下一步

[Statistic 基础统计值](statistic.md) · [PulsChart 原生图表](puls-chart.md) · [图表视觉参数和 CSS](chart-css.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsStatisticCard

```java
public PulsStatisticCard();
public PulsStatisticCard(String, double);
public PulsStatisticCard(String, double, PulsStatisticCard.Appearance);
public PulsStatisticCard.Appearance getAppearance();
public void setAppearance(PulsStatisticCard.Appearance);
public String getTitle();
public void setTitle(String);
public String getUnit();
public void setUnit(String);
public double getValue();
public void setValue(double);
public Double getPreviousValue();
public void setPreviousValue(Double);
public Double getTargetValue();
public void setTargetValue(Double);
public boolean isHigherIsBetter();
public void setHigherIsBetter(boolean);
public ObservableList<Double> getTrend();
public DoubleFunction<String> getValueFormatter();
public void setValueFormatter(DoubleFunction<String>);
```

### PulsStatisticCard.Appearance

```java
public PulsStatisticCard.Appearance(double, double, double, double, double, Paint, Paint, String, boolean, boolean, boolean);
public static PulsStatisticCard.Appearance defaults();
public PulsStatisticCard.Appearance withSpacing(double, double);
public PulsStatisticCard.Appearance withSparkline(double, double, double, Paint, Paint);
public PulsStatisticCard.Appearance withEmptyText(String);
public PulsStatisticCard.Appearance withSections(boolean, boolean, boolean);
public double spacing();
public double headlineGap();
public double sparkHeight();
public double sparkStrokeWidth();
public double sparkFillOpacity();
public Paint sparkTracePaint();
public Paint sparkAreaPaint();
public String emptyText();
public boolean showComparison();
public boolean showTrend();
public boolean showTarget();
```
