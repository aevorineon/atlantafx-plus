/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class OrderExportTest {
    @TempDir Path dir;

    @Test void csvCannotReplaceWorkingFiles() throws Exception {
        Path work = Files.writeString(dir.resolve("workspace.dat"), "私有台账");
        Path lock = Files.writeString(dir.resolve("workspace.dat.lck"), "锁标记");
        assertThrows(IllegalArgumentException.class, () -> OrderDashboard.writeExport(work, work, "report"));
        assertThrows(IllegalArgumentException.class, () -> OrderDashboard.writeExport(lock, work, "report"));
        var ops = Files.writeString(dir.resolve("workspace.dat.operations"), "履约台账");
        var opsLock = Files.writeString(dir.resolve("workspace.dat.operations.lck"), "履约锁");
        assertThrows(IllegalArgumentException.class, () -> OrderDashboard.writeExport(ops, work, "report"));
        assertThrows(IllegalArgumentException.class, () -> OrderDashboard.writeExport(opsLock, work, "report"));
        var suppliers = Files.writeString(dir.resolve("workspace.dat.suppliers"), "供应商台账");
        var suppliersLock = dir.resolve("workspace.dat.suppliers.lck");
        assertThrows(IllegalArgumentException.class, () -> OrderDashboard.writeExport(suppliers, work, "report"));
        assertThrows(IllegalArgumentException.class, () -> OrderDashboard.writeExport(suppliersLock, work, "report"));
        assertEquals("供应商台账", Files.readString(suppliers));
        assertFalse(Files.exists(suppliersLock));
        assertEquals("履约台账", Files.readString(ops));
        assertEquals("履约锁", Files.readString(opsLock));
        assertEquals("私有台账", Files.readString(work));
        assertEquals("锁标记", Files.readString(lock));
        var out = Files.writeString(dir.resolve("report.csv"), "旧数据");
        OrderDashboard.writeExport(out, work, "新数据");
        assertEquals("新数据", Files.readString(out));
    }

    @Test void textNotFormulaAndQuotesEscaped() {
        assertEquals("\"'=SUM(1,2)\"", OrderDashboard.csv("=SUM(1,2)"));
        assertEquals("\"双\"\"引号\"", OrderDashboard.csv("双\"引号"));
    }
}
