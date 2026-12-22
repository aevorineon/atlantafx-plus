/* SPDX-License-Identifier: MIT */

package atlantafx.validation.actions;

import javafx.scene.Node;
import atlantafx.validation.Descriptor;
import atlantafx.validation.Failure;

import java.util.List;

/**
 * 一个管理目标节点能见度的动作.
 *
 * <p>此动作会隐藏节点,从布局计算中删除它们
 * ({@code visible = false},{@code managed = false}]当审定失败时,
 * ,并在清除后恢复。如果{@code inverted}被设定为{@code true},
 * 行为是逆向的。
 *
 * @param nodes    要管理的目标节点
 * @param inverted 是否要反转可见度行为
 */
public record VisibleAction(List<Node> nodes, boolean inverted) implements Action {

    public VisibleAction {
        nodes = List.copyOf(nodes);
    }

    /**
     * 为默认的指定节点构造 {@code VisibleAction}
     * (无倒入)行为.
     *
     * @param nodes 要管理的目标节点
     */
    public VisibleAction(List<Node> nodes) {
        this(nodes, false);
    }

    /**
     * 为默认的指定节点构造 {@code VisibleAction}
     * (无倒入)行为.
     *
     * @param nodes 要管理的目标节点
     */
    public VisibleAction(Node... nodes) {
        this(List.of(nodes), false);
    }

    /**
     * 为指定的节点构造一个{@code VisibleAction},并设置明确的倒置设置。
     *
     * @param nodes    要管理的目标节点
     * @param inverted 是否要反转可见度行为
     */
    public VisibleAction(boolean inverted, Node... nodes) {
        this(List.of(nodes), inverted);
    }

    @Override
    public void apply(Failure failure) {
        setNodesState(inverted());
    }

    @Override
    public void clear(Descriptor descriptor) {
        setNodesState(!inverted());
    }

    private void setNodesState(boolean visible) {
        for (var node : nodes) {
            node.setVisible(visible);
            node.setManaged(visible);
        }
    }
}