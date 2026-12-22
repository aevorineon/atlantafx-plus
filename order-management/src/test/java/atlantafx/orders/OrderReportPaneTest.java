/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Status;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class OrderReportPaneTest {
    @TempDir Path temp;

    @Test
    void reconcilesReservationsAndCumulativeShipmentsAfterRestart() throws IOException {
        var path = temp.resolve("workspace.dat");
        var store = OrderStore.open(path);
        store.createProduct("REPORT-A", "检验件", BigDecimal.TEN, 20);
        var reserved = store.createDraft("本地测试客户", "", Map.of("REPORT-A", 3));
        store.transition(reserved.id(), Status.CONFIRMED);
        var shipped = store.createDraft("本地测试客户", "", Map.of("REPORT-A", 4));
        store.transition(shipped.id(), Status.CONFIRMED);
        store.transition(shipped.id(), Status.SHIPPED);
        var complete = store.createDraft("本地测试客户", "", Map.of("REPORT-A", 2));
        store.transition(complete.id(), Status.CONFIRMED);
        store.transition(complete.id(), Status.SHIPPED);
        store.transition(complete.id(), Status.COMPLETED);
        var cancelled = store.createDraft("本地测试客户", "", Map.of("REPORT-A", 5));
        store.transition(cancelled.id(), Status.CONFIRMED);
        store.transition(cancelled.id(), Status.CANCELLED);
        store.createDraft("本地测试客户", "", Map.of("REPORT-A", 7));

        var reopened = OrderStore.open(path);
        var rows = OrderReportPane.rows(reopened.products(), reopened.orders());
        var item = rows.stream().filter(row -> row.sku().equals("REPORT-A")).findFirst().orElseThrow();
        assertEquals(new OrderReportPane.StockRow("REPORT-A", "检验件", 14, 3, 11, 6), item);
        assertEquals(new OrderReportPane.Totals(1, 14, 3, 11, 6), OrderReportPane.Totals.of(List.of(item)));
    }

    @Test
    void csvPreservesFilterOrderEscapesFormulaAndContainsNoCustomerColumn() {
        var rows = List.of(
            new OrderReportPane.StockRow("SKU-B", " =HYPERLINK(\"x\")", 4, 1, 3, 8),
            new OrderReportPane.StockRow("SKU-A", "工具,备件", 0, 0, 0, 9));
        var csv = OrderReportPane.toCsv(rows);
        assertTrue(csv.startsWith("\ufeffSKU,商品,现货,待出库,可售,累计出库\r\n"));
        assertTrue(csv.contains("\"SKU-B\",\"' =HYPERLINK(\"\"x\"\")\",4,1,3,8\r\n"));
        assertTrue(csv.contains("\"SKU-A\",\"工具,备件\",0,0,0,9\r\n"));
        assertTrue(csv.indexOf("SKU-B") < csv.indexOf("SKU-A"));
        assertFalse(csv.contains("客户"));
    }
}
