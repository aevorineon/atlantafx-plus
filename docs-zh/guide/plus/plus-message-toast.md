# PlusMessageToast：九方向轻消息

在当前应用窗口的九个位置展示短反馈，每个位置同一时间只保留一条。

## 实窗预览

![同一窗口顶部中间的成功消息与右下角的待复核信息](../assets/components/plus/plus-message-toast.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

九方位相对于宿主应用窗口。将 show 的 anchor 附着到活跃窗口，在重复操作时复用位置而不是强制堆满屏。短文本不用承载需要键盘操作的决策；将错误详情或确认场景放到弹框或标注明确的通知卡片。


## 学习步骤

1. 确保传入 Node 属于已经打开的窗口。
2. 选择 Tone 和 Position。
3. 用有限 Duration 控制消失并在需要时关闭 Handle。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
PlusMessageToast.show(anchor, "已保存", PlusMessageToast.Tone.SUCCESS,
    PlusMessageToast.Position.TOP_CENTER, Duration.seconds(2));
```

## 关键 API

`show`, `Tone`, `Position`, `Handle`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

定位相对窗口而非屏幕。九方向保留 PLUS 示例和另一个原版 AtlantaFX Message 示例；两者都不是通知中心。

## 下一步

[MessageBox 确认、提示与输入弹框](message-box.md) · [PlusNotification 应用内通知卡片](plus-notification.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PlusMessageToast

```java
public static PlusMessageToast.Handle show(Node, String, PlusMessageToast.Tone, PlusMessageToast.Position, Duration);
```

### PlusMessageToast.Handle

```java
public boolean isShowing();
public void close();
```

### PlusMessageToast.Position

```java
public static final PlusMessageToast.Position TOP_LEFT;
public static final PlusMessageToast.Position TOP_CENTER;
public static final PlusMessageToast.Position TOP_RIGHT;
public static final PlusMessageToast.Position CENTER_LEFT;
public static final PlusMessageToast.Position CENTER;
public static final PlusMessageToast.Position CENTER_RIGHT;
public static final PlusMessageToast.Position BOTTOM_LEFT;
public static final PlusMessageToast.Position BOTTOM_CENTER;
public static final PlusMessageToast.Position BOTTOM_RIGHT;
public static PlusMessageToast.Position[] values();
public static PlusMessageToast.Position valueOf(String);
```

### PlusMessageToast.Tone

```java
public static final PlusMessageToast.Tone INFO;
public static final PlusMessageToast.Tone SUCCESS;
public static final PlusMessageToast.Tone WARNING;
public static final PlusMessageToast.Tone DANGER;
public static final PlusMessageToast.Tone PRIMARY;
public static PlusMessageToast.Tone[] values();
public static PlusMessageToast.Tone valueOf(String);
```
