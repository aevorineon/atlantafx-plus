# PulsLoading：加载遮罩

在指定 StackPane 内显示真正的忙碌状态，可限制输入和提供取消按钮。

## 实窗预览

![加载动画和提示位于半透明遮罩中央](../assets/components/plus/puls-loading.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

只覆盖真正需要阻塞或提示的区域，并决定 lock 是否阻断交互。完成、异常与取消都应调用 close()；把业务操作放在后台，随后在 FX 线程更新状态和释放遮罩。不要用固定时长表示后台任务已完成。


## 学习步骤

1. 以实际局部或根区域为宿主。
2. 启动工作时显示遮罩。
3. 在成功、失败或取消都关闭 handle。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var mask = PulsLoading.show(host, PulsLoading.Options.defaults("正在读取订单…"));
// 此处启动异步业务，统一在 JavaFX Application Thread 调用：
mask.close();
```

## 关键 API

`show`, `Options.defaults`, `mask`, `isShowing`, `setText`, `close`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

遮罩不是后台任务本身，不接管数据锁。别阻塞 JavaFX Application Thread；多个异步流程应避免互相关闭。

## 下一步

[PulsMessageToast 九方向轻消息](puls-message-toast.md) · [局部和整窗加载的生命周期](loading-recipes.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsLoading

```java
public static PulsLoading show(StackPane, PulsLoading.Options);
public StackPane mask();
public boolean isShowing();
public void setText(String);
public void close();
```

### PulsLoading.Options

```java
public PulsLoading.Options(String, boolean, Supplier<? extends Node>, Paint, String, Runnable);
public static PulsLoading.Options defaults(String);
public String text();
public boolean lock();
public Supplier<? extends Node> spinner();
public Paint background();
public String cancelText();
public Runnable onClosed();
```
