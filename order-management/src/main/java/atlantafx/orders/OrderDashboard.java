/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.base.controls.Card;
import atlantafx.base.controls.RingProgressIndicator;
import atlantafx.base.theme.Styles;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OperationsStore;
import atlantafx.orders.domain.OrderStore.Order;
import atlantafx.orders.domain.OrderStore.Status;
import atlantafx.orders.scaffold.access.AccessDeniedException;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.OrderAccess;
import atlantafx.orders.scaffold.access.OrderDemoProfiles;
import atlantafx.orders.scaffold.access.PermissionView;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import io.github.aevorineon.atlantafxplus.controls.PlusNotification;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/** 从持久化数据计算经营指标，不显示与记录无关的模拟报表。 */
final class OrderDashboard {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private final OrderStore store;
    private final Stage stage;
    private final AccessSession access;

    OrderDashboard(OrderStore store, Stage stage) {
        this(store, stage, new AccessSession(OrderDemoProfiles.Profile.DEMO_ADMIN.principal()));
    }

    OrderDashboard(OrderStore store, Stage stage, AccessSession access) {
        this.store = java.util.Objects.requireNonNull(store);
        this.stage = java.util.Objects.requireNonNull(stage);
        this.access = java.util.Objects.requireNonNull(access);
    }

    Node create(Runnable products, Runnable orders) {
        if (!access.allows(OrderAccess.OVERVIEW.capability())) return new Label("当前身份没有查看概览的权限。");
        List<Order> data = store.orders();
        long total = data.size();
        long awaiting = data.stream().filter(order -> order.status() == Status.CONFIRMED).count();
        var amount = data.stream().filter(order -> order.status() != Status.DRAFT && order.status() != Status.CANCELLED)
            .map(Order::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        var low = store.products().stream().filter(product -> product.available() <= 5)
            .sorted(Comparator.comparingInt(OrderStore.Product::available).thenComparing(OrderStore.Product::sku)).toList();
        var header = OrderManagementApp.label("经营概览", "orders-page-title");
        header.setId("orders-dashboard-title");
        var subtitle = OrderManagementApp.label("基于本机商品与订单台账。金额为已确认、已发货和已完成订单总额，并不代表实收款。", "orders-muted");
        subtitle.setWrapText(true);
        var csv = new Button("导出订单 CSV");
        csv.setId("orders-dashboard-export");
        PermissionView.showWhen(csv, access, OrderAccess.REPORTS_EXPORT.capability());
        csv.setOnAction(_ -> export(store.orders()));
        var ordersLink = new Button("进入订单管理");
        ordersLink.getStyleClass().add(Styles.ACCENT);
        PermissionView.showWhen(ordersLink, access, OrderAccess.ORDERS_READ.capability());
        ordersLink.setOnAction(_ -> orders.run());
        var inventoryLink = new Button("查看库存");
        PermissionView.showWhen(inventoryLink, access, OrderAccess.PRODUCTS_READ.capability());
        inventoryLink.setOnAction(_ -> products.run());
        var stats = new FlowPane(12, 12,
            kpi("订单总数", String.valueOf(total)),
            kpi("待发货", String.valueOf(awaiting)),
            kpi("已确认订单额", "¥ " + amount.toPlainString()),
            kpi("低库存商品", String.valueOf(low.size())));
        var recent = new VBox(8);
        if (data.isEmpty()) recent.getChildren().add(OrderManagementApp.label("当前没有订单。创建草稿后会显示在这里。", "orders-muted"));
        data.stream().sorted(Comparator.comparing(Order::updatedAt).reversed()).limit(7).forEach(order -> {
            var caption = new Label(order.id() + "  ·  " + order.customer());
            caption.setWrapText(true);
            caption.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(caption, Priority.ALWAYS);
            var state = OrderManagementApp.label(title(order.status()) + "  /  " + DATE.format(order.updatedAt()), "orders-muted");
            caption.setMinWidth(0);
            state.setWrapText(true);
            var row = new HBox(12, caption, state);
            row.getStyleClass().add("admin-overview-order");
            row.setAlignment(Pos.CENTER_LEFT);
            recent.getChildren().add(row);
        });
        if (!data.isEmpty()) recent.getChildren().getLast().getStyleClass().add("admin-overview-last-order");
        var inventory = new FlowPane(6, 6);
        if (low.isEmpty()) inventory.getChildren().add(OrderManagementApp.label("没有低库存商品。预警规则：可售库存 ≤ 5。", "orders-muted"));
        low.stream().limit(12).forEach(product -> inventory.getChildren().add(
            OrderManagementApp.label(product.sku() + " · " + product.name() + "：" + product.available(), "orders-signal")));
        var funnel = new VBox(8);
        for (Status value : Status.values()) {
            long count = data.stream().filter(order -> order.status() == value).count();
            var bar = new ProgressBar(total == 0 ? 0 : (double) count / total);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setAccessibleText(title(value) + " " + count);
            HBox.setHgrow(bar, Priority.ALWAYS);
            var text = new Label(title(value)); text.setMinWidth(53);
            var amountLabel = new Label(String.valueOf(count)); amountLabel.setMinWidth(32);
            var row = new HBox(10, text, bar, amountLabel); row.setAlignment(Pos.CENTER_LEFT);
            funnel.getChildren().add(row);
        }
        double done = total == 0 ? 0 : (double) data.stream().filter(o -> o.status() == Status.COMPLETED).count() / total;
        var ring = new RingProgressIndicator(done);
        ring.setPrefSize(52, 52);
        ring.setAccessibleText("完成订单占比");
        var stateSummary = new HBox(13, ring, funnel);
        stateSummary.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(funnel, Priority.ALWAYS);
        var actions = AdminSurfaces.toolbar(new FlowPane(8, 8, ordersLink, inventoryLink, csv));
        var body = AdminSurfaces.page(new VBox(16, new VBox(5, header, subtitle), actions, stats,
            card("订单状态", stateSummary), card("最近变动", recent), card("库存预警", inventory)));
        body.getStyleClass().add("orders-dashboard");
        body.setMinWidth(0);
        return AdminSurfaces.pageScroll(new ScrollPane(body));
    }

    private static Node kpi(String title, String value) {
        var metric = OrderManagementApp.label(value, "orders-kpi-value");
        metric.setWrapText(true);
        var box = AdminSurfaces.panel(new VBox(4, OrderManagementApp.label(title, "orders-muted"), metric));
        box.getStyleClass().add("admin-overview-metric");
        box.setMinWidth(154);
        box.setPrefWidth(211);
        return box;
    }

    private static Node card(String title, Node content) {
        // Card 的皮肤已有单一边界，勿在外面再调用 AdminSurfaces.panel。
        var group = new Card();
        group.getStyleClass().add("admin-overview-card");
        group.setMaxWidth(Double.MAX_VALUE);
        group.setHeader(OrderManagementApp.label(title, "orders-section"));
        group.setBody(content);
        return group;
    }

    private void export(List<Order> data) {
        if (!access.allows(OrderAccess.REPORTS_EXPORT.capability())) return;
        var chooser = new FileChooser();
        chooser.setTitle("导出订单汇总");
        chooser.setInitialFileName("orders.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV 文件", "*.csv"));
        var destination = chooser.showSaveDialog(stage);
        if (destination == null) return;
        var output = new StringBuilder("\ufeff订单号,客户,状态,合计,最近更新时间\r\n");
        for (var order : data) output.append(csv(order.id())).append(',').append(csv(order.customer())).append(',')
            .append(csv(title(order.status()))).append(',').append(order.total().toPlainString()).append(',')
            .append(csv(DATE.format(order.updatedAt()))).append("\r\n");
        var center = PlusNotification.install((StackPane)stage.getScene().getRoot());
        try {
            access.require(OrderAccess.REPORTS_EXPORT.capability());
            writeExport(destination.toPath(), store.path(), output);
            center.show("导出成功", "已写入 " + data.size() + " 条记录。");
        } catch (AccessDeniedException denied) {
            center.show("未导出报表", "当前演示角色没有导出权限。");
        } catch (IllegalArgumentException protectedDestination) {
            center.show("不能导出到工作区文件", "请选择另一个 CSV 文件，不会覆盖业务台账或锁文件。");
        } catch (IOException error) {
            center.show("导出失败", "请检查目标目录、权限和可用空间。现有文件未被截断。");
        }
    }

