/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.base.theme.CupertinoDark;
import atlantafx.base.theme.CupertinoLight;
import atlantafx.base.theme.Dracula;
import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.feature.suppliers.SupplierWorkspace;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.OrderAccess;
import atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile;
import atlantafx.orders.scaffold.shell.AdminConfiguration;
import atlantafx.orders.scaffold.shell.AdminPage;
import atlantafx.orders.scaffold.shell.AdminRoute;
import atlantafx.orders.scaffold.shell.AdminShell;
import atlantafx.orders.scaffold.shell.RouteRegistry;
import atlantafx.orders.scaffold.ui.AdminFeedback;
import io.github.aevorineon.atlantafxplus.controls.Avatar;
import io.github.aevorineon.atlantafxplus.controls.Badge;
import io.github.aevorineon.atlantafxplus.controls.MessageBox;
import io.github.aevorineon.atlantafxplus.controls.PlusTrayNotification;
import io.github.aevorineon.atlantafxplus.controls.PlusNotification;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.prefs.Preferences;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

/** 装配示例业务。自己的应用可以保留 scaffold 包并替换此处的依赖与路由。 */
public final class OrderManagementApp extends Application {
    private static final String BUSINESS = "商品与订单";
    private static final String OPERATIONS = "运营";
    private static final String PREFERENCES = "工作区选项";
    private static final List<Theme> THEMES = themes();
    private final AccessSession access = new AccessSession(Profile.DEMO_ADMIN.principal());
    private final Avatar avatar = new Avatar("", 28);
    private final Badge dueBadge = new Badge();
    private AdminShell shell;
    private Stage stage;
    private OrderStore store;
    private Path data;
    private OrderPreferences.Store preferences;
    private String lastRoute;

    @Override public void start(Stage stage) throws IOException {
        this.stage = stage;
        var configuration = loadConfiguration();
        shell = new AdminShell(stage, configuration, access);
        shell.scene().getStylesheets().add(OrderDialogChrome.CSS);
        shell.setHeaderActions(label("演示身份", "orders-role-label"), profileSelector());
        avatar.setId("orders-profile-summary-avatar");
        shell.setOnNavigated(key -> {
            if ("settings".equals(lastRoute) && !"settings".equals(key)) applyPreferences(preferences.current());
            lastRoute = key;
            refreshBadge();
        });
        shell.setOnSessionChanged(() -> {
            closeBusinessPopups();
            applyPreferences(preferences.current());
            lastRoute = null;
        });
        Preferences prefs = null;
        try { prefs = Preferences.userNodeForPackage(OrderManagementApp.class); }
        catch (SecurityException ignored) { /* 受限桌面仅保存本次会话。 */ }
        preferences = new OrderPreferences.Store(prefs, THEMES.getFirst().getName(),
            THEMES.stream().map(Theme::getName).toList());
        applyPreferences(preferences.current());
        String preferredTheme = setting(System.getProperty("plus.orders.theme"),
            System.getProperty("puls.orders.theme"));
        selectTheme(preferredTheme == null ? preferences.current().theme() : preferredTheme);
        try {
            data = resolveData();
            store = OrderStore.open(data);
            String landing = preferences.current().landingPage().route();
            shell.mount(assembleRoutes(), "overview".equals(landing) ? configuration.homeRoute() : landing);
        } catch (Exception error) {
            boolean dataError = store == null;
            var summary = label(dataError ? "无法载入本地工作区" : "无法装配工作区页面", "orders-page-title");
            var hint = new Label(dataError
                ? "请确认目录可写，或让 PLUS_ORDERS_FILE 指向另一个文件。原文件不会被覆盖。"
                : "请检查 app.home、app.disabled-routes 和业务注册表中的路由名称。原文件不会被覆盖。");
            hint.setWrapText(true);
            var path = new Label(data == null ? "路径格式不正确" : data.toString());
            path.setWrapText(true);
            var message = new VBox(16, summary, hint, path);
            message.setPadding(new Insets(28));
            shell.showStartupError(message);
            System.err.println("订单工作区无法打开: " + error.getMessage());
        }
        shell.shortcut("Shortcut+1", () -> shell.open("overview"));
        shell.shortcut("Shortcut+2", () -> shell.open("products"));
        shell.shortcut("Shortcut+3", () -> shell.open("orders"));
        shell.shortcut("Shortcut+4", () -> shell.open("operations"));
        shell.shortcut("Shortcut+5", () -> shell.open("reports"));
        shell.shortcut("Shortcut+6", () -> shell.open("analysis"));
        shell.shortcut("Shortcut+7", () -> shell.open("suppliers"));
        shell.shortcut("Shortcut+Comma", () -> shell.open("settings"));
        shell.shortcut("F5", this::reload);
        stage.show();
    }

