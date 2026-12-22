# Popconfirm：气泡确认

锚点附近的小范围确认，适合撤回、删除、释放等局部动作。

## 实窗预览

![移除封面按钮下方的确认与取消气泡](../assets/components/plus/popconfirm.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

适合与一个按钮绑定的短问题。调用 show(anchor) 前确认按钮仍在已显示场景；离开页面 hide/dismiss，业务按钮禁用期间不重复打开。无法在短句说明影响或需输入时，改用 MessageBox。


## 学习步骤

1. 创建问题和确认行为。
2. 以当前可见按钮为锚点显示。
3. 关闭或取消时不执行数据变更。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var pop = new Popconfirm("移除此商品封面？");
pop.setPlacement(BubblePlacement.AUTO);
pop.setOnConfirm(() -> System.out.println("用户确认移除"));
anchor.setOnAction(event -> pop.show(anchor));
```

## 关键 API

`show`, `dismiss`, `setOnResult`, `setActionsFactory`, `setPlacement`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

更重要的多步或复杂输入用 MessageBox。确保确认和取消不同于气泡被自然关闭。

## 下一步

[BubblePlacement 气泡定位](bubble-placement.md) · [MessageBox 确认、提示与输入弹框](message-box.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Popconfirm

```java
public Popconfirm(String);
public void setTitle(String);
public String getTitle();
public void setConfirmText(String);
public void setCancelText(String);
public void setConfirmTone(Popconfirm.ButtonTone);
public void setCancelTone(Popconfirm.ButtonTone);
public void setIconColor(Color);
public void setIcon(Node);
public void setHideIcon(boolean);
public boolean isHideIcon();
public void setWidth(double);
public double getWidth();
public void setActionsFactory(Function<Popconfirm.Actions, Node>);
public boolean show(Node);
public boolean isShowing();
public void dismiss();
public void hide();
public void setOnResult(Consumer<Popconfirm.Result>);
public void setOnConfirm(Runnable);
public void setOnCancel(Runnable);
public void setPlacement(BubblePlacement);
```

### Popconfirm.Actions

```java
public Popconfirm.Actions(Runnable, Runnable);
public Runnable confirm();
public Runnable cancel();
```

### Popconfirm.ButtonTone

```java
public static final Popconfirm.ButtonTone DEFAULT;
public static final Popconfirm.ButtonTone PRIMARY;
public static final Popconfirm.ButtonTone SUCCESS;
public static final Popconfirm.ButtonTone WARNING;
public static final Popconfirm.ButtonTone DANGER;
public static final Popconfirm.ButtonTone TEXT;
public static Popconfirm.ButtonTone[] values();
public static Popconfirm.ButtonTone valueOf(String);
```

### Popconfirm.Result

```java
public static final Popconfirm.Result CONFIRMED;
public static final Popconfirm.Result CANCELLED;
public static final Popconfirm.Result DISMISSED;
public static Popconfirm.Result[] values();
public static Popconfirm.Result valueOf(String);
```
