# PlusContributionHeatmap：贡献日历热力图

按周排列日期，用五级颜色表达活动量，支持月份标签和键盘选择。

## 实窗预览

![贡献日历展示周列、星期行、月份和五档色阶](../assets/components/plus/plus-contribution-heatmap.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

先在应用侧把时间戳按业务时区聚合为 LocalDate，再传入值映射和明确的开始／结束日期。日历用日期、色阶和键盘选择，跟矩阵热力图的行与列不是同一数据契约。不读取 GitHub 账户记录；截图为固定种子的合成数据。


## 学习步骤

1. 明确日期区间和业务时区。
2. 将每天的数量存入 Map。
3. 视设计需要配置首日、Locale、色阶和选中动作。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var start = LocalDate.of(2026, 1, 1);
var calendar = new PlusContributionHeatmap(start, start.plusDays(364));
calendar.setValues(Map.of(start, 4, start.plusDays(3), 9));
calendar.setFirstDayOfWeek(DayOfWeek.MONDAY);
```

## 关键 API

`setRange`, `setValues`, `setLevels`, `setFirstDayOfWeek`, `setLocale`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

借鉴 GitHub 的贡献日历视觉，不读取 GitHub 用户或网络。处理时区后再传 LocalDate；原矩阵热图仍用 PlusChart.Kind.HEATMAP。

## 下一步

[PlusChart 原生图表](plus-chart.md) · [仪表盘和贡献日历案例](gauge-calendar.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PlusContributionHeatmap

```java
public PlusContributionHeatmap();
public PlusContributionHeatmap(LocalDate, LocalDate);
public LocalDate getStartDate();
public LocalDate getEndDate();
public void setRange(LocalDate, LocalDate);
public Map<LocalDate, Double> getValues();
public void setValues(Map<LocalDate, ? extends Number>);
public List<Double> getLevelThresholds();
public List<Paint> getLevelPaints();
public void setLevels(List<Double>, List<Paint>);
public DayOfWeek getFirstDayOfWeek();
public void setFirstDayOfWeek(DayOfWeek);
public Locale getLocale();
public void setLocale(Locale);
public String getTitle();
public void setTitle(String);
public String getSubtitle();
public void setSubtitle(String);
public double getCellSize();
public void setCellSize(double);
public double getCellGap();
public void setCellGap(double);
public double getCornerRadius();
public void setCornerRadius(double);
public double getDayLabelWidth();
public void setDayLabelWidth(double);
public int getWeekdayLabelInterval();
public void setWeekdayLabelInterval(int);
public boolean isMonthLabelsVisible();
public void setMonthLabelsVisible(boolean);
public boolean isDayLabelsVisible();
public void setDayLabelsVisible(boolean);
public boolean isLegendVisible();
public void setLegendVisible(boolean);
public boolean isTotalVisible();
public void setTotalVisible(boolean);
public void setLegendCaptions(String, String);
public String getUnit();
public void setUnit(String);
public void setTooltipFormatter(Function<PlusContributionHeatmap.DayValue, String>);
public void setOnDaySelected(Consumer<PlusContributionHeatmap.DayValue>);
public PlusContributionHeatmap.DayValue getSelectedDay();
public ReadOnlyObjectProperty<PlusContributionHeatmap.DayValue> selectedDayProperty();
public void clearSelection();
public void selectDay(LocalDate);
```

### PlusContributionHeatmap.DayValue

```java
public PlusContributionHeatmap.DayValue(LocalDate, double, int);
public LocalDate date();
public double value();
public int level();
```
