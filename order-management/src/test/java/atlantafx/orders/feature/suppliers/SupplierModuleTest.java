/* SPDX-License-Identifier: MIT */
package atlantafx.orders.feature.suppliers;

import static atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile.DEMO_ADMIN;
import static atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile.DEMO_VIEWER;
import static org.junit.jupiter.api.Assertions.*;

import atlantafx.orders.scaffold.access.AccessDeniedException;
import atlantafx.orders.scaffold.access.AccessSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class SupplierModuleTest {
    @TempDir Path directory;

    @Test
    void listCreateEditPauseDeleteAndReloadPreserveUnrelatedLedger() throws IOException {
        var ledger = directory.resolve("sales.dat");
        byte[] unchanged = {1, 2, 3, 4};
        Files.write(ledger, unchanged);
        var file = ledger.resolveSibling(ledger.getFileName() + ".suppliers");
        var session = new AccessSession(DEMO_ADMIN.principal());
        var service = new SupplierService(session, new FileSupplierRepository(file));

        assertEquals(3, service.list().size());
        assertFalse(Files.exists(file), "预览样例不写盘");
        var added = find(service.create(draft(" QA-01 ", "浦江（测试）")), "QA-01");
        assertEquals("采购联系人", added.contact());
        assertEquals("浦江（测试）", find(new FileSupplierRepository(file).load(), "QA-01").name());

        var edited = find(service.edit(added, draft("QA-02", "新名称")), "QA-02");
        assertEquals(added.id(), edited.id());
        assertEquals(Supplier.Status.ACTIVE, edited.status());
        assertThrows(IllegalStateException.class, () -> service.delete(added), "过期详情不能覆盖另一个保存");
        var paused = find(service.changeStatus(edited, Supplier.Status.PAUSED), "QA-02");
        assertEquals(Supplier.Status.PAUSED, find(new FileSupplierRepository(file).load(), "QA-02").status());
        assertEquals(3, service.delete(paused).size());
        assertArrayEquals(unchanged, Files.readAllBytes(ledger));
    }

    @Test
    void readOnlyAndNoSessionAreRejectedAtServiceBoundary() throws IOException {
        var file = directory.resolve("isolated.dat.suppliers");
        var session = new AccessSession(DEMO_VIEWER.principal());
        var service = new SupplierService(session, new FileSupplierRepository(file));
        var row = service.list().getFirst();
        assertThrows(AccessDeniedException.class, () -> service.create(draft("ABC", "不能创建")));
        assertThrows(AccessDeniedException.class, () -> service.edit(row, draft("ABC", "不能编辑")));
        assertThrows(AccessDeniedException.class, () -> service.changeStatus(row, Supplier.Status.PAUSED));
        assertThrows(AccessDeniedException.class, () -> service.delete(row));
        assertFalse(Files.exists(file));
        assertFalse(Files.exists(file.resolveSibling(file.getFileName() + ".lck")));
        session.clear();
        assertThrows(AccessDeniedException.class, service::list);
    }

    @Test
    void corruptedFileIsNotReplacedByDefaultsOrWrites() throws IOException {
        var file = directory.resolve("corrupt.dat.suppliers");
        byte[] contents = {7, 0, 4, 0, 6};
        Files.write(file, contents);
        var service = new SupplierService(new AccessSession(DEMO_ADMIN.principal()), new FileSupplierRepository(file));
        assertThrows(IOException.class, service::list);
        assertThrows(IOException.class, () -> service.create(draft("QA-01", "不得覆盖损坏档案")));
        assertArrayEquals(contents, Files.readAllBytes(file));
    }

    @Test
    void uniquenessIsNormalizedAndFailedSaveLeavesOriginalBytes() throws IOException {
        var file = directory.resolve("unique.suppliers");
        var service = new SupplierService(new AccessSession(DEMO_ADMIN.principal()), new FileSupplierRepository(file));
        var newRecord = find(service.create(draft("qa-02", "供应商")), "QA-02");
        var before = Files.readAllBytes(file);
        assertThrows(IllegalArgumentException.class, () -> service.create(draft(" Qa-02 ", "重复编码")));
        assertThrows(IllegalArgumentException.class, () -> service.edit(newRecord, draft("sup-001", "保留原文件")));
        assertThrows(IllegalArgumentException.class, () ->
            service.create(new Supplier.Draft("QA-03", " 无电话校验 ", "", "abc123", 3, "")));
        assertArrayEquals(before, Files.readAllBytes(file));
    }

    @Test
    void intentionalEmptyListDoesNotReseedAcrossRestarts() throws IOException {
        var file = directory.resolve("empty.suppliers");
        var service = new SupplierService(new AccessSession(DEMO_ADMIN.principal()), new FileSupplierRepository(file));
        for (var row : service.list()) service.delete(row);
        assertTrue(Files.isRegularFile(file));
        assertEquals(List.of(), new FileSupplierRepository(file).load());
    }

    @Test
    void modelClearsDraftOnDowngradeAndRefusesMutationWhenNotActive() throws IOException {
        var file = directory.resolve("vm.suppliers");
        var access = new AccessSession(DEMO_ADMIN.principal());
        var model = new SupplierViewModel(access, new SupplierService(access, new FileSupplierRepository(file)));
        assertFalse(model.beginEdit(null));
        model.activate();
        model.refresh();
        assertEquals(3, model.rowsProperty().get().size());
        assertTrue(model.beginEdit(null));
        model.codeProperty().set("TMP-01");
        model.nameProperty().set("不能留下草稿");
        access.install(DEMO_VIEWER.principal());
        assertFalse(model.editingProperty().get());
        assertFalse(model.canWriteProperty().get());
        assertFalse(model.save());
        assertEquals("", model.nameProperty().get());
        assertFalse(Files.exists(file));
        assertEquals(3, model.rowsProperty().get().size());
        access.clear();
        assertTrue(model.rowsProperty().get().isEmpty());
        model.close();
        assertTrue(model.isClosed());
    }

    private static Supplier.Draft draft(String code, String name) {
        return new Supplier.Draft(code, name, "采购联系人", "010-12345678", 9, "合格后入库");
    }

    private static Supplier find(List<Supplier> rows, String code) {
        return rows.stream().filter(row -> row.code().equals(code)).findFirst().orElseThrow();
    }
}
