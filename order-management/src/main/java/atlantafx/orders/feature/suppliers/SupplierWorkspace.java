/* SPDX-License-Identifier: MIT */
package atlantafx.orders.feature.suppliers;

import atlantafx.base.theme.Styles;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.mvvm.View;
import atlantafx.orders.scaffold.ui.AdminFeedback;
import atlantafx.orders.scaffold.ui.AdminForms;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import atlantafx.orders.scaffold.ui.AdminTables;
import io.github.aevorineon.atlantafxplus.controls.MessageBox;
import io.github.aevorineon.atlantafxplus.controls.PlusForm;
import io.github.aevorineon.atlantafxplus.controls.PlusInputNumber;
import io.github.aevorineon.atlantafxplus.controls.PlusMessageToast;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** 新业务样板：负责场景布局、双向属性绑定和反馈，不直接访问数据文件。 */
public final class SupplierWorkspace extends BorderPane implements View<SupplierViewModel> {
    private enum StatusFilter {
        ALL("全部状态", null), ACTIVE("合作中", Supplier.Status.ACTIVE),
        PAUSED("已停用", Supplier.Status.PAUSED);

        private final String label;
        private final Supplier.Status status;

        StatusFilter(String label, Supplier.Status status) {
            this.label = label;
            this.status = status;
        }

        @Override public String toString() { return label; }
    }

    private final SupplierViewModel model;
    private final StackPane host = new StackPane();

    public SupplierWorkspace(AccessSession access, Path supplierFile) {
        this(new SupplierViewModel(access, new SupplierService(access, new FileSupplierRepository(supplierFile))));
    }

    /** 接入其他数据源时，在装配入口注入已经构建好的 ViewModel。 */
    public SupplierWorkspace(SupplierViewModel model) {
        this.model = Objects.requireNonNull(model);
        setId("suppliers-page");
        setMinWidth(0);
        getStyleClass().add("suppliers-page");
        AdminSurfaces.page(this);
        getStylesheets().add(Objects.requireNonNull(getClass().getResource("supplier-workspace.css")).toExternalForm());
        host.getStyleClass().add("suppliers-host");

        var heading = new Label("供应商档案");
        heading.getStyleClass().add("suppliers-heading");
        heading.textProperty().bind(Bindings.when(model.editingProperty())
            .then(model.editorTitleProperty()).otherwise("供应商档案"));
        var caption = new Label("按编码、名称或联系人查找供应商，维护采购联系方式和预计交货周期。");
        caption.setWrapText(true);
        caption.getStyleClass().add("suppliers-subtitle");
        caption.visibleProperty().bind(model.editingProperty().not());
        caption.managedProperty().bind(caption.visibleProperty());
        var readonly = new Label("当前为只读角色，可以查询和查看，不能编辑档案。");
        readonly.setId("suppliers-readonly");
        readonly.setWrapText(true);
        readonly.getStyleClass().add("suppliers-subtitle");
        readonly.visibleProperty().bind(model.canWriteProperty().not());
        readonly.managedProperty().bind(readonly.visibleProperty());

        var filter = new ComboBox<StatusFilter>();
        filter.getItems().setAll(StatusFilter.values());
        filter.setValue(StatusFilter.ALL);
        filter.setId("suppliers-status-filter");
        filter.setAccessibleText("按合作状态筛选供应商");

        var query = AdminTables.query(columns(), new AdminTables.QueryOptions<>(
            "搜索供应商编码、名称或联系人", 10, Supplier::matches));
        query.searchField().setId("suppliers-search");
        query.table().setId("suppliers-table");
        query.table().setAccessibleText("供应商档案列表");
        query.table().setMinHeight(148);
        query.setPageSizes(10, 20, 50);
        query.setRowKey(Supplier::id);
        query.pagination().setId("suppliers-pagination");
        query.addFilter(filter.valueProperty(), StatusFilter.ALL,
            (row, current) -> current == null || current.status == null || current.status == row.status());
        Runnable repaint = () -> {
            if (model.loadFailedProperty().get()) query.showLoadFailure(model.issueProperty().get(), model::refresh);
            else query.replaceRows(model.rowsProperty().get());
        };
        model.rowsProperty().addListener((_, old, value) -> repaint.run());
        model.loadFailedProperty().addListener((_, old, value) -> repaint.run());
        model.issueProperty().addListener((_, old, value) -> {
            if (model.loadFailedProperty().get() && value != null && !value.isBlank()) repaint.run();
        });
        repaint.run();

        var create = button("suppliers-add", "新增供应商");
        create.getStyleClass().add(Styles.ACCENT);
        var edit = button("suppliers-edit", "编辑供应商");
        var toggle = button("suppliers-toggle", "停用／启用");
        var remove = button("suppliers-delete", "删除供应商");
        var refresh = button("suppliers-refresh", "刷新档案");
        var selected = query.selectedItemProperty();
        var blocked = model.canWriteProperty().not().or(model.editingProperty()).or(model.loadFailedProperty());
        create.disableProperty().bind(blocked);
        for (var action : List.of(edit, toggle, remove)) {
            action.disableProperty().bind(blocked.or(selected.isNull()));
        }
        refresh.disableProperty().bind(model.editingProperty());
        create.setOnAction(_ -> model.beginEdit(null));
        edit.setOnAction(_ -> model.beginEdit(selected.get()));
        toggle.textProperty().bind(Bindings.createStringBinding(() ->
            selected.get() == null || selected.get().status() == Supplier.Status.ACTIVE
                ? "停用供应商" : "启用供应商", selected));
        toggle.setOnAction(_ -> {
            if (model.toggle(selected.get())) announce("供应商状态已更新。");
        });
        remove.setOnAction(_ -> {
            var row = selected.get();
            if (row == null) return;
            AdminFeedback.confirm(host, "删除供应商",
                "删除「" + row.name() + "」的本地档案？商品库存和历史订单不会变动。",
                options -> options.confirmButtonText("删除").confirmButtonType(MessageBox.ButtonTone.DANGER))
                .result().thenAccept(result -> {
                    if (result.action() == MessageBox.Action.CONFIRM && model.delete(row)) {
                        announce("供应商档案已删除。");
                    }
                });
        });
        refresh.setOnAction(_ -> model.refresh());

        var actions = new FlowPane(8, 8, filter, create, edit, toggle, remove, refresh);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.setMinWidth(0);
        AdminSurfaces.toolbar(actions);
        for (var browseOnly : List.of(actions, query.view())) {
            browseOnly.visibleProperty().bind(model.editingProperty().not());
            browseOnly.managedProperty().bind(browseOnly.visibleProperty());
        }
        var notice = notice();
        notice.setId("suppliers-error");
        notice.visibleProperty().bind(model.issueProperty().isNotEmpty()
            .and(model.editingProperty().not()).and(model.loadFailedProperty().not()));
        var details = new Label();
        details.setId("suppliers-selection-details");
        details.setWrapText(true);
        details.setMaxWidth(Double.MAX_VALUE);
        details.getStyleClass().add("suppliers-details");
        AdminSurfaces.panel(details);
        details.textProperty().bind(Bindings.createStringBinding(() -> detailText(selected.get()), selected));
        details.visibleProperty().bind(selected.isNotNull().and(model.editingProperty().not()));
        details.managedProperty().bind(details.visibleProperty());
        var editor = makeEditor();
        var body = new VBox(12, new VBox(5, heading, caption, readonly), actions, notice, query.view(), details, editor);
        body.getStyleClass().add("suppliers-content");
        body.setMinWidth(0);
        VBox.setVgrow(query.view(), Priority.ALWAYS);
        host.getChildren().add(body);
        setCenter(host);
    }

