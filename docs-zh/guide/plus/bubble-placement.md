# BubblePlacement：气泡定位

给 Popconfirm 和 Tour 选择相对于锚点的气泡方向。

## 实窗预览

![归档按钮上方、右侧对齐的气泡确认](../assets/components/plus/bubble-placement.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

截图使用 ABOVE_END。实际页面要把锚点滚到视口内并等待布局完成；在窗口边缘用 AUTO 做安全回退。枚举表达首选相对位置，不等同于绝对屏幕坐标。


## 学习步骤

1. 小屏先选自动定位。
2. 固定设计时选择明确方向。
3. 实际窗口验证靠近边界的回退表现。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var confirm = new Popconfirm("归档选中的记录？");
confirm.setPlacement(BubblePlacement.AUTO);
```

## 关键 API

`AUTO`, `各种方位枚举`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

定位不是全屏屏幕坐标，组件可根据可用空间改变实际方向。

## 下一步

[Popconfirm 气泡确认](popconfirm.md) · [Tour 界面引导](tour.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### BubblePlacement

```java
public static final BubblePlacement AUTO;
public static final BubblePlacement ABOVE;
public static final BubblePlacement BELOW;
public static final BubblePlacement ABOVE_START;
public static final BubblePlacement ABOVE_END;
public static final BubblePlacement BELOW_START;
public static final BubblePlacement BELOW_END;
public static final BubblePlacement LEFT;
public static final BubblePlacement LEFT_START;
public static final BubblePlacement LEFT_END;
public static final BubblePlacement RIGHT;
public static final BubblePlacement RIGHT_START;
public static final BubblePlacement RIGHT_END;
public static BubblePlacement[] values();
public static BubblePlacement valueOf(String);
```
