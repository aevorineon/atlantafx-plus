# PlusNotification：应用内通知卡片

在宿主的四角叠放通知，可定时、进度指示、关闭、跟踪关闭原因。

## 实窗预览

![订单窗口右上角展示持久的成功通知卡片](../assets/components/plus/plus-notification.png)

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
var notifications = PlusNotification.install(host);
notifications.show("更新完成", "已重新读取本地工作区");
```

## 关键 API

`install`, `show`, `Options`, `Handle`, `activeCountProperty`, `updateOffsets`, `closeAll`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不要在后台线程直接操作。成功卡片应表示真实成功；错误应保留重试上下文。系统桌面提醒单独使用 PlusTrayNotification 或 OS API。

## 下一步

[PlusMessageToast 九方向轻消息](plus-message-toast.md) · [PlusTrayNotification 桌面角落轻通知](plus-tray-notification.md) · [应用内、桌面与系统通知的选择](notification-recipes.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PlusNotification

```java
public static PlusNotification install(StackPane);
public static String stylesheet();
public PlusNotification.Handle show(String, String);
public PlusNotification.Handle show(PlusNotification.Options);
public int getActiveCount();
public ReadOnlyIntegerProperty activeCountProperty();
public void updateOffsets(PlusNotification.Position, double);
public void closeAll();
public void close();
```

### PlusNotification.CloseReason

```java
public static final PlusNotification.CloseReason USER;
public static final PlusNotification.CloseReason TIMEOUT;
public static final PlusNotification.CloseReason PROGRAMMATIC;
public static final PlusNotification.CloseReason HOST_REMOVED;
public static PlusNotification.CloseReason[] values();
public static PlusNotification.CloseReason valueOf(String);
```

### PlusNotification.Handle

```java
public boolean isShowing();
public ReadOnlyBooleanProperty showingProperty();
public PlusNotification.Options getOptions();
public void close();
```

### PlusNotification.Options

```java
public PlusNotification.Options(String, String, PlusNotification.Tone, PlusNotification.Position, Duration, double, boolean, Node, Node, String, Runnable, Consumer<PlusNotification.CloseReason>, boolean);
public PlusNotification.Options(String, String, PlusNotification.Tone, PlusNotification.Position, Duration);
public PlusNotification.Options(String, String);
public String title();
public String message();
public PlusNotification.Tone tone();
public PlusNotification.Position position();
public Duration duration();
public double offset();
public boolean showClose();
public Node content();
public Node icon();
public String styleClass();
public Runnable onClick();
public Consumer<PlusNotification.CloseReason> onClose();
public boolean showProgress();
```

### PlusNotification.Position

```java
public static final PlusNotification.Position TOP_LEFT;
public static final PlusNotification.Position TOP_RIGHT;
public static final PlusNotification.Position BOTTOM_LEFT;
public static final PlusNotification.Position BOTTOM_RIGHT;
public static PlusNotification.Position[] values();
public static PlusNotification.Position valueOf(String);
```

### PlusNotification.Tone

```java
public static final PlusNotification.Tone PRIMARY;
public static final PlusNotification.Tone SUCCESS;
public static final PlusNotification.Tone WARNING;
public static final PlusNotification.Tone INFO;
public static final PlusNotification.Tone ERROR;
public static PlusNotification.Tone[] values();
public static PlusNotification.Tone valueOf(String);
```
