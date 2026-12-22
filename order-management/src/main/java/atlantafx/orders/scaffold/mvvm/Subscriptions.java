/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.mvvm;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;

/** 管理绑定和回调的作用域；关闭时以注册的相反顺序清理，重复关闭无效。 */
public final class Subscriptions implements AutoCloseable {
    private final Deque<Runnable> removals = new ArrayDeque<>();
    private boolean closed;

    /** 注册取消操作。仅在尚未关闭的作用域上调用。 */
    public void add(Runnable removal) {
        if (closed) throw new IllegalStateException("作用域已关闭");
        removals.push(Objects.requireNonNull(removal, "removal"));
    }

    /** 添加属性监听器，并在关闭时自动移除。 */
    public <T> void listen(ObservableValue<T> property, ChangeListener<? super T> listener) {
        Objects.requireNonNull(property, "property");
        Objects.requireNonNull(listener, "listener");
        if (closed) throw new IllegalStateException("作用域已关闭");
        property.addListener(listener);
        add(() -> property.removeListener(listener));
    }

    /** 关闭所有已注册的资源。一个清理失败不会阻止其他资源清理。 */
    @Override public void close() {
        if (closed) return;
        closed = true;
        Throwable failure = null;
        while (!removals.isEmpty()) {
            try {
                removals.pop().run();
            } catch (RuntimeException | Error ex) {
                if (failure == null) failure = ex;
                else if (failure != ex) failure.addSuppressed(ex);
            }
        }
        rethrow(failure);
    }

    static void rethrow(Throwable failure) {
        if (failure instanceof RuntimeException ex) throw ex;
        if (failure instanceof Error ex) throw ex;
    }
}