    @Override public Node root() { return this; }
    @Override public SupplierViewModel viewModel() { return model; }

    private Label notice() {
        var label = new Label();
        label.setWrapText(true);
        label.getStyleClass().add("suppliers-error");
        label.textProperty().bind(model.issueProperty());
        label.managedProperty().bind(label.visibleProperty());
        return label;
    }

    private VBox makeEditor() {
        var form = AdminForms.create(new AdminForms.Layout(PlusForm.LabelPosition.RIGHT, 95, PlusForm.Size.DEFAULT, false));
        form.setId("supplier-form");
        form.setStatusIcon(true);
        var code = input("supplier-form-code", "如 SUP-004");
        var name = input("supplier-form-name", "供应商简称或企业名称");
        var contact = input("supplier-form-contact", "便于采购人员联络");
        var phone = input("supplier-form-phone", "选填电话");
        var leadDays = new PlusInputNumber();
        leadDays.setId("supplier-form-days");
        leadDays.setAccessibleText("预计交货周期（天）");
        leadDays.setBounds(BigDecimal.ZERO, BigDecimal.valueOf(365));
        leadDays.setPrecision(0);
        leadDays.setValueOnClear(BigDecimal.ZERO);
        leadDays.setControlsPosition(PlusInputNumber.ControlsPosition.RIGHT);
        leadDays.setValue(model.leadDaysProperty().get());
        leadDays.valueProperty().addListener((_, previous, value) -> model.leadDaysProperty().set(value));
        model.leadDaysProperty().addListener((_, previous, value) -> {
            if (!Objects.equals(leadDays.getValue(), value)) leadDays.setValue(value);
        });
        var note = new TextArea();
        note.setId("supplier-form-note");
        note.setPromptText("如：到货验收事项，选填");
        note.setPrefRowCount(2);
        note.setWrapText(true);
        code.textProperty().bindBidirectional(model.codeProperty());
        name.textProperty().bindBidirectional(model.nameProperty());
        contact.textProperty().bindBidirectional(model.contactProperty());
        phone.textProperty().bindBidirectional(model.phoneProperty());
        note.textProperty().bindBidirectional(model.noteProperty());
        form.addField("code", "供应商编码", code, () -> checked(() ->
            Supplier.normalizeCode(code.getText())));
        form.addField("name", "供应商名称", name, () -> checked(() -> {
            var normalized = Supplier.string(name.getText(), 80, "供应商名称");
            if (normalized.isEmpty()) throw new IllegalArgumentException("请输入供应商名称。");
            return normalized;
        }));
        form.addField("contact", "联系人", contact, () -> checked(() ->
            Supplier.string(contact.getText(), 40, "联系人")));
        form.addField("phone", "联系电话", phone, () -> checked(() -> Supplier.normalizePhone(phone.getText())));
        form.addField("leadDays", "交货周期（天）", leadDays, () -> leadDays.commit() ? null : "请输入有效的交货天数。");
        form.addField("note", "备注", note, () -> checked(() ->
            Supplier.string(note.getText(), 200, "备注")));
        for (var id : List.of("code", "name")) {
            form.setFieldAppearance(id, new PlusForm.Appearance(null, null, true, null, null, null));
        }

        var error = notice();
        error.visibleProperty().bind(model.issueProperty().isNotEmpty());
        var save = button("supplier-form-save", "保存档案");
        save.getStyleClass().add(Styles.ACCENT);
        // 被点击时输入框会失焦并进行字段校验，不应因该过渡状态吞掉保存点击。
        save.disableProperty().bind(model.canWriteProperty().not().or(AdminForms.submittingProperty(form)));
        save.setOnAction(_ -> AdminForms.submit(form, () -> CompletableFuture.completedFuture(model.save()))
            .whenComplete((result, failure) -> {
                if (failure != null) inform("保存未完成，请检查表单或稍后重试。", PlusMessageToast.Tone.DANGER);
                else if (Boolean.TRUE.equals(result.value())) announce("供应商档案已保存。");
            }));
        var cancel = button("supplier-form-cancel", "取消");
        cancel.setOnAction(_ -> model.closeEditor());
        var buttons = new HBox(8, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.getStyleClass().add("suppliers-editor-actions");
        var scrolling = new ScrollPane(form);
        scrolling.setFitToWidth(true);
        scrolling.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrolling.setPrefViewportHeight(172);
        scrolling.setMinHeight(80);
        scrolling.setMaxHeight(240);
        scrolling.getStyleClass().add("suppliers-form-scroll");
        var section = AdminForms.section("档案字段", "带星号的字段为必填项。", scrolling);
        var box = new VBox(10, section, error, buttons);
        box.setMinHeight(0);
        box.setMaxHeight(Region.USE_PREF_SIZE);
        VBox.setVgrow(scrolling, Priority.ALWAYS);
        VBox.setVgrow(section, Priority.ALWAYS);
        box.getStyleClass().add("suppliers-editor");
        box.visibleProperty().bind(model.editingProperty());
        box.managedProperty().bind(box.visibleProperty());
        model.editingProperty().addListener((_, previous, active) -> {
            if (!AdminForms.cancelValidation(form)) form.clearValidation();
            if (active) {
                leadDays.setValue(model.leadDaysProperty().get());
                scrolling.setVvalue(0);
                code.requestFocus();
            }
        });
        return box;
    }

    private void announce(String text) {
        inform(text, PlusMessageToast.Tone.SUCCESS);
    }

    private void inform(String text, PlusMessageToast.Tone tone) {
        if (getScene() != null && getScene().getWindow() != null && getScene().getWindow().isShowing()) {
            AdminFeedback.message(this, text, tone);
        }
    }

    private static TextField input(String id, String prompt) {
        var field = new TextField();
        field.setId(id);
        field.setPromptText(prompt);
        field.setMaxWidth(Double.MAX_VALUE);
        return field;
    }

    private static Button button(String id, String caption) {
        var button = new Button(caption);
        button.setId(id);
        return button;
    }

    private static String checked(java.util.function.Supplier<String> validator) {
        try { validator.get(); return null; }
        catch (IllegalArgumentException invalid) { return invalid.getMessage(); }
    }

    private static List<TableColumn<Supplier, ?>> columns() {
        var code = AdminTables.column("供应商编码", Supplier::code);
        code.setPrefWidth(125);
        var name = AdminTables.column("供应商名称", Supplier::name);
        name.setPrefWidth(240);
        var contact = AdminTables.column("联系人", Supplier::contact);
        contact.setPrefWidth(105);
        var days = AdminTables.column("交货天数", Supplier::leadDays);
        days.setPrefWidth(100);
        var status = AdminTables.column("合作状态", Supplier::status);
        status.setPrefWidth(100);
        status.setCellFactory(_ -> new TableCell<>() {
            private final Label pill = new Label();
            @Override protected void updateItem(Supplier.Status state, boolean empty) {
                super.updateItem(state, empty);
                if (empty || state == null) {
                    setGraphic(null);
                } else {
                    pill.setText(state.toString());
                    pill.getStyleClass().setAll("supplier-status",
                        state == Supplier.Status.ACTIVE
                            ? "supplier-status-active" : "supplier-status-paused");
                    setGraphic(pill);
                }
            }
        });
        return List.of(code, name, contact, days, status);
    }

    private static String detailText(Supplier row) {
        if (row == null) return "";
        var contact = row.contact().isBlank() ? "未登记" : row.contact();
        var phone = row.phone().isBlank() ? "未登记" : row.phone();
        return "联系人：" + contact + "　电话：" + phone
            + (row.note().isBlank() ? "" : "\n" + row.note());
    }
}
