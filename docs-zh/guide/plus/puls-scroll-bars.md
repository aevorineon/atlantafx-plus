# PulsScrollBars：滚动条样式策略

按场景、控件族或单个控件配置滚动条可见策略、宽度和外观。

## 实窗预览

![同屏对照常显、悬停或焦点、隐藏但仍可滚动的三个列表](../assets/components/plus/puls-scroll-bars.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

从场景默认开始，再按控件族覆写，有例外时才调用 setLocal。HIDDEN 不改变皮肤的滚动范围，建议保留可以通过 Tab 进入或用滚轮的方式。悬停不可见时，键盘用户要考虑 HOVER_OR_FOCUS 的发现性。


## 学习步骤

1. 先决定场景默认策略。
2. 设置某族覆盖或某一实例例外。
3. 确认窄布局下鼠标滚轮和键盘仍可操作。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var scrollbars = PulsScrollBars.install(scene);
scrollbars.set(PulsScrollBars.Family.TABLE_VIEW,
    new PulsScrollBars.Options(PulsScrollBars.Visibility.HOVER_OR_FOCUS,
        PulsScrollBars.Style.MINIMAL));
```

## 关键 API

`install`, `Scope.setDefault`, `Scope.set`, `setLocal`, `clearLocal`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

隐藏滚动条不会关闭原生滚动；Hover 保留焦点提示。Scope 与当前 Scene 绑定，关闭后可重新安装。

## 下一步

[PulsStyles PLUS 样式安装](puls-styles.md) · [场景和单个控件滚动案例](scrollbar-recipes.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsScrollBars

```java
public static PulsScrollBars.Scope install(Scene);
public static void setLocal(Control, PulsScrollBars.Options);
public static void clearLocal(Control);
```

### PulsScrollBars.Family

```java
public static final PulsScrollBars.Family SCROLL_PANE;
public static final PulsScrollBars.Family TEXT_AREA;
public static final PulsScrollBars.Family LIST_VIEW;
public static final PulsScrollBars.Family TREE_VIEW;
public static final PulsScrollBars.Family TABLE_VIEW;
public static final PulsScrollBars.Family TREE_TABLE_VIEW;
public static final PulsScrollBars.Family SCROLL_BAR;
public static PulsScrollBars.Family[] values();
public static PulsScrollBars.Family valueOf(String);
```

### PulsScrollBars.Options

```java
public static final PulsScrollBars.Options THEME;
public PulsScrollBars.Options(PulsScrollBars.Visibility, PulsScrollBars.Style);
public PulsScrollBars.Visibility visibility();
public PulsScrollBars.Style style();
```

### PulsScrollBars.Scope

```java
public PulsScrollBars.Scope setDefault(PulsScrollBars.Options);
public PulsScrollBars.Options getDefault();
public PulsScrollBars.Scope set(PulsScrollBars.Family, PulsScrollBars.Options);
public PulsScrollBars.Options get(PulsScrollBars.Family);
public PulsScrollBars.Scope clear(PulsScrollBars.Family);
public void close();
```

### PulsScrollBars.Style

```java
public static final PulsScrollBars.Style THEME;
public static final PulsScrollBars.Style MINIMAL;
public static final PulsScrollBars.Style COMFORTABLE;
public static PulsScrollBars.Style[] values();
public static PulsScrollBars.Style valueOf(String);
```

### PulsScrollBars.Visibility

```java
public static final PulsScrollBars.Visibility THEME;
public static final PulsScrollBars.Visibility ALWAYS;
public static final PulsScrollBars.Visibility HOVER;
public static final PulsScrollBars.Visibility HOVER_OR_FOCUS;
public static final PulsScrollBars.Visibility HIDDEN;
public static PulsScrollBars.Visibility[] values();
public static PulsScrollBars.Visibility valueOf(String);
```
