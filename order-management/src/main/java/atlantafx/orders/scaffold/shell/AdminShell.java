/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.shell;

import atlantafx.base.controls.Breadcrumbs;
import atlantafx.base.controls.ModalPane;
import atlantafx.base.controls.Sidebar;
import atlantafx.base.controls.SidebarFooter;
import atlantafx.base.controls.SidebarGroup;
import atlantafx.base.controls.SidebarHeader;
import atlantafx.base.controls.SidebarNav;
import atlantafx.base.controls.SidebarSection;
import atlantafx.base.controls.Spacer;
import atlantafx.base.controls.Tab;
import atlantafx.base.controls.TabContextMenu;
import atlantafx.base.controls.TabLine;
import atlantafx.base.controls.TabMenuButton;
import atlantafx.base.layout.DeckPane;
import atlantafx.orders.scaffold.access.AccessPrincipal;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.ui.AdminFeedback;
import io.github.aevorineon.atlantafxpuls.controls.MessageBox;
import io.github.aevorineon.atlantafxpuls.controls.PulsCloseButton;
import io.github.aevorineon.atlantafxpuls.controls.PulsNotification;
import io.github.aevorineon.atlantafxpuls.controls.PulsStyles;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** 与订单数据、角色来源及业务服务无关的 AtlantaFX PLUS 单窗口工作区。仅在 FX 线程使用。 */
public final class AdminShell implements AutoCloseable {
    private static final String CSS = Objects.requireNonNull(AdminShell.class
        .getResource("/atlantafx/orders/order-shell.css")).toExternalForm();
    private static final PseudoClass CURRENT = PseudoClass.getPseudoClass("current");
    private static final PseudoClass DENSE = PseudoClass.getPseudoClass("dense");
    private final Stage stage;
    private final AdminConfiguration config;
    private final AccessSession access;
    private final Map<String, AdminRoute> routes = new LinkedHashMap<>();
    private final Map<String, SidebarNav<String>> navItems = new LinkedHashMap<>();
    private final Map<String, Label> navIcons = new LinkedHashMap<>();
    private final Map<String, UnaryOperator<Node>> routeGraphics = new LinkedHashMap<>();
    private final Map<String, Tab> openTabs = new LinkedHashMap<>();
    private final Map<String, AdminPage> pages = new LinkedHashMap<>();
    private final BorderPane frame = new BorderPane();
    private final StackPane surface = new StackPane(frame);
    private final DeckPane content = new DeckPane();
    private final Sidebar<String> sidebar = new Sidebar<>();
    private final Breadcrumbs<String> breadcrumb = new Breadcrumbs<>();
    private final TabLine tabs = new TabLine();
    private final Button searchButton = new Button("查找页面");
    private MessageBox.Session routeSearch;
    private final HBox headerActions = new HBox(8);
    private final SidebarFooter<String> footer = new SidebarFooter<>("", null);
    private final Scene scene;
    private final PulsNotification notifications;
    private final ChangeListener<AccessPrincipal> authorizationChanged = (obs, old, next) -> resetForSession();
    private Consumer<String> onNavigated = key -> { };
    private Runnable onSessionChanged = () -> { };
    private String route;
    private boolean mounted, closed, updatingTabs, confirmingClose;
    private Rectangle2D restored;
    private double dragX, dragY, stageX, stageY, width, height;
    private int resizeX, resizeY;
    private boolean maximized;

