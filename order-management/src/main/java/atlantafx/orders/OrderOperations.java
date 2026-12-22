/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.scaffold.access.AccessDeniedException;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.OrderDemoProfiles;
import atlantafx.orders.scaffold.access.PermissionView;
import atlantafx.orders.scaffold.ui.AdminFeedback;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import atlantafx.orders.scaffold.ui.AdminTables;
import static atlantafx.orders.scaffold.access.OrderAccess.*;
import atlantafx.base.controls.Calendar;
import atlantafx.base.controls.CaptionMenuItem;
import atlantafx.base.controls.CustomTextField;
import atlantafx.base.controls.MaskTextField;
import atlantafx.base.controls.Message;
import atlantafx.base.controls.Popover;
import atlantafx.base.controls.SegmentedControl;
import atlantafx.base.controls.SelectableTextFlow;
import atlantafx.base.controls.Tab;
import atlantafx.base.controls.TabContextMenu;
import atlantafx.base.controls.TabLine;
import atlantafx.base.controls.TabMenuButton;
import atlantafx.base.controls.ToggleLabel;
import atlantafx.base.theme.Styles;
import atlantafx.orders.domain.OperationsStore;
import atlantafx.orders.domain.OperationsStore.Entry;
import atlantafx.orders.domain.OperationsStore.Outcome;
import atlantafx.orders.domain.OperationsStore.Plan;
import atlantafx.orders.domain.OperationsStore.Priority;
import atlantafx.orders.domain.OperationsStore.Review;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Order;
import atlantafx.orders.domain.OrderStore.Status;
import atlantafx.spins.DoubleArcSpin;
import io.github.aevorineon.atlantafxplus.controls.AtlantaDescriptions;
import io.github.aevorineon.atlantafxplus.controls.AtlantaSpanReport;
import io.github.aevorineon.atlantafxplus.controls.AtlantaTable;
import io.github.aevorineon.atlantafxplus.controls.Badge;
import io.github.aevorineon.atlantafxplus.controls.Countdown;
import io.github.aevorineon.atlantafxplus.controls.Popconfirm;
import io.github.aevorineon.atlantafxplus.controls.PlusForm;
import io.github.aevorineon.atlantafxplus.controls.PlusInputOtp;
import io.github.aevorineon.atlantafxplus.controls.PlusLoading;
import io.github.aevorineon.atlantafxplus.controls.PlusMessageToast;
import io.github.aevorineon.atlantafxplus.controls.PlusNotification;
import io.github.aevorineon.atlantafxplus.controls.Rate;
import io.github.aevorineon.atlantafxplus.controls.Statistic;
import io.github.aevorineon.atlantafxplus.controls.Timeline;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.util.Duration;

/** 真实订单的履约计划、交接复核和售后回访。 */
final class OrderOperations {
    private static final ZoneId ZONE = ZoneId.systemDefault();
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withZone(ZONE);
    private final OrderStore orders;
    private final OperationsStore operations;
    private final StackPane surface;
    private final BiConsumer<String, String> desktopReminder;
    private final ScrollPane view;
    private final AccessSession access;
    private final StackPane content = new StackPane();
    private final VBox pages = new VBox(12);
    private final VBox details = new VBox(10);
    private final VBox report = new VBox(8);
    private final Calendar calendar = new Calendar(LocalDate.now());
    private final VBox calendarPanel = new VBox(8);
    private final GridPane fulfillmentLayout = new GridPane();
    private final Button reset = new Button("重置筛选");
    private final Label resultCount = new Label();
    private final Label queueEmptyTitle = new Label();
    private final Label queueEmptyHint = new Label();
    private Row detailsRow;
    private AtlantaDescriptions itemDescription;
    private boolean detailsReviewMode;
    private boolean narrowLayout;
    private Boolean twoColumns;
    private final Tab work = new Tab("履约安排");
    private final Tab after = new Tab("售后回访");
    private final TabLine tabs = new TabLine(work, after);
    private final AtlantaTable<Row> queue = new AtlantaTable<>();
    private final ToggleGroup filterGroup = new ToggleGroup();
    private final ToggleLabel all = new ToggleLabel("全部");
    private final ToggleLabel due = new ToggleLabel("选中日期");
    private final ToggleLabel open = new ToggleLabel("待复核");
    private final SegmentedControl filters = new SegmentedControl(all, due, open);
    private final CustomTextField search = new CustomTextField();
    private final Label status = new Label();
    private final Statistic pending = new Statistic("未安排", 0);
    private final Statistic planned = new Statistic("待交接", 0);
    private final Statistic verified = new Statistic("已复核", 0);
    private final Statistic callbacks = new Statistic("待回访", 0);
    private final Badge urgent = new Badge(new Label("待处理加急"));
    private final Button reload = new Button("刷新运营数据");
    private Map<String, Entry> entries = Map.of();
    private List<Order> snapshot = List.of();
    private boolean updating;
    private boolean dataAvailable;
    private boolean loading;
    private final ObjectProperty<Map<LocalDate, Long>> markedDates = new SimpleObjectProperty<>(Map.of());

