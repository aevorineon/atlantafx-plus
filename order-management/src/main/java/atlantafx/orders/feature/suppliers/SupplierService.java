/* SPDX-License-Identifier: MIT */
package atlantafx.orders.feature.suppliers;

import static atlantafx.orders.scaffold.access.OrderAccess.SUPPLIERS_READ;
import static atlantafx.orders.scaffold.access.OrderAccess.SUPPLIERS_WRITE;
import atlantafx.orders.scaffold.access.AccessSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.UnaryOperator;

/** 业务授权位于读写用例入口，不依赖界面按钮可见性。 */
public final class SupplierService {
    private final AccessSession session;
    private final SupplierRepository repository;

    public SupplierService(AccessSession session, SupplierRepository repository) {
        this.session = Objects.requireNonNull(session);
        this.repository = Objects.requireNonNull(repository);
    }

    public List<Supplier> list() throws IOException {
        session.require(SUPPLIERS_READ.capability());
        return repository.load();
    }

    public List<Supplier> create(Supplier.Draft draft) throws IOException {
        requireWrite();
        var next = Objects.requireNonNull(draft).build(UUID.randomUUID(), Supplier.Status.ACTIVE);
        return repository.update(rows -> {
            requireUniqueCode(rows, next);
            var changed = new ArrayList<>(rows);
            changed.add(next);
            return changed;
        });
    }

    public List<Supplier> edit(Supplier expected, Supplier.Draft draft) throws IOException {
        requireWrite();
        Objects.requireNonNull(expected, "请先选择供应商。");
        var newValue = Objects.requireNonNull(draft).build(expected.id(), expected.status());
        return updateExisting(expected, ignored -> newValue);
    }

    public List<Supplier> changeStatus(Supplier expected, Supplier.Status status) throws IOException {
        requireWrite();
        Objects.requireNonNull(status);
        Objects.requireNonNull(expected, "请先选择供应商。");
        return updateExisting(expected, row -> Supplier.Draft.of(row).build(row.id(), status));
    }

    public List<Supplier> delete(Supplier expected) throws IOException {
        requireWrite();
        Objects.requireNonNull(expected, "请先选择供应商。");
        return updateExisting(expected, ignored -> null);
    }

    private void requireWrite() {
        session.require(SUPPLIERS_READ.capability());
        session.require(SUPPLIERS_WRITE.capability());
    }

    private List<Supplier> updateExisting(Supplier expected, UnaryOperator<Supplier> apply) throws IOException {
        return repository.update(rows -> {
            int index = rows.indexOf(expected);
            if (index < 0) throw new IllegalStateException("该档案已被修改或删除，请刷新后再试。");
            var changed = new ArrayList<>(rows);
            var next = apply.apply(rows.get(index));
            if (next == null) {
                changed.remove(index);
            } else {
                requireUniqueCode(rows, next);
                changed.set(index, next);
            }
            return changed;
        });
    }

    private static void requireUniqueCode(List<Supplier> rows, Supplier next) {
        if (rows.stream().anyMatch(row -> !row.id().equals(next.id()) && row.code().equals(next.code()))) {
            throw new IllegalArgumentException("该供应商编码已存在。");
        }
    }
}
