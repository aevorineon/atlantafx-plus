/* SPDX-License-Identifier: MIT */
package atlantafx.orders.feature.suppliers;

import static atlantafx.orders.scaffold.access.OrderAccess.SUPPLIERS_READ;
import static atlantafx.orders.scaffold.access.OrderAccess.SUPPLIERS_WRITE;

import atlantafx.orders.scaffold.access.AccessDeniedException;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.mvvm.ViewModel;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/** JavaFX 属性与业务动作；不持有控件、窗口或弹窗。 */
public final class SupplierViewModel extends ViewModel {
    private final SupplierService service;
    private final AccessSession access;
    private final BooleanBinding canWrite;
    private final ReadOnlyObjectWrapper<List<Supplier>> rows = new ReadOnlyObjectWrapper<>(List.of());
    private final ReadOnlyStringWrapper issue = new ReadOnlyStringWrapper("");
    private final ReadOnlyBooleanWrapper editing = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper loadFailed = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyStringWrapper editorTitle = new ReadOnlyStringWrapper("");
    private final StringProperty code = new SimpleStringProperty("");
    private final StringProperty name = new SimpleStringProperty("");
    private final StringProperty contact = new SimpleStringProperty("");
    private final StringProperty phone = new SimpleStringProperty("");
    private final StringProperty note = new SimpleStringProperty("");
    private final ObjectProperty<BigDecimal> leadDays = new SimpleObjectProperty<>(BigDecimal.ZERO);
    private Supplier expected;

    public SupplierViewModel(AccessSession access, SupplierService service) {
        this.access = Objects.requireNonNull(access);
        this.service = Objects.requireNonNull(service);
        canWrite = access.allowedBinding(SUPPLIERS_READ.capability())
            .and(access.allowedBinding(SUPPLIERS_WRITE.capability()));
        subscriptions().add(canWrite::dispose);
        subscriptions().listen(access.principalProperty(), (_, previous, next) -> {
            if (previous != next) {
                closeEditor();
                if (!access.allows(SUPPLIERS_READ.capability())) rows.set(List.of());
                else if (isActive()) refresh();
            }
        });
    }

    public ReadOnlyObjectProperty<List<Supplier>> rowsProperty() { return rows.getReadOnlyProperty(); }
    public ReadOnlyStringProperty issueProperty() { return issue.getReadOnlyProperty(); }
    public ReadOnlyBooleanProperty editingProperty() { return editing.getReadOnlyProperty(); }
    public ReadOnlyBooleanProperty loadFailedProperty() { return loadFailed.getReadOnlyProperty(); }
    public ReadOnlyStringProperty editorTitleProperty() { return editorTitle.getReadOnlyProperty(); }
    public BooleanBinding canWriteProperty() { return canWrite; }
    public StringProperty codeProperty() { return code; }
    public StringProperty nameProperty() { return name; }
    public StringProperty contactProperty() { return contact; }
    public StringProperty phoneProperty() { return phone; }
    public StringProperty noteProperty() { return note; }
    public ObjectProperty<BigDecimal> leadDaysProperty() { return leadDays; }

    @Override protected void onDeactivate() { closeEditor(); }
    @Override protected void onClose() { rows.set(List.of()); }

    @Override protected void onRefresh() {
        boolean loaded = updateRows(service::list);
        loadFailed.set(!loaded);
        if (!loaded) rows.set(List.of()); // 禁止将旧快照误当成当前导入或可写数据。
    }

    public boolean beginEdit(Supplier supplier) {
        if (!isActive() || !canWrite.get() || loadFailed.get()) return false;
        expected = supplier;
        code.set(supplier == null ? "" : supplier.code());
        name.set(supplier == null ? "" : supplier.name());
        contact.set(supplier == null ? "" : supplier.contact());
        phone.set(supplier == null ? "" : supplier.phone());
        leadDays.set(supplier == null ? BigDecimal.ZERO : BigDecimal.valueOf(supplier.leadDays()));
        note.set(supplier == null ? "" : supplier.note());
        editorTitle.set(supplier == null ? "新增供应商" : "编辑供应商：" + supplier.code());
        issue.set("");
        editing.set(true);
        return true;
    }

    public void closeEditor() {
        editing.set(false);
        expected = null;
        editorTitle.set("");
        code.set("");
        name.set("");
        contact.set("");
        phone.set("");
        leadDays.set(BigDecimal.ZERO);
        note.set("");
        issue.set("");
    }

    public boolean save() {
        if (!isActive() || !editing.get()) return false;
        var value = leadDays.get();
        if (value == null || value.signum() < 0 || value.compareTo(BigDecimal.valueOf(365)) > 0
                || value.stripTrailingZeros().scale() > 0) {
            issue.set("请输入 0 至 365 天的整数交货周期。");
            return false;
        }
        var draft = new Supplier.Draft(code.get(), name.get(), contact.get(), phone.get(), value.intValueExact(), note.get());
        boolean ok = updateRows(() -> expected == null ? service.create(draft) : service.edit(expected, draft));
        if (ok) closeEditor();
        return ok;
    }

    public boolean toggle(Supplier supplier) {
        if (!isActive() || supplier == null) return false;
        var status = supplier.status() == Supplier.Status.ACTIVE ? Supplier.Status.PAUSED : Supplier.Status.ACTIVE;
        return updateRows(() -> service.changeStatus(supplier, status));
    }

    public boolean delete(Supplier supplier) {
        return isActive() && supplier != null && updateRows(() -> service.delete(supplier));
    }

    private boolean updateRows(IoRows action) {
        try {
            rows.set(List.copyOf(action.get()));
            issue.set("");
            return true;
        } catch (AccessDeniedException forbidden) {
            // 不显示其他角色的旧数据；服务层也会拒绝直接调用。
            if (!access.allows(SUPPLIERS_READ.capability())) rows.set(List.of());
            issue.set("当前演示角色没有权限执行此操作。");
        } catch (IllegalArgumentException | IllegalStateException invalid) {
            issue.set(Objects.toString(invalid.getMessage(), "供应商操作未完成，请检查档案并重试。"));
        } catch (IOException failure) {
            issue.set("无法读取或保存供应商档案。请确认数据目录可读写，或关闭另一个正在编辑的实例后重试。");
        }
        return false;
    }

    @FunctionalInterface
    private interface IoRows {
        List<Supplier> get() throws IOException;
    }
}
