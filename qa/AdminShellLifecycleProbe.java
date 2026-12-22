/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.scaffold.access.AccessPrincipal;
import atlantafx.orders.scaffold.access.AccessRole;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.Capability;
import atlantafx.orders.scaffold.mvvm.ViewModel;
import atlantafx.orders.scaffold.shell.AdminConfiguration;
import atlantafx.orders.scaffold.shell.AdminPage;
import atlantafx.orders.scaffold.shell.AdminRoute;
import atlantafx.orders.scaffold.shell.AdminShell;
import atlantafx.orders.scaffold.shell.RouteRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.stage.Stage;

/** 不依赖订单数据，两次连续切换和清空会话后，页面权限与资源仍同步。 */
public final class AdminShellLifecycleProbe extends Application {
    private final Capability catalog = new Capability("sample.catalog");
    private final Capability secret = new Capability("sample.secret");
    private final List<String> events = new ArrayList<>();

    @Override public void start(Stage stage) {
        try {
            ThemeManager.instance().setTheme(new PrimerLight());
            var editor = user("editor", Set.of(catalog, secret));
            var reader = user("reader", Set.of(catalog));
            var session = new AccessSession(reader);
            var config = new AdminConfiguration("扩展验证", "可配置桌面工作区", "TEST", "测试工作区",
                "catalog", "", 920, 640, 760, 540, false, Set.of("lab"));
            var shell = new AdminShell(stage, config, session);
            var routes = new RouteRegistry()
                .register(new AdminRoute("catalog", "资料", "▦", "", catalog, () -> page("catalog")))
                .register(new AdminRoute("secret", "内部示例", "◇", "受限", secret, () -> page("secret")))
                .register(new AdminRoute("lab", "不发布的示例", "□", "受限", catalog,
                    () -> { throw new AssertionError("disabled factory ran"); }));
            shell.mount(routes, "secret");
            stage.show();
            check("可配置桌面工作区".equals(stage.getTitle()), "window title");
            check("catalog".equals(shell.currentRoute()), "default read route");
            check(!shell.open("secret") && !shell.open("lab"), "denied or disabled targets");
            check(!events.contains("secret:activate"), "permission gated before factory");
            session.install(editor);
            check(shell.open("secret"), "authorized target");
            check(shell.open("secret") && count("secret:activate") == 1, "one VM per live tab");
            session.install(reader);
            check("catalog".equals(shell.currentRoute()) && !shell.open("secret"), "immediate downgrade");
            check(count("secret:close") == 1, "forbidden instance closed");
            session.clear();
            check(shell.currentRoute() == null && !shell.open("catalog"), "logout closes even foreground route");
            session.install(editor);
            check("catalog".equals(shell.currentRoute()) && shell.open("secret"), "fresh route after logout");
            check(count("secret:activate") == 2, "does not reuse closed VM");
            shell.close();
            check(count("secret:close") == 2, "last view disposed once");
            stage.close();
            System.out.println("ADMIN_SHELL_LIFECYCLE_PASS " + events);
            Platform.exit();
        } catch (Throwable error) {
            error.printStackTrace();
            System.exit(1);
        }
    }

    private AdminPage page(String id) {
        return new AdminPage(new Label(id), new ViewModel() {
            @Override protected void onActivate() { events.add(id + ":activate"); }
            @Override protected void onRefresh() { events.add(id + ":refresh"); }
            @Override protected void onDeactivate() { events.add(id + ":deactivate"); }
            @Override protected void onClose() { events.add(id + ":close"); }
        });
    }

    private long count(String event) { return events.stream().filter(event::equals).count(); }

    private static AccessPrincipal user(String id, Set<Capability> rights) {
        return new AccessPrincipal(id, id, Set.of(new AccessRole(id, id, rights)));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) { launch(args); }
}
