# Borders：流式边框组合

在视觉层组合描边、留白和标题，不修改被包裹组件的子节点。

## 实窗预览

![流式组装产生带标题的库存风险虚线框](../assets/components/plus/borders.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

lineBorder() 或 emptyBorder() 末尾的 build() 会回到外层组合器；最后一次 build() 才返回可放入布局的节点。从内到外组合时，先添加内容内边距，再决定线宽和圆角，避免多层边距挤压窄屏。


## 学习步骤

1. 声明要包裹的 Node。
2. 选择描边与留白的配置顺序。
3. 只把最终的返回节点放入布局。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var wrapper = Borders.wrap(new Label("库存风险"))
    .lineBorder().style(Border.Variant.DASHED).padding(12).build()
    .build();
```

## 关键 API

`wrap`, `Builder`, `LineBuilder`, `SpaceBuilder`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

Builder 的嵌套顺序决定内外层。主题优先用查找色，业务代码只传有意义的语义。

## 下一步

[Border 边框与分隔线](border.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Borders

```java
public static Borders.Builder wrap(Node);
```

### Borders.Builder

```java
public Borders.LineBuilder lineBorder();
public Borders.SpaceBuilder emptyBorder();
public Node build();
```

### Borders.LineBuilder

```java
public Borders.LineBuilder style(Border.Variant);
public Borders.LineBuilder color(Color);
public Borders.LineBuilder width(double);
public Borders.LineBuilder width(Insets);
public Borders.LineBuilder radius(double);
public Borders.LineBuilder padding(double);
public Borders.LineBuilder padding(Insets);
public Borders.LineBuilder title(String);
public Borders.Builder build();
```

### Borders.SpaceBuilder

```java
public Borders.SpaceBuilder padding(double);
public Borders.SpaceBuilder padding(Insets);
public Borders.Builder build();
```
