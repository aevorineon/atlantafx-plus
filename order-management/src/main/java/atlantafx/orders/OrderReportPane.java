/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.scaffold.access.AccessDeniedException;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.OrderDemoProfiles;
import atlantafx.orders.scaffold.access.PermissionView;
import atlantafx.orders.scaffold.ui.AdminDialogs;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import atlantafx.orders.scaffold.ui.AdminTables;
import static atlantafx.orders.scaffold.access.OrderAccess.*;
import atlantafx.base.controls.Message;
import atlantafx.base.controls.ModalPane;
import atlantafx.base.controls.Notification;
import atlantafx.base.controls.Popover;
import atlantafx.base.theme.Styles;
import atlantafx.orders.domain.OrderStore;
import atlantafx.spins.DoubleArcSpin;
import io.github.aevorineon.atlantafxplus.controls.AtlantaTable;
import io.github.aevorineon.atlantafxplus.controls.Avatar;
import io.github.aevorineon.atlantafxplus.controls.AvatarGroup;
import io.github.aevorineon.atlantafxplus.controls.Mention;
import io.github.aevorineon.atlantafxplus.controls.MessageBox;
import io.github.aevorineon.atlantafxplus.controls.OverflowTableCell;
import io.github.aevorineon.atlantafxplus.controls.PlusLoading;
import io.github.aevorineon.atlantafxplus.controls.TableColumnFilter;
import io.github.aevorineon.atlantafxplus.controls.TableColumnSummary;
import io.github.aevorineon.atlantafxplus.controls.TableDataPipeline;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/** 真实商品库存与出库数量报表；不导出客户资料。 */
final class OrderReportPane {
    private static final String SCOPE =
        "待出库来自当前已确认未发货的订单；累计出库包含已发货及已完成订单，不包含取消订单。";
    private final OrderStore store;
    private final AccessSession access;
    private final Path workspace;
    private final Stage owner;
    private final StackPane surface;
    private final StackPane root = new StackPane();
    private final VBox body = new VBox(11);
    private final VBox statusArea = new VBox();
    private final StackPane grid = new StackPane();
    private final ModalPane modal = new ModalPane(ModalPane.Z_FRONT);
    private final AtlantaTable<StockRow> table = new AtlantaTable<>();
    private final TableDataPipeline<StockRow, String> pipeline;
    private final Mention search = new Mention();
    private final AvatarGroup attentionGroup = new AvatarGroup();
    private final Label attentionLabel = new Label();
    private final TableColumnFilter<StockRow, StockBand> stockFilter;
    private List<String> catalogSkus = List.of();
    private final Button export = new Button("导出当前筛选 CSV");
    private final Button refresh = new Button("刷新报表");
    private final Button reset = new Button("重置筛选");
    private final Label resultCount = new Label();
    private final Label emptyTitle = new Label();
    private final Label emptyHint = new Label();
    private boolean busy;
    private boolean loading;
    private boolean fresh;
    private boolean reloadFailed;

    OrderReportPane(OrderStore store, Path workspace, StackPane surface, Stage owner) {
        this(store, workspace, surface, owner, new AccessSession(OrderDemoProfiles.Profile.DEMO_ADMIN.principal()));
    }

