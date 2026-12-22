/* SPDX-License-Identifier: MIT */
package atlantafx.orders.domain;

import atlantafx.orders.domain.OrderStore.Status;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** 文件生命周期使用真实临时目录；没有网络或外部数据。 */
class OrderStoreTest {
    @TempDir Path folder;

    @Test void reservedShippedCompletedSurviveRestart() throws Exception {
        Path file=folder.resolve("orders.bin");
        var store=OrderStore.open(file);
        assertEquals(5,store.products().size());
        var order=store.createDraft("专案客户","核对金额",Map.of("WRIST-001",3,"CABLE-003",1));
        assertEquals(new BigDecimal("149.60"),order.total());
        assertEquals(0,sku(store,"WRIST-001").reserved());
        assertEquals(Status.CONFIRMED,store.transition(order.id(),Status.CONFIRMED).status());
        assertEquals(3,sku(store,"WRIST-001").reserved());
        assertEquals(57,sku(store,"WRIST-001").available());
        var restarted=OrderStore.open(file);
        assertEquals(Status.CONFIRMED,restarted.orders().getFirst().status());
        assertEquals(3,sku(restarted,"WRIST-001").reserved());
        restarted.transition(order.id(),Status.SHIPPED);
        assertEquals(57,sku(restarted,"WRIST-001").stock());
        assertEquals(0,sku(restarted,"WRIST-001").reserved());
        restarted.transition(order.id(),Status.COMPLETED);
        var completed=OrderStore.open(file);
        assertEquals(Status.COMPLETED,completed.orders().getFirst().status());
        assertEquals(57,sku(completed,"WRIST-001").available());
        assertEquals(119,sku(completed,"CABLE-003").stock());
        assertThrows(IllegalStateException.class,()->completed.transition(order.id(),Status.CANCELLED));
        assertThrows(UnsupportedOperationException.class,()->completed.orders().clear());
    }

    @Test void cancellationReleasesAllWithoutDebitingStock() throws Exception {
        var store=OrderStore.open(folder.resolve("orders.bin"));
        var order=store.createDraft("客户","",Map.of("BOX-004",12,"CABLE-003",12));
        store.transition(order.id(),Status.CONFIRMED);
        assertEquals(6,sku(store,"BOX-004").available());
        assertEquals(108,sku(store,"CABLE-003").available());
        assertThrows(IllegalStateException.class,()->store.updateDraft(order.id(),"非法更新","",Map.of("BOX-004",1)));
        store.transition(order.id(),Status.CANCELLED);
        assertEquals(18,sku(store,"BOX-004").stock());
        assertEquals(18,sku(store,"BOX-004").available());
        assertEquals(120,sku(store,"CABLE-003").available());
        assertEquals(Status.CANCELLED,OrderStore.open(store.path()).orders().getFirst().status());
        assertThrows(IllegalStateException.class,()->store.transition(order.id(),Status.CONFIRMED));
    }

    @Test void failedMultiItemConfirmationIsAtomicEvenWithStaleInstance() throws Exception {
        Path file=folder.resolve("orders.bin");
        var first=OrderStore.open(file);
        var another=OrderStore.open(file);
        var take=first.createDraft("A","",Map.of("BOX-004",17));
        var shortage=new LinkedHashMap<String,Integer>();
        shortage.put("CABLE-003",12); shortage.put("BOX-004",2);
        var competitor=another.createDraft("B","",shortage);
        first.transition(take.id(),Status.CONFIRMED);
        var before=Files.readAllBytes(file);
        assertThrows(IllegalStateException.class,()->another.transition(competitor.id(),Status.CONFIRMED));
        assertArrayEquals(before,Files.readAllBytes(file));
        another.refresh();
        assertEquals(2,another.orders().size());
        assertEquals(17,sku(another,"BOX-004").reserved());
        assertEquals(0,sku(another,"CABLE-003").reserved());
        assertEquals(Status.DRAFT,another.orders().stream().filter(o->o.id().equals(competitor.id())).findFirst().orElseThrow().status());
        first.transition(take.id(),Status.CANCELLED);
        another.transition(competitor.id(),Status.CONFIRMED);
        assertEquals(2,sku(another,"BOX-004").reserved());
        assertEquals(12,sku(another,"CABLE-003").reserved());
    }

    @Test void duplicateCreationUsesLockedSnapshotRatherThanStaleCatalog() throws Exception {
        Path file=folder.resolve("orders.bin");
        var first=OrderStore.open(file);
        var stale=OrderStore.open(file);
        var created=first.createProduct("new-sku","第一家商品",new BigDecimal("6.25"),12);
        assertTrue(stale.products().stream().noneMatch(p->p.sku().equals("NEW-SKU")));
        var committed=Files.readAllBytes(file);
        assertThrows(IllegalArgumentException.class,
            ()->stale.createProduct(" NeW-SkU ","重复商品",new BigDecimal("88.00"),20));
        assertArrayEquals(committed,Files.readAllBytes(file));
        stale.refresh();
        assertEquals(created,sku(stale,"NEW-SKU"));
        assertEquals("合法编辑",stale.saveProduct("new-sku","合法编辑",BigDecimal.ONE,11).name());
        assertEquals("合法编辑",sku(OrderStore.open(file),"NEW-SKU").name());
    }

