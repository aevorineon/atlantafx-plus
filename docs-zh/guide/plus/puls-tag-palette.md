# PulsTagPalette：标签配色模型

保存标签的背景色、前景色和边框色；也可基于文字确定稳定的自动配色。

## 组件实跑展示

![补货、常售、质检、华东仓四个标签经自动调色板显示在真实标签栏。](../assets/components/plus/puls-tag-palette.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 选择主题默认或局部色板。
2. 若交给自动色，检查跨主题对比度。
3. 业务分类还需要借文字或图标表达。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var tags = new PulsInputTag();
tags.setTagPalette(PulsTagPalette::automatic);
```

## 关键 API

`on`, `automatic`, `contrast`, `PulsTagPalette`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不要用颜色唯一表示标签含义；自选颜色应验证实际背景和正文对比。

## 下一步

[PulsInputTag 标签输入](puls-input-tag.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

这是外观辅助类型，不单独创建控件。对业务有要求的标签可配置稳定映射；无需维护映射时调用 `automatic`。不要只用颜色传达补货或禁止等状态：示例保留文字，视觉语义需要独立的提示或访问说明。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsTagPalette

```java
public PulsTagPalette(Color, Color, Color);
public static PulsTagPalette on(Color, Color);
public static PulsTagPalette automatic(String);
public static double contrast(Color, Color);
public final String toString();
public final int hashCode();
public final boolean equals(Object);
public Color background();
public Color foreground();
public Color border();
```
