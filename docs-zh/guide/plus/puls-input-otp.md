# PulsInputOtp：分格输入

固定格数的短码输入，支持粘贴、长度校验、遮蔽和键盘焦点移动。

## 组件实跑展示

![四格已输入 2048，长尺寸控件用分隔符把两组数字隔开。](../assets/components/plus/puls-input-otp.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 先确定长度和允许字符。
2. 设置录入完成回调。
3. 以字符串读取以保留开头的零。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var code = new PulsInputOtp(4);
code.setOnComplete(value -> System.out.println("收到 " + value.length() + " 格"));
```

## 关键 API

`setLength`, `setCode`, `codeProperty`, `completeProperty`, `setOnComplete`, `clear`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

这是外观和录入组件，不生成或传送验证码。演示用于比对商品标签末位，不作为认证。勿记录真实验证码。

## 下一步

[PulsForm 验证表单](puls-form.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

配置四格后可以用 `codeProperty()` 绑定读值，完成回调只说明输入已填满，不代表验证码已经验证。需要约束字符时使用 `setValidator`；掩码仅改变本地显示，不应打印或存储生产环境的一次性密码。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsInputOtp

```java
public PulsInputOtp();
public PulsInputOtp(int);
public int getLength();
public void setLength(int);
public String getCode();
public ReadOnlyStringProperty codeProperty();
public boolean isComplete();
public ReadOnlyBooleanProperty completeProperty();
public void setOnComplete(Consumer<String>);
public void setOnGroupFocus(Runnable);
public void setOnGroupBlur(Runnable);
public void setOnChange(Consumer<String>);
public boolean isGroupFocused();
public ReadOnlyBooleanProperty groupFocusedProperty();
public void focus();
public void blur();
public TextField getCell(int);
public List<TextField> getCells();
public void setValidator(BiPredicate<String, Integer>);
public void setMasked(boolean);
public void setReadOnly(boolean);
public void setSeparator(Supplier<Node>);
public void setIndexedSeparator(IntFunction<Node>);
public void setVariant(PulsInputOtp.Variant);
public void setSize(PulsInputOtp.Size);
public void setCode(String);
public void clear();
```

### PulsInputOtp.Size

```java
public static final PulsInputOtp.Size SMALL;
public static final PulsInputOtp.Size REGULAR;
public static final PulsInputOtp.Size LARGE;
public static PulsInputOtp.Size[] values();
public static PulsInputOtp.Size valueOf(String);
```

### PulsInputOtp.Variant

```java
public static final PulsInputOtp.Variant OUTLINED;
public static final PulsInputOtp.Variant FILLED;
public static final PulsInputOtp.Variant UNDERLINED;
public static PulsInputOtp.Variant[] values();
public static PulsInputOtp.Variant valueOf(String);
```
