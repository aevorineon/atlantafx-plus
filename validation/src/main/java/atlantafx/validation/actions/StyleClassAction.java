/* SPDX-License-Identifier: MIT */

package atlantafx.validation.actions;

import javafx.scene.Node;
import atlantafx.validation.Descriptor;
import atlantafx.validation.Failure;

import java.util.List;

/**
 * 一个在目标节点上管理样式类的动作.
 *
 * <p>此动作在验证失败时会添加样式类,在清除时会删除.
 * 如果{@code inverted}被设定为{@code true},则行为被倒置.
 *
 * @param styleClass 样式类名称
 * @param nodes      要管理的目标节点
 * @param inverted   是否要倒置样式类管理行为
 */
public record StyleClassAction(String styleClass, List<Node> nodes, boolean inverted) implements Action {

    public StyleClassAction {
        nodes = List.copyOf(nodes);
    }

    /**
     * 为默认的指定节点构造 {@code StyleClassAction}
     * (无倒入)行为.
     *
     * @param styleClass 样式类名称
     * @param nodes      要管理的目标节点
     */
    public StyleClassAction(String styleClass, List<Node> nodes) {
        this(styleClass, nodes, false);
    }

    /**
     * 为默认的指定节点构造 {@code StyleClassAction}
     * (无倒入)行为.
     *
     * @param styleClass 样式类名称
     * @param nodes      要管理的目标节点
     */
    public StyleClassAction(String styleClass, Node... nodes) {
        this(styleClass, List.of(nodes), false);
    }

    /**
     * 为指定节点构造一个 {@code StyleClassAction},并带有明确的
     * 倒置设置。
     *
     * @param styleClass 样式类名称
     * @param nodes      要管理的目标节点
     * @param inverted   是否要倒置样式类管理行为
     */
    public StyleClassAction(String styleClass, boolean inverted, Node... nodes) {
        this(styleClass, List.of(nodes), inverted);
    }

    @Override
    public void apply(Failure failure) {
        if (inverted()) {
            Action.removeStylesClass(styleClass(), nodes());
        } else {
            Action.addStylesClass(styleClass(), nodes());
        }
    }

    @Override
    public void clear(Descriptor descriptor) {
        if (inverted()) {
            Action.addStylesClass(styleClass(), nodes());
        } else {
            Action.removeStylesClass(styleClass(), nodes());
        }
    }
}