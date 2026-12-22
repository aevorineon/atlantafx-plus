/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.scaffold.mvvm.UiState;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class OrderAnalyticsViewModelTest {
    @Test void exposesSnapshotWithAnInjectedClockAndStopsAfterClose() {
        var reads = new AtomicInteger();
        var clock = Clock.fixed(Instant.parse("2026-12-19T17:30:00Z"), ZoneId.of("Asia/Shanghai"));
        var model = new OrderAnalyticsViewModel(() -> {
            reads.incrementAndGet();
            return new OrderStore.AnalyticsSnapshot(List.of(), List.of());
        }, clock);
        var events = new ArrayList<UiState<OrderAnalytics>>();
        model.onResult(events::add);
        assertEquals(UiState.Phase.IDLE, events.getLast().phase());
        model.activate();
        model.refresh();
        assertEquals(LocalDate.of(2026, 12, 20), events.getLast().data().lastDay());
        assertEquals(10, events.getLast().data().buckets().size());
        assertEquals(UiState.Phase.EMPTY, events.getLast().phase());
        model.selectDays(7);
        assertEquals(LocalDate.of(2026, 12, 14), events.getLast().data().firstDay());
        assertEquals(7, events.getLast().data().buckets().size());
        assertThrows(IllegalArgumentException.class, () -> model.selectDays(365));
        model.selectDays(7);
        assertEquals(2, reads.get());
        model.close();
        model.selectDays(90);
        assertEquals(2, reads.get());
        assertEquals(3, events.size());
    }
}