    private record Row(Order order, Plan plan, Review review) {}

    OrderOperations(OrderStore store, Path data, StackPane surface, BiConsumer<String, String> desktopReminder) {
        this(store, data, surface, desktopReminder, new AccessSession(OrderDemoProfiles.Profile.DEMO_ADMIN.principal()));
    }

    OrderOperations(OrderStore store, Path data, StackPane surface, BiConsumer<String, String> desktopReminder,
                    AccessSession access) {
        this.access = Objects.requireNonNull(access);
        this.orders = Objects.requireNonNull(store);
        if (!store.path().equals(data.toAbsolutePath().normalize())) throw new IllegalArgumentException("运营与订单工作区路径不一致。");
        this.operations = new OperationsStore(orders);
        this.surface = Objects.requireNonNull(surface);
        this.desktopReminder = Objects.requireNonNull(desktopReminder);
        this.view = new ScrollPane(pages);
        configure();
    }

    Node view() { return view; }

    /** 导航刷新与异步刷新共用相同渲染；切换模块不写入记录。 */
    void refresh() {
        if (!access.allows(OPERATIONS_READ.capability())) return;
        if (loading) return;
        try {
            orders.refresh();
            install(orders.orders(), operations.snapshot());
        } catch (IOException error) {
            failLoad(error);
        }
    }

