# AtlantaFX PLUS 是什么

AtlantaFX PLUS 把 AtlantaFX 原版控件、布局及主题，与本项目的 PLUS 扩展组合在同一个 JavaFX 工程里。一个界面可以同时使用 JavaFX 的常规控件、AtlantaFX 的 `ToggleSwitch`，以及 PLUS 的图表、表单、增强表格和通知。

## 从哪里开始

1. [安装开发环境](install.md)：配置 JDK 和 Maven，用 VS Code 或 IntelliJ IDEA 打开工程。
2. [运行第一个程序](first-app.md)：在同一个窗口中组合三种来源的组件。
3. [切换与定制主题](themes.md)：使用 13 套主题、语义色及局部样式。
4. [运行快速开发脚手架](../scaffold/index.md)：复用 MVVM、权限路由及反馈工具，从已有业务页扩展。
5. [实际订单工作流](../recipes/orders-workflow.md)：把组件放进业务场景，看清输入、状态和数据变化。
6. [验证改动](../recipes/verify.md)：区分本地构建、自动测试与真实窗口验证。

## 项目怎么拆分

| 模块 | 用途 |
| --- | --- |
| `base` | 原版控件、布局、主题入口和工具；包含本项目附带的主题。 |
| `styles` | 主题源码及分发的 CSS。 |
| `plus-controls` | PLUS 独立控件和组合 API：表单、数据展示、反馈、图表与滚动条等。 |
| `decorations`、`spins` | 可选窗口装饰和加载动画模块。 |
| `validation` | 可选表单校验库，包含在默认构建中。 |
| `scene-builder` | 可用 `upstream-extras` 配置加入 Maven 构建的可选工具。 |
| `sampler` | 组件示例、换肤、实时预览和源码。 |
| `order-management` | 以本地商品订单工作台为样板的快速开发脚手架，使用 `orders` 配置启动。 |
| `docs-zh` | 本中文文档工程；不是运行时依赖。 |

## 适用场景和边界

PLUS 提供 JavaFX 节点和 Java API，不依赖 Vue 运行时或 WebView 绘制图表。受 JavaFX 布局、焦点和操作系统窗口机制约束，不保证复现 web 组件的 DOM、插槽或每项行为。订单工作台能操作本地台账，展示可替换的本地权限策略，但没有真实账号认证、支付或远程多人协作。

