/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.mvvm;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ViewModelLifecycleTest {
    @Test void mountIsOnceWhileActivationAndSubscriptionsFollowTabVisibility() {
        var history = new ArrayList<String>();
        var source = new SimpleStringProperty("");
        var bound = new SimpleStringProperty();
        var model = new ViewModel() {
            @Override protected void onMounted() {
                history.add("mount");
                listen(source, (_, _, value) -> history.add("lifetime:" + value));
                bind(bound, source);
                cleanup(() -> history.add("lifetime cleanup"));
            }
            @Override protected void onActivate() {
                history.add("active");
                activeSubscriptions().listen(source, (_, _, value) -> history.add("active:" + value));
                activeSubscriptions().add(() -> history.add("visibility cleanup"));
            }
            @Override protected void onDeactivate() { history.add("inactive"); }
            @Override protected void onRefresh() { history.add("refresh"); }
            @Override protected void onClose() { history.add("close"); }
        };
        model.mount();
        model.activate();
        model.activate();
        assertTrue(model.isActive());
        source.set("a");
        assertEquals("a", bound.get());
        model.deactivate();
        model.deactivate();
        assertFalse(model.isActive());
        source.set("b");
        model.activate();
        model.refresh();
        model.close();
        model.close();
        source.set("c");
        assertEquals("b", bound.get());
        assertFalse(bound.isBound());
        assertTrue(model.isClosed());
        assertThrows(IllegalStateException.class, model::activate);
        assertThrows(IllegalStateException.class, model::refresh);
        assertEquals(List.of("mount", "active", "lifetime:a", "active:a", "inactive", "visibility cleanup",
            "lifetime:b", "active", "refresh", "inactive", "visibility cleanup", "close", "lifetime cleanup"), history);
    }

    @Test void failedMountReleasesThePartiallyInitializedModel() {
        var closing = new AtomicInteger();
        var model = new ViewModel() {
            @Override protected void onMounted() {
                cleanup(closing::incrementAndGet);
                throw new IllegalStateException("mount");
            }
        };
        var failure = assertThrows(IllegalStateException.class, model::activate);
        assertEquals("mount", failure.getMessage());
        assertTrue(model.isClosed());
        assertEquals(1, closing.get());
    }

    @Test void failedActivationReleasesActivationScopeAndAllowsRetry() {
        var attempts = new AtomicInteger();
        var cleanup = new AtomicInteger();
        var model = new ViewModel() {
            @Override protected void onActivate() {
                activeSubscriptions().add(cleanup::incrementAndGet);
                if (attempts.getAndIncrement() == 0) throw new IllegalStateException("first attempt");
            }
        };
        assertThrows(IllegalStateException.class, model::activate);
        assertEquals(1, cleanup.get());
        assertFalse(model.isActive());
        model.activate();
        model.close();
        assertEquals(2, cleanup.get());
    }

    @Test void cleanupKeepsGoingAfterAFailureAndClosesTheTab() {
        var history = new ArrayList<Integer>();
        var model = new ViewModel() {
            @Override protected void onMounted() {
                cleanup(() -> history.add(1));
                cleanup(() -> { throw new IllegalStateException("cleanup"); });
                cleanup(() -> history.add(2));
            }
            @Override protected void onDeactivate() { throw new IllegalArgumentException("deactivate"); }
            @Override protected void onClose() { history.add(3); }
        };
        model.activate();
        var failure = assertThrows(IllegalArgumentException.class, model::close);
        assertEquals(1, failure.getSuppressed().length);
        assertEquals("cleanup", failure.getSuppressed()[0].getMessage());
        assertEquals(List.of(3, 2, 1), history);
        assertTrue(model.isClosed());
        assertFalse(model.isActive());
    }

    @Test void commandGuardsReentrancyAndCanBeClosedBeforeActionStarts() {
        var allowed = new SimpleBooleanProperty(false);
        var calls = new AtomicInteger();
        var executing = new AtomicReference<UiCommand<Void>>();
        var command = UiCommand.of(allowed, () -> {
            assertTrue(executing.get().isRunning());
            assertFalse(executing.get().execute(null));
            calls.incrementAndGet();
        });
        executing.set(command);
        assertFalse(command.execute(null));
        allowed.set(true);
        assertTrue(command.canExecuteProperty().get());
        assertTrue(command.execute(null));
        assertEquals(1, calls.get());
        command.runningProperty().addListener((_, _, running) -> { if (running) command.close(); });
        assertFalse(command.execute(null));
        assertFalse(command.canExecute());
        assertEquals(1, calls.get());
    }

    @Test void callbackCommandDiscardsInvalidatedAndClosedCompletions() {
        var command = new CallbackCommand<String>();
        var first = new AtomicReference<Runnable>();
        var second = new AtomicReference<Runnable>();
        var calls = new AtomicInteger();
        assertTrue(command.execute("first", () -> true, (_, success, _) -> first.set(success),
            calls::incrementAndGet, ignored -> fail()));
        assertFalse(command.execute("busy", () -> true, (_, _, _) -> fail(), () -> fail(), ignored -> fail()));
        command.invalidate();
        assertTrue(command.execute("second", () -> true, (_, success, _) -> second.set(success),
            calls::incrementAndGet, ignored -> fail()));
        first.get().run();
        assertTrue(command.busyProperty().get());
        assertEquals(0, calls.get());
        second.get().run();
        assertEquals(1, calls.get());
        command.close();
        second.get().run();
        assertEquals(1, calls.get());
        assertFalse(command.busyProperty().get());
    }

    @Test void immutableDraftOnlyCommitsByExplicitlyReplacingItsBaseline() {
        record Product(String name, int quantity) { }
        var original = new Product("示例", 10);
        var draft = new Draft<>(original);
        var name = draft.field(Product::name, (old, text) -> new Product(text, old.quantity()));
        var count = draft.field(Product::quantity, (old, next) -> new Product(old.name(), next));
        name.set("草稿");
        count.set(11);
        assertTrue(draft.dirty());
        assertEquals(new Product("草稿", 11), draft.snapshot());
        draft.reset();
        assertEquals("示例", name.get());
        assertEquals(10, count.get());
        assertFalse(draft.dirty());
        draft.resetTo(new Product("确认", 12));
        assertEquals(new Product("确认", 12), draft.snapshot());
        assertEquals(new Product("示例", 10), original);
    }
}