    OrderReportPane(OrderStore store, Path workspace, StackPane surface, Stage owner, AccessSession access) {
        this.access = Objects.requireNonNull(access);
        this.store = Objects.requireNonNull(store);
        this.workspace = Objects.requireNonNull(workspace);
        this.owner = Objects.requireNonNull(owner);
        this.surface = Objects.requireNonNull(surface);
        root.setId("orders-report-pane");
        root.getStylesheets().add(Objects.requireNonNull(
                OrderReportPane.class.getResource("order-report.css")).toExternalForm());

        var title = OrderManagementApp.label("经营报表", "orders-page-title");
        title.setId("orders-report-title");
        var description = new Message("库存与出库台账", SCOPE);
        description.getStyleClass().add(Styles.ACCENT);
        description.setId("orders-report-definition");
        search.setId("orders-report-sku-mention");
        search.setTriggers('#');
        search.setWhole(true);
        search.setMaxSuggestions(7);
        search.getEditor().setId("orders-report-query");
        search.getEditor().setPromptText("搜索商品，或输入 # 补全 SKU");
        search.getEditor().setAccessibleText("搜索报表中的 SKU 或商品名称");
        search.setSuggestionProvider(query -> {
            var match = query.toUpperCase(Locale.ROOT);
            return catalogSkus.stream().filter(sku -> sku.startsWith(match)).limit(7).toList();
        });
        refresh.setId("orders-report-refresh");
        refresh.setOnAction(_ -> refreshFromDisk());
        reset.setId("orders-report-reset-filters");
        reset.getStyleClass().add(Styles.FLAT);
        // 没有任何条件时不挤占窄窗的第二行；有条件时才提供重置。
        reset.visibleProperty().bind(reset.disableProperty().not());
        reset.managedProperty().bind(reset.visibleProperty());
        reset.setOnAction(_ -> resetFilters());
        export.setId("orders-report-export");
        PermissionView.showWhen(export,access,REPORTS_EXPORT.capability());
        export.getStyleClass().add(Styles.ACCENT);
        export.setOnAction(_ -> previewExport());
        var help = new Button("指标说明");
        help.setId("orders-report-help");
        attachPopover(help, root);

        table.setId("orders-report-table");
        table.setMinHeight(165);
        table.setPrefHeight(275);
        table.setMinWidth(0);
        AdminTables.frame(table);
        emptyTitle.getStyleClass().add("orders-section");
        emptyHint.getStyleClass().add("orders-muted");
        emptyHint.setWrapText(true);
        emptyHint.setMaxWidth(285);
        emptyHint.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        var empty = new VBox(5, emptyTitle, emptyHint);
        empty.setId("orders-report-empty");
        empty.setAlignment(Pos.CENTER);
        table.setPlaceholder(empty);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        var sku = column("SKU", StockRow::sku, 80);
        sku.setCellFactory(OverflowTableCell.factory(Function.identity(), "复制完整 SKU"));
        var name = column("商品", StockRow::name, 82);
        name.setCellFactory(OverflowTableCell.factory(Function.identity(), "复制完整商品名称"));
        var stock = column("现货", StockRow::stock, 52);
        var reserved = column("待出库", StockRow::reserved, 64);
        var available = column("可售", StockRow::available, 52);
        var shipped = column("累计出库", StockRow::shipped, 76);
        table.getColumns().setAll(List.of(sku, name, stock, reserved, available, shipped));

        pipeline = new TableDataPipeline<>(table, FXCollections.observableArrayList(), StockRow::sku);
        stockFilter = new TableColumnFilter<>("可售库存", pipeline, StockRow::band,
            Arrays.stream(StockBand.values())
                .map(band -> new TableColumnFilter.Option<>(band.label, band)).toList());
        stockFilter.setId("orders-report-stock-filter");
        available.setGraphic(stockFilter);
        search.textProperty().addListener((_, _, input) -> {
            applyQuery();
            updateResultState();
        });
        stockFilter.selectedValuesProperty().addListener((_, _, selected) -> updateResultState());
        available.setMinWidth(105);
        var summary = new TableColumnSummary<>(table);
        summary.setId("orders-report-summary");
        var totals = pipeline.summary(Totals::of);
        summary.setValue(sku, new SimpleStringProperty("筛选合计"));
        summary.setValue(name, Bindings.createStringBinding(() -> totals.get().skus + " 项", totals));
        summary.setValue(stock, Bindings.createStringBinding(() -> Long.toString(totals.get().stock), totals));
        summary.setValue(reserved, Bindings.createStringBinding(() -> Long.toString(totals.get().reserved), totals));
        summary.setValue(available, Bindings.createStringBinding(() -> Long.toString(totals.get().available), totals));
        summary.setValue(shipped, Bindings.createStringBinding(() -> Long.toString(totals.get().shipped), totals));

        search.setMinWidth(148);
        search.setPrefWidth(230);
        var toolbar = AdminSurfaces.toolbar(new FlowPane(8, 8, search, refresh, help, export, reset));
        toolbar.setMinWidth(0);
        resultCount.setId("orders-report-result-count");
        resultCount.getStyleClass().add("orders-muted");
        resultCount.setWrapText(true);
        var region = new VBox(0, table, summary);
        region.setMinWidth(0);
        VBox.setVgrow(table, Priority.ALWAYS);
        grid.getChildren().add(region);
        VBox.setVgrow(grid, Priority.ALWAYS);
        attentionLabel.setWrapText(true);
        attentionLabel.setMinWidth(0);
        attentionGroup.setId("orders-report-reorder-group");
        attentionGroup.setMax(4);
        attentionGroup.setOverlap(6);
        var attention = new FlowPane(8, 6, attentionLabel, attentionGroup);
        attention.setAlignment(Pos.CENTER_LEFT);
        var attentionPanel = AdminSurfaces.panel(new VBox(6, OrderManagementApp.label("补货关注", "orders-section"), attention));
        statusArea.visibleProperty().bind(Bindings.isNotEmpty(statusArea.getChildren()));
        statusArea.managedProperty().bind(statusArea.visibleProperty());
        body.getChildren().setAll(title, description, attentionPanel, toolbar, statusArea, grid, resultCount);
        body.getStyleClass().add("orders-report-body");
        AdminSurfaces.page(body);
        body.setMinWidth(0);
        var scroll = new ScrollPane(body);
        scroll.setId("orders-report-scroll");
        scroll.getStyleClass().add("orders-dashboard-scroll");
        AdminSurfaces.pageScroll(scroll);
        scroll.setFitToHeight(true);
        scroll.setMinWidth(0);

        modal.setId("orders-report-export-modal");
        modal.getStyleClass().add("orders-modal");
        // 页内确认卡只需一个稳定位置；滚动容器里跳过缩放动效。
        modal.setInTransitionFactory(null);
        modal.setOutTransitionFactory(null);
        modal.setManaged(false);
        modal.setMouseTransparent(true);
        modal.displayProperty().addListener((_, wasShowing, showing) -> {
            modal.setManaged(showing);
            modal.setMouseTransparent(!showing);
            scroll.setDisable(showing);
            if (!showing && root.getScene() != null) export.requestFocus();
        });
        root.getChildren().setAll(scroll, modal);
        root.sceneProperty().addListener((_, old, scene) -> {
            if (scene == null && modal.isDisplay()) modal.hide(true);
        });
        root.visibleProperty().addListener((_, _, showing) -> {
            if (!showing && modal.isDisplay()) modal.hide(true);
        });
        table.getItems().addListener(reportListListener);
        refresh();
    }

