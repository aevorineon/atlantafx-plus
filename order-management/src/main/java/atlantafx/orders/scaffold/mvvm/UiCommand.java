/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.mvvm;

import java.util.Objects;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.value.ObservableBooleanValue;

/**
 * ViewModel 中的同步 UI 命令；可绑定按钮的禁用状态，不依赖具体控件。
 * 执行时再次检查条件，并避免同一个命令同步重入。
 * 长耗时工作应在业务服务的后台任务中执行，不要阻塞 JavaFX 线程。
 */
public final class UiCommand<T> implements AutoCloseable {
    private final ReadOnlyBooleanWrapper executable = new ReadOnlyBooleanWrapper(this, "canExecute");
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(this, "running");
    private final ReadOnlyBooleanWrapper closed = new ReadOnlyBooleanWrapper(this, "closed");
    private final Consumer<? super T> action;
    private final ObservableBooleanValue condition;

    public UiCommand(ObservableBooleanValue condition, Consumer<? super T> action) {
        this.action = Objects.requireNonNull(action, "action");
        this.condition = condition;
        var ready = closed.not().and(running.not());
        executable.bind(condition == null ? ready : ready.and(condition));
    }

    /** 创建无输入参数的按钮命令。condition 为 null 时不附加执行条件。 */
    public static UiCommand<Void> of(ObservableBooleanValue condition, Runnable action) {
        Objects.requireNonNull(action, "action");
        return new UiCommand<>(condition, unused -> action.run());
    }

    public ReadOnlyBooleanProperty canExecuteProperty() { return executable.getReadOnlyProperty(); }
    public ReadOnlyBooleanProperty runningProperty() { return running.getReadOnlyProperty(); }
    public boolean canExecute() { return executable.get(); }
    public boolean isRunning() { return running.get(); }

    /** 在不可执行时返回 false；执行异常交给调用方处理，随后恢复运行状态。 */
    public boolean execute(T input) {
        if (!canExecute()) return false;
        running.set(true);
        try {
            // 运行状态的监听器可能同步关闭命令或改变条件，真正执行前再次检查。
            if (closed.get() || (condition != null && !condition.get())) return false;
            action.accept(input);
            return true;
        } finally {
            running.set(false);
        }
    }

    /** 关闭并与外部条件解绑；关闭后的命令不再执行。 */
    @Override public void close() {
        if (closed.get()) return;
        closed.set(true);
        executable.unbind();
        executable.set(false);
    }
}
