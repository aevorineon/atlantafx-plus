# 弹框结果、验证与关闭原因

先决定关闭或取消的含义，再绑定异步驱动的验证及提交反馈。

`MessageBox` 是在现有 JavaFX 场景中显示的轻量提示、确认与输入弹框。所有操作及回调在 JavaFX 应用线程运行。宿主是已接入场景的 `AnchorPane` 或 `StackPane`；传它而不是创建新的原生窗口。自定义正文使用新的 JavaFX 节点，随宿主使用主题和应用服务。

```java
MessageBox.prompt(root, "报告邮箱", "提交内容", options -> options
    .inputPlaceholder("name@example.com")
    .inputPattern(Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
    .inputErrorMessage("请输入有效的邮箱地址。")
    .distinguishCancelAndClose(true))
    .result().thenAccept(result -> {
        if (result.action() == MessageBox.Action.CONFIRM)
            emailLabel.setText(result.value().orElseThrow());
    });
```

| 上游语义 | JavaFX 实现 |
| --- | --- |
| alert / confirm / prompt / 构造方法 | `MessageBox.alert/confirm/prompt/show`。alert 默认禁用 Esc／遮罩关闭，confirm 默认显示取消，prompt 再显示输入。 |
| type / icon / closeIcon | `Options.type/icon/closeIcon`；供应器每次提供新的原生 Node。 |
| message / VNode / action handlers | `text(String)` 或 `content(Function<Actions,Node>)`；自定义节点调用 confirm/cancel/close，走同一校验与关闭流程。属性绑定替代 Vue 响应式节点。 |
| callback / Promise | 可用 `Options.callback` 或 `Session.result()`，二者可同时订阅。取消不是异常；返回 `Result(Action,Reason,Optional<String>)`，仅确认提供输入；原始关闭原因始终保留。默认把关闭归为取消，`distinguishCancelAndClose(true)` 则分开。 |
| beforeClose / loading icon | 返回 `CompletionStage<Decision>`。等待期间锁定重复操作；`reject(说明)` 保持弹框并反馈，异常保持弹框并提示重试。异步完成可来自后台线程。 |
| inputPattern / inputValidator / inputErrorMessage | Java Pattern 查找语义；业务校验返回 `Decision`，失败信息显示在输入处。支持文本、密码两种输入控件，非确认结果不携带旧输入。 |
| autofocus / showClose / modal / lockScroll | 原生焦点、Tab 导航与宿主范围内的遮罩；用户可配置 Esc、遮罩和关闭图标。关闭后还原原控件焦点。 |
| style / 按钮 / 拖动 | 样式类／JavaFX 行内 CSS、颜色类型、按钮显隐与文字、加载图标、尺寸和圆角；默认限宿主边界，显式允许越界。 |
| close / appendTo / Vue context | `Session.close()` 请求关闭并经过守卫；`MessageBox.closeAll(owner)` 强制结束指定宿主弹框；显式 JavaFX 宿主代替 DOM 选择器，业务上下文由 Java 对象注入。 |

不执行任意 HTML，不启用 WebView；富文本用 `TextFlow`，用户内容只作为文本。无浏览器 URL hash、Vue 安装入口或 HTML 字段类型。JavaFX 主题类和大小不等于 DOM 的 CSS API。原生实现参考 [Element Plus MessageBox 文档](https://element-plus.org/zh-CN/component/message-box) 和 [MIT 上游组件](https://github.com/element-plus/element-plus/tree/ebb4e4e2e12be6dc75c6c5d1b6865df94310b743/packages/components/message-box)，未复制 Vue、TypeScript 或网页样式源码。

## 实窗预览

![实际发货确认框的确认与取消按钮](../assets/components/plus/message-box.png)

Linux JavaFX 27、Primer Light 实窗配图。实际流程不仅测试确认，也在 Escape、取消和数据校验失败下验证计划不被写入。


## 确认反馈与主题

Sampler 的确认操作完成后使用 `PulsMessageToast` 显示结果，可用 `Position` 放在当前宿主窗口的九个位置。同位置新消息替代旧消息；非确认操作不应发出成功提示。短消息和确认结果使用统一的 1 px 中性边框，成功、提醒、警告和错误由状态图标区分。消息会继续跟随宿主窗口的主题，未启用 AtlantaFX 时使用独立的中性配色；输入校验错误则以语义文字呈现，不使用贯穿卡片的彩色边。

## 继续阅读

[PLUS 组件总览](index.md)
