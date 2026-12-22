# Rate：评分

显示或输入有限范围评分，可选半级、图形和只读。

## 组件实跑展示

![本次评价显示三星半，上次显示禁用的四星回访记录。](../assets/components/plus/rate.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 创建明确最大分值。
2. 决定是否允许半星和重置。
3. 通过 valueProperty 读取评分并保存所需上下文。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var score = new Rate(5);
score.setAllowHalf(true);
score.setValue(3.5);
score.setAccessibleText("回访评分，满分五分");
```

## 关键 API

`Rate(int)`, `setAllowHalf`, `setReadOnly`, `setClearable`, `valueProperty`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不同满分的评分不能直接平均；无评分和零分可能是不同业务状态。保留键盘操作。

## 下一步

[PulsForm 验证表单](puls-form.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

先确定总星数与是否允许半星；列表中的历史评分禁用输入，编辑中的值可绑定业务属性。不要把颜色当成唯一分值，页面同时显示数值与满分。事件数据提交前要校验范围，不从图标数反推实际存储值。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Rate

```java
public Rate();
public Rate(int);
public int getMaximum();
public final DoubleProperty valueProperty();
public final double getValue();
public final void setValue(double);
public final BooleanProperty allowHalfProperty();
public final boolean isAllowHalf();
public final void setAllowHalf(boolean);
public final BooleanProperty readOnlyProperty();
public final boolean isReadOnly();
public final void setReadOnly(boolean);
public final BooleanProperty clearableProperty();
public final boolean isClearable();
public final void setClearable(boolean);
public final ObjectProperty<Rate.Shape> glyphShapeProperty();
public final Rate.Shape getGlyphShape();
public final void setGlyphShape(Rate.Shape);
public final DoubleProperty glyphSizeProperty();
public final double getGlyphSize();
public final void setGlyphSize(double);
public final ObjectProperty<IntFunction<Node>> glyphFactoryProperty();
public final IntFunction<Node> getGlyphFactory();
public final void setGlyphFactory(IntFunction<Node>);
public Object queryAccessibleAttribute(AccessibleAttribute, Object...);
public void executeAccessibleAction(AccessibleAction, Object...);
```

### Rate.Shape

```java
public static final Rate.Shape STAR;
public static final Rate.Shape HEART;
public static final Rate.Shape DIAMOND;
public static final Rate.Shape CIRCLE;
public static final Rate.Shape LIKE;
public static Rate.Shape[] values();
public static Rate.Shape valueOf(String);
```
