/* SPDX-License-Identifier: MIT */
package atlantafx.orders.domain;

import atlantafx.orders.domain.OrderStore.CatalogDetails;
import atlantafx.orders.domain.OrderStore.CatalogProduct;
import atlantafx.orders.domain.OrderStore.Status;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CommerceV1MigrationTest {
    @TempDir Path directory;

    @Test
    void opensExactOriginalV1WithoutTouchingBytesAndRetainsBusinessRecordsOnV2Write() throws Exception {
        Path work = directory.resolve("workspace.dat");
        byte[] v1;
        try (var fixture = CommerceV1MigrationTest.class.getResourceAsStream("commerce-workspace-v1.dat")) {
            assertNotNull(fixture, "必须用上版原始 OrderFile 写出的真实 v1 台账验证");
            v1 = fixture.readAllBytes();
        }
        assertEquals(1, ByteBuffer.wrap(v1).getInt(4));
        Files.write(work, v1);

        var current = OrderStore.open(work);
        assertArrayEquals(v1, Files.readAllBytes(work), "只打开不应写入迁移");
        var prior = current.orders();
        assertEquals(3, prior.size());
        assertEquals(3L, prior.stream().map(OrderStore.Order::status).distinct().count());
        assertTrue(prior.stream().anyMatch(order -> order.status() == Status.SHIPPED
            && order.lines().getFirst().quantity() == 2 && order.note().equals("历史已出库")));
        assertTrue(prior.stream().anyMatch(order -> order.status() == Status.CONFIRMED
            && order.lines().getFirst().quantity() == 3 && order.note().equals("历史待出库")));
        var before = item(current);
        assertEquals(CatalogDetails.EMPTY, before.details());
        assertEquals(8, before.product().stock());
        assertEquals(3, before.product().reserved());
        assertEquals(5, before.product().available());

        var details = new CatalogDetails("office/storage", List.of("验收标签"), 7, new byte[0]);
        current.reviseCatalogProduct(before, "新版商品名", new BigDecimal("99.00"), 8, details);
        assertEquals(2, ByteBuffer.wrap(Files.readAllBytes(work)).getInt(4));
        var reopened = OrderStore.open(work);
        assertEquals(prior, reopened.orders(), "新目录数据不能改动已有单号、金额、状态、备注或时间");
        assertEquals(details, item(reopened).details());
        assertEquals(new BigDecimal("99.00"), item(reopened).product().price());
        assertTrue(reopened.orders().stream().allMatch(order ->
            order.lines().getFirst().price().equals(new BigDecimal("12.35"))));
        assertEquals(8, item(reopened).product().stock());
        assertEquals(3, item(reopened).product().reserved());
        assertEquals(5, item(reopened).product().available());
    }

    private static CatalogProduct item(OrderStore store) {
        return store.catalogProducts().stream()
            .filter(product -> product.product().sku().equals("MIG-001"))
            .findFirst().orElseThrow();
    }
}
