package atlantafx.base.util;

import javafx.application.Platform;
import javafx.scene.Node;
import org.jspecify.annotations.Nullable;

/**
 * 允许一个组件指定一个应该接收键盘焦点的主节点.
 */
public interface Focusable {

    /**
     * 返回应该被聚焦的节点.
     *
     * @return 如果当前该组件没有焦点目标,则{@code null}
     */
    @Nullable
    Node getFocusTarget();

    /**
     * 试图将键盘焦点移到 {@link #getFocusTarget()}.
     *
     * @see #focus(Node, int)
     */
    default void focus(int attempts) {
        focus(getFocusTarget(), attempts);
    }

    /**
     * 尝试将键盘焦点移到给定节点上。
     *
     * <p>每次尝试都通过 {@link Platform#runLater} 推迟到下一个 JavaFX 脉冲,
     * 因此这种方法可以安全地从任何线程调用。一旦目标被调用,就停止调用。
     * 节点报告{@link Node#isFocused()},或{@code attempts}已用完一次,
     * 哪个先来.
     *
     * @param node     重点目标
     * @param attempts 最多发出重点请求的数量
     */
    static void focus(@Nullable Node node, int attempts) {
        if (node == null || attempts <= 0) {
            return;
        }

        Platform.runLater(() -> {
            if (!node.isFocused()) {
                node.requestFocus();
                focus(node, attempts - 1);
            }
        });
    }
}