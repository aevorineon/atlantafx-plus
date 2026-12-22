# 局部和整窗加载的生命周期

以任务真实提交/退出为边界管理临时遮罩，不让其长期夺取键盘焦点。

参考 [Element Plus Loading](https://element-plus.org/zh-CN/component/loading.html) 的局部遮罩、整窗服务、加载文字、指示图形、背景定制及句柄关闭。Plus 提供 JavaFX 原生 API，不依赖 WebView、DOM、Vue 指令或 SVG 字符串注入。

```java
// 目标须是挂在当前场景中的 StackPane，调用须在 JavaFX 应用线程。
var loading = PlusLoading.show(tableHost, PlusLoading.Options.defaults("正在读取数据"));
// 在 Task 的成功、失败或取消回调中：
loading.close();
```

- 局部：给数据面板外包一个 `StackPane`。外层导航不被遮罩。
- 整窗：以覆盖原窗口全部场景内容的 `StackPane` 为宿主。不会创建新的 Stage、进入操作系统全屏或遮挡窗口系统边框。嵌套对话框、弹出窗口和应用自行注册的全局快捷键不在目标子树内，调用方应管理其生命周期。
- `lock=true` 时拦截目标的输入和遮罩上的滚动，关闭会归还焦点（如果原节点仍在场景）。不会重设目标的禁用、滚动以及其他绑定属性；`lock=false` 允许背景继续交互。
- `Options` 接收原生指示节点工厂和 `Paint`；默认是不确定进度的 `ProgressIndicator` 和主题遮罩。取消文字为空时仅由调用方关闭；设置时显示按钮，Esc 同样关闭。可传入关闭回调取消后台任务与更新状态。
- 同一宿主的重复请求返回同一个实例。句柄可以更新文本；关闭、重复关闭、宿主脱离场景均不留下旧遮罩。调用者应在本地任务自动结束时显式调用 `close()`，并避免将耗时操作阻塞在 JavaFX 线程。

在 Sampler **Plus → Basic & Feedback → Feedback Gallery** 中检查两个示例。局部例通过可切换选项比较默认样式和原生自定义提示、旋转指示、蓝调背景，等待时仍保留旧数据，取消不改数据，下一次成功才替换记录。全窗口例使用主题遮罩和默认指示，展示正文、顶部及导航统一被覆盖。

## 实窗预览

![局部加载遮罩的提示和动画](../assets/components/plus/plus-loading.png)

Linux JavaFX 27、Primer Light 实窗配图。在短成功、后台失败、主动取消三条路径上逐一验证遮罩清理。


## 继续阅读

[PLUS 组件总览](index.md)