    private void configure() {
        tabs.setId("operations-tabs");
        tabs.setTabClosingPolicy(Tab.ClosingPolicy.NO_TABS);
        var workRefresh = new MenuItem("刷新运营数据");
        var reviewRefresh = new MenuItem("刷新运营数据");
        workRefresh.setOnAction(event -> refreshAsynchronously());
        reviewRefresh.setOnAction(event -> refreshAsynchronously());
        work.setContextMenu(new TabContextMenu(new CaptionMenuItem("履约工作区"), workRefresh));
        after.setContextMenu(new TabContextMenu(new CaptionMenuItem("回访工作区"), reviewRefresh));
        tabs.setRightNode(new TabMenuButton(tabs));
        tabs.getSelectionModel().select(work);
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, old, value) -> render(false));

        filters.setToggleGroup(filterGroup);
        filterGroup.selectToggle(all);
        filterGroup.selectedToggleProperty().addListener((obs, old, value) -> {
            if (value == null) filterGroup.selectToggle(old == null ? all : old);
            else render(true);
        });
        due.setId("operations-filter-date");
        open.setId("operations-filter-open");
        calendar.setId("operations-calendar");
        calendar.valueProperty().addListener((obs, old, date) -> render(true));
        calendar.setPrefWidth(275);
        calendar.setDayCellFactory(ignore -> new DateCell() {
            private final InvalidationListener marksChanged = observable -> mark();
            {
                markedDates.addListener(new WeakInvalidationListener(marksChanged));
            }
            @Override public void updateItem(LocalDate day, boolean empty) {
                super.updateItem(day, empty);
                mark();
            }
            private void mark() {
                var count = isEmpty() || getItem() == null ? null : markedDates.get().get(getItem());
                pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("has-operations-work"), count != null);
                setTooltip(count == null ? null : new Tooltip(count + " 个待发货订单已安排至这天"));
            }
        });
        search.setId("operations-search");
        search.setPromptText("搜索单号、客户、负责人或库位");
        search.setAccessibleText("搜索运营订单");
        search.setPrefColumnCount(17);
        search.setLeft(label("⌕", "orders-muted"));
        var clear = new Button("清空");
        clear.getStyleClass().add(Styles.FLAT);
        clear.setAccessibleText("清空运营搜索");
        clear.visibleProperty().bind(search.textProperty().isNotEmpty());
        clear.managedProperty().bind(clear.visibleProperty());
        clear.setOnAction(event -> search.clear());
        search.setRight(clear);
        search.textProperty().addListener((obs, old, value) -> render(true));
        urgent.setTone(Badge.Tone.WARNING);

        configureQueue();
        var head = label("履约与售后", "orders-page-title");
        head.setId("operations-title");
        status.getStyleClass().add("orders-muted");
        status.setWrapText(true);
        reload.setId("operations-refresh");
        reload.setOnAction(event -> refreshAsynchronously());
        var help = new Button("履约规则");
        var tips = new Message("本地履约说明", "订单确认后可安排备货。工作日历按本机日期显示，每日 17:00 为工作台约定截止时间。交接只复核实物标签，不会代替订单发货或扣库存。");
        tips.setPrefWidth(328);
        var popover = new Popover(tips);
        popover.setDetachable(false);
        help.setOnAction(event -> {
            if (popover.isShowing()) popover.hide();
            else popover.show(help);
        });
        view.visibleProperty().addListener((_, _, showing) -> {
            if (!showing && popover.isShowing()) popover.hide();
        });
        view.sceneProperty().addListener((_, _, scene) -> {
            if (scene == null && popover.isShowing()) popover.hide();
        });
        var summary = new FlowPane(14, 10, pending, planned, verified, callbacks, urgent);
        reset.setId("operations-reset-filters");
        reset.getStyleClass().add(Styles.FLAT);
        reset.setOnAction(_ -> resetFilters());
        var actions = AdminSurfaces.toolbar(new FlowPane(8, 8, search, reload, help, reset));
        actions.setMinWidth(0);
        var results = new VBox(8, filters, queue, resultCount);
        results.setMinWidth(0);
        resultCount.getStyleClass().add("orders-muted");
        resultCount.setWrapText(true);
        resultCount.setId("operations-result-count");
        var calendarTitle = label("履约日历", "orders-section");
        calendarTitle.setLabelFor(calendar);
        calendarPanel.getChildren().setAll(calendarTitle, calendar);
        AdminSurfaces.panel(calendarPanel);
        calendarPanel.setMinWidth(230);
        calendarPanel.setMaxHeight(VBox.USE_PREF_SIZE);
        calendar.setMaxWidth(Double.MAX_VALUE);
        fulfillmentLayout.setHgap(14);
        fulfillmentLayout.setVgap(14);
        fulfillmentLayout.setMinWidth(0);
        fulfillmentLayout.getChildren().setAll(calendarPanel, results);
        setLayout(false);
        fulfillmentLayout.widthProperty().addListener((_, _, width) -> {
            boolean narrow = width.doubleValue() < 724;
            if (narrow != narrowLayout) {
                narrowLayout = narrow;
                setLayout(reviewMode());
                if (itemDescription != null) itemDescription.setColumns(narrow ? 2 : 3);
            }
        });
        content.getChildren().setAll(new VBox(14, fulfillmentLayout, report, details));
        pages.getChildren().setAll(head, status, summary, tabs, actions, content);
        pages.getStyleClass().add("orders-operations");
        AdminSurfaces.page(pages);
        AdminSurfaces.pageScroll(view);
        view.setMinWidth(0);
        view.setId("operations-view");
        view.getStyleClass().add("orders-dashboard-scroll");
        view.getStylesheets().add(Objects.requireNonNull(OrderOperations.class.getResource("order-operations.css")).toExternalForm());
        render(false);
    }

    private void setLayout(boolean review) {
        var results = fulfillmentLayout.getChildren().get(1);
        boolean separateCalendar = !review && !narrowLayout;
        if (Objects.equals(twoColumns, separateCalendar)) return;
        twoColumns = separateCalendar;
        var fill = new ColumnConstraints(0, 320, Double.MAX_VALUE);
        fill.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        if (separateCalendar) {
            var calendarColumn = new ColumnConstraints(230, 252, 275);
            fulfillmentLayout.getColumnConstraints().setAll(calendarColumn, fill);
            GridPane.setConstraints(results, 1, 0);
            GridPane.setConstraints(calendarPanel, 0, 0);
        } else {
            fulfillmentLayout.getColumnConstraints().setAll(fill);
            GridPane.setConstraints(results, 0, 0);
            GridPane.setConstraints(calendarPanel, 0, 1);
        }
    }

    private void resetFilters() {
        search.clear();
        filterGroup.selectToggle(all);
        search.requestFocus();
    }

    private void configureQueue() {
        queue.setId("operations-queue");
        queue.setStriped(true);
        queue.setPrefHeight(252);
        queue.setMinHeight(182);
        queue.setMinWidth(0);
        queue.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        AdminTables.frame(queue);
        queueEmptyTitle.getStyleClass().add("orders-section");
        queueEmptyHint.getStyleClass().add("orders-muted");
        queueEmptyHint.setWrapText(true);
        queueEmptyHint.setMaxWidth(280);
        queueEmptyHint.setAlignment(javafx.geometry.Pos.CENTER);
        queueEmptyHint.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        var empty = new VBox(5, queueEmptyTitle, queueEmptyHint);
        empty.setAlignment(javafx.geometry.Pos.CENTER);
        empty.setId("operations-queue-empty");
        queue.setPlaceholder(empty);
        queue.addOverflowColumn("订单 / 客户", row -> shortId(row.order.id()) + " · " + row.order.customer(), Function.identity())
            .setPrefWidth(265);
        queue.addColumn("履约日期", row -> row.plan == null ? "未排期" : row.plan.date().toString()).setPrefWidth(110);
        queue.addColumn("进度", this::stageText).setPrefWidth(116);
        queue.setRowTone(row -> needsUrgent(row) ? AtlantaTable.RowTone.WARNING : AtlantaTable.RowTone.NONE);
        queue.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (!updating) showDetails(row);
        });
    }

    private void install(List<Order> rows, Map<String, Entry> state) {
        dataAvailable = true;
        this.snapshot = rows;
        this.entries = state;
        status.setText("安排备货、复核交接与记录回访。数据仅保存在当前工作区，不联络客户或承运方。");
        render(true);
    }

    private void failLoad(Exception error) {
        snapshot = List.of();
        entries = Map.of();
        dataAvailable = false;
        status.setText("运营数据无法读取。原记录未修改。 " + message(error));
        render(false);
    }

    private void refreshAsynchronously() {
        if (!access.allows(OPERATIONS_READ.capability())) return;
        if (loading) return;
        loading = true;
        reload.setDisable(true);
        var mask = PlusLoading.show(content, new PlusLoading.Options("正在读取工作区…", true, DoubleArcSpin::create,
            null, null, null));
        var task = new Task<ReadState>() {
            @Override protected ReadState call() throws IOException {
                orders.refresh();
                return new ReadState(orders.orders(), operations.snapshot());
            }
        };
        task.setOnSucceeded(event -> {
            loading = false;
            mask.close();
            reload.setDisable(false);
            if (access.allows(OPERATIONS_READ.capability())) install(task.getValue().orders, task.getValue().entries);
        });
        task.setOnFailed(event -> {
            loading = false;
            mask.close();
            reload.setDisable(false);
            var failure = task.getException();
            if (access.allows(OPERATIONS_READ.capability()))
                failLoad(failure instanceof Exception problem ? problem : new IOException("无法读取运营记录"));
        });
        Thread.ofVirtual().name("orders-operations-refresh").start(task);
    }

    private record ReadState(List<Order> orders, Map<String, Entry> entries) {}

    private boolean reviewMode() { return tabs.getSelectionModel().getSelectedItem() == after; }

    private void render(boolean preserve) {
        if (loading) return;
        var selection = preserve ? queue.getSelectionModel().getSelectedItem() : null;
        var mode = reviewMode();
        var rows = snapshot.stream().filter(order -> mode ? order.status() == Status.COMPLETED : order.status() == Status.CONFIRMED)
            .map(this::row).toList();
        var text = Objects.toString(search.getText(), "").strip().toLowerCase(Locale.ROOT);
        var displayed = rows.stream().filter(row -> matches(row, text))
            .filter(row -> mode || filterGroup.getSelectedToggle() == all
                || (filterGroup.getSelectedToggle() == due && row.plan != null && row.plan.date().equals(calendar.getValue()))
                || (filterGroup.getSelectedToggle() == open && (row.plan == null || row.plan.verifiedAt() == null)))
            .sorted(Comparator.comparing((Row row) -> !needsUrgent(row))
                .thenComparing(row -> row.plan == null ? LocalDate.MAX : row.plan.date())
                .thenComparing(row -> row.order.createdAt(), Comparator.reverseOrder())
                .thenComparing(row -> row.order.id()))
            .toList();
        var realPlans = snapshot.stream().filter(order -> order.status() == Status.CONFIRMED).map(this::row).toList();
        pending.setValue(realPlans.stream().filter(row -> row.plan == null).count());
        planned.setValue(realPlans.stream().filter(row -> row.plan != null && row.plan.verifiedAt() == null).count());
        verified.setValue(snapshot.stream().filter(order -> order.status() != Status.CANCELLED).map(this::row)
            .filter(row -> row.plan != null && row.plan.verifiedAt() != null).count());
        callbacks.setValue(snapshot.stream().filter(order -> order.status() == Status.COMPLETED)
            .map(this::row).filter(row -> row.review == null || row.review.outcome() == Outcome.RETRY).count());
        urgent.setCount((int) realPlans.stream().filter(OrderOperations::needsUrgent).count());

        boolean filtered = !text.isEmpty() || (!mode && filterGroup.getSelectedToggle() != all);
        reset.setDisable(!filtered);
        if (!dataAvailable) {
            queueEmptyTitle.setText("运营记录尚未就绪");
            queueEmptyHint.setText("使用“刷新运营数据”重新读取工作区。");
        } else if (!rows.isEmpty()) {
            queueEmptyTitle.setText("没有匹配的订单");
            queueEmptyHint.setText("调整查询条件，或重置筛选查看完整队列。");
        } else {
            queueEmptyTitle.setText(mode ? "暂无可回访订单" : "暂无待发货订单");
            queueEmptyHint.setText(mode ? "已完成的订单会出现在这里。" : "已确认、尚未登记发货的订单会出现在这里。");
        }
        resultCount.setText("显示 " + displayed.size() + " / " + rows.size() + " 条");
        updating = true;
        try {
            setPresent(calendarPanel, !mode);
            setLayout(mode);
            setPresent(filters, !mode);
            setPresent(report, !mode);
            queue.getColumns().get(1).setVisible(!mode);
            if (!mode) {
                report.getChildren().setAll(label("当前筛选汇总", "orders-section"), buildReport(displayed));
                var dates = realPlans.stream().filter(row -> row.plan != null)
                    .map(row -> row.plan.date()).collect(java.util.stream.Collectors.groupingBy(Function.identity(), java.util.stream.Collectors.counting()));
                if (!dates.equals(markedDates.get())) markedDates.set(Map.copyOf(dates));
            }
            queue.getSelectionModel().clearSelection();
            queue.getItems().setAll(displayed);
            if (selection != null) {
                displayed.stream().filter(row -> row.order.id().equals(selection.order.id())).findFirst()
                    .ifPresent(row -> queue.getSelectionModel().select(row));
            }
        } finally { updating = false; }
        showDetails(queue.getSelectionModel().getSelectedItem());
    }

    private void showDetails(Row row) {
        if (row == null) {
            detailsRow = null;
            itemDescription = null;
            details.getChildren().setAll(label(dataAvailable ? "选择一条订单查看明细并记录操作。" : "运营记录尚未就绪。", "orders-muted"));
            return;
        }
        var reviewing = reviewMode();
        // 仅改变搜索或排序时保留选中订单的输入；数据、页签或选中订单变化时重新建立编辑器。
        if (row.equals(detailsRow) && reviewing == detailsReviewMode) return;
        detailsRow = row;
        detailsReviewMode = reviewing;
        var description = new AtlantaDescriptions();
        itemDescription = description;
        description.setId("operations-order-details");
        description.setBordered(true);
        description.setColumns(narrowLayout ? 2 : 3);
        description.setItems(List.of(new AtlantaDescriptions.Item("客户", row.order.customer()),
            new AtlantaDescriptions.Item("金额", "¥ " + row.order.total().toPlainString()),
            new AtlantaDescriptions.Item("品种 / 件数", row.order.lines().size() + " / " + row.order.lines().stream().mapToInt(OrderStore.Line::quantity).sum())));
        var label = label(reviewMode() ? "售后回访记录" : "拣货与交接单", "orders-section");
        var formatted = new ArrayList<Timeline.Entry>();
        formatted.add(new Timeline.Entry(DATE_TIME.format(row.order.createdAt()), "订单建立", Badge.Tone.NEUTRAL));
        if (row.plan != null) {
            formatted.add(new Timeline.Entry(row.plan.date().toString(), row.plan.worker() + " · 库位 " + row.plan.station()
                + " · " + row.plan.priority(), Badge.Tone.ACCENT));
            if (row.plan.verifiedAt() != null)
                formatted.add(new Timeline.Entry(DATE_TIME.format(row.plan.verifiedAt()), "交接单已复核", Badge.Tone.SUCCESS));
        }
        if (row.order.status() == Status.COMPLETED)
            formatted.add(new Timeline.Entry(DATE_TIME.format(row.order.updatedAt()), "订单完成", Badge.Tone.SUCCESS));
        if (row.review != null)
            formatted.add(new Timeline.Entry(DATE_TIME.format(row.review.updatedAt()), row.review.outcome().toString(), Badge.Tone.ACCENT));
        var timeline = new Timeline();
        timeline.getEntries().setAll(formatted);
        Node editor = reviewMode() ? reviewEditor(row) : scheduleEditor(row);
        details.getChildren().setAll(label, description, pickingSlip(row.order), editor, timeline);
    }

    private Node pickingSlip(Order order) {
        String text = "单号 " + order.id() + "\n" + order.lines().stream()
            .map(line -> line.sku() + " · " + line.name() + " × " + line.quantity())
            .collect(java.util.stream.Collectors.joining("\n"));
        var selectable = new SelectableTextFlow(new Text(text));
        selectable.setId("operations-picking-slip");
        selectable.setMaxWidth(Double.MAX_VALUE);
        var copy = new Button("复制拣货单");
        copy.setId("operations-copy-slip");
        copy.setOnAction(event -> {
            if (!access.allows(OPERATIONS_READ.capability())) return;
            try {
                var clipboard = new ClipboardContent();
                clipboard.putString(text);
                if (!Clipboard.getSystemClipboard().setContent(clipboard))
                    throw new IllegalStateException("未写入系统剪贴板。");
                toast("拣货单已复制", PlusMessageToast.Tone.SUCCESS);
            } catch (RuntimeException error) {
                toast("无法复制到剪贴板。", PlusMessageToast.Tone.DANGER);
            }
        });
        return AdminSurfaces.panel(new VBox(8, label("拣货清单", "orders-section"), selectable, copy));
    }

    private Node scheduleEditor(Row row) {
        var plan = row.plan;
        if (plan != null && plan.verifiedAt() != null)
            return new Message("交接已复核", "订单状态与库存未改变。实际出库时，请在订单管理中登记发货。");
        var date = new DatePicker(plan == null ? calendar.getValue() : plan.date());
        date.setId("operations-schedule-date");
        date.setEditable(false);
        if (date.getValue() == null) date.setValue(LocalDate.now());
        var worker = new CustomTextField(plan == null ? "" : plan.worker());
        worker.setId("operations-worker");
        worker.setPromptText("录入实际负责人");
        var station = new MaskTextField("999-999");
        station.setId("operations-station");
        station.setPromptText("001-002");
        if (plan != null) station.setText(plan.station());
        var priority = new ComboBox<Priority>();
        priority.setId("operations-priority");
        priority.getItems().setAll(Priority.values());
        priority.setValue(plan == null ? Priority.REGULAR : plan.priority());

        var form = new PlusForm();
        form.setLabelWidth(98);
        form.addField("date", "履约日期", date, () -> date.getValue() == null || date.getValue().isBefore(LocalDate.now()) ? "选择今天或之后的日期。" : null);
        form.addField("worker", "备货负责人", worker, () -> worker.getText().isBlank() || worker.getText().strip().length() > 60 ? "录入 1–60 字的姓名。" : null);
        form.addField("station", "库位", station, () -> !station.getText().matches("[0-9]{3}-[0-9]{3}") ? "库位格式为三位数字-三位数字。" : null);
        form.addField("priority", "优先级", priority, () -> null);
        var save = new Button(plan == null ? "保存履约安排" : "更新履约安排");
        save.setId("operations-schedule-save");
        PermissionView.showWhen(save,access,OPERATIONS_WRITE.capability());
        save.getStyleClass().add(Styles.ACCENT);
        save.setOnAction(event -> {
            if (!form.validate()) return;
            action(() -> operations.schedule(row.order.id(), plan, date.getValue(), worker.getText(), station.getText(), priority.getValue()), "履约安排已保存", false);
        });
        form.disableProperty().bind(access.allowedBinding(OPERATIONS_WRITE.capability()).not());
        if (plan == null) return AdminSurfaces.panel(new VBox(10, label("备货安排", "orders-section"), form, save));

        var withdraw = new Button("撤销安排");
        withdraw.setId("operations-schedule-withdraw");
        PermissionView.showWhen(withdraw,access,OPERATIONS_WRITE.capability());
        withdraw.setOnAction(event -> {
            AdminFeedback.popconfirm(withdraw, "撤销这条履约安排？订单和库存不会改变。", ask -> {
                ask.setConfirmText("撤销安排");
                ask.setConfirmTone(Popconfirm.ButtonTone.DANGER);
                ask.setOnConfirm(() -> action(() -> operations.withdrawSchedule(row.order.id(), plan), "履约安排已撤销", false));
            });
        });
        var code = new PlusInputOtp(4);
        code.setValidator((value, index) -> value.matches("[0-9A-Fa-f]"));
        code.setId("operations-label-suffix");
        code.setAccessibleText("实物标签订单号后四位");
        var verify = new Button("登记交接复核");
        verify.setId("operations-handoff");
        PermissionView.showWhen(verify,access,OPERATIONS_WRITE.capability());
        verify.getStyleClass().add(Styles.ACCENT);
        verify.disableProperty().bind(code.completeProperty().not());
        verify.setOnAction(event -> action(() -> operations.verifyHandoff(row.order.id(), plan, code.getCode()), "实物标签交接复核已登记", true));
        var deadline = new Countdown("距当日 17:00 履约截止");
        deadline.setId("operations-deadline");
        deadline.setFormat("DD [天] HH:mm:ss");
        deadline.setDeadline(plan.deadline(ZONE));
        deadline.setOnFinished(queue::refresh);
        var overdue = label("已过约定截止时间", "orders-signal");
        overdue.visibleProperty().bind(deadline.finishedProperty());
        overdue.managedProperty().bind(overdue.visibleProperty());
        var explanation = label("输入实物交接标签上订单号的最后四个十六进制字符（0–9、A–F）。这是本机防错检查，不是身份验证。", "orders-muted");
        explanation.setWrapText(true);
        var booking = AdminSurfaces.panel(new VBox(10, label("备货安排", "orders-section"), form,
            new FlowPane(8, 8, save, withdraw)));
        code.disableProperty().bind(access.allowedBinding(OPERATIONS_WRITE.capability()).not());
        var handoff = AdminSurfaces.panel(new VBox(10, label("交接复核", "orders-section"),
            new FlowPane(8, 8, deadline, overdue), explanation, new FlowPane(8, 8, code, verify)));
        return new VBox(12, booking, handoff);
    }

    private Node reviewEditor(Row row) {
        var existing = row.review;
        var outcome = new ComboBox<Outcome>();
        outcome.setId("operations-review-outcome");
        outcome.getItems().setAll(Outcome.values());
        outcome.setValue(existing == null ? null : existing.outcome());
        outcome.setPromptText("选择回访结果");
        var rating = new Rate(5);
        rating.setId("operations-review-rating");
        rating.setAccessibleText("记录已回访客户的满意度");
        if (existing != null) rating.setValue(existing.rating());
        rating.disableProperty().bind(outcome.valueProperty().isNotEqualTo(Outcome.REACHED));
        outcome.valueProperty().addListener((obs, old, value) -> {
            if (value != Outcome.REACHED) rating.setValue(0);
        });
        var note = new TextArea(existing == null ? "" : existing.note());
        note.setId("operations-review-note");
        note.setPromptText("记录反馈要点，不要填入联系方式等个人数据");
        note.setPrefRowCount(3);
        note.setWrapText(true);
        var form = new PlusForm();
        form.setLabelWidth(98);
        form.addField("outcome", "回访结果", outcome, () -> outcome.getValue() == null ? "请选择回访结果。" : null);
        form.addField("rating", "满意度", rating, () -> outcome.getValue() == Outcome.REACHED && rating.getValue() == 0 ? "已回访需选择 1–5 星。" : null);
        form.addField("note", "反馈要点", note, () -> note.getText().strip().length() > 1200 ? "备注不得超过 1200 字。" : null);
        var save = new Button("保存回访记录");
        save.setId("operations-review-save");
        PermissionView.showWhen(save,access,OPERATIONS_WRITE.capability());
        save.getStyleClass().add(Styles.ACCENT);
        save.setOnAction(event -> {
            if (!form.validate()) return;
            action(() -> operations.saveReview(row.order.id(), existing, outcome.getValue(), (int) rating.getValue(), note.getText()), "售后回访记录已保存", false);
        });
        form.disableProperty().bind(access.allowedBinding(OPERATIONS_WRITE.capability()).not());
        return AdminSurfaces.panel(new VBox(10, label("编辑回访", "orders-section"), form, save));
    }

    private Node buildReport(List<Row> rows) {
        var grid = new AtlantaSpanReport(3, 3);
        grid.setId("operations-span-report");
        var standard = rows.stream().filter(row -> row.plan != null && row.plan.priority() == Priority.REGULAR).count();
        var express = rows.stream().filter(row -> row.plan != null && row.plan.priority() == Priority.URGENT).count();
        grid.setCells(List.of(new AtlantaSpanReport.Cell(0, 0, 1, 3, "待发货订单 · 当前筛选", true),
            new AtlantaSpanReport.Cell(1, 0, 1, 1, "未安排", true),
            new AtlantaSpanReport.Cell(1, 1, 1, 1, "标准", true),
            new AtlantaSpanReport.Cell(1, 2, 1, 1, "加急", true),
            new AtlantaSpanReport.Cell(2, 0, 1, 1, Long.toString(rows.size() - standard - express), false),
            new AtlantaSpanReport.Cell(2, 1, 1, 1, Long.toString(standard), false),
            new AtlantaSpanReport.Cell(2, 2, 1, 1, Long.toString(express), false)));
        return grid;
    }

    private Row row(Order order) {
        var data = entries.get(order.id());
        return new Row(order, data == null ? null : data.plan(), data == null ? null : data.review());
    }

    private static boolean needsUrgent(Row row) {
        return row.plan != null && row.plan.verifiedAt() == null && row.plan.priority() == Priority.URGENT;
    }

    private String stageText(Row row) {
        if (reviewMode()) return row.review == null ? "待回访" : row.review.outcome().toString();
        if (row.plan == null) return "未安排";
        if (row.plan.verifiedAt() != null) return "已复核";
        return row.plan.deadline(ZONE).isBefore(Instant.now()) ? "已超时" : "待交接";
    }

    private static boolean matches(Row row, String q) {
        if (q.isEmpty()) return true;
        return row.order.id().toLowerCase(Locale.ROOT).contains(q) || row.order.customer().toLowerCase(Locale.ROOT).contains(q)
            || (row.plan != null && (row.plan.worker().toLowerCase(Locale.ROOT).contains(q) || row.plan.station().contains(q)));
    }

    private static void setPresent(Node node, boolean present) {
        node.setVisible(present);
        node.setManaged(present);
    }

    private static String shortId(String id) { return id.length() <= 12 ? id : "…" + id.substring(id.length() - 8); }

    @FunctionalInterface private interface Mutation { void run() throws IOException; }

    private void action(Mutation operation, String success, boolean desktop) {
        try {
            access.require(OPERATIONS_WRITE.capability());
            operation.run();
        } catch (IOException | IllegalArgumentException | IllegalStateException | AccessDeniedException error) {
            toast(message(error), PlusMessageToast.Tone.DANGER);
            return;
        }
        // 光标、物理剪贴板、通知均不参与数据事务；不在原子写入前发成功提示。
        refresh();
        if (desktop) desktopReminder.accept("订单交接复核", success);
        else PlusNotification.install(surface).show("履约与售后", success);
    }

    private static String message(Exception error) {
        String value = error.getMessage();
        return value == null || value.isBlank() ? "操作未完成，请重试。" : value;
    }

    private void toast(String text, PlusMessageToast.Tone tone) {
        if (view.getScene() != null) PlusMessageToast.show(view, text, tone, PlusMessageToast.Position.TOP_CENTER, Duration.seconds(4));
    }

    private static Label label(String text, String style) { return OrderManagementApp.label(text, style); }
}
