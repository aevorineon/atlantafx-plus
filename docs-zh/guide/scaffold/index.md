# AtlantaFX PLUS 快速开发脚手架

脚手架是在「商品订单管理」示例上改造的可运行模板：保留商品、库存、订单与履约这条业务主线，把窗口壳、导航、权限、MVVM 生命周期和常用 UI 调用从业务中分出来。你可以先跑示例，再逐步换成自己的业务，而不必先搭建 UI 框架。

## 先运行，不用先改代码

在项目根目录准备 JDK 25、Maven 3.9+ 和图形桌面。运行 `mvn -version`，确认 Maven 也使用 JDK 25：

```shell
mvn -Porders javafx:run
```

Windows 也可在已配置 JDK 的机器双击根目录 `run-scaffold.cmd`，macOS/Linux 可执行 `sh ./run-scaffold.sh`。脚本优先使用本机 Maven，否则使用随源码提供的 Maven Wrapper（初次可能下载 Maven）。

这个入口运行脚手架，不需要预先执行 `mvn install`。`mvn javafx:run` 仍打开独立的 Sampler。两个入口使用仓库里已经生成的 CSS，默认不运行 Sass。第一次 Maven 解析依赖可能需要联网。

先用非生产数据。要与上一版示例隔离，在启动前按照[工作区备份与隔离](../recipes/orders-storage.md)指定新的 `PLUS_ORDERS_FILE`；只解压到新目录不会隔离用户主目录里的样例数据。

## 建议的第一小时

1. 在管理员演示身份下跑一遍[商品订单流程](../recipes/orders-workflow.md)，确认主题、表格、表单和反馈均能使用。
2. 在「商品与订单」打开[供应商管理](suppliers.md)，新建一项测试记录，再切到只读身份。检查列表仍可看、写操作不可用。参阅[演示权限和实际部署边界](access.md)。
3. 先用 `admin-app.properties` 改应用名称和首页，并通过配置隐藏不需要的路由，再按[新增业务页](../recipes/new-order-page.md)复制一个最小模块。不需要供应商或订单业务，可先配置禁用路由，也可[替换成无订单的应用入口](own-app.md)。
4. 让业务模块通过[工具类](ui.md)显示询问、反馈和加载，避免每页重新实现浮层及主题。新页面优先复用页面边距、工具栏、表格边框和表单分组约定，不要复制业务样例的局部 CSS。

## 用键盘直接打开页面

点击工具栏搜索按钮，或按 Ctrl+K（macOS 用 ⌘+K）。可以输入页面名称、业务分组或路由 ID，再按上下键选择、Enter 打开、Esc 退出。搜索只列出当前身份能访问且没有被配置禁用的路由；确认已有业务弹窗后再使用搜索。

## 与原脚手架的对应关系

设计参照 `fx-admin-scaffold-0.11.0.zip` 中的窗口壳、选项卡、权限可见性、MVVM 命令、查询组件和反馈工具。这里采用的是 AtlantaFX PLUS 的组件与 JavaFX 属性模型，不是另一个脚手架的二进制复制品。

| 原脚手架中解决的问题 | 本脚手架的对应分工 |
| --- | --- |
| `ShellController`、`WorkspaceTabPane`、`WindowChromeController` | 应用组装入口注册配置和路由，通用窗口壳负责导航、页签、刷新和退出。 |
| `ViewModel`、`ViewController`、`CallbackCommand` | `View` 配对节点和 ViewModel；属性向视图公开状态；`UiCommand` 表达可用性及执行。 |
| `Permissions` 和 `PermissionVisibility` | `Capability` 声明权限；独立会话供路由和按钮订阅；服务入口再次确认权限。 |
| `FormPane`、`DataTable`、`Dialogs`、`Notifications` | 复用 PLUS 表单、表格、消息和通知；常见初始化放进静态工具，而不是再造控件皮肤。 |

旧版 FX Admin 脚手架的身份服务、登录验证码、网络、打包、自动更新与存储格式不属于本示例的运行依赖。可以在同一份 AtlantaFX PLUS 源码上定制一个本地应用；要成为实际部署系统，仍需接入可信登录和后端权限、选定数据服务、补测试及目标平台打包。

## 源码边界

| 位置（模块根为 `order-management`） | 放什么 |
| --- | --- |
| `src/main/java/atlantafx/orders` | 应用入口、示例业务装配、已有商品和订单页面 |
| `src/main/java/atlantafx/orders/scaffold/shell` | 与业务页面分离的窗口壳及路由 |
| `src/main/java/atlantafx/orders/scaffold/mvvm` | 页面生命周期、绑定与命令 |
| `src/main/java/atlantafx/orders/scaffold/access` | 权限标识、身份和会话；也包含本例的演示定义 |
| `src/main/java/atlantafx/orders/scaffold/ui` | 使用 AtlantaFX PLUS 控件的快捷 UI 调用 |
| `src/main/java/atlantafx/orders/feature/suppliers` | 一套从数据模型到页面的独立业务样板 |

这里的工具类在脚手架源码内复用，不等于已经作为独立 Maven 产物发布。若只想在既有工程用控件，不需要把订单模块一起引入，按[依赖说明](../start/dependencies.md)接入 `base` 和 `plus-controls` 即可。
