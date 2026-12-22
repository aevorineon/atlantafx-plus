/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.mvvm;

import java.util.Objects;
import javafx.beans.property.Property;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;

/**
 * 页面状态与行为的基类，不持有窗口或控件。
 * 构造时注入业务模型/服务，状态用 JavaFX 属性公开给 View。
 * 由宿主在同一 UI 线程上调用生命周期方法。
 */
public abstract class ViewModel implements AutoCloseable {
    private final Subscriptions lifetime = new Subscriptions();
    private Subscriptions activation;
    private boolean closed;
    private boolean mounted;
    private boolean transitioning;

    /**
     * 首次挂载页面；与原脚手架的 mount 模型一致，至多成功初始化一次。
     * 普通宿主可只调用 activate()，它会先完成首次挂载。
     */
    public final void mount() {
        requireOpen();
        if (mounted) return;
        beginTransition();
        mounted = true;
        try {
            onMounted();
        } catch (RuntimeException | Error ex) {
            transitioning = false;
            try { close(); }
            catch (RuntimeException | Error cleanup) { if (ex != cleanup) ex.addSuppressed(cleanup); }
            throw ex;
        } finally {
            transitioning = false;
        }
    }

    /** 页面是否为当前选中页。尚未装载或离开页面均返回 false。 */
    public final boolean isActive() { return activation != null; }

    /** 页签已移除或窗口关闭后不可再次启用；重新打开应创建新 ViewModel。 */
    public final boolean isClosed() { return closed; }

    /** 保存整个页面生命周期的属性监听器、解绑回调或任务取消操作。 */
    protected final Subscriptions subscriptions() { return lifetime; }

    /** 仅在当前页可见时存在的订阅；离开页面即清理，不等到关闭页签。 */
    protected final Subscriptions activeSubscriptions() {
        if (activation == null) throw new IllegalStateException("页面未激活");
        return activation;
    }

    /** 像原版脚手架一样，在关闭页面时自动移除监听器。 */
    protected final <T> void listen(ObservableValue<T> source, ChangeListener<? super T> listener) {
        if (!closed) lifetime.listen(source, listener);
    }

    /** 建立单向绑定，在 ViewModel 关闭时自动解除。 */
    protected final <T> void bind(Property<T> target, ObservableValue<? extends T> source) {
        if (closed) return;
        target.bind(source);
        cleanup(target::unbind);
    }

    /** 建立双向绑定，在 ViewModel 关闭时自动解除。 */
    protected final <T> void bindBoth(Property<T> left, Property<T> right) {
        if (closed) return;
        left.bindBidirectional(right);
        cleanup(() -> left.unbindBidirectional(right));
    }

    /** 关闭时释放指定资源；若已关闭，马上释放资源。 */
    protected final <T extends AutoCloseable> T own(T child) {
        Objects.requireNonNull(child, "child");
        cleanup(() -> {
            try { child.close(); }
            catch (RuntimeException ex) { throw ex; }
            catch (Exception ex) { throw new IllegalStateException("释放托管资源失败", ex); }
        });
        return child;
    }

    /** 注册页签拥有的清理动作。 */
    protected final void cleanup(Runnable removal) {
        Objects.requireNonNull(removal, "removal");
        if (closed) removal.run();
        else lifetime.add(removal);
    }

    /** 选中页面时调用；已激活时不重复调用子类。 */
    public final void activate() {
        mount();
        requireOpen();
        if (activation != null) return;
        beginTransition();
        var scope = new Subscriptions();
        activation = scope;
        try {
            onActivate();
        } catch (RuntimeException | Error ex) {
            activation = null;
            try { scope.close(); }
            catch (RuntimeException | Error cleanup) { if (ex != cleanup) ex.addSuppressed(cleanup); }
            throw ex;
        } finally {
            transitioning = false;
        }
    }

    /** 切走页面时调用，已离开（或已关闭）时无操作。 */
    public final void deactivate() {
        if (activation == null) return;
        beginTransition();
        try (var scope = activation) {
            activation = null;
            onDeactivate();
        } finally {
            transitioning = false;
        }
    }

    /** 刷新当前数据；启动和页签切换是否自动刷新由宿主决定。 */
    public final void refresh() {
        requireOpen();
        onRefresh();
    }

    /**
     * 销毁页签；先离开页面，再释放页面级资源。
     * 即使某个生命周期钩子出错，也会尽量完成其余清理。
     */
    @Override public final void close() {
        if (closed) return;
        if (transitioning) throw new IllegalStateException("不允许从生命周期钩子销毁页面");
        Throwable failure = null;
        try {
            deactivate();
        } catch (RuntimeException | Error ex) {
            failure = ex;
        }
        closed = true;
        try (var scope = lifetime) {
            onClose();
        } catch (RuntimeException | Error ex) {
            if (failure == null) failure = ex;
            else if (failure != ex) failure.addSuppressed(ex);
        }
        Subscriptions.rethrow(failure);
    }

    protected void onMounted() { }
    protected void onActivate() { }
    protected void onDeactivate() { }
    protected void onRefresh() { }
    protected void onClose() { }

    /** 兼容只提供刷新回调的旧页面；新页面优先直接定义 ViewModel。 */
    public static ViewModel forRefresh(Runnable refresh) {
        Objects.requireNonNull(refresh, "refresh");
        return new ViewModel() {
            @Override protected void onRefresh() { refresh.run(); }
        };
    }

    private void requireOpen() {
        if (closed) throw new IllegalStateException("页面已关闭");
    }

    private void beginTransition() {
        if (transitioning) throw new IllegalStateException("不允许嵌套页面生命周期切换");
        transitioning = true;
    }
}
