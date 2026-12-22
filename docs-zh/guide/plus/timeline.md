# Timeline：时间线

以时间、节点内容和语义标记呈现实际历史。

## 实窗预览

![履约时间线显示订单确认、库存预留和待出库复核](../assets/components/plus/timeline.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

先使用真实时间对事件排序；reverse 只调整展示。将异常状态和事件描述写成文字，保留对键盘和读屏的线索。未持久化的记录不要显示为既成事实；若业务只能读取当前状态，用步骤条或描述列表更准确。


## 学习步骤

1. 先整理真实事件顺序。
2. 用 Entry 提供时间和可访问文字。
3. 需要反序或双侧时使用 setMode 与 setReverse。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var timeline = new Timeline();
timeline.getEntries().add(new Timeline.Entry("09:10", new Label("订单已确认"), Badge.Tone.SUCCESS, null));
```

## 关键 API

`getEntries`, `Timeline.Entry`, `setMode`, `setReverse`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

只有真实保存的时间才能表示已经发生的事件。不同日期或时区应在数据准备阶段统一。

## 下一步

[Steps 步骤条](steps.md) · [Badge 徽标](badge.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Timeline

```java
public Timeline();
public ObservableList<Timeline.Entry> getEntries();
public boolean isReverse();
public void setReverse(boolean);
public BooleanProperty reverseProperty();
public Timeline.Mode getMode();
public void setMode(Timeline.Mode);
public ObjectProperty<Timeline.Mode> modeProperty();
```

### Timeline.Entry

```java
public Timeline.Entry(String, Node, Badge.Tone, Node, Timeline.TimestampPlacement, boolean, boolean, Color, double);
public Timeline.Entry(String, Node, Badge.Tone, Node);
public Timeline.Entry(String, Node, Badge.Tone);
public Timeline.Entry(String, String, Badge.Tone);
public Timeline.Entry withTimestampPlacement(Timeline.TimestampPlacement);
public Timeline.Entry withCentered(boolean);
public Timeline.Entry withDot(boolean, Color, double);
public String time();
public Node content();
public Badge.Tone tone();
public Node marker();
public Timeline.TimestampPlacement timestampPlacement();
public boolean centered();
public boolean hollow();
public Color markerColor();
public double markerSize();
```

### Timeline.Mode

```java
public static final Timeline.Mode START;
public static final Timeline.Mode END;
public static final Timeline.Mode ALTERNATE;
public static Timeline.Mode[] values();
public static Timeline.Mode valueOf(String);
```

### Timeline.TimestampPlacement

```java
public static final Timeline.TimestampPlacement TOP;
public static final Timeline.TimestampPlacement BOTTOM;
public static final Timeline.TimestampPlacement HIDDEN;
public static Timeline.TimestampPlacement[] values();
public static Timeline.TimestampPlacement valueOf(String);
```
