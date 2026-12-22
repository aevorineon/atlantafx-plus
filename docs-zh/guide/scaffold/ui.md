# 用静态工具快速搭建页面

便捷 API 位于 `atlantafx.orders.scaffold.ui`。调用形态是 `类.方法(宿主, 配置参数)`，底层仍返回真实的 PLUS 控件、句柄或结果，因此原 API 可以继续使用。不需要全局单例或提前绑定一个全局窗口。

## 便捷 API 一览

| 类 | 常用方法 | 返回值与用途 |
| --- | --- | --- |
| `AdminSurfaces` | `page(region)`、`pageScroll(scroll)`、`heading(region)`、`footer(region)`、`panel(region)`、`toolbar(region)` | 给现有区域附加页面留白、分组或操作栏样式，不创建额外容器。 |
| `AdminDialogs` | `window(owner, title, body, width)`、`modal(host, title, body, actions, width)`、`show(host, card)`、`scrollBody(body, owner, limit)` | 同一套外壳用于独立窗口及场景内模态；长内容单独滚动。 |
| `AdminFeedback` | `message(node, text, tone)`、`notify(stack, title, text, tone)` | 短提示与有标题的通知；返回底层 Handle。 |
| `AdminFeedback` | `confirm(pane, title, text)`、`alert(pane, title, text, tone)`、`popconfirm(anchor, text, configure)` | 确认、提示框和锚点气泡。确认返回 `MessageBox.Session`，可判断明确的动作。 |
| `AdminFeedback` | `trackLoading(stack, text, task)` | 将已有的异步操作与独立宿主的遮罩绑定。 |
| `AdminForms` | `create()`、`create(layout)`、`section(title, description, fields...)`、`submit(form, save)` | 初始化 `PulsForm`；校验通过后才交接给保存用例。 |
| `AdminTables` | `column(title, getter)`、`observableColumn(title, getter)`、`frame(table)`、`table(columns, rows)`、`query(columns, options)` | 类型安全的表格列、`AtlantaTable`、本地查询分页组合。 |
| `AdminImages` | `preview(stack, image, title)`、`preview(stack, items, index)` | 在同一窗口使用 PLUS 图片预览；当前方法不会发出网络请求或读文件。 |

控件、属性绑定和工具方法在 JavaFX 应用线程调用。短消息需要已经显示的窗口；弹层需要实际加入 Scene 的宿主。每个窗或页面可提供自己的 `StackPane`，不要为方便调用把多个 Stage 的弹层都送到同一宿主。

## 页面如何分层

- **页面范围**：把 `AdminSurfaces.page(content)` 加在实际承载页面内容的区域。若页面需要滚动，把页面标记加在滚动内容上，用 `AdminSurfaces.pageScroll(scroll)` 标记滚动容器。固定标题或固定脚栏可分别用 `heading` 和 `footer`。常规 24 px、窄内容区（不足 720 px）18 px 是页面边距，不是每一层容器的重复边距。不要在业务子组件重复加一层页面边距。
- **有意义的边界**：查询操作用 `AdminSurfaces.toolbar(row)` 分隔，互不相干的表单或摘要用 `AdminSurfaces.panel(group)`；表格由 `AdminTables.frame(table)` 自己拥有边界。不要给带框表格再套一个有边框的容器。
- **弹窗只留一层外框**：弹窗标题、滚动内容、底部操作各有职责。只有真正有信息层级的分组才单独用标题或边框，不在内容外再套整张卡片。窄窗让正文滚动，始终保留可到达的关闭、取消与提交按钮。简单确认用 `AdminFeedback.confirm(...)`，不把普通表单硬塞进通知或确认组件。