    @Test void productValidationAndSnapshotProtectHistory() throws Exception {
        var store=OrderStore.open(folder.resolve("orders.bin"));
        store.saveProduct("widget-x","旧名",new BigDecimal("1.23"),5);
        var draft=store.createDraft("客户","",Map.of("widget-x",3));
        store.saveProduct("WIDGET-X","改名",new BigDecimal("2.50"),5);
        var same=store.updateDraft(draft.id(),"修改客户","",Map.of("WIDGET-X",4));
        assertEquals("旧名",same.lines().getFirst().name());
        assertEquals(new BigDecimal("4.92"),same.total());
        var next=store.createDraft("客户","",Map.of("WIDGET-X",1));
        assertEquals(new BigDecimal("2.50"),next.total());
        assertEquals("改名",next.lines().getFirst().name());
        store.transition(draft.id(),Status.CONFIRMED);
        assertThrows(IllegalStateException.class,()->store.saveProduct("widget-x","现货不足",new BigDecimal("2.50"),3));
        assertThrows(IllegalStateException.class,()->store.deleteProduct("widget-x"));
        assertThrows(IllegalArgumentException.class,()->store.saveProduct("bad sku","商品",BigDecimal.ONE,1));
        assertThrows(IllegalArgumentException.class,()->store.saveProduct("ß","商品",BigDecimal.ONE,1));
        assertThrows(IllegalArgumentException.class,()->store.saveProduct("GOODS","商品",new BigDecimal("1.234"),1));
        assertThrows(IllegalArgumentException.class,()->store.createDraft("","",Map.of("WIDGET-X",1)));
        assertThrows(IllegalArgumentException.class,()->store.createDraft("客户","",Map.of("WIDGET-X",0)));
        assertThrows(IllegalArgumentException.class,()->store.createDraft("客户","",Map.of("widget-x",1,"WIDGET-X",1)));
        store.saveProduct("UNUSED","独立商品",BigDecimal.ONE,1);
        assertTrue(store.deleteProduct("unused"));
        assertFalse(store.deleteProduct("unused"));
    }

    @Test void corruptionAndVersionMismatchNeverOverwriteExistingBytes() throws Exception {
        Path file=folder.resolve("orders.bin");
        OrderStore.open(file);
        byte[] valid=Files.readAllBytes(file);
        byte[] future=valid.clone();
        ByteBuffer.wrap(future).putInt(4,9);
        Files.write(file,future);
        assertThrows(IOException.class,()->OrderStore.open(file));
        assertArrayEquals(future,Files.readAllBytes(file));
        byte[] shortFile=java.util.Arrays.copyOf(valid,12);
        Files.write(file,shortFile);
        assertThrows(IOException.class,()->OrderStore.open(file));
        assertArrayEquals(shortFile,Files.readAllBytes(file));
        Files.write(file,valid);
        Files.write(file,new byte[]{0},StandardOpenOption.APPEND);
        assertThrows(IOException.class,()->OrderStore.open(file));
    }

    @Test void fileLockRejectsConcurrentMutationAndReleases() throws Exception {
        Path file=folder.resolve("orders.bin");
        var store=OrderStore.open(file);
        try(var channel=FileChannel.open(folder.resolve("orders.bin.lck"),StandardOpenOption.WRITE);
            var lock=channel.lock()) {
            assertTrue(lock.isValid());
            assertThrows(IOException.class,()->store.createDraft("锁定","",Map.of("BOX-004",1)));
        }
        assertTrue(store.orders().isEmpty());
        assertEquals(Status.DRAFT,store.createDraft("解锁","",Map.of("BOX-004",1)).status());
        try(var paths=Files.list(folder)){assertEquals(0,paths.filter(p->p.getFileName().toString().endsWith(".tmp")).count());}
    }

    @Test void clockRollbackDoesNotReverseOrderTimeline() throws Exception {
        Path file=folder.resolve("orders.bin");
        Instant latest=Instant.parse("2026-12-19T10:30:00Z");
        var store=OrderStore.open(file,Clock.fixed(latest,ZoneOffset.UTC));
        var draft=store.createDraft("跨时钟","",Map.of("BOX-004",1));
        var restarted=OrderStore.open(file,Clock.fixed(latest.minusSeconds(60),ZoneOffset.UTC));
        var changed=restarted.transition(draft.id(),Status.CONFIRMED);
        assertEquals(latest,changed.updatedAt());
        assertEquals(latest,changed.createdAt());
    }
    private static OrderStore.Product sku(OrderStore store,String code){
        return store.products().stream().filter(p->p.sku().equals(code)).findFirst().orElseThrow();
    }
}
