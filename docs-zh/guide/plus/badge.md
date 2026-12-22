# Badge：徽标

给已有节点叠加数量、文字或圆点，提示订单待办数、消息或异常等级。

## 实窗预览

![徽标分别显示 12、9+ 和未读圆点](../assets/components/plus/badge.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

待执行计数用 setCount，已读提示可切到 setDot。对于很长或动态计数，把上限 9+／99+ 与可访问说明分开：视觉上截断，父按钮仍提供真实数量。用 setShowZero 决定空计数是否显示。


## 学习步骤

1. 传入一个图标或按钮。
2. 按业务数据设置计数与上限。
3. 绑定可访问文本，不只用颜色区分状态。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var badge = new Badge(new Label("待发货"));
badge.setTone(Badge.Tone.WARNING);
badge.setCount(12);
```

## 关键 API

`setCount`, `setMaximum`, `setTone`, `setDot`, `setText`, `setContent`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不要把徽标当业务按钮。点状提醒需要配套的文本或可访问名称。

## 下一步

[PlusNotification 应用内通知卡片](plus-notification.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Badge

```java
public Badge();
public Badge(Node);
public Node getContent();
public void setContent(Node);
public ObjectProperty<Node> contentProperty();
public int getCount();
public void setCount(int);
public IntegerProperty countProperty();
public int getMaximum();
public void setMaximum(int);
public IntegerProperty maximumProperty();
public String getText();
public void setText(String);
public StringProperty textProperty();
public boolean isDot();
public void setDot(boolean);
public BooleanProperty dotProperty();
public boolean isShowZero();
public void setShowZero(boolean);
public BooleanProperty showZeroProperty();
public Badge.Tone getTone();
public void setTone(Badge.Tone);
public ObjectProperty<Badge.Tone> toneProperty();
public Pos getPlacement();
public void setPlacement(Pos);
public ObjectProperty<Pos> placementProperty();
public boolean isHidden();
public void setHidden(boolean);
public BooleanProperty hiddenProperty();
public double getOffsetX();
public void setOffsetX(double);
public DoubleProperty offsetXProperty();
public double getOffsetY();
public void setOffsetY(double);
public DoubleProperty offsetYProperty();
public void setOffset(double, double);
public Node getBadgeGraphic();
public void setBadgeGraphic(Node);
public ObjectProperty<Node> badgeGraphicProperty();
public Color getBadgeColor();
public void setBadgeColor(Color);
public ObjectProperty<Color> badgeColorProperty();
public String getBadgeStyle();
public void setBadgeStyle(String);
public StringProperty badgeStyleProperty();
public ObservableList<String> getBadgeStyleClass();
```

### Badge.Tone

```java
public static final Badge.Tone NEUTRAL;
public static final Badge.Tone ACCENT;
public static final Badge.Tone SUCCESS;
public static final Badge.Tone WARNING;
public static final Badge.Tone DANGER;
public static Badge.Tone[] values();
public static Badge.Tone valueOf(String);
```
