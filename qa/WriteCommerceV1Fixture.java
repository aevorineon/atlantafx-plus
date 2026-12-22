/* SPDX-License-Identifier: MIT */
package atlantafx.orders.domain;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
public final class WriteCommerceV1Fixture {
    public static void main(String[] args) throws Exception {
        var store = OrderStore.open(Path.of(args[0]), Clock.fixed(Instant.parse("2026-01-15T10:00:00Z"), ZoneOffset.UTC));
        store.createProduct("MIG-001", "迁移验证商品", new BigDecimal("12.35"), 10);
        var shipped = store.createDraft("示例甲", "历史已出库", Map.of("MIG-001", 2));
        store.transition(shipped.id(), OrderStore.Status.CONFIRMED);
        store.transition(shipped.id(), OrderStore.Status.SHIPPED);
        var confirmed = store.createDraft("示例乙", "历史待出库", Map.of("MIG-001", 3));
        store.transition(confirmed.id(), OrderStore.Status.CONFIRMED);
        store.createDraft("示例丙", "历史草稿", Map.of("MIG-001", 1));
    }
}
