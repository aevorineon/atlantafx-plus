/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import java.util.Objects;
import java.util.function.BiConsumer;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import org.jspecify.annotations.Nullable;

/**
 * An internal convenience class for implementing slot-based approach.
 *
 * <p>It is intended to be used for controls that allow custom user nodes
 * to be placed inside their skins. his class automatically adds or removes
 * an updated <code>ObservableValue<? extends Node></code> value to/from the
 * given container and also maintains the <code>:filled</code> pseudo-class
 * state to indicate whether the corresponding slot is empty or not.
 */
final class SlotListener implements ChangeListener<Node> {

    private static final PseudoClass FILLED = PseudoClass.getPseudoClass("filled");

    private final Pane slot;
    private final @Nullable BiConsumer<@Nullable Node, Boolean> onContentUpdate;

    /**
     * 创建新监听器并将其绑入指定的容器.
     *
     * @param slot 用户指定节点的容器。
     */
    public SlotListener(Pane slot) {
        this(slot, null);
    }

    /**
     * 创建新监听器并将其绑入指定的容器.
     * 此外,它还登记了将予通知的自定义召回处理器
     * 更改了容器内容。
     *
     * @param slot            用户指定节点的容器。
     * @param onContentUpdate 调用处理器待通知
     *                        更改容器内容。
     */
    public SlotListener(Node slot, @Nullable BiConsumer<Node, Boolean> onContentUpdate) {
        Objects.requireNonNull(slot, "Slot cannot be null.");

        this.onContentUpdate = onContentUpdate;

        if (slot instanceof Pane pane) {
            this.slot = pane;
        } else {
            throw new IllegalArgumentException("Invalid slot type. Pane is required.");
        }
    }

    @Override
    public void changed(ObservableValue<? extends Node> obs, @Nullable Node old, @Nullable Node val) {
        if (val != null) {
            slot.getChildren().setAll(val);
        } else {
            slot.getChildren().clear();
        }
        slot.setVisible(val != null);
        slot.setManaged(val != null);
        slot.pseudoClassStateChanged(FILLED, val != null);

        if (onContentUpdate != null) {
            onContentUpdate.accept(val, val != null);
        }
    }
}
