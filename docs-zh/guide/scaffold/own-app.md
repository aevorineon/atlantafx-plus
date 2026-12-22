# 从脚手架启动一个无订单的应用

如果不打算保留商品订单功能，先在源码副本里换掉应用入口，而不是先批量删除旧代码。本例复用同一窗口壳、路由和 PLUS 提示，不引用订单服务、订单台账或演示角色。它是一个本地工具页面，不包含登录或数据持久化。

## 新建入口

在源码副本的 `order-management/src/main/java/atlantafx/orders/InventoryToolsApp.java` 新建文件，暂时沿用当前模块已经导出的包：

```java
package atlantafx.orders;

import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.scaffold.access.AccessPrincipal;
import atlantafx.orders.scaffold.access.AccessRole;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.Capability;
import atlantafx.orders.scaffold.shell.AdminConfiguration;
import atlantafx.orders.scaffold.shell.AdminPage;
import atlantafx.orders.scaffold.shell.AdminRoute;
import atlantafx.orders.scaffold.shell.AdminShell;
import atlantafx.orders.scaffold.shell.RouteRegistry;
import atlantafx.orders.scaffold.ui.AdminFeedback;
import io.github.aevorineon.atlantafxplus.controls.PlusMessageToast;
import java.util.Set;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public final class InventoryToolsApp extends Application {
    private AdminShell shell;

    @Override
    public void start(Stage stage) {
        ThemeManager.instance().setTheme(new PrimerLight());
        var read = new Capability("tools.read");
        // 固定身份只用于无远程服务的本机工具，不做生产身份认证。
        var role = new AccessRole("local", "本机工具", Set.of(read));
        var session = new AccessSession(new AccessPrincipal("local", "本机用户", Set.of(role)));
        var config = new AdminConfiguration("仓库工具箱", "仓库工具箱", "TOOLS",
            "现场工具", "tools", "", 960, 660, 820, 575, false);

        shell = new AdminShell(stage, config, session);
        var routes = new RouteRegistry().register(new AdminRoute("tools", "库存工具", "▦",
            "", read, () -> {
                var run = new Button("试运行");
                run.setOnAction(event -> AdminFeedback.message(
                    run, "工具入口可用", PlusMessageToast.Tone.SUCCESS));
                var page = new VBox(12, new Label("将此处替换为你的工具页面。"), run);
                page.setPadding(new Insets(24));
                return AdminPage.staticPage(page);
            }));
        shell.mount(routes, null);
        stage.show();
    }

    @Override
    public void stop() {
        if (shell != null) shell.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

把源码副本 `order-management/pom.xml` 中的 `<mainClass>` 值改为 `atlantafx.orders/atlantafx.orders.InventoryToolsApp`，然后从根目录运行 `mvn -Porders javafx:run`。窗口应只显示「库存工具」，点「试运行」应出现成功消息。此时不会实例化订单入口或打开订单仓库。若仍需要对照原样板，可在另一份解压目录保留原入口。

## 下一步改什么

1. 把单个工具按钮换成自己的 View 与 ViewModel，把真实业务数据放在仓库/服务，不放进按钮回调。
2. 按 [新增 MVVM 业务页](../recipes/new-order-page.md) 的路由注册方式接入更多工具。需要写入或操作共享资源时，新增加写能力并在服务用例检查。
3. 当新入口的独立测试通过后，再删除未用到的示例路由、业务类、资源和测试。主题、静态帮助、权限及 MVVM 在 `scaffold` 包下，先保留。
4. 若最后想改 Maven 模块名/包名，应一起检查根 POM 的 profiles 与模块路径、子 POM 的主类、JPMS `module-info.java` 和资源位置。只改显示名称不需要改这些标识。

使用其它模块的已有源码时，可先根据 [依赖说明](../start/dependencies.md) 接入基础组件。这里演示的是对源码模板的改造，不需要等待一个已发布的远程脚手架依赖。
