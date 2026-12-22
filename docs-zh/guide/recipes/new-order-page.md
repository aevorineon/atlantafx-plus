# 实战：新增自己的 MVVM 业务页

本例增加「订单速览」，使用已有路由、主题和订单读取权限，不改变库存、交易和数据格式。使用其他业务时，把示例中的 `OrderStore` 换成自己的服务。想看带表单、持久化、查询和写权限的完整模块，参阅[供应商样板](../scaffold/suppliers.md)。

## 第一步：改品牌和启动配置

编辑 `order-management/src/main/resources/atlantafx/orders/admin-app.properties`。文件使用 UTF-8：

```properties
app.name=我的业务工作台
app.window-title=我的业务工作台 · AtlantaFX PLUS
app.badge=PLUS
app.workspace=本地工作区
app.home=overview
app.profile=settings
app.disabled-routes=controls
window.width=1260
window.height=810
window.min-width=820
window.min-height=575
window.confirm-close=true
```

`app.home` 与 `app.profile` 是路由 ID，不是按钮显示名称。`app.profile` 可设为空。保留至少一条当前身份可访问的首页。个人设置中「经营概览」作为默认项跟随 `app.home`；一个已保存且仍可访问的非默认启动页优先。验证新配置时先检查界面中的启动页设置。窗口最小尺寸不能大于初始尺寸。用 `app.disabled-routes` 填入逗号分隔的已注册路由，如 `controls,suppliers`，就能同时关闭对应菜单和导航；不能禁用已配置的首页。保留业务依赖时，仅禁用路由不会删除代码或本地数据。

也可把这整份配置复制到任意 UTF-8 文件，不改变源码就更换品牌或入口。把文件路径设置为环境变量 `PULS_ADMIN_CONFIG`；直接使用 Java 启动时，可用优先级更高的 `-Dpuls.admin.config=路径`。外置文件中的键覆盖内置值，未写的键仍使用内置配置。应用配置路径和数据路径是两个独立设置。

## 第二步：用 ViewModel 公开状态

在 `order-management/src/main/java/atlantafx/orders/OrderQuickView.java` 写入：

```java
package atlantafx.orders;

import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.scaffold.mvvm.ViewModel;
import atlantafx.orders.scaffold.shell.AdminPage;
import io.github.aevorineon.atlantafxpuls.controls.PulsStatisticCard;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.geometry.Insets;
import javafx.scene.layout.VBox;

final class OrderQuickView {
    static AdminPage create(OrderStore store) {
        var vm = new QuickViewModel(store);
        var card = new PulsStatisticCard("工作区订单总量", 0);
        card.setUnit("单");
        var subscription = vm.countProperty().subscribe(number -> card.setValue(number.doubleValue()));
        vm.releaseOnClose(subscription::unsubscribe);

        var root = new VBox(12, card);
        root.getStyleClass().add("orders-page");
        root.setPadding(new Insets(18));
        return new AdminPage(root, vm);
    }

    private static final class QuickViewModel extends ViewModel {
        private final OrderStore orders;
        private final ReadOnlyIntegerWrapper count = new ReadOnlyIntegerWrapper();

        private QuickViewModel(OrderStore orders) {
            this.orders = orders;
        }

        private ReadOnlyIntegerProperty countProperty() {
            return count.getReadOnlyProperty();
        }

        private void releaseOnClose(Runnable removal) {
            cleanup(removal);
        }

        @Override
        protected void onRefresh() {
            count.set(orders.orders().size());
        }
    }
}
```

真实应用可把查询提取成服务。最小样例直接使用已打开的 `OrderStore` 读取条数，不重写台账。这里的构造将在打开新页签时执行，不要缓存一个已经关闭的 ViewModel 或同时把同一个 Node 加到多个页签。

## 第三步：在应用组装层注册路由

在 `OrderManagementApp.assembleRoutes()` 返回 `routes` 之前追加：

```java
routes.register(new AdminRoute("quick-orders", "订单速览", "▥", "运营",
    OrderAccess.ORDERS_READ.capability(), () -> OrderQuickView.create(store)));
```

使用 `atlantafx.orders.scaffold.shell.AdminRoute` 和 `atlantafx.orders.scaffold.access.OrderAccess`。路由 ID 必须唯一，只用小写字母、数字和连字符，且以字母开头。当前样例复用已有订单读取权限；新业务可创建 `Capability`，让演示角色和生产身份适配器明确授予。`RouteRegistry.include(registry -> …)` 可将一组路由移到单独的注册方法，由组装层统一启用。窗口壳和页面导航不用随业务字段变化而改写。

## 第四步：验证不是只画了一页

1. 使用[隔离台账](orders-storage.md)，运行 `mvn -Porders javafx:run`。在「运营」打开「订单速览」，空工作区显示 0。
2. 新建一笔测试草稿，然后回到速览页、必要时按 F5，确认数量变为 1。更改主题确认统计卡随工作台换肤。
3. 关闭并重开速览页，不应重复挂接监听或复用已关闭的实例。用演示只读员验证能查看但不会改变订单。
4. 如果还要加入导出或编辑，给命令分配独立能力，再在服务用例执行时复查。不要让统计页的读取能力变成默认的保存权限。

如果完全不需要订单示例，改用[不读取订单文件的自定义入口](../scaffold/own-app.md)。
