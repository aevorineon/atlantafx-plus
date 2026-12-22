# 应用内、桌面与系统通知的选择

根据提醒是否应留在工作区或出现在桌面角落选择不同通知通道。

这三种机制独立，互不接管：

- `PulsNotification.install(StackPane)`：在选定的 JavaFX 宿主内按四角显示，默认 4500 ms，零时长表示常驻；支持五种类型、堆叠、动态偏移、隐藏关闭按钮、自定义正文/图标、点击与关闭回调、剩余时间和悬停暂停。返回的句柄可关闭单条；`closeAll()` 关闭当前通知；`close()` 卸载通知层。
- `PlusTrayNotification`：独立、可指定 Owner 的 JavaFX 桌面角落窗口，使用当前显示器可用区，不依赖系统托盘。可滑入、淡入、弹出或无动画，支持常驻或定时、Esc/关闭按钮及释放。取法于 [PlusHaze/TrayNotification](https://github.com/PlusHaze/TrayNotification)，是独立实现，未引入该项目代码/二进制。
- `SystemTrayNotifications`：可选 Java AWT 系统托盘。它只管理自己注册的托盘图标；`show(...)` 异步返回系统是否接受请求，系统可受通知设置或桌面环境限制。示例在不支持时使用桌面 JavaFX 窗口，不把后者称作系统通知。应用结束或示例离开时应 `close()`。

应用内示例对照 [Element Plus Notification](https://element-plus.org/zh-CN/component/notification) 的八组示例。原 HTML 示例改用受控 JavaFX TextFlow；不解析不受信任的 HTML，不引入浏览器 DOM、Vue VNode，也不是通知中心存档。多屏与 Windows/macOS 的系统托盘外观、提示权限及实际弹出由运行系统决定。


## 实窗预览

![本窗内通知卡片的右上角布局](../assets/components/plus/puls-notification.png)

Linux JavaFX 27、Primer Light 实窗配图。相比系统托盘，这条路径完全受宿主控制，关闭语义和过期时机能用程序验证。


## 桌面布局与结果反馈

桌面角落通知保留 [PlusHaze 原实现](https://github.com/PlusHaze/TrayNotification) 的独立窗口和入场动画，视觉借鉴 [Fluent 2 的轻量 Toast](https://fluent2.microsoft.design/components/web/react/core/toast/usage)：中性色卡、克制的阴影、单个视觉状态图标与清晰正文。移除旧版左侧 32px 全高色条，只在 36px 圆形徽标内使用强调色；标题和正文不会被自定义图标压缩。普通屏幕卡片宽约 392 个逻辑像素，文字可自动换行并增加高度。`setAccent(Paint)` 仅修改徽标浅底（传入 `null` 恢复语义色），不影响独立的状态图形或操作系统原生通知。应用内通知继续使用五种矢量语义图标，自定义 Node 图标不受语义画法限制。

MessageBox 示例的有效确认、提交、取消和关闭后，使用测例所处窗口上方的 `PulsMessageToast` 显示结果，并保留示例内反馈文本。输入校验失败时保留输入框，不会误报提交成功。参照 [Element Plus MessageBox](https://element-plus.org/zh-CN/component/message-box) 完成操作后调用 Message 的模式。


## Primary 与 Info 状态

`PulsNotification.Tone.PRIMARY`、`PlusTrayNotification` 的 `PRIMARY`、
`PulsMessageToast.Tone.PRIMARY` 和 `MessageBox.Tone.PRIMARY` 用蓝色信息标记。
`INFO` 使用相同的信息符号和中性灰。不会把任一颜色延伸成左侧或顶部条带。
五种桌面通知可以在 Sampler 的 Tray Notification 页面逐一显示；系统原生托盘
仍由操作系统决定视觉样式。反馈页的 Puls 九方向示例保留，新增的 AtlantaFX
原版九方向示例使用真实 `atlantafx.base.controls.Message`，独立计时和关闭。

参考：[Element Plus 通知](https://element-plus.org/zh-CN/component/notification)、
[Element Plus 2.14.9 的状态图标映射](https://github.com/element-plus/element-plus/blob/2.14.9/packages/utils/vue/icon.ts#L34-L40)。

## 继续阅读

[PLUS 组件总览](index.md)
