# PulsNotification：应用内通知卡片

在宿主的四角叠放通知，可定时、进度指示、关闭、跟踪关闭原因。

## 实窗预览

![订单窗口右上角展示持久的成功通知卡片](../assets/components/plus/puls-notification.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

先对一个 StackPane 安装一次管理器，再选方位、时长和语义。Duration.ZERO 由用户或程序关闭，动态消息关注 close reason。在卡片内使用无需推断含义的文字，实时队列较大时聚合而不是逐条提示。


## 学习步骤

1. 在同一 StackPane 安装服务。
2. 按不同业务事件发布 Options。
3. 在销毁宿主时释放服务或关闭通知。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var notifications = PulsNotification.install(host);
notifications.show("更新完成", "已重新读取本地工作区");
```

## 关键 API

`install`, `show`, `Options`, `Handle`, `activeCountProperty`, `updateOffsets`, `closeAll`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不要在后台线程直接操作。成功卡片应表示真实成功；错误应保留重试上下文。系统桌面提醒单独使用 PlusTrayNotification 或 OS API。

## 下一步

[PulsMessageToast 九方向轻消息](puls-message-toast.md) · [PlusTrayNotification 桌面角落轻通知](plus-tray-notification.md) · [应用内、桌面与系统通知的选择](notification-recipes.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsNotification

```java
public static PulsNotification install(StackPane);
public static String stylesheet();
public PulsNotification.Handle show(String, String);
public PulsNotification.Handle show(PulsNotification.Options);
public int getActiveCount();
public ReadOnlyIntegerProperty activeCountProperty();
public void updateOffsets(PulsNotification.Position, double);
public void closeAll();
public void close();
```

### PulsNotification.CloseReason

```java
public static final PulsNotification.CloseReason USER;
public static final PulsNotification.CloseReason TIMEOUT;
public static final PulsNotification.CloseReason PROGRAMMATIC;
public static final PulsNotification.CloseReason HOST_REMOVED;
public static PulsNotification.CloseReason[] values();
public static PulsNotification.CloseReason valueOf(String);
```

### PulsNotification.Handle

```java
public boolean isShowing();
public ReadOnlyBooleanProperty showingProperty();
public PulsNotification.Options getOptions();
public void close();
```

### PulsNotification.Options

```java
public PulsNotification.Options(String, String, PulsNotification.Tone, PulsNotification.Position, Duration, double, boolean, Node, Node, String, Runnable, Consumer<PulsNotification.CloseReason>, boolean);
public PulsNotification.Options(String, String, PulsNotification.Tone, PulsNotification.Position, Duration);
public PulsNotification.Options(String, String);
public String title();
public String message();
public PulsNotification.Tone tone();
public PulsNotification.Position position();
public Duration duration();
public double offset();
public boolean showClose();
public Node content();
public Node icon();
public String styleClass();
public Runnable onClick();
public Consumer<PulsNotification.CloseReason> onClose();
public boolean showProgress();
```

### PulsNotification.Position

```java
public static final PulsNotification.Position TOP_LEFT;
public static final PulsNotification.Position TOP_RIGHT;
public static final PulsNotification.Position BOTTOM_LEFT;
public static final PulsNotification.Position BOTTOM_RIGHT;
public static PulsNotification.Position[] values();
public static PulsNotification.Position valueOf(String);
```

### PulsNotification.Tone

```java
public static final PulsNotification.Tone PRIMARY;
public static final PulsNotification.Tone SUCCESS;
public static final PulsNotification.Tone WARNING;
public static final PulsNotification.Tone INFO;
public static final PulsNotification.Tone ERROR;
public static PulsNotification.Tone[] values();
public static PulsNotification.Tone valueOf(String);
```
