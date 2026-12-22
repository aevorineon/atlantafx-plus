# MessageBox：确认、提示与输入弹框

用可管理的 JavaFX overlay 承载确认、提示和输入。区分用户明确动作和因遮罩、Escape 或宿主状态结束。

## 实窗预览

![发货复核弹窗展示确认与取消](../assets/components/plus/message-box.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

把确认动作、业务提交与完成提醒明确分成三步。确认代表用户同意，不代表已持久化。处理 result() 时区分 CONFIRM、CANCEL、CLOSE，异步提交成功后再显示成功；失败应保留原有数据和可理解的提示。


## 学习步骤

1. 准备 Pane 宿主与明确的动作文字。
2. 使用会话结果判定 confirm/cancel。
3. 验证失败或未落盘时不要先报成功。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var session = MessageBox.confirm(host, "确认扣减库存？", "发货复核");
session.result().thenAccept(result -> {
    if (result.action() == MessageBox.Action.CONFIRM) {
        System.out.println("已收到确认，下一步提交数据");
    }
});
```

## 关键 API

`alert`, `confirm`, `prompt`, `show`, `Options`, `Session`, `Result`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

完成操作再显示 Message toast。用 TextFlow 构造可信富文本；不传入任意 HTML 或 Vue VNode。

## 下一步

[PulsMessageToast 九方向轻消息](puls-message-toast.md) · [Popconfirm 气泡确认](popconfirm.md) · [弹框结果、验证与关闭原因](messagebox-recipes.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### MessageBox

```java
public static MessageBox.Session show(Pane, MessageBox.Options);
public static MessageBox.Session alert(Pane, String, String);
public static MessageBox.Session alert(Pane, String, String, Consumer<MessageBox.Options>);
public static MessageBox.Session confirm(Pane, String, String);
public static MessageBox.Session confirm(Pane, String, String, Consumer<MessageBox.Options>);
public static MessageBox.Session prompt(Pane, String, String);
public static MessageBox.Session prompt(Pane, String, String, Consumer<MessageBox.Options>);
public static void closeAll(Pane);
```

### MessageBox.Action

```java
public static final MessageBox.Action CONFIRM;
public static final MessageBox.Action CANCEL;
public static final MessageBox.Action CLOSE;
public static MessageBox.Action[] values();
public static MessageBox.Action valueOf(String);
```

### MessageBox.Actions

```java
public abstract void confirm();
public abstract void cancel();
public abstract void close();
```

### MessageBox.Attempt

```java
public MessageBox.Attempt(MessageBox.Action, MessageBox.Reason, Optional<String>);
public MessageBox.Action action();
public MessageBox.Reason reason();
public Optional<String> value();
```

### MessageBox.ButtonTone

```java
public static final MessageBox.ButtonTone DEFAULT;
public static final MessageBox.ButtonTone PRIMARY;
public static final MessageBox.ButtonTone SUCCESS;
public static final MessageBox.ButtonTone WARNING;
public static final MessageBox.ButtonTone DANGER;
public static final MessageBox.ButtonTone INFO;
public static MessageBox.ButtonTone[] values();
public static MessageBox.ButtonTone valueOf(String);
```

### MessageBox.Decision

```java
public MessageBox.Decision(boolean, String);
public static MessageBox.Decision allow();
public static MessageBox.Decision reject(String);
public boolean permitted();
public String explanation();
```

### MessageBox.InputType

```java
public static final MessageBox.InputType TEXT;
public static final MessageBox.InputType PASSWORD;
public static MessageBox.InputType[] values();
public static MessageBox.InputType valueOf(String);
```

### MessageBox.Options

```java
public MessageBox.Options();
public MessageBox.Options title(String);
public MessageBox.Options text(String);
public MessageBox.Options content(Function<MessageBox.Actions, ? extends Node>);
public MessageBox.Options autofocus(boolean);
public MessageBox.Options modal(boolean);
public MessageBox.Options lockScroll(boolean);
public MessageBox.Options showClose(boolean);
public MessageBox.Options showConfirmButton(boolean);
public MessageBox.Options showCancelButton(boolean);
public MessageBox.Options showInput(boolean);
public MessageBox.Options distinguishCancelAndClose(boolean);
public MessageBox.Options closeOnClickModal(boolean);
public MessageBox.Options closeOnPressEscape(boolean);
public MessageBox.Options center(boolean);
public MessageBox.Options draggable(boolean);
public MessageBox.Options overflow(boolean);
public MessageBox.Options roundButton(boolean);
public MessageBox.Options buttonSize(MessageBox.Size);
public MessageBox.Options type(MessageBox.Tone);
public MessageBox.Options icon(Supplier<? extends Node>);
public MessageBox.Options closeIcon(Supplier<? extends Node>);
public MessageBox.Options customClass(String);
public MessageBox.Options customStyle(String);
public MessageBox.Options modalClass(String);
public MessageBox.Options confirmButtonText(String);
public MessageBox.Options cancelButtonText(String);
public MessageBox.Options confirmButtonType(MessageBox.ButtonTone);
public MessageBox.Options cancelButtonType(MessageBox.ButtonTone);
public MessageBox.Options confirmButtonClass(String);
public MessageBox.Options cancelButtonClass(String);
public MessageBox.Options confirmButtonLoadingIcon(Supplier<? extends Node>);
public MessageBox.Options cancelButtonLoadingIcon(Supplier<? extends Node>);
public MessageBox.Options inputType(MessageBox.InputType);
public MessageBox.Options inputValue(String);
public MessageBox.Options inputPlaceholder(String);
public MessageBox.Options inputPattern(Pattern);
public MessageBox.Options inputValidator(Function<String, MessageBox.Decision>);
public MessageBox.Options inputErrorMessage(String);
public MessageBox.Options beforeClose(Function<MessageBox.Attempt, ? extends CompletionStage<MessageBox.Decision>>);
public MessageBox.Options callback(Consumer<MessageBox.Result>);
```

### MessageBox.Reason

```java
public static final MessageBox.Reason CONFIRM_BUTTON;
public static final MessageBox.Reason CANCEL_BUTTON;
public static final MessageBox.Reason CLOSE_BUTTON;
public static final MessageBox.Reason BACKDROP;
public static final MessageBox.Reason ESCAPE;
public static final MessageBox.Reason CONTENT;
public static final MessageBox.Reason PROGRAMMATIC;
public static final MessageBox.Reason OWNER_REMOVED;
public static MessageBox.Reason[] values();
public static MessageBox.Reason valueOf(String);
```

### MessageBox.Result

```java
public MessageBox.Result(MessageBox.Action, MessageBox.Reason, Optional<String>);
public MessageBox.Action action();
public MessageBox.Reason reason();
public Optional<String> value();
```

### MessageBox.Session

```java
public CompletionStage<MessageBox.Result> result();
public boolean isShowing();
public void close();
```

### MessageBox.Size

```java
public static final MessageBox.Size SMALL;
public static final MessageBox.Size DEFAULT;
public static final MessageBox.Size LARGE;
public static MessageBox.Size[] values();
public static MessageBox.Size valueOf(String);
```

### MessageBox.Tone

```java
public static final MessageBox.Tone NONE;
public static final MessageBox.Tone PRIMARY;
public static final MessageBox.Tone SUCCESS;
public static final MessageBox.Tone WARNING;
public static final MessageBox.Tone INFO;
public static final MessageBox.Tone ERROR;
public static MessageBox.Tone[] values();
public static MessageBox.Tone valueOf(String);
```