    Node view() {
        return root;
    }

    void refresh() {
        if (loading) return;
        if (!access.allows(REPORTS_READ.capability())) {
            catalogSkus = List.of();
            pipeline.replaceRows(List.of());
            rebuildAttention(List.of());
            fresh = false;
            updateResultState();
            return;
        }
        if (reloadFailed) {
            if (root.getScene() != null) refreshFromDisk();
        } else {
            installSnapshot(snapshot());
        }
    }

    private record ReportSnapshot(List<OrderStore.CatalogProduct> catalog, List<OrderStore.Order> orders) { }

    private ReportSnapshot snapshot() {
        // 同一内存版本中的库存、预留和订单才可用于同一张报表。
        synchronized (store) {
            return new ReportSnapshot(store.catalogProducts(), store.orders());
        }
    }

    private void installSnapshot(ReportSnapshot state) {
        var catalog = state.catalog();
        catalogSkus = catalog.stream().map(item -> item.product().sku()).toList();
        applyQuery();
        pipeline.replaceRows(rows(catalog.stream().map(OrderStore.CatalogProduct::product).toList(), state.orders()));
        rebuildAttention(catalog);
        fresh = true;
        reloadFailed = false;
        updateResultState();
    }

    private static String queryText(String value) {
        return Objects.requireNonNullElse(value, "").strip().toLowerCase(Locale.ROOT);
    }

    private void applyQuery() {
        var key = queryText(search.getText());
        if (key.isEmpty() || key.equals("#")) {
            pipeline.setFilter(null);
        } else if (key.startsWith("#")) {
            var requestedSku = key.substring(1).toUpperCase(Locale.ROOT);
            boolean exact = catalogSkus.contains(requestedSku);
            pipeline.setFilter(row -> exact ? row.sku().equals(requestedSku) : row.sku().startsWith(requestedSku));
        } else {
            pipeline.setFilter(row -> row.sku().toLowerCase(Locale.ROOT).contains(key)
                || row.name().toLowerCase(Locale.ROOT).contains(key));
        }
    }

    private void resetFilters() {
        search.setText("");
        stockFilter.setSelectedValues(Set.of());
        search.getEditor().requestFocus();
    }

