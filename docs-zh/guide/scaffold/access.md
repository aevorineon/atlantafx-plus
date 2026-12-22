# 演示权限与接入真实身份

窗口中的「演示身份」是用于前台验证权限行为的本地选择器，不是登录。它不收集账号密码、不校验凭据、不向服务端请求身份。默认演示身份用于让新下载的脚手架可以直接运行；放入实际应用前应移除该选择器。

## 看、写与导出分开

| 演示身份 | 能查看 | 能修改或导出 |
| --- | --- | --- |
| 演示管理员 | 本例提供的全部页面，包括组件实验 | 本例提供的全部修改、报表导出与个人设置 |
| 演示业务员 | 经营概览、商品、订单、供应商、履约、报表、分析、设置 | 商品、订单、供应商、履约与个人设置；不授予报表导出 |
| 演示只读员 | 经营概览、商品、订单、供应商、报表、分析及设置 | 不授予业务修改、报表导出和设置写入 |

每次启动默认选择演示管理员；演示身份不作为个人偏好保存。

这里的能力不是模糊的「能看菜单就能执行」。`OrderAccess` 分别声明例如 `suppliers.read` 与 `suppliers.write`，路由在创建页面时检查读取授权，业务用例在处理保存时另行检查写入授权。隐藏菜单、禁用按钮都是体验的一部分，不能替代动作入口的检查。

下图为 Linux 实窗：已经切换为演示只读员，供应商列表仍可访问；供应商写操作不可用，使用快捷键打开履约页时显示权限不足提示。

![演示只读员可见供应商查询，写操作禁用，履约快捷键显示拒绝提示](../assets/components/scaffold/starter-viewer.png)

## 为自己的功能加两条能力

定义权限 ID 时使用稳定的小写名称。例子里的 `shipments.write` 和 `shipments.read` 必须分别授予，不存在 `shipments.*` 通配：

```java
var canView = new Capability("shipments.read");
var canEdit = new Capability("shipments.write");
var role = new AccessRole("warehouse", "仓库人员", Set.of(canView, canEdit));

var session = new AccessSession(); // 初始拒绝一切
session.install(new AccessPrincipal("local-demo", "本地演示", Set.of(role)));

saveButton.disableProperty().bind(session.allowedBinding(canEdit).not());
```

代码使用 `atlantafx.orders.scaffold.access` 中的四个类型以及 `java.util.Set`，`saveButton` 是视图中的 JavaFX Button。如果希望没有权限的按钮不占位而不是禁用，可调用 `PermissionView.showWhen(saveButton, session, canEdit)`；这是另一种视觉呈现，不能给已经绑定可见、布局或焦点属性的控件重复安装。不要为了改变按钮状态反过来安装角色。在应用用例的第一步做实际检查，授权失败不会走到写入：

```java
public void saveShipment(ShipmentDraft draft) {
    session.require(canEdit);
    repository.save(draft);
}
```

这里的 `ShipmentDraft` 和 `repository` 代表你自己的业务模型和存储。应用需要根据当前身份加载相应范围内的数据时，另行设计数据范围规则；当前示例不是租户、行级或字段级授权系统。

## 真实系统的接入检查表

- 让受信任的身份适配器在验证完成后创建 `AccessPrincipal`，在 JavaFX 应用线程安装到 `AccessSession`。令牌不属于 `AccessPrincipal`，不要写进示例偏好或台账。
- 退出、换身份或认证失效要清理会话和旧页面状态；服务层/后端保持独立授权，不依赖客户端菜单是否可见。
- 关闭无法授权的页面前应处理其尚未提交的数据。异步调用要校验完成结果仍属于当前会话；服务端写操作必须实时授权，不能使用之前缓存的 UI 权限值。
- 本地台账可被有系统读权限的人直接打开。本例没有加密、生产身份认证、组织租户、服务端 API 或生产审计，不能把演示角色当作文件防护。
