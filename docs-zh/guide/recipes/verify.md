# 构建、自验与提交前检查

测试分为三个独立问题：源码能否启动、业务逻辑是否正确、真实窗口是否可用。一次 Maven 构建不等于验证了操作系统行为。

## 第一步：启动两个 GUI

```text
mvn javafx:run
mvn -Porders javafx:run
```

运行后正常关闭窗口，分开观察退出和 Mojos 输出。主题、图表和弹层至少检查两种对比明显的配色，缩窄窗口检查换行、遮挡、滚动和关键按钮可达性。

## 第二步：运行订单领域回归

在根目录执行：

```text
mvn -Porders -pl order-management -am -Dtest=OrderStoreTest,OrderExportTest,OrderPreferencesTest,OperationsStoreTest,OrderReportPaneTest,ProductCatalogTest,CommerceV1MigrationTest,OrderAnalyticsTest,AvatarPhotoTest -Dsurefire.failIfNoSpecifiedTests=false test
```

如果用 PowerShell，将含逗号的整段 `"-Dtest=…"` 放在引号中。领域测试用临时目录，不应指向真实订单文件。若新增领域测试，要同步加入选择列表，或者在图形桌面另运行全部模块测试。`-Dsurefire.failIfNoSpecifiedTests=false` 允许不含指定测试名的其他 Reactor 模块继续构建。

## 第三步：验证脚手架权限和扩展点

脚手架相关 JUnit 包含 `AccessSessionTest`、`ViewModelLifecycleTest`、`OrderAnalyticsViewModelTest` 和 `SupplierModuleTest`。单独选中时沿用上面的 Maven 回归命令，替换 `-Dtest` 的列表。建议另用隔离工作区测试几条跨模块路径：新增供应商→重启再读、只读身份→无写入、切到受限页后降级身份→关闭旧页签、[换成自己的启动入口](../scaffold/own-app.md)→不打开订单文件。

## 第四步：做实窗检查

`qa/` 中的 Java 源探针对应真实窗口验证，例如：

| 路线 | 探针例子 |
| --- | --- |
| 独立业务壳、会话切换及数据隔离 | `ScaffoldIntegrationProbe.java`（Linux/macOS 可在准备好 JDK、Maven 依赖和显示服务后运行 `bash qa/run-order-scaffold.sh`） |
| 订单流程、主题和布局 | `OrderWorkspaceProbe.java`、`OrderAppShellProbe.java`、`OrderDetailSpacingProbe.java` |
| 图表行为和目录 | `PlusChartGalleryProbe.java`、`PlusExtendedChartsProbe.java`、`PlusChartLineInteractionProbe.java`、`PlusGaugeCalendarProbe.java` |
| 分析与数据保护 | `OrderAnalyticsProbe.java` |
| 特定浮层或滚动样式 | `FeedbackSurfaceStyleProbe.java`、`PlusScrollBarsProbe.java` |

这些源码探针需要实际 JavaFX 模块路径、可用显示服务和附带模块输出，不是 `mvn test` 中自动扫描的 JUnit。开始实窗检查前结束访问同一编译目录的构建进程，避免运行时读到被 Maven 重建中的类文件。输入法、系统托盘、字体渲染、平台文件选择器以及自绘窗口边界需要在目标系统单独验证；Linux 图形环境的结论不能替代 Windows/macOS。