    private void updateResultState() {
        int count = table.getItems().size();
        refresh.setDisable(loading);
        export.setDisable(busy || loading || !fresh || count == 0);
        reset.setDisable(Objects.toString(search.getText(), "").isEmpty()
            && stockFilter.selectedValuesProperty().get().isEmpty());
        var counts = count + " / " + catalogSkus.size() + " 项商品";
        if (loading) resultCount.setText("正在读取工作区…");
        else if (!fresh && !catalogSkus.isEmpty()) resultCount.setText("显示上次读取的数据：" + counts);
        else resultCount.setText("显示 " + counts);
        if (!fresh) {
            emptyTitle.setText("报表数据尚未就绪");
            emptyHint.setText("刷新报表后重试。");
        } else if (catalogSkus.isEmpty()) {
            emptyTitle.setText("暂无商品库存");
            emptyHint.setText("在商品与库存页登记商品后，这里会显示库存和出库统计。");
        } else {
            emptyTitle.setText("没有匹配的商品");
            emptyHint.setText("修改关键词、库存条件，或重置筛选后再试。");
        }
    }

    private void refreshFromDisk() {
        if (!access.allows(REPORTS_READ.capability()) || loading) return;
        loading = true;
        statusArea.getChildren().clear();
        updateResultState();
        var mask = PlusLoading.show(grid, new PlusLoading.Options("正在读取库存与出库数据…", true,
            DoubleArcSpin::create, null, null, null));
        var work = new Task<ReportSnapshot>() {
            @Override protected ReportSnapshot call() throws IOException {
                synchronized (store) {
                    store.refresh();
                    return snapshot();
                }
            }
        };
        work.setOnSucceeded(_ -> {
            loading = false;
            mask.close();
            if (access.allows(REPORTS_READ.capability())) installSnapshot(work.getValue());
            else updateResultState();
        });
        work.setOnFailed(_ -> {
            loading = false;
            fresh = false;
            reloadFailed = true;
            mask.close();
            updateResultState();
            if (access.allows(REPORTS_READ.capability())) {
                publish("无法读取工作区。保留上次读取的记录，成功刷新前不会导出。", Styles.DANGER, null);
            }
        });
        Thread.ofVirtual().name("orders-report-refresh").start(work);
    }

