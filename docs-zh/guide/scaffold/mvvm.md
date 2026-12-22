# MVVM 页面怎么分层

脚手架把「业务能不能做」「数据怎么样保存」「页面怎么展示」分开。切换主题、切换身份或关闭页签，不应该由领域对象操作窗口。

## 五个角色

| 角色 | 负责 | 不负责 |
| --- | --- | --- |
| Model | 值对象、字段与业务约束。例如 `Supplier` 的名称和可用状态。 | 实例化 JavaFX 控件。 |
| Repository | 读写边界。样板的 `SupplierRepository` 可以替换为内存、文件或接入自己的服务。 | 决定哪个按钮显示，或给当前用户发放权限。 |
| Service | 用例与授权，负责在访问仓库前再检查权限。 | 依赖某个 Scene 或弹窗。 |
| ViewModel | 把筛选、当前页、行集合和命令转成可绑定的状态；决定何时刷新。 | 直接持有 Window 或切换应用主题。 |
| View | 创建 PLUS 控件，把输入映射给 ViewModel，把结果显示给用户。 | 绕过 Service 直接写入持久化。 |

新业务先看 `order-management/src/main/java/atlantafx/orders/feature/suppliers/`。其中 `SupplierWorkspace` 是视图，`SupplierViewModel` 处理页面状态，`SupplierService` 访问仓库。原有订单页面可以继续运行，已有页面通过生命周期适配接入，不需要为了加新功能先把旧业务全部重写。图表分析也有独立 ViewModel，视图与统计计算分开。

## ViewModel 的时机

| 何时 | 子类覆盖 | 适合做什么 |
| --- | --- | --- |
| 页面首次装载 | `onMounted()` | 初始化一次性绑定或命令，显示前调用。 |
| 页签成为当前页 | `onActivate()` | 安装只在当前页运行的监听、计时或通知。 |
| 切走或关闭当前页签 | `onDeactivate()` | 停止当前视图的活动，取消仅服务于该页的延迟请求。 |
| 宿主要求重新读取，例如 F5 | `onRefresh()` | 经参考服务重新读取可见数据；不要用刷新覆盖未确认输入。 |
| 页签销毁 | `onClose()` | 释放页面级资源。再次打开应创建新的实例。 |

把页面级取消动作注册到 `subscriptions()`，只在可见时用户订阅的数据注册到 `activeSubscriptions()`。后者只能在当前页处于激活状态时使用，离开即清理。对于手动绑定的属性，可以登记 `unbind()`；对于 `UiCommand` 可以登记 `close()`。不要从钩子里递归开始另一次页面生命周期。沿用原脚手架写法时，也可使用适配后的 `Draft`、`CallbackCommand`、`UiState` 和 `ViewController`；`ViewController` 可用于组装 FXML 视图，但本例的页面主要由 Java 构建。

## 绑定命令，而不是复制禁用条件

```java
// 在 ViewModel：这里的 condition 是只读的可执行状态。
var command = UiCommand.of(condition, this::reload);
subscriptions().add(command::close);

// 在 View：从 ViewModel 获取命令后，状态与动作使用同一个来源。
reloadButton.disableProperty().bind(command.canExecuteProperty().not());
reloadButton.setOnAction(event -> command.execute(null));
```

`UiCommand` 是同步 UI 命令。它在执行时复查条件并避免同步重入，不会自动把工作移到后台，也不能代替授权。对数据库、网络或大文件任务，使用自己的后台服务，把 JavaFX 属性和组件更新切回 JavaFX 应用线程。结果要与当时发起请求的页面/会话对应，避免换页后旧结果覆盖新数据。

继续：[为自己的应用注册一个只读页](../recipes/new-order-page.md) · [权限模型与路由检查](access.md) · [静态 UI 工具](ui.md)。
