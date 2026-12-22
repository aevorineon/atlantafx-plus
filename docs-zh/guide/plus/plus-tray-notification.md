# PlusTrayNotification：桌面角落轻通知

带 JavaFX Stage 的桌面角落卡片，独立于系统托盘服务。

## 实窗预览

![JavaFX 桌面通知的绿色成功图标和关闭按钮](../assets/components/plus/plus-tray-notification.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

应用侧通知使用独立 JavaFX 窗口。适用于已完成的短提示；持久消息配关闭按钮。页面关闭时 dismiss/close，避免离开工作台后继续弹出。不要把这张实际 JavaFX 卡片误认为 Windows 或 Linux 系统通知。


## 学习步骤

1. 传入当前 Window 作为 owner。
2. 选择语义 Tone 和动画。
3. 短反馈用定时、必要反馈保留可显式关闭。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var notice = new PlusTrayNotification(owner, "存档完成", "保存了 4 份清单", PulsNotification.Tone.SUCCESS);
notice.setAnimation(PlusTrayNotification.Animation.FADE);
notice.showFor(Duration.seconds(3));
```

## 关键 API

`PlusTrayNotification`, `setAnimation`, `setAccent`, `showFor`, `showPersistent`, `setOnDismissed`, `close`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不占系统通知列表，不应把敏感商品信息写进桌面标题。适时关闭会话；平台原生气泡使用独立适配器。

## 下一步

[SystemTrayNotifications 系统托盘适配](system-tray-notifications.md) · [PulsNotification 应用内通知卡片](puls-notification.md) · [应用内、桌面与系统通知的选择](notification-recipes.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PlusTrayNotification

```java
public PlusTrayNotification(Window, String, String, PulsNotification.Tone);
public PlusTrayNotification(Window, String, String, PulsNotification.Tone, Node);
public boolean isShowing();
public ReadOnlyBooleanProperty showingProperty();
public Window getWindow();
public PlusTrayNotification.Animation getAnimation();
public void setAnimation(PlusTrayNotification.Animation);
public void setAlwaysOnTop(boolean);
public void setOnShown(Runnable);
public void setOnDismissed(Consumer<PulsNotification.CloseReason>);
public void setInset(double);
public void setAccent(Paint);
public void showPersistent();
public void showFor(Duration);
public void dismiss();
public void close();
```

### PlusTrayNotification.Animation

```java
public static final PlusTrayNotification.Animation SLIDE;
public static final PlusTrayNotification.Animation FADE;
public static final PlusTrayNotification.Animation POPUP;
public static final PlusTrayNotification.Animation NONE;
public static PlusTrayNotification.Animation[] values();
public static PlusTrayNotification.Animation valueOf(String);
```
