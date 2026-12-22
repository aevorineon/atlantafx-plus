/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import static org.junit.jupiter.api.Assertions.*;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Order;
import atlantafx.orders.domain.OrderStore.Status;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderAnalyticsTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final LocalDate END = LocalDate.of(2026, 12, 19);

    @Test void appliesLocalCreationDateAndExactBookedExclusionsAndComparison() {
        var states = List.of(
            order("old", "2026-12-04T15:59:59Z", Status.COMPLETED, 90),
            order("prior-start", "2026-12-05T16:00:00Z", Status.CONFIRMED, 35),
            order("prior-end", "2026-12-12T15:59:59Z", Status.COMPLETED, 25),
            order("current-start", "2026-12-12T16:00:00Z", Status.DRAFT, 99),
            order("shipped", "2026-12-13T00:00:00Z", Status.SHIPPED, 10),
            order("completed", "2026-12-15T00:00:00Z", Status.COMPLETED, 15),
            order("cancelled", "2026-12-16T00:00:00Z", Status.CANCELLED, 88),
            order("current-end", "2026-12-19T15:59:59Z", Status.CONFIRMED, 20),
            order("future", "2026-12-19T16:00:00Z", Status.COMPLETED, 999)
        );
        var data = OrderAnalytics.calculate(states, List.of(), END, ZONE, 7);
        assertEquals(END.minusDays(6), data.firstDay());
        assertEquals(5, data.total());
        assertEquals(2, data.previousTotal());
        assertEquals(new BigDecimal("45.00"), data.booked());
        assertEquals(new BigDecimal("60.00"), data.previousBooked());
        assertEquals(20.0, data.completionRate());
        assertEquals(50.0, data.priorCompletionRate());
        for (var status : Status.values()) assertEquals(1L, data.counts().get(status));
        assertEquals(7, data.buckets().size());
        assertEquals(new BigDecimal("20.00"), data.buckets().getLast().booked());
        assertEquals(2, data.buckets().getFirst().orders());
    }

    @Test void emptyPeriodHasNoCompletionRateAndInventoryUsesAvailable() {
        var products = new ArrayList<OrderStore.Product>();
        for (int n = 0; n < 14; n++) {
            products.add(new OrderStore.Product("SKU-" + n, "商品 " + n, BigDecimal.ONE, 20, n));
        }
        var data = OrderAnalytics.calculate(List.of(), products, END, ZONE, 90);
        assertNull(data.completed());
        assertNull(data.priorCompletionRate());
        assertEquals(13, data.buckets().size());
        assertEquals(END, data.buckets().getLast().lastDay());
        assertEquals(END.minusDays(89), data.buckets().getFirst().firstDay());
        assertEquals(10, data.inventory().size());
        assertEquals("SKU-13", data.inventory().getFirst().sku());
        assertEquals(7, data.inventory().getFirst().available());
        assertThrows(IllegalArgumentException.class, () -> OrderAnalytics.calculate(List.of(), products, END, ZONE, 0));
    }

    private static Order order(String id, String time, Status state, int unitValue) {
        var instant = Instant.parse(time);
        return new Order(id, "隔离测试客户", "", List.of(new OrderStore.Line("SKU-TEST",
            "隔离测试商品", BigDecimal.valueOf(unitValue), 1)), state, instant, instant);
    }
}
