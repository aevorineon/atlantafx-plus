# PulsCloseButton：关闭按钮规范

创建或装饰统一的图标关闭按钮，支持键盘焦点和无障碍名称。

## 实窗预览

![商品详情标题右侧为可访问的统一关闭按钮](../assets/components/plus/puls-close-button.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

create 只生成通用关闭控件，不猜测业务关闭行为。配置无障碍名称后再绑定动作；若有未保存内容，按实际场景执行确认并恢复焦点。按钮只负责反馈与输入，不应替应用保存或丢弃数据。


## 学习步骤

1. 传入明确的可访问名称。
2. 设置与窗口/图层生命周期对应的关闭动作。
3. 确保 Tab 可达。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var close = PulsCloseButton.create("关闭商品详情");
close.setOnAction(event -> System.out.println("关闭当前层"));
```

## 关键 API

`create`, `style`, `stylesheet`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

此帮助类仅提供样式和图标，不拥有窗口或业务状态。关闭前是否需要确认由应用负责。

## 下一步

[MessageBox 确认、提示与输入弹框](message-box.md) · [PlusTrayNotification 桌面角落轻通知](plus-tray-notification.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsCloseButton

```java
public static Button create(String);
public static <T extends ButtonBase> T style(T);
public static String stylesheet();
```
