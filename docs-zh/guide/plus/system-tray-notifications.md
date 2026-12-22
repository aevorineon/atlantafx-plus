# SystemTrayNotifications：系统托盘适配

当操作系统支持时调用系统原生托盘通知，外观和显示权限不由 JavaFX 控制。

## 实窗预览

![当前实测环境的 AWT 托盘能力及窗内通知回退文案](../assets/components/plus/system-tray-notifications.png)

当前环境能力诊断，由 JavaFX 实窗记录，不是 OS 托盘通知。

## 接入与验收细节

这是本机能力检测的实窗结果，不是原生系统托盘气泡截图。系统后端为 UNSUPPORTED 或 UNAVAILABLE 时可选择应用内通知，并在退出时关闭对象；即使返回 SHOWN，也不能断言用户看到了消息。系统样式由操作系统管理。


## 学习步骤

1. 检测 isSupported。
2. 准备应用名称和内容。
3. 读取异步 State，再判断是否局部消息回退。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
if (SystemTrayNotifications.isSupported()) {
    var tray = new SystemTrayNotifications("订单工作台");
    tray.show("本地提醒", "有一条待复核记录", PulsNotification.Tone.INFO);
    // 在应用关闭时调用 tray.close()。
}
```

## 关键 API

`isSupported`, `show`, `State`, `close`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

用户通知策略、高 DPI、桌面环境和权限都可能阻止呈现。不要把调用完成当作用户实际已读，也不要混同桌面角落 Stage。

## 下一步

[PlusTrayNotification 桌面角落轻通知](plus-tray-notification.md) · [PulsNotification 应用内通知卡片](puls-notification.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### SystemTrayNotifications

```java
public SystemTrayNotifications(String);
public static boolean isSupported();
public CompletableFuture<SystemTrayNotifications.State> show(String, String, PulsNotification.Tone);
public void close();
```

### SystemTrayNotifications.State

```java
public static final SystemTrayNotifications.State SHOWN;
public static final SystemTrayNotifications.State UNSUPPORTED;
public static final SystemTrayNotifications.State UNAVAILABLE;
public static final SystemTrayNotifications.State CLOSED;
public static SystemTrayNotifications.State[] values();
public static SystemTrayNotifications.State valueOf(String);
```
