/* SPDX-License-Identifier: MIT */
package atlantafx.orders.domain;

import atlantafx.orders.domain.OperationsStore.Outcome;
import atlantafx.orders.domain.OperationsStore.Priority;
import atlantafx.orders.domain.OrderStore.Status;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class OperationsStoreTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-03T11:07:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.now(CLOCK);
    @TempDir Path folder;
    private OrderStore orders;
    private OperationsStore store;

    @BeforeEach void open() throws IOException {
        orders = OrderStore.open(folder.resolve("orders.dat"), CLOCK);
        store = new OperationsStore(orders, CLOCK);
    }

    @Test void realConfirmedOrderCanBeAssignedAndVerifiedWithoutChangingInventory() throws IOException {
        var order = confirmed();
        var before = Files.readAllBytes(orders.path());
        var plan = store.schedule(order.id(), null, TODAY, "顾小美", "001-020", Priority.URGENT);
        assertEquals(Instant.parse("2026-01-03T17:00:00Z"), plan.deadline(ZoneOffset.UTC));
        assertEquals(plan, new OperationsStore(OrderStore.open(orders.path()), CLOCK).snapshot().get(order.id()).plan());
        var bytes = Files.readAllBytes(OperationsStore.pathFor(orders.path()));
        String suffix = OperationsStore.handoffSuffix(order);
        assertThrows(IllegalArgumentException.class, () -> store.verifyHandoff(order.id(), plan, suffix.equals("0000") ? "0001" : "0000"));
        assertArrayEquals(bytes, Files.readAllBytes(OperationsStore.pathFor(orders.path())));
        var verified = store.verifyHandoff(order.id(), plan, suffix.toLowerCase(java.util.Locale.ROOT));
        assertEquals(CLOCK.instant(), verified.verifiedAt());
        assertEquals(verified, new OperationsStore(OrderStore.open(orders.path()), CLOCK).snapshot().get(order.id()).plan());
        assertArrayEquals(before, Files.readAllBytes(orders.path()));
        assertThrows(IllegalStateException.class, () -> store.verifyHandoff(order.id(), verified, suffix));
        assertThrows(IllegalStateException.class, () -> store.withdrawSchedule(order.id(), verified));
    }

    @Test void invalidDatesLocationsAndStatesDoNotCreateOperationalRecords() throws IOException {
        var draft = orders.createDraft("测试", "", Map.of("BOX-004", 1));
        assertThrows(IllegalStateException.class, () -> store.schedule(draft.id(), null, TODAY, "吴明", "100-200", Priority.REGULAR));
        var real = orders.transition(draft.id(), Status.CONFIRMED);
        assertThrows(IllegalArgumentException.class, () -> store.schedule(real.id(), null, TODAY.minusDays(1), "吴明", "100-200", Priority.REGULAR));
        assertThrows(IllegalArgumentException.class, () -> store.schedule(real.id(), null, TODAY, "吴明", "A100-B200", Priority.REGULAR));
        assertThrows(IllegalStateException.class, () -> store.saveReview(real.id(), null, Outcome.REACHED, 4, "尚未结束"));
        assertTrue(store.snapshot().isEmpty());
        assertFalse(Files.exists(OperationsStore.pathFor(orders.path())));
    }

    @Test void staleChangesOrStatusAfterShippingCannotReplaceSchedule() throws IOException {
        var order = confirmed();
        var otherOrders = OrderStore.open(orders.path(), CLOCK);
        var other = new OperationsStore(otherOrders, CLOCK);
        var first = store.schedule(order.id(), null, TODAY, "吴明", "100-200", Priority.REGULAR);
        var second = other.schedule(order.id(), first, TODAY.plusDays(1), "苏红", "111-222", Priority.URGENT);
        assertThrows(IllegalStateException.class, () -> store.withdrawSchedule(order.id(), first));
        assertEquals(second, store.snapshot().get(order.id()).plan());
        otherOrders.transition(order.id(), Status.SHIPPED);
        assertThrows(IllegalStateException.class, () -> store.verifyHandoff(order.id(), second, OperationsStore.handoffSuffix(order)));
        assertEquals(second, store.snapshot().get(order.id()).plan());
    }

    @Test void callbacksRequireCompletedOrderAndStoreRatingOnlyForReachedCustomer() throws IOException {
        var order = confirmed();
        orders.transition(order.id(), Status.SHIPPED);
        orders.transition(order.id(), Status.COMPLETED);
        assertThrows(IllegalArgumentException.class, () -> store.saveReview(order.id(), null, Outcome.REACHED, 0, ""));
        assertThrows(IllegalArgumentException.class, () -> store.saveReview(order.id(), null, Outcome.RETRY, 3, ""));
        var noAnswer = store.saveReview(order.id(), null, Outcome.RETRY, 0, "未接；明天回访");
        var answered = store.saveReview(order.id(), noAnswer, Outcome.REACHED, 4, "包装完整");
        assertThrows(IllegalStateException.class, () -> store.saveReview(order.id(), noAnswer, Outcome.DECLINED, 0, ""));
        assertEquals(answered, new OperationsStore(OrderStore.open(orders.path()), CLOCK).snapshot().get(order.id()).review());
    }

    @Test void corruptedOrBusyFilesAreNotOverwritten() throws IOException {
        var order = confirmed();
        var opsPath = OperationsStore.pathFor(orders.path());
        Files.write(opsPath, new byte[]{1, 2, 3, 4});
        assertThrows(IOException.class, store::snapshot);
        assertThrows(IOException.class, () -> store.schedule(order.id(), null, TODAY, "吴明", "100-200", Priority.REGULAR));
        assertArrayEquals(new byte[]{1, 2, 3, 4}, Files.readAllBytes(opsPath));
        Files.delete(opsPath);
        try (var channel = FileChannel.open(OperationsStore.lockFor(orders.path()), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var ignored = channel.lock()) {
            assertThrows(IOException.class, () -> store.schedule(order.id(), null, TODAY, "吴明", "100-200", Priority.REGULAR));
        }
        assertTrue(store.snapshot().isEmpty());
    }

    @Test void sidecarWriteUsesLiveOrderLockAndCanBeRetriedWithoutLosingOperations() throws IOException {
        var order = confirmed();
        var lockPath = orders.path().resolveSibling(orders.path().getFileName() + ".lck");
        try (var channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var ignored = channel.lock()) {
            assertThrows(IOException.class, () -> store.schedule(order.id(), null, TODAY, "吴明", "100-200", Priority.REGULAR));
        }
        var scheduled = store.schedule(order.id(), null, TODAY, "吴明", "100-200", Priority.REGULAR);
        store.withdrawSchedule(order.id(), scheduled);
        assertTrue(store.snapshot().isEmpty());
    }

    private OrderStore.Order confirmed() throws IOException {
        var draft = orders.createDraft("王客户", "", Map.of("BOX-004", 2));
        return orders.transition(draft.id(), Status.CONFIRMED);
    }
}