    static void writeExport(Path requested, Path workspace, CharSequence output) throws IOException {
        Path target = requested.toAbsolutePath().normalize();
        Path ledger = workspace.toAbsolutePath().normalize();
        Path lock = ledger.resolveSibling(ledger.getFileName() + ".lck");
        Path operations = OperationsStore.pathFor(ledger);
        Path operationsLock = OperationsStore.lockFor(ledger);
        Path suppliers = ledger.resolveSibling(ledger.getFileName() + ".suppliers");
        Path suppliersLock = suppliers.resolveSibling(suppliers.getFileName() + ".lck");
        if (isAlias(target, ledger) || isAlias(target, lock)
                || isAlias(target, operations) || isAlias(target, operationsLock)
                || isAlias(target, suppliers) || isAlias(target, suppliersLock))
            throw new IllegalArgumentException("不能覆盖订单、履约、供应商台账或锁文件");
        Path directory = target.getParent();
        if (directory == null) throw new IOException("导出需要目标文件");
        Path temporary = Files.createTempFile(directory, ".orders-csv-", ".tmp");
        try {
            Files.writeString(temporary, output, StandardCharsets.UTF_8);
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static boolean isAlias(Path target, Path source) throws IOException {
        return target.equals(source) || Files.exists(target) && Files.exists(source) && Files.isSameFile(target, source);
    }

    // Excel 兼容的 UTF-8 CSV；外部可编辑字段采用普通文本，不解释为公式。
    static String csv(String value) {
        var initial = value.stripLeading();
        if (!initial.isEmpty() && "=+-@".indexOf(initial.charAt(0)) >= 0
            || !value.isEmpty() && "\t\n\r".indexOf(value.charAt(0)) >= 0) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static String title(Status status) {
        return switch (status) {
            case DRAFT -> "草稿";
            case CONFIRMED -> "待发货";
            case SHIPPED -> "已发货";
            case COMPLETED -> "已完成";
            case CANCELLED -> "已取消";
        };
    }
}
