# AtlantaFX PLUS 快速开发脚手架

这是一个可直接运行的 JavaFX 桌面工作台，以商品订单为业务样板。窗口壳、导航、页面生命周期、演示权限和常用 UI 帮助方法与业务代码分开；不依赖 Sampler，也不需要把本示例连到数据库才能试用。

## 开箱运行

推荐 JDK 25；若已安装 Maven 3.9+，在仓库根目录执行：

```powershell
mvn -Porders javafx:run
```

Windows 提供根目录 `run-scaffold.cmd`，macOS/Linux 可以执行 `sh ./run-scaffold.sh`。脚本优先用已安装的 Maven，否则调用 Maven Wrapper。第一次可能下载 Maven 与依赖；不需要预先 `mvn install` 或运行 Sass。组件浏览器仍用 `mvn javafx:run`。

## 跑通业务和权限

Ctrl+K（macOS 用 ⌘+K）可按页面名称、业务分组或路由 ID 查找当前身份有权访问的页面。

1. 在「商品与库存」查看现货和预留，或新建带封面的测试 SKU；在「订单管理」创建草稿、批量选品、确认并发货。
2. 在「履约与售后」安排拣货、复核测试单号尾四位；完成后记录回访。尾号仅防止手误，不是身份凭据。
3. 在「经营报表」筛选或导出数据，在「图表分析」（Ctrl+6）查看时间范围、账面金额与十字线。账面金额不等于已收款。
4. 打开「供应商管理」，试用查询、表单、启停和删除。切换到演示只读员，再检查读取仍可用、写入不可提交。
5. 在「个人设置」试用头像、13 套主题、密度与通知设置。此处的偏好不是业务台账，也不是登录凭据。

## 换成自己的应用

- 先改 `src/main/resources/atlantafx/orders/admin-app.properties` 里的应用名称、标题、首页和窗口配置。
- 新业务参考 `src/main/java/atlantafx/orders/feature/suppliers`：Model → Repository/Service → ViewModel → View。在应用组装层注册路由和读取能力，不需要改窗口壳。
- 在任意符合宿主条件的业务页调用 `AdminFeedback.confirm(host, title, text)`、`AdminForms.create(layout)`、`AdminTables.query(columns, options)` 等，无需重复实现组件。
- 用自己的身份适配器替换演示角色。路由、按钮可观察当前能力，真正的数据用例必须再次检查；远程系统应在服务端独立授权。

## 验收布局

保留页面四周的留白；表格本身有边界，不额外套有边框的卡片。弹窗只保留外壳、标题、正文和操作区；长表单在正文中滚动。调整 UI 后，在常规窗口和最小窗口分别看一次浅色／深色主题，再从商品或订单页打开表单、详情和批量选品；操作按钮不能出界。

在具备可用图形桌面的 Linux/macOS 测试机，可从项目根目录编译并运行布局探针：

```shell
mvn -Porders -DskipTests compile
bash qa/run-order-layout.sh
```

探针使用临时台账与临时偏好，不需要打开个人订单。需要保留示例截图，可按需设置 `PULS_QA_SCREENS`。该检查不替代目标 Windows 真机的字体、缩放与窗口行为验收。

## 隔离、备份与边界

默认业务文件位于用户主目录的 `.atlantafx-puls/orders/`。任选新的测试数据路径可避免读写旧版台账：

```powershell
$env:PULS_ORDERS_FILE = Join-Path $env:LOCALAPPDATA 'AtlantaFXPuls\test-workspace.dat'
mvn -Porders javafx:run
```

初始订单库有五项虚构商品和空订单。备份时先关闭窗口，再一起复制台账、已存在的 `.operations` 和 `.suppliers` 邻接文件。不要在运行时删除锁文件。Java Preferences 内的本地头像、主题和启动页不随台账移动。本示例没有远程身份认证、支付、物流、多人协作、加密或生产审计；请用合成数据练习。

[脚手架中文手册](../docs-zh/guide/scaffold/index.md) · [添加业务页](../docs-zh/guide/recipes/new-order-page.md) · [换成自己的启动入口](../docs-zh/guide/scaffold/own-app.md) · [工具类手册](../docs-zh/guide/scaffold/ui.md) · [离线文档](../docs-zh/site/index.html)