    /** 初始化窗口容器。先组装业务依赖并注册路由，最后调用 {@link #mount}。 */
    public AdminShell(Stage stage, AdminConfiguration config, AccessSession access) {
        this.stage = Objects.requireNonNull(stage, "stage");
        this.config = Objects.requireNonNull(config, "config");
        this.access = Objects.requireNonNull(access, "access");
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setTitle(config.windowTitle());
        stage.setMinWidth(config.minWidth());
        stage.setMinHeight(config.minHeight());
        frame.getStyleClass().add("orders-shell");
        scene = new Scene(surface, config.width(), config.height());
        stage.setScene(scene);
        PulsStyles.install(scene);
        scene.getStylesheets().add(CSS);
        frame.setTop(titlebar());
        frame.setCenter(body());
        notifications = AdminFeedback.installNotifications(surface);
        installSidebar();
        footer.setValue(config.profileRoute());
        stage.setOnCloseRequest(event -> {
            if (config.confirmClose()) { event.consume(); requestClose(); }
        });
        addResizing(scene);
        shortcut("F11", this::toggleMaximize);
        var quickSearch = KeyCombination.keyCombination("Shortcut+K");
        // 使用场景过滤器：焦点在表格或输入框时快捷键仍能打开页面查找。
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (quickSearch.match(event) && mounted && !closed && openRouteSearch()) event.consume();
        });
    }

    public Scene scene() { return scene; }
    public StackPane surface() { return surface; }
    public PulsNotification notifications() { return notifications; }
    public String currentRoute() { return route; }

    public void setHeaderActions(Node... nodes) { headerActions.getChildren().setAll(nodes); }

    public void setProfile(String text, Node graphic) {
        footer.setText(text);
        footer.setGraphic(graphic);
    }

    public void setCompact(boolean compact) { surface.pseudoClassStateChanged(DENSE, compact); }

    public void setOnNavigated(Consumer<String> callback) { onNavigated = Objects.requireNonNull(callback); }
    public void setOnSessionChanged(Runnable callback) { onSessionChanged = Objects.requireNonNull(callback); }

    /** 将指定路由的默认图标包装为徽章等控件，应在 mount 之前调用。 */
    public void setRouteGraphic(String id, UnaryOperator<Node> decorate) {
        if (mounted) throw new IllegalStateException("请在挂载路由之前配置菜单图标");
        routeGraphics.put(Objects.requireNonNull(id), Objects.requireNonNull(decorate));
    }

    public void shortcut(String combination, Runnable action) {
        scene.getAccelerators().put(KeyCombination.keyCombination(combination), Objects.requireNonNull(action));
    }

    /** 注册表在挂载时快照；空白或无权限的启动页回退到第一个可用页。 */
    public void mount(RouteRegistry registry, String landingPage) {
        if (mounted || closed) throw new IllegalStateException("工作区不能重复挂载");
        for (var id : config.disabledRoutes()) {
            if (registry.find(id).isEmpty()) throw new IllegalArgumentException("试图停用未注册的页面：" + id);
        }
        for (var target : Objects.requireNonNull(registry).routes()) {
            if (!config.disabledRoutes().contains(target.id())) routes.put(target.id(), target);
        }
        if (!routes.containsKey(config.homeRoute())) throw new IllegalArgumentException("工作区首页未注册：" + config.homeRoute());
        mounted = true;
        access.principalProperty().addListener(authorizationChanged);
        frame.setLeft(sidebar);
        searchButton.setDisable(false);
        rebuildMenu();
        showLanding(landingPage);
    }

    public void showStartupError(Node message) {
        sidebar.setDisable(true);
        searchButton.setDisable(true);
        frame.setCenter(Objects.requireNonNull(message));
    }

    /** 所有入口，包括快捷键、业务按钮及页签，均校验当前会话。 */
    public boolean open(String key) {
        AdminRoute target = routes.get(key);
        if (target == null || closed || !mounted) return false;
        if (!target.permitted(access)) {
            AdminFeedback.notify(surface, "没有访问权限", "当前演示身份不能打开「" + target.title() + "」。",
                PulsNotification.Tone.WARNING);
            if (route != null) {
                SidebarNav<String> selected = navItems.get(route);
                if (selected != null) sidebar.getSelectionModel().select(selected);
            }
            return false;
        }
        var tab = openTabs.get(key);
        if (tab == null || !tabs.getTabs().contains(tab)) {
            if (tab != null) discardPage(key);
            tab = createTab(target);
            openTabs.put(key, tab);
            var old = updatingTabs;
            updatingTabs = true;
            try { tabs.getTabs().add(tab); }
            finally { updatingTabs = old; }
        }
        if (!activate(target)) return false;
        var old = updatingTabs;
        updatingTabs = true;
        try { tabs.getSelectionModel().select(tab); }
        finally { updatingTabs = old; }
        return true;
    }

    /**
     * 查看当前身份可访问的页面；名称、分组和路由标识支持组合匹配。
     * 如果已有工作流弹框、加载遮罩或此窗口不可用，返回 false 并保持现状。
     */
    public boolean openRouteSearch() {
        if (!mounted || closed || searchButton.isDisabled() || !stage.isShowing()) return false;
        if (routeSearch != null && routeSearch.isShowing()) return true;
        if (surface.getChildren().stream().anyMatch(child -> child.isVisible() &&
                child.getStyleClass().contains("ap-message-box-overlay"))
                || surface.lookup(".ap-loading-mask") != null
                || surface.lookupAll(".modal-pane").stream().anyMatch(node ->
                    node instanceof ModalPane modal && modal.isDisplay())) return false;
        var allowed = routes.values().stream().filter(target -> target.permitted(access)).toList();
        var selected = new AdminRoute[1];
        var body = new RouteSearch[1];
        routeSearch = MessageBox.show(surface, new MessageBox.Options()
            .title("查找工作区页面")
            .customClass("admin-route-search-card")
            .showConfirmButton(false)
            .autofocus(false)
            .content(actions -> {
                body[0] = new RouteSearch(allowed, target -> {
                    selected[0] = target;
                    actions.confirm();
                });
                return body[0];
            }));
        var session = routeSearch;
        session.result().thenAccept(result -> {
            if (routeSearch == session) routeSearch = null;
            if (result.action() == MessageBox.Action.CONFIRM && selected[0] != null) open(selected[0].id());
        });
        surface.applyCss();
        surface.layout();
        body[0].focusSearch();
        Platform.runLater(() -> { if (routeSearch == session && session.isShowing()) body[0].focusSearch(); });
        return true;
    }

    private void dismissRouteSearch() {
        if (routeSearch != null && routeSearch.isShowing()) routeSearch.close();
    }

    /** 仅刷新当前已挂载页；不自动访问被拒绝的页面。 */
    public void refresh() {
        var current = pages.get(route);
        if (current != null && routes.get(route).permitted(access)) current.viewModel().refresh();
    }

    private HBox titlebar() {
        var brand = label(config.badge(), "orders-brand-chip");
        var title = label(config.name(), "orders-brand");
        title.setId("admin-app-title");
        title.setMaxWidth(365);
        var minimize = chrome("−", "最小化");
        minimize.setOnAction(event -> stage.setIconified(true));
        var maximize = chrome("◇", "最大化或还原");
        maximize.setOnAction(event -> toggleMaximize());
        var close = PulsCloseButton.create("关闭工作区");
        close.setId("orders-window-close");
        close.setOnAction(event -> requestClose());
        var dragArea = new HBox(12, brand, title, new Spacer());
        dragArea.setAlignment(Pos.CENTER_LEFT);
        dragArea.setMinWidth(0);
        HBox.setHgrow(dragArea, Priority.ALWAYS);
        dragArea.setOnMousePressed(event -> {
            if (!event.isPrimaryButtonDown()) return;
            dragX = event.getScreenX() - stage.getX();
            dragY = event.getScreenY() - stage.getY();
        });
        dragArea.setOnMouseDragged(event -> {
            if (!event.isPrimaryButtonDown() || maximized || resizeX != 0 || resizeY != 0) return;
            stage.setX(event.getScreenX() - dragX);
            stage.setY(event.getScreenY() - dragY);
        });
        dragArea.setOnMouseClicked(event -> {
            if (event.getButton() == javafx.scene.input.MouseButton.PRIMARY && event.getClickCount() == 2) toggleMaximize();
        });
        headerActions.setAlignment(Pos.CENTER_RIGHT);
        headerActions.setId("admin-header-actions");
        searchButton.setId("admin-route-search-open");
        searchButton.getStyleClass().add("admin-search-button");
        searchButton.setDisable(true);
        searchButton.setAccessibleText("查找工作区页面");
        searchButton.setTooltip(new Tooltip("查找页面 (" + KeyCombination.keyCombination("Shortcut+K").getDisplayText() + ")"));
        searchButton.setOnAction(_ -> openRouteSearch());
        var bar = new HBox(7, dragArea, searchButton, headerActions, minimize, maximize, close);
        bar.setId("orders-titlebar");
        bar.getStyleClass().add("orders-titlebar");
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    private void requestClose() {
        if (!config.confirmClose() || !mounted || !stage.isShowing()) {
            stage.close();
        } else if (!confirmingClose) {
            confirmingClose = true;
            AdminFeedback.confirm(surface, "退出工作区", "确认关闭当前工作区？").result().thenAccept(result -> {
                confirmingClose = false;
                if (result.action() == MessageBox.Action.CONFIRM) stage.close();
            });
        }
    }

    private Node body() {
        breadcrumb.setId("orders-breadcrumb");
        breadcrumb.getStyleClass().add("orders-breadcrumb");
        breadcrumb.setAutoNavigationEnabled(false);
        breadcrumb.setDividerFactory(crumb ->
            crumb == null || crumb == breadcrumb.getSelectedCrumb() ? null : label("/", "orders-crumb-divider"));
        breadcrumb.setOnCrumbAction(event -> {
            if (event.getSelectedCrumb() != null && event.getSelectedCrumb().getParent() == null)
                open(config.homeRoute());
        });
        tabs.setId("orders-tab-line");
        tabs.setTabDragPolicy(Tab.DragPolicy.REORDER);
        tabs.setTabClosingPolicy(Tab.ClosingPolicy.ALL_TABS);
        tabs.setAnimated(false);
        tabs.setTabMinWidth(76);
        tabs.getTabs().addListener((ListChangeListener<Tab>) change -> {
            while (change.next()) {
                if (change.wasRemoved() && !updatingTabs) Platform.runLater(this::discardClosedTabs);
            }
        });
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, old, next) -> {
            if (!updatingTabs && next != null && !next.getId().equals(route)) open(next.getId());
        });
        var quick = new TabMenuButton(tabs);
        quick.setId("orders-tabs-menu");
        quick.setAccessibleText("切换已打开页面");
        quick.setTooltip(new Tooltip("切换已打开页面"));
        tabs.setRightNode(quick);
        content.setId("orders-route-deck");
        content.getStyleClass().add("orders-content");
        content.setMinHeight(0);
        content.setMinWidth(0);
        VBox.setVgrow(content, Priority.ALWAYS);
        var navigation = new VBox(breadcrumb, tabs);
        navigation.getStyleClass().add("admin-workspace-header");
        return new VBox(navigation, content);
    }

    private void installSidebar() {
        sidebar.setId("orders-sidebar");
        sidebar.getStyleClass().add("orders-sidebar");
        sidebar.setHeader(new SidebarHeader<>(config.workspace(), label(config.badge().substring(0,
            config.badge().offsetByCodePoints(0, 1)), "orders-nav-brand")));
        sidebar.setOnItemClick(event -> {
            String key = event.getItem().getValue();
            if (key != null) open(key);
        });
    }

    private void rebuildMenu() {
        sidebar.getSelectionModel().clearSelection();
        sidebar.getItems().clear();
        navItems.clear();
        navIcons.clear();
        var groups = new LinkedHashMap<String, SidebarGroup<String>>();
        sidebar.getItems().add(new SidebarSection<>("工作台"));
        for (var target : routes.values()) {
            if (!target.permitted(access)) continue;
            var icon = label(target.icon(), "orders-nav-icon");
            icon.setId("orders-nav-" + target.id());
            var decorate = routeGraphics.get(target.id());
            var item = new SidebarNav<String>(target.title(), decorate == null ? icon : decorate.apply(icon));
            item.setValue(target.id());
            navItems.put(target.id(), item);
            navIcons.put(target.id(), icon);
            if (target.group().isEmpty()) sidebar.getItems().add(item);
            else {
                var group = groups.computeIfAbsent(target.group(), title -> {
                    var created = new SidebarGroup<String>(title, label("◇", "orders-group-icon"));
                    created.setExpanded(true);
                    sidebar.getItems().add(created);
                    return created;
                });
                group.getItems().add(item);
            }
        }
        var settings = routes.get(config.profileRoute());
        sidebar.setFooter(settings != null && settings.permitted(access) ? footer : null);
    }

    private Tab createTab(AdminRoute target) {
        var tab = new Tab(target.id(), target.title());
        tab.setPinned(config.homeRoute().equals(target.id()));
        if (tab.isPinned()) tab.setOnCloseRequest(event -> event.consume());
        var close = new MenuItem("关闭此页面");
        close.setDisable(tab.isPinned());
        close.setOnAction(event -> tabs.getTabs().remove(tab));
        var moveHome = new MenuItem("返回首页");
        moveHome.setOnAction(event -> open(config.homeRoute()));
        tab.setContextMenu(new TabContextMenu(close, moveHome));
        return tab;
    }

    private void showLanding(String preferred) {
        var home = routes.get(config.homeRoute());
        if (home != null && home.permitted(access)) open(home.id());
        var next = routes.get(preferred);
        if (next != null && next.permitted(access) && !next.id().equals(route)) open(next.id());
        if (route == null) {
            for (var target : routes.values()) {
                if (target.permitted(access) && open(target.id())) break;
            }
        }
        if (route == null) {
            var notice = label("当前会话没有可访问的页面", "orders-page-title");
            notice.setWrapText(true);
            content.getChildren().add(notice);
            content.setTopNode(notice);
        }
    }

    private void discardClosedTabs() {
        if (closed || updatingTabs) return;
        var live = tabs.getTabs();
        var removed = openTabs.entrySet().stream()
            .filter(e -> !live.contains(e.getValue())).map(Map.Entry::getKey).toList();
        for (String key : removed) {
            openTabs.remove(key);
            if (key.equals(route)) route = null;
            discardPage(key);
        }
        if (route == null && !removed.isEmpty()) showLanding(null);
    }

    private boolean activate(AdminRoute target) {
        String key = target.id();
        if (key.equals(route)) return true;
        var next = pages.get(key);
        boolean created = next == null;
        try {
            if (created) {
                next = Objects.requireNonNull(target.factory().get(), "页面工厂未返回页面");
                if (next.root().getParent() != null || next.viewModel().isClosed()) {
                    throw new IllegalStateException("页面工厂须返回新的视图和 ViewModel");
                }
                content.addChildren(Insets.EMPTY, next.root());
                pages.put(key, next);
            }
            next.viewModel().activate();
            next.viewModel().refresh();
        } catch (RuntimeException error) {
            if (created) discardPage(key);
            else if (next != null) safely(next.viewModel()::deactivate);
            var failed = openTabs.remove(key);
            var old = updatingTabs;
            updatingTabs = true;
            try {
                if (failed != null) tabs.getTabs().remove(failed);
                Tab previousTab = openTabs.get(route);
                if (previousTab != null) tabs.getSelectionModel().select(previousTab);
            } finally { updatingTabs = old; }
            System.err.println("无法加载页面 " + key + "：" + error.getMessage());
            AdminFeedback.notify(surface, "无法打开页面", "无法载入「" + target.title() + "」。",
                PulsNotification.Tone.ERROR);
            return false;
        }
        String previous = route;
        route = key;
        if (previous != null) {
            var previousPage = pages.get(previous);
            if (previousPage != null) safely(previousPage.viewModel()::deactivate);
            if (!routes.get(previous).retainWhenHidden()) discardPage(previous);
        }
        Node shown = next.root();
        content.setTopNode(shown);
        pages.values().forEach(page -> {
            page.root().setVisible(page.root() == shown);
            page.root().setManaged(page.root() == shown);
        });
        var item = navItems.get(key);
        if (item != null) {
            if (item.getParentGroup() != null) item.getParentGroup().setExpanded(true);
            sidebar.getSelectionModel().select(item);
        }
        navIcons.forEach((id, graphic) -> graphic.pseudoClassStateChanged(CURRENT, id.equals(key)));
        var home = routes.get(config.homeRoute());
        breadcrumb.setSelectedCrumb(home == null || key.equals(home.id()) || !home.permitted(access)
            ? Breadcrumbs.buildTreeModel(target.title())
            : Breadcrumbs.buildTreeModel(home.title(), target.title()));
        onNavigated.accept(key);
        return true;
    }

    private void resetForSession() {
        if (closed || !mounted) return;
        String previous = route;
        dismissRouteSearch();
        safely(onSessionChanged);
        emptyWorkspace();
        rebuildMenu();
        showLanding(previous);
    }

    private void emptyWorkspace() {
        updatingTabs = true;
        try {
            tabs.getTabs().clear();
            openTabs.clear();
            route = null;
            for (String key : List.copyOf(pages.keySet())) discardPage(key);
            content.getChildren().clear();
            breadcrumb.setSelectedCrumb(null);
        } finally {
            updatingTabs = false;
        }
    }

    private void discardPage(String key) {
        var removed = pages.remove(key);
        if (removed == null) return;
        try { safely(removed.viewModel()::close); }
        finally { content.getChildren().remove(removed.root()); }
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        dismissRouteSearch();
        searchButton.setDisable(true);
        access.principalProperty().removeListener(authorizationChanged);
        emptyWorkspace();
        notifications.close();
    }

    private static void safely(Runnable action) {
        try { action.run(); }
        catch (RuntimeException error) { System.err.println("工作区释放失败：" + error.getMessage()); }
    }

    private void toggleMaximize() {
        if (maximized) {
            if (restored != null) {
                stage.setX(restored.getMinX()); stage.setY(restored.getMinY());
                stage.setWidth(restored.getWidth()); stage.setHeight(restored.getHeight());
            }
            maximized = false;
        } else {
            restored = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
            var displays = Screen.getScreensForRectangle(stage.getX() + stage.getWidth() / 2,
                stage.getY() + stage.getHeight() / 2, 1, 1);
            Rectangle2D screen = (displays.isEmpty() ? Screen.getPrimary() : displays.getFirst()).getVisualBounds();
            stage.setX(screen.getMinX()); stage.setY(screen.getMinY());
            stage.setWidth(screen.getWidth()); stage.setHeight(screen.getHeight());
            maximized = true;
        }
    }

    private void addResizing(Scene scene) {
        scene.addEventFilter(MouseEvent.MOUSE_MOVED, event -> {
            int x = edge(event.getSceneX(), scene.getWidth()), y = edge(event.getSceneY(), scene.getHeight());
            scene.setCursor(maximized ? Cursor.DEFAULT : cursor(x, y));
        });
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (!event.isPrimaryButtonDown() || maximized) return;
            resizeX = edge(event.getSceneX(), scene.getWidth());
            resizeY = edge(event.getSceneY(), scene.getHeight());
            if (resizeX == 0 && resizeY == 0) return;
            dragX = event.getScreenX(); dragY = event.getScreenY();
            stageX = stage.getX(); stageY = stage.getY(); width = stage.getWidth(); height = stage.getHeight();
            event.consume();
        });
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {
            if (resizeX == 0 && resizeY == 0) return;
            double w = Math.max(stage.getMinWidth(), width + resizeX * (event.getScreenX() - dragX));
            double h = Math.max(stage.getMinHeight(), height + resizeY * (event.getScreenY() - dragY));
            if (resizeX < 0) stage.setX(stageX + width - w);
            if (resizeY < 0) stage.setY(stageY + height - h);
            stage.setWidth(w); stage.setHeight(h);
            event.consume();
        });
        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, _ -> { resizeX = 0; resizeY = 0; });
    }

    private static int edge(double at, double size) { return at < 6 ? -1 : at > size - 6 ? 1 : 0; }

    private static Cursor cursor(int x, int y) {
        if (x == 0) return y < 0 ? Cursor.N_RESIZE : y > 0 ? Cursor.S_RESIZE : Cursor.DEFAULT;
        if (y == 0) return x < 0 ? Cursor.W_RESIZE : Cursor.E_RESIZE;
        if (x < 0) return y < 0 ? Cursor.NW_RESIZE : Cursor.SW_RESIZE;
        return y < 0 ? Cursor.NE_RESIZE : Cursor.SE_RESIZE;
    }

    private static Button chrome(String glyph, String name) {
        var button = new Button(glyph);
        button.getStyleClass().add("orders-window-button");
        button.setAccessibleText(name);
        button.setTooltip(new Tooltip(name));
        return button;
    }

    static Label label(String text, String style) {
        var label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

}
