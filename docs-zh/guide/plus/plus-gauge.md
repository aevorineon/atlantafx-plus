# PlusGauge：仪表盘

用带阈值标签和刻度的原生表盘表达当前度量。

## 实窗预览

![仪表显示 72% 并覆盖实际阈值带与刻度](../assets/components/plus/plus-gauge.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

量程、带区和当前值先统一单位；目标应是业务阈值而不是缩放比例。指针会按可显示量程截取，标签仍可反映设置的值；给区间用可读标签，避免只靠红绿判断。用截图或实窗核对最小值、边界和全量程呈现。


## 学习步骤

1. 明确最小、最大和读数。
2. 如有经业务确认的阈值，加入色带描述。
3. 配置单位、主次刻度与指针再检查无障碍。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var gauge = new PlusGauge(0, 100, 72);
gauge.setTitle("拣货完成率");
gauge.setUnit("%");
gauge.getBands().setAll(new PlusGauge.Band(70, 100, Color.SEAGREEN, "目标区间"));
```

## 关键 API

`PlusGauge`, `setRange`, `valueProperty`, `getBands`, `setUnit`, `setTitle`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

业务上下限与数据值不是一回事。旧 PlusChart GAUGE 用 setGaugeConfigurator 接入，新功能也可直接使用 PlusGauge。

## 下一步

[PlusChart 原生图表](plus-chart.md) · [仪表盘和贡献日历案例](gauge-calendar.md) · [PlusStatisticCard 增强统计卡](plus-statistic-card.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PlusGauge

```java
public PlusGauge();
public PlusGauge(double, double, double);
public double getValue();
public void setValue(double);
public DoubleProperty valueProperty();
public double getMin();
public double getMax();
public void setRange(double, double);
public ObservableList<PlusGauge.Band> getBands();
public String getTitle();
public void setTitle(String);
public String getSubtitle();
public void setSubtitle(String);
public String getUnit();
public void setUnit(String);
public int getMajorTickCount();
public void setMajorTickCount(int);
public int getMinorTickCount();
public void setMinorTickCount(int);
public double getSweepAngle();
public void setSweepAngle(double);
public double getRotation();
public void setRotation(double);
public double getTrackThicknessRatio();
public void setTrackThicknessRatio(double);
public double getBandThicknessRatio();
public void setBandThicknessRatio(double);
public boolean isNeedleVisible();
public void setNeedleVisible(boolean);
public boolean isLabelsVisible();
public void setLabelsVisible(boolean);
public boolean isBandsVisible();
public void setBandsVisible(boolean);
public boolean isBandLabelsVisible();
public void setBandLabelsVisible(boolean);
public Paint getValuePaint();
public void setValuePaint(Paint);
public Paint getTrackPaint();
public void setTrackPaint(Paint);
public Paint getNeedlePaint();
public void setNeedlePaint(Paint);
public Paint getTickPaint();
public void setTickPaint(Paint);
public DoubleFunction<String> getValueFormatter();
public void setValueFormatter(DoubleFunction<String>);
public boolean isEmbedded();
public void setEmbedded(boolean);
```

### PlusGauge.Band

```java
public PlusGauge.Band(double, double, Paint, String);
public PlusGauge.Band(double, double, Paint);
public double from();
public double to();
public Paint paint();
public String label();
```