    private static AdminConfiguration loadConfiguration() throws IOException {
        String configured = setting(System.getProperty("plus.admin.config"), System.getenv("PLUS_ADMIN_CONFIG"),
            System.getProperty("puls.admin.config"), System.getenv("PULS_ADMIN_CONFIG"));
        try (var stream = Objects.requireNonNull(OrderManagementApp.class.getResourceAsStream("admin-app.properties"));
             var defaults = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            if (configured == null || configured.isBlank()) return AdminConfiguration.load(defaults);
            try (var overrides = Files.newBufferedReader(Path.of(configured), StandardCharsets.UTF_8)) {
                return AdminConfiguration.load(defaults, overrides);
            }
        }
    }

    private static Path resolveData() {
        String configured = setting(System.getProperty("plus.orders.file"), System.getenv("PLUS_ORDERS_FILE"),
            System.getProperty("puls.orders.file"), System.getenv("PULS_ORDERS_FILE"));
        return workspacePath(Path.of(System.getProperty("user.home")), configured);
    }

    private static String setting(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    static Path workspacePath(Path home, String configured) {
        if (configured != null && !configured.isBlank()) return Path.of(configured).toAbsolutePath().normalize();
        Path current = home.resolve(".atlantafx-plus/orders/workspace.dat");
        Path previous = home.resolve(".atlantafx-puls/orders/workspace.dat");
        // 继续读取旧台账与同目录的附属文件，不自动复制、搬移或覆盖用户数据。
        return Files.notExists(current) && !Files.notExists(previous) ? previous : current;
    }

    private ComboBox<Profile> profileSelector() {
        var selector = new ComboBox<Profile>();
        selector.getItems().setAll(Profile.values());
        selector.getSelectionModel().select(Profile.DEMO_ADMIN);
        selector.setId("admin-demo-profile");
        selector.setAccessibleText("本地演示身份切换，不是登录");
        selector.setTooltip(new Tooltip("用于演示菜单、页面及写入权限，不是生产登录"));
        selector.setPrefWidth(146);
        selector.valueProperty().addListener((obs, old, next) -> {
            if (next != null && next != old) access.install(next.principal());
        });
        return selector;
    }

    private RouteRegistry assembleRoutes() {
        var routes = new RouteRegistry();
        var surface = shell.surface();
        shell.setRouteGraphic("orders", icon -> {
            dueBadge.setTone(Badge.Tone.ACCENT);
            dueBadge.setOffset(3, -2);
            dueBadge.setId("orders-due-badge");
            dueBadge.setContent(icon);
            return dueBadge;
        });
        routes.register(new AdminRoute("overview", "经营概览", "▦", "", OrderAccess.OVERVIEW.capability(), () -> {
            var pane = new StackPane();
            var dashboard = new OrderDashboard(store, stage, access);
            return AdminPage.refreshed(pane, () -> {
                var old = pane.getChildren().isEmpty() ? null : pane.getChildren().getFirst();
                var next = dashboard.create(() -> shell.open("products"), () -> shell.open("orders"));
                if (old instanceof ScrollPane before && next instanceof ScrollPane after) after.setVvalue(before.getVvalue());
                pane.getChildren().setAll(next);
            });
        }));
        routes.register(new AdminRoute("products", "商品与库存", "▣", BUSINESS, OrderAccess.PRODUCTS_READ.capability(), () -> {
            var products = new ProductCatalog(store, surface, access);
            return AdminPage.refreshed(products.view(), products::refresh);
        }));
        routes.register(new AdminRoute("orders", "订单管理", "▤", BUSINESS, OrderAccess.ORDERS_READ.capability(), () -> {
            var orders = new OrderWorkspace(store, access);
            orders.setOnChanged(this::refreshBadge);
            return AdminPage.refreshed(orders.ordersView(), orders::refresh);
        }));
        routes.include(this::registerSuppliers);
        routes.register(new AdminRoute("operations", "履约与售后", "◇", OPERATIONS, OrderAccess.OPERATIONS_READ.capability(), () -> {
            var operations = new OrderOperations(store, data, surface, this::remind, access);
            return AdminPage.refreshed(operations.view(), operations::refresh);
        }));
        routes.register(new AdminRoute("reports", "经营报表", "▥", OPERATIONS, OrderAccess.REPORTS_READ.capability(), () -> {
            var reports = new OrderReportPane(store, data, surface, stage, access);
            return AdminPage.refreshed(reports.view(), reports::refresh);
        }));
        routes.register(new AdminRoute("analysis", "图表分析", "▥", OPERATIONS, OrderAccess.ANALYSIS_READ.capability(), () -> {
            var analytics = new OrderAnalyticsPane(new OrderAnalyticsViewModel(() -> {
                access.require(OrderAccess.ANALYSIS_READ.capability());
                return store.analyticsSnapshot();
            }, java.time.Clock.systemDefaultZone()));
            return new AdminPage(analytics.root(), analytics.viewModel());
        }));
        routes.register(new AdminRoute("settings", "个人设置", "◈", PREFERENCES, OrderAccess.SETTINGS_READ.capability(), false,
            () -> AdminPage.staticPage(
                new OrderSettings(preferences, THEMES, data, this::applyPreferences, this::previewTheme, this::reload, access).view())));
        routes.register(new AdminRoute("controls", "组件参考", "□", PREFERENCES, OrderAccess.DESIGN_LAB.capability(),
            () -> AdminPage.staticPage(OrderDesignLab.create(surface))));
        return routes;
    }

    /** 同样的模块注册方法可用于新的独立业务。 */
    private void registerSuppliers(RouteRegistry routes) {
        routes.register(new AdminRoute("suppliers", "供应商管理", "▧", BUSINESS, OrderAccess.SUPPLIERS_READ.capability(), () -> {
            var suppliers = new SupplierWorkspace(access, data.resolveSibling(data.getFileName() + ".suppliers"));
            return new AdminPage(suppliers, suppliers.viewModel());
        }));
    }

    private void refreshBadge() {
        if (store == null || !access.allows(OrderAccess.ORDERS_READ.capability())) {
            dueBadge.setCount(0);
            dueBadge.setAccessibleText("待发货订单");
            return;
        }
        long pending = store.orders().stream().filter(order -> order.status() == OrderStore.Status.CONFIRMED).count();
        dueBadge.setCount((int) Math.min(pending, Integer.MAX_VALUE));
        dueBadge.setAccessibleText("待发货订单 " + pending + " 笔");
    }

    private void selectTheme(String name) {
        THEMES.stream().filter(t -> t.getName().equals(name)).findFirst()
            .ifPresent(theme -> ThemeManager.instance().setTheme(theme));
    }

    private void previewTheme(Theme theme) {
        if (theme != null && THEMES.contains(theme)) ThemeManager.instance().setTheme(theme);
    }

    private void applyPreferences(OrderPreferences current) {
        selectTheme(current.theme());
        shell.setCompact(current.compact());
        avatar.setInitials(current.initials());
        avatar.setImage(current.avatarPhoto() == null ? null : current.avatarPhoto().image());
        avatar.setAccessibleText("个人头像：" + current.displayName());
        shell.setProfile(current.displayName(), avatar);
    }

    private void remind(String title, String message) {
        if (preferences.current().desktopNotifications()) {
            new PlusTrayNotification(stage, title, message, PlusNotification.Tone.INFO).showFor(Duration.seconds(5));
        } else {
            AdminFeedback.notify(shell.surface(), title, message, PlusNotification.Tone.INFO);
        }
    }

    private void reload() {
        if (store == null) return;
        try {
            store.refresh();
            shell.refresh();
            refreshBadge();
            AdminFeedback.notify(shell.surface(), "工作区已刷新", "界面已读取当前本地数据。", PlusNotification.Tone.INFO);
        } catch (Exception error) {
            AdminFeedback.notify(shell.surface(), "无法刷新", "请检查数据文件权限和完整性。", PlusNotification.Tone.ERROR);
        }
    }

    private void closeBusinessPopups() {
        MessageBox.closeAll(shell.surface());
        // 会话改变时不保留上一身份打开的对话框；不触碰其他窗口或应用。
        for (Window window : List.copyOf(Window.getWindows())) {
            if (window instanceof Stage child && child.getOwner() == stage) child.hide();
        }
    }

    @Override public void stop() {
        if (shell != null) shell.close();
    }

    static Label label(String text, String style) {
        var label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

    private static List<Theme> themes() {
        var list = new ArrayList<Theme>();
        list.addAll(ScaffoldThemes.all());
        list.addAll(List.of(new PrimerLight(), new PrimerDark(), new NordLight(), new NordDark(),
            new CupertinoLight(), new CupertinoDark(), new Dracula()));
        return List.copyOf(list);
    }

    public static void main(String[] args) { launch(args); }
}
