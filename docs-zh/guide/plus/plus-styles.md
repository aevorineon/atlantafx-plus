# PlusStyles：PLUS 样式安装

把 PLUS 组件样式表按 Area 安装到当前 Scene 或局部 Parent，和 AtlantaFX 主题叠加。

## 实窗预览

![原生按钮、原版 ToggleSwitch 和 PLUS 徽标共用同一主题场景](../assets/components/plus/plus-styles.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

需要全局样式时在 Scene 安装；仅局部窗口使用时可给指定 Parent 安装所需 Area。保留宿主 AtlantaFX 用户代理主题，不要把 PlusStyles.install 当作换肤方法。示例中的控件确实同窗运行，组件不是通过 WebView 嵌入。


## 学习步骤

1. 先确定原版主题。
2. 按需安装 PLUS 样式。
3. 检查换肤及多窗口，不要求把主题逻辑放进每个控件。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
PlusStyles.install(scene);
```

## 关键 API

`install(Scene,Area...)`, `install(Parent,Area...)`, `stylesheet`, `stylesheets`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

重复安装应由组件识别并避免重复。场景样式与 JavaFX Agent stylesheet 分层；按实际场景控制作用范围。

## 下一步

[PlusConfig 可复用流式设置](plus-config.md) · [PlusScrollBars 滚动条样式策略](plus-scroll-bars.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PlusStyles

```java
public static String stylesheet(PlusStyles.Area);
public static List<String> stylesheets();
public static void install(Scene, PlusStyles.Area...);
public static void install(Parent, PlusStyles.Area...);
```

### PlusStyles.Area

```java
public static final PlusStyles.Area CHOICES;
public static final PlusStyles.Area TRANSFER;
public static final PlusStyles.Area FORMS;
public static final PlusStyles.Area DATA;
public static final PlusStyles.Area TABLE;
public static final PlusStyles.Area MEDIA;
public static final PlusStyles.Area LOADING;
public static PlusStyles.Area[] values();
public static PlusStyles.Area valueOf(String);
```