    private void rebuildAttention(List<OrderStore.CatalogProduct> catalog) {
        var reorder = catalog.stream().filter(OrderStore.CatalogProduct::needsReorder)
            .sorted(Comparator.comparingInt((OrderStore.CatalogProduct item) -> item.product().available())
                .thenComparing(item -> item.product().sku())).toList();
        attentionLabel.setText(reorder.isEmpty() ? "没有商品达到补货线。" :
            "达到各商品补货线：" + reorder.size() + " 项（显示前 " + Math.min(reorder.size(), 8) + " 项）");
        attentionGroup.setManaged(!reorder.isEmpty());
        attentionGroup.setVisible(!reorder.isEmpty());
        attentionGroup.getAvatars().setAll(reorder.stream().limit(8).map(item -> {
            var product = item.product();
            // 默认以 SKU 尾段标识货品；有本地封面时优先展示图片。
            var initials = product.sku().substring(Math.max(0, product.sku().length() - 3));
            var thumb = new Avatar(initials, 32);
            thumb.setAvatarShape(Avatar.Shape.SQUARE);
            if (item.details().hasCover()) {
                try (var bytes = new ByteArrayInputStream(item.details().cover())) {
                    var image = new Image(bytes, 32, 32, true, true);
                    if (!image.isError()) thumb.setImage(image);
                } catch (IOException ignored) {
                    // 内存输入流不会因读写磁盘失败；这里保留安全回退。
                }
            }
            var hint = product.sku() + " · " + product.name() + " · 可售 " + product.available() + " 件";
            Tooltip.install(thumb, new Tooltip(hint));
            thumb.setAccessibleRole(AccessibleRole.BUTTON);
            thumb.setAccessibleText("定位 " + hint);
            thumb.setFocusTraversable(true);
            Runnable locate = () -> {
                stockFilter.setSelectedValues(Set.of());
                search.setText("#" + product.sku());
                table.getItems().stream().filter(row -> row.sku().equals(product.sku())).findFirst().ifPresent(row -> {
                    table.getSelectionModel().select(row);
                    table.scrollTo(row);
                });
            };
            thumb.setOnMouseClicked(event -> {
                if (event.isPrimaryButtonDown() || event.getButton() == javafx.scene.input.MouseButton.PRIMARY)
                    locate.run();
            });
            thumb.setOnKeyPressed(event -> {
                if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
                    event.consume();
                    locate.run();
                }
            });
            return thumb;
        }).toList());
    }

    // 使用同一监听器；在首次构造后安装一次，刷新不会重复注册。
    private final javafx.collections.ListChangeListener<StockRow> reportListListener =
        ignored -> updateResultState();

    private static <T> TableColumn<StockRow, T> column(String label, Function<StockRow, T> read, double width) {
        var result = new TableColumn<StockRow, T>(label);
        result.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(read.apply(data.getValue())));
        result.setPrefWidth(width + 25);
        result.setMinWidth(width);
        return result;
    }

    private static void attachPopover(Button owner, Node scope) {
        var title = OrderManagementApp.label("库存口径", "orders-section");
        var detail = new Label("现货包含待出库的预留量。可售 = 现货 − 待出库。"
            + "筛选不改变报表口径；导出只包含表格中匹配的商品，采用当前排序。");
        detail.setWrapText(true);
        detail.setMaxWidth(250);
        var text = new VBox(8, title, detail);
        text.setPadding(new Insets(13));
        var popover = new Popover(text);
        popover.setArrowLocation(Popover.ArrowLocation.TOP_CENTER);
        popover.setDetachable(false);
        popover.setCloseButtonEnabled(false);
        owner.setOnAction(_ -> {
            if (popover.isShowing()) popover.hide();
            else popover.show(owner);
        });
        owner.sceneProperty().addListener((_, old, scene) -> {
            if (scene == null && popover.isShowing()) popover.hide();
        });
        scope.visibleProperty().addListener((_, _, shown) -> {
            if (!shown && popover.isShowing()) popover.hide();
        });
    }

    private void previewExport() {
        if (!access.allows(REPORTS_EXPORT.capability()) || busy || loading || !fresh || table.getItems().isEmpty()) return;
        var selection = List.copyOf(table.getItems());
        var detail = new Label("将导出当前筛选的 " + selection.size() + " 项商品（库存与数量）。");
        detail.setWrapText(true);
        var privacy = new Label("不包含客户资料。接下来选择保存位置。");
        privacy.setWrapText(true);
        for (var line : List.of(detail, privacy)) line.setMinHeight(Region.USE_PREF_SIZE);
        var cancel = new Button("取消");
        cancel.setId("orders-report-export-cancel");
        cancel.setCancelButton(true);
        var next = new Button("选择保存位置");
        next.setId("orders-report-export-choose");
        next.getStyleClass().add(Styles.ACCENT);
        cancel.setOnAction(_ -> modal.hide(true));
        next.setOnAction(_ -> {
            modal.hide(true);
            Platform.runLater(() -> chooseExport(selection));
        });
        var body = new VBox(7, detail, privacy);
        var actions = new HBox(8, cancel, next);
        actions.setAlignment(Pos.CENTER_RIGHT);
        var dialog = AdminDialogs.modal(modal, "确认导出库存报表", body, actions, 430);
        dialog.setId("orders-report-export-preview");
        AdminDialogs.closeButton(dialog).setId("orders-report-modal-close");
        AdminDialogs.show(modal, dialog);
        Platform.runLater(cancel::requestFocus);
    }

    private void chooseExport(List<StockRow> selection) {
        if (!access.allows(REPORTS_EXPORT.capability()) || busy || loading || !fresh
                || root.getScene() == null || !root.isVisible() || !owner.isShowing()) return;
        var chooser = new FileChooser();
        chooser.setTitle("保存库存与出库报表");
        chooser.setInitialFileName("stock-movement.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV 文件", "*.csv"));
        var picked = chooser.showSaveDialog(owner);
        if (picked != null) writeAsync(picked.toPath(), selection);
    }

    private void writeAsync(Path target, List<StockRow> selection) {
        if (!access.allows(REPORTS_EXPORT.capability()) || loading || busy || !fresh) return;
        busy = true;
        export.setDisable(true);
        statusArea.getChildren().clear();
        var spinner = DoubleArcSpin.create();
        spinner.setId("orders-report-export-spin");
        spinner.autostart(true);
        var overlay = PlusLoading.show(grid,
            new PlusLoading.Options("正在写入报表…", true, () -> spinner, null, null, spinner::stop));
        var work = new Task<Void>() {
            @Override protected Void call() throws IOException {
                String csv = toCsv(selection);
                access.require(REPORTS_EXPORT.capability());
                OrderDashboard.writeExport(target, workspace, csv);
                return null;
            }
        };
        work.setOnSucceeded(_ -> {
            finish(overlay);
            if (access.allows(REPORTS_READ.capability()) && root.getScene() != null) {
                publish("报表已导出，共 " + selection.size() + " 项商品。", Styles.SUCCESS, target.toAbsolutePath());
            }
        });
        work.setOnFailed(_ -> {
            finish(overlay);
            String reason = switch (work.getException()) {
                case AccessDeniedException denied -> "当前演示角色没有导出报表权限。";
                case IllegalArgumentException invalid -> "不能写到工作区数据或锁文件。请选择其他 CSV 文件。";
                default -> "无法保存报表，请检查目标目录权限和磁盘空间。";
            };
            if (!access.allows(REPORTS_READ.capability()) || root.getScene() == null) return;
            if (root.isVisible() && surface.getScene() != null && owner.isShowing()) {
                MessageBox.alert(surface, reason, "报表未导出",
                    options -> options.type(MessageBox.Tone.ERROR).confirmButtonText("知道了"));
            } else {
                publish(reason, Styles.DANGER, null);
            }
        });
        var writer = new Thread(work, "order-stock-report-export");
        writer.setDaemon(true);
        writer.start();
    }

    private void finish(PlusLoading overlay) {
        overlay.close();
        busy = false;
        updateResultState();
    }

    private void publish(String text, String tone, Path destination) {
        var notification = new Notification(text);
        notification.setId("orders-report-export-notification");
        notification.getStyleClass().add(tone);
        notification.setMaxWidth(Double.MAX_VALUE);
        var dismiss = new Button("关闭");
        dismiss.setOnAction(_ -> statusArea.getChildren().clear());
        if (destination != null) {
            var copy = new Button("复制保存路径");
            copy.setOnAction(_ -> {
                var content = new ClipboardContent();
                content.putString(destination.toString());
                if (Clipboard.getSystemClipboard().setContent(content)) {
                    copy.setText("已复制");
                }
            });
            notification.setPrimaryActions(copy, dismiss);
        } else {
            notification.setPrimaryActions(dismiss);
        }
        statusArea.getChildren().setAll(notification);
        // 正常完成或失败提示贴近导出区，无需在窄窗滚动到底查找反馈。
        VBox.setMargin(notification, new Insets(0, 0, 3, 0));
    }

    static List<StockRow> rows(List<OrderStore.Product> stock, List<OrderStore.Order> orders) {
        Map<String, Long> shipped = new HashMap<>();
        for (var order : orders) {
            if (order.status() != OrderStore.Status.SHIPPED && order.status() != OrderStore.Status.COMPLETED) continue;
            for (var line : order.lines()) shipped.merge(line.sku(), (long) line.quantity(), Long::sum);
        }
        return stock.stream()
            .map(p -> new StockRow(p.sku(), p.name(), p.stock(), p.reserved(), p.available(),
                shipped.getOrDefault(p.sku(), 0L)))
            .toList();
    }

    static String toCsv(List<StockRow> rows) {
        var out = new StringBuilder("\ufeffSKU,商品,现货,待出库,可售,累计出库\r\n");
        for (var row : rows) {
            out.append(OrderDashboard.csv(row.sku)).append(',').append(OrderDashboard.csv(row.name)).append(',')
                .append(row.stock).append(',').append(row.reserved).append(',').append(row.available).append(',')
                .append(row.shipped).append("\r\n");
        }
        return out.toString();
    }

    private enum StockBand {
        EMPTY("无库存"), LOW("低库存（1–5 件）"), NORMAL("充足（6 件起）");
        final String label;

        StockBand(String label) {
            this.label = label;
        }
    }

    record StockRow(String sku, String name, long stock, long reserved, long available, long shipped) {
        StockBand band() {
            return available == 0 ? StockBand.EMPTY : available <= 5 ? StockBand.LOW : StockBand.NORMAL;
        }
    }

    record Totals(int skus, long stock, long reserved, long available, long shipped) {
        static Totals of(List<StockRow> rows) {
            long stock = 0, reserved = 0, available = 0, shipped = 0;
            for (var row : rows) {
                stock += row.stock;
                reserved += row.reserved;
                available += row.available;
                shipped += row.shipped;
            }
            return new Totals(rows.size(), stock, reserved, available, shipped);
        }
    }
}
