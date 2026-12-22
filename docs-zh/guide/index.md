# AtlantaFX PLUS 中文文档

AtlantaFX PLUS 由 AtlantaFX 基础库与 PLUS 扩展组成。它们可以在同一个 JavaFX 场景配合使用：基础库提供主题和通用桌面控件，PLUS 补充表单、增强表格、反馈、图表和媒体等能力。

## 按任务开始

| 想做什么 | 从这里开始 | 完成后能做到 |
| --- | --- | --- |
| 第一次运行 | [配置开发环境](start/install.md) → [选择运行入口](start/introduction.md) | 打开 Sampler，切换主题并查看示例源码。 |
| 接入已有应用 | [接入 Maven 工程](start/dependencies.md) → [第一个窗口](start/first-app.md) | 在同一场景中使用 JavaFX 控件、AtlantaFX 主题与 PLUS 控件。 |
| 选择主题 | [主题与样式](start/themes.md) | 在 13 套主题中选择，理解语义色和局部样式。 |
| 选用组件或查 API | [原版组件](base/index.md) · [PLUS 扩展](plus/index.md) · [加载动画](spins/index.md) | 查看每种控件的运行截图、代码、配置和方法。 |
| 从业务页面开始 | [快速开发脚手架](scaffold/index.md) → [商品订单工作流](recipes/orders-workflow.md) | 了解页面间如何共享状态，再扩展成自己的应用。 |
| 找不到制品或窗口打不开 | [安装与运行故障排查](start/troubleshooting.md) · [验证改动](recipes/verify.md) | 区分环境、依赖和界面问题，并选择有效的验证方法。 |

## 两个运行入口

安装 **JDK 25** 和 Maven 后，在包含 `pom.xml` 的根目录选择一个命令：

```shell
mvn javafx:run
mvn -Porders javafx:run
```

第一条打开 Sampler，适合对照组件外观和示例代码；第二条打开订单工作台，适合观察页面组织和业务流程。首次运行可能需要下载 Maven 依赖，默认直接使用预编译 CSS，不需要 Sass。

## 如何阅读组件文档

- 知道类名时，可在站内直接搜索，例如 `PulsChart`；不知道类名时，按“表单”“气泡确认”“十字线”等用途搜索。
- 先看组件页的预览和最小示例，再查属性、事件和方法。点击文档中的图片可打开原图；[配图说明](reference/illustrations.md)标明实窗、组合用法和系统桥接的区别。
- 想复用完整页面时，可从 [MVVM 分层](scaffold/mvvm.md)、[静态 UI 工具](scaffold/ui.md)和[供应商样板](scaffold/suppliers.md)开始。工作台仅用于演示，不需要输入真实客户资料。