布局取舍参照 [PatternFly 表单](https://www.patternfly.org/components/forms/form/design-guidelines/)、[PatternFly 模态框](https://www.patternfly.org/components/modal/design-guidelines/)和 [Carbon 数据表格](https://www.carbondesignsystem.com/building-blocks/core/components/data-table/guidelines)。这些是设计参考；样式与组件均在当前 JavaFX/AtlantaFX PLUS 项目中实现。

## 单层弹窗的两种宿主

独立窗口适合商品表单、订单详情或带下一层选品的编辑流。用 `window` 得到还没有显示的 `Dialog<ButtonType>`，保留 JavaFX 的按钮事件、键盘和结果格式。场景内弹窗适合在当前工作台继续下一步，例如导出前预览。两套工具都接收业务正文，不需要在正文之外再画一个边框。

```java
// 已经显示的 Stage owner；如果内容只有一段话，直接传 body。
var body = new javafx.scene.control.Label("这里放可能较长的业务内容。");
var scroll = AdminDialogs.scrollBody(body, owner, 360);
var detail = AdminDialogs.window(owner, "查看记录", scroll, 520);
detail.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);
detail.show();

// 另一种选项：把下面的 ModalPane host 放在工作区的一层。
var cancel = new Button("取消");
var actions = new javafx.scene.layout.HBox(8, cancel);
var preview = AdminDialogs.modal(host, "导出预览",
    new javafx.scene.control.Label("核对当前筛选结果。"), actions, 430);
cancel.setOnAction(event -> preview.close());
AdminDialogs.show(host, preview);
```

实际代码根据需要选择一种。用独立窗口时至少提供一个取消／关闭按钮，让关闭图标和 Esc 走 JavaFX 的原生关闭契约。正文可以包含滚动区域，操作按钮在正文外单独排列。场景内模态层仍需传入真实的 `ModalPane` 宿主，严禁把另一窗口的内容挂到同一层。

## 一次确认，只对明确确认执行

在已显示页面的按钮回调中调用。本例中的 `host` 是页面 `StackPane`：

```java
import atlantafx.orders.scaffold.ui.AdminFeedback;
import io.github.aevorineon.atlantafxpuls.controls.MessageBox;
import io.github.aevorineon.atlantafxpuls.controls.PulsMessageToast;

// 在按钮事件中：
AdminFeedback.confirm(host, "提交申请", "要继续提交这份申请吗？",
        options -> options.confirmButtonText("提交").cancelButtonText("返回"))
    .result().thenAccept(result -> {
        if (result.action() == MessageBox.Action.CONFIRM) {
            AdminFeedback.message(host, "已确认", PulsMessageToast.Tone.SUCCESS);
        }
    });
```

接入实际写入时，把保存服务放在确认分支；当前示例只展示提示。关闭、取消和 Esc 都不视为确认。长耗时写入交给后台任务，并在服务层重新检查权限。调用成功之后再显示「保存成功」，不要把用户点了确认等同于业务写入成功。完整定制请看 [MessageBox](../plus/message-box.md)；`notify` 也有接受底层 `PulsNotification.Options` 的重载。

## 列定义、模糊搜索和分页

下面的片段可放进页面视图工厂。搜索词在传给匹配器之前已经去首尾空格并按 `Locale.ROOT` 转小写：

```java
import atlantafx.orders.scaffold.ui.AdminTables;
import java.util.List;
import java.util.Locale;

// 在 JavaFX 应用线程创建页面：
record Asset(String code, String name) {}
var columns = List.of(AdminTables.column("编号", Asset::code),
    AdminTables.column("名称", Asset::name));
var options = new AdminTables.QueryOptions<Asset>("搜索编号或名称", 10,
    (item, term) -> item.code().toLowerCase(Locale.ROOT).contains(term)
        || item.name().toLowerCase(Locale.ROOT).contains(term));
var query = AdminTables.query(columns, options);
var onlyScanners = new javafx.beans.property.SimpleBooleanProperty(false);
query.addFilter(onlyScanners, false, (item, checked) -> !checked || item.name().contains("扫描"));
query.setRowKey(Asset::code);
query.setPageSizes(10, 20, 50);
query.replaceRows(List.of(new Asset("EQ-001", "扫描仪"), new Asset("EQ-002", "工作灯")));
// 将 query.view() 加入页面；读取选中项用 query.selectedItemProperty()。
```

`Query` 用于数量可控的本地快照：先筛选、全量排序，再分页；少于两页时不显示分页区。页索引从 0 开始。不要替换 `query.table()` 的 items 或 sortPolicy，否则会破坏分页。列值会原地改变，用 `observableColumn`。大数据及远程列表应把筛选、排序和分页交给服务端，用 `AdminTables.table` 展示返回的一页；不要把服务器的一页再次当作全量数据套 `query`。

### 组合筛选与结果状态

用 `query.addFilter(property, defaultValue, predicate)` 注册状态等条件，它与文字搜索叠加。保留入口返回的关闭句柄，路由卸载时解绑；`query.resetFilters()` 统一恢复搜索词和已注册条件，避免只清搜索框却仍受状态限制。`setPageSizes(...)` 与 `setPageSize(...)` 管理每页条数，`setRowKey(...)` 可按稳定业务键在快照替换时恢复仍可见的选中行。

页面读取失败用 `query.showLoadFailure(message, retry)`，不要伪装成零记录。结果状态可从 `resultStateProperty()` 读取：`ROWS` 有结果、`EMPTY` 没有可供查询的数据、`NO_MATCHES` 有数据但没有匹配当前条件、`FAILED` 读取失败。成功取得新快照用 `replaceRows(rows)` 恢复结果，不在错误状态继续让用户操作旧行。

## 表单提交与加载

```java
var form = AdminForms.create(new AdminForms.Layout(
    PulsForm.LabelPosition.TOP, 120, PulsForm.Size.DEFAULT, false));
var section = AdminForms.section("基本资料", "名称和编号用于搜索。", form);
// 页面表单可以挂 section；弹窗里的单组简单表单直接挂 form。
```

按 [PulsForm](../plus/puls-form.md) 的用法加字段和规则。在已挂载的表单中调用 `AdminForms.submit(form, saveTask)`，其中 `saveTask` 立即返回一个 `CompletionStage<T>`。正常结束的 `Submission` 有五种状态：

| 状态 | 业务回调 |
| --- | --- |
| `SUBMITTED` | 回调成功完成，`value()` 可用。 |
| `INVALID` | 规则校验未通过，未调用保存。 |
| `DETACHED` | 验证期间表单已离开场景，未调用保存。 |
| `BUSY` | 同一表单已有提交在进行，未发起额外保存。 |
| `CANCELLED` | 在开始保存之前取消了本次验证，没有调用保存。 |

可绑定 `AdminForms.submittingProperty(form)`，在验证或保存未结束时禁用提交按钮。`AdminForms.cancelValidation(form)` 只能取消尚未开始保存的验证。异常通过异步结果传回；一旦保存已开始，移除页面不会撤销已提交的业务。对独立的加载区，可调用 `AdminFeedback.trackLoading(content, "正在加载", repository::loadAsync)`；每个宿主同一时刻支持一个此类任务，保证遮罩配合成功、失败和取消关闭。不要在供给函数中直接做阻塞 IO。大型工作区可为各个页签提供各自的宿主。
