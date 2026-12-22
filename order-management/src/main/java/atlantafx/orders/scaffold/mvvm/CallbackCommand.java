/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.mvvm;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** 对已有回调式服务提供单飞、过期回执防护和可观察的忙碌状态。所有入口及完成回调在 FX 线程使用。 */
public final class CallbackCommand<T> implements AutoCloseable {
    @FunctionalInterface
    public interface Action<T> { void run(T request, Runnable success, Consumer<Throwable> failure); }

    private final ReadOnlyBooleanWrapper busy = new ReadOnlyBooleanWrapper();
    private boolean closed;
    private long generation;

    public ReadOnlyBooleanProperty busyProperty() { return busy.getReadOnlyProperty(); }

    /**
     * guard 在提交及通知视图前重新执行；它不是服务端授权。close/invalidate 忽略旧回执，
     * 并不承诺撤销已经发送给后端的写入。
     */
    public boolean execute(T request, BooleanSupplier guard, Action<T> action,
                           Runnable success, Consumer<Throwable> failure) {
        Objects.requireNonNull(guard);
        Objects.requireNonNull(action);
        Objects.requireNonNull(success);
        Objects.requireNonNull(failure);
        if (closed || busy.get() || !guard.getAsBoolean()) return false;
        long ticket = ++generation;
        busy.set(true);
        if (!active(ticket)) return false;
        if (!guard.getAsBoolean()) { invalidate(); return false; }
        try {
            action.run(request, () -> complete(ticket, guard, success),
                    error -> complete(ticket, guard, () -> failure.accept(error)));
        } catch (RuntimeException error) {
            if (active(ticket)) complete(ticket, guard, () -> failure.accept(error));
            else throw error;
        }
        return true;
    }

    private void complete(long ticket, BooleanSupplier guard, Runnable update) {
        if (!active(ticket)) return;
        busy.set(false);
        if (!closed && generation == ticket && guard.getAsBoolean()) update.run();
    }

    private boolean active(long ticket) { return !closed && generation == ticket && busy.get(); }
    public void invalidate() { generation++; busy.set(false); }
    @Override public void close() { if (!closed) { closed = true; invalidate(); } }
}
