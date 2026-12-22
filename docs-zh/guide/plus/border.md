# Border：边框与分隔线

给已有 Node 加实线、虚线或点线，也可用带标题的水平/垂直分隔线。

## 实窗预览

![虚线内容边框和居中标题分隔线](../assets/components/plus/border.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

卡片边框承载内容，分隔线只标记信息分组；不要用分隔线当表单提示。窄容器中长标题可能压缩线段，建议缩短标题或使用 LEADING。样式验收时同时检查背景与边框对比。


## 学习步骤

1. 用边框包裹一张卡片。
2. 在多段表单之间用 rule 插入文字分隔。
3. 把颜色与粗细放到可切换的主题规则。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var card = new Border(new Label("待核对项目"), Border.Variant.DASHED);
var separator = Border.rule(Orientation.HORIZONTAL,
    Border.Variant.SOLID, "交接记录", Border.Caption.CENTER);
```

## 关键 API

`Border(Node,Variant)`, `rule`, `stylesheet`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不要给同一个 Node 建立两个边框父级；组合多层时使用 Borders。

## 下一步

[Borders 流式边框组合](borders.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Border

```java
public Border(Node, Border.Variant);
public static String stylesheet();
public static Node rule(Orientation, Border.Variant, String, Border.Caption);
```

### Border.Caption

```java
public static final Border.Caption LEADING;
public static final Border.Caption CENTER;
public static final Border.Caption TRAILING;
public static Border.Caption[] values();
public static Border.Caption valueOf(String);
```

### Border.Variant

```java
public static final Border.Variant SOLID;
public static final Border.Variant DASHED;
public static final Border.Variant DOTTED;
public static Border.Variant[] values();
public static Border.Variant valueOf(String);
```
