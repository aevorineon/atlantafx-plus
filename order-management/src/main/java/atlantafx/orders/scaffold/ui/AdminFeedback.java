/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.ui;

import io.github.aevorineon.atlantafxpuls.controls.MessageBox;
import io.github.aevorineon.atlantafxpuls.controls.Popconfirm;
import io.github.aevorineon.atlantafxpuls.controls.PulsLoading;
import io.github.aevorineon.atlantafxpuls.controls.PulsMessageToast;
import io.github.aevorineon.atlantafxpuls.controls.PulsNotification;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/** 所有反馈都使用明确传入的宿主。调用须在 FX 线程上，业务步骤仍由调用方决定。 */
public final class AdminFeedback {
    private static final Object ACTIVE_LOAD = new Object();

    private AdminFeedback() { }

    public static PulsMessageToast.Handle message(Node scope, String text, PulsMessageToast.Tone tone) {
        return message(scope, text, tone, PulsMessageToast.Position.TOP_CENTER, Duration.seconds(3));
    }

    public static PulsMessageToast.Handle message(Node scope, String text, PulsMessageToast.Tone tone,
                                                   PulsMessageToast.Position position, Duration duration) {
        var scene = FxScope.requireAttached(scope);
        if (scene.getWindow() == null || !scene.getWindow().isShowing()) {
            throw new IllegalArgumentException("轻提示需要已显示的窗口。");
        }
        return PulsMessageToast.show(scope, text, tone, position, duration);
    }

    /** 初始化时可对未挂载的 StackPane 使用；显示通知时必须已挂载。 */
    public static PulsNotification installNotifications(StackPane host) {
        FxScope.requireThread();
        return PulsNotification.install(host);
    }

    public static PulsNotification.Handle notify(StackPane host, String title, String message,
                                                  PulsNotification.Tone tone) {
        return notify(host, new PulsNotification.Options(title, message, tone,
            PulsNotification.Position.TOP_RIGHT, Duration.millis(4500)));
    }

    public static PulsNotification.Handle notify(StackPane host, PulsNotification.Options options) {
        FxScope.requireAttached(host);
        return installNotifications(host).show(options);
    }

    public static MessageBox.Session confirm(Pane host, String title, String message) {
        return confirm(host, title, message, _ -> { });
    }

    /** 默认外部点击不关闭，Esc/关闭按钮不会误触确认。通过 Session.result() 区分各类动作。 */
    public static MessageBox.Session confirm(Pane host, String title, String message,
                                              Consumer<MessageBox.Options> configure) {
        FxScope.requireAttached(host);
        Objects.requireNonNull(configure, "configure");
        return MessageBox.confirm(host, message, title, options -> {
            options.type(MessageBox.Tone.WARNING)
                .closeOnClickModal(false)
                .distinguishCancelAndClose(true);
            configure.accept(options);
        });
    }

    public static MessageBox.Session alert(Pane host, String title, String message, MessageBox.Tone tone) {
        FxScope.requireAttached(host);
        return MessageBox.alert(host, message, title, options -> options.type(tone));
    }

    /** 为明确锚点显示气泡；若锚点尚未显示，返回原组件，调用方可检查 isShowing()。 */
    public static Popconfirm popconfirm(Node anchor, String question, Consumer<Popconfirm> configure) {
        FxScope.requireThread();
        Objects.requireNonNull(anchor, "anchor");
        var popup = new Popconfirm(question);
        Objects.requireNonNull(configure, "configure").accept(popup);
        popup.show(anchor);
        return popup;
    }

    /**
     * 将一个已有的异步操作绑定到宿主的加载遮罩，成功、失败和取消都收起遮罩。
     * supplier 在 FX 线程调用，应立即返回 CompletionStage；耗时工作不应放在 supplier 本体。
     * 每个宿主最多一项 trackLoading 操作。同一宿主不要混用手动 PulsLoading。
     * 宿主脱离 Scene 时 PLUS 会清理遮罩；业务操作不会因此自动取消。
     */
    public static <T> CompletionStage<T> trackLoading(StackPane host, String text,
                                                      Supplier<? extends CompletionStage<T>> supplier) {
        return trackLoading(host, PulsLoading.Options.defaults(text), supplier);
    }

    public static <T> CompletionStage<T> trackLoading(StackPane host, PulsLoading.Options options,
                                                      Supplier<? extends CompletionStage<T>> supplier) {
        FxScope.requireAttached(host);
        Objects.requireNonNull(supplier, "supplier");
        if (host.getProperties().containsKey(ACTIVE_LOAD)) {
            return CompletableFuture.<T>failedFuture(new IllegalStateException("此宿主仍有加载操作。")).minimalCompletionStage();
        }
        var overlay = PulsLoading.show(host, Objects.requireNonNull(options, "options"));
        host.getProperties().put(ACTIVE_LOAD, overlay);
        var result = new CompletableFuture<T>();
        try {
            Objects.requireNonNull(supplier.get(), "加载操作须返回 CompletionStage。")
                .whenComplete((value, error) -> FxScope.onFx(() -> finish(host, overlay, result, value, error)));
        } catch (RuntimeException error) {
            finish(host, overlay, result, null, error);
        } catch (Error error) {
            finish(host, overlay, result, null, error);
            throw error;
        }
        return result.minimalCompletionStage();
    }

    private static <T> void finish(StackPane host, PulsLoading overlay, CompletableFuture<T> result,
                                   T value, Throwable error) {
        if (!host.getProperties().remove(ACTIVE_LOAD, overlay)) return;
        try {
            overlay.close();
        } catch (RuntimeException cleanup) {
            if (error == null) error = cleanup;
            else if (cleanup != error) error.addSuppressed(cleanup);
        }
        if (error == null) result.complete(value);
        else result.completeExceptionally(error);
    }
}
