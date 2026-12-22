# Statistic：基础统计值

单一数值、标题和前后缀。适合库存数量、计数或金额概览。

## 实窗预览

![可售库存使用千位分隔的数值 12,500](../assets/components/plus/statistic.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

用 value 的实际 Number 保持排序与业务运算，precision 只决定展示和小数位。必要时与本地化小数及分组分隔符配合，勿从 UI 切分文本回算库存。需要趋势、目标或上期时换 PlusStatisticCard。


## 学习步骤

1. 传入标题和 Number。
2. 选择精度与分隔符。
3. 若需要同比、迷你趋势与目标，改用增强统计卡。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var count = new Statistic("可售库存", 12500);
count.setPrecision(0);
count.setGroupSeparator(",");
```

## 关键 API

`Statistic(title,value)`, `setPrecision`, `setGroupSeparator`, `setDecimalSeparator`, `setTitleGraphic`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

明确金额的币种、库存口径或百分比分母，避免把未知数据展示成既成事实。

## 下一步

[PlusStatisticCard 增强统计卡](plus-statistic-card.md) · [Countdown 倒计时](countdown.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Statistic

```java
public Statistic();
public Statistic(String, Number);
public int getPrecision();
public void setPrecision(int);
public IntegerProperty precisionProperty();
public String getGroupSeparator();
public void setGroupSeparator(String);
public StringProperty groupSeparatorProperty();
public String getDecimalSeparator();
public void setDecimalSeparator(String);
public StringProperty decimalSeparatorProperty();
public Node getTitleGraphic();
public void setTitleGraphic(Node);
public ObjectProperty<Node> titleGraphicProperty();
public Node getPrefixGraphic();
public void setPrefixGraphic(Node);
public ObjectProperty<Node> prefixGraphicProperty();
public String getTitle();
public void setTitle(String);
public StringProperty titleProperty();
public String getPrefix();
public void setPrefix(String);
public StringProperty prefixProperty();
public String getSuffix();
public void setSuffix(String);
public StringProperty suffixProperty();
public Number getValue();
public void setValue(Number);
public ObjectProperty<Number> valueProperty();
public Locale getLocale();
public void setLocale(Locale);
public ObjectProperty<Locale> localeProperty();
public Function<Number, String> getFormatter();
public void setFormatter(Function<Number, String>);
public ObjectProperty<Function<Number, String>> formatterProperty();
public void setNumberFormat(NumberFormat);
public Node getGraphic();
public void setGraphic(Node);
public ObjectProperty<Node> graphicProperty();
public String getFormattedValue();
public ReadOnlyStringProperty formattedValueProperty();
```
