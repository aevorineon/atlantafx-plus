/* SPDX-License-Identifier: MIT */

package atlantafx.validation.actions;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import atlantafx.validation.Descriptor;
import atlantafx.validation.Failure;

import java.util.List;

/**
 * 一个在目标节点上切换出伪类的动作.
 *
 * <p>This action enables the pseudo-class when validation fails and disables it when
 * the failure is cleared. If {@code inverted} is set to {@code true}, the behavior is reversed.
 *
 * @param pseudoClass 要切换的伪类
 * @param nodes       要管理的目标节点
 * @param inverted    是否反转伪类行为
 */
public record PseudoClassAction(PseudoClass pseudoClass, List<Node> nodes, boolean inverted) implements Action {

    public PseudoClassAction {
        nodes = List.copyOf(nodes);
    }

    /**
     * 为默认的指定节点构造 {@code PseudoClassAction}
     * (无倒入)行为.
     *
     * @param pseudoClass 要切换的伪类
     * @param nodes       要管理的目标节点
     */
    public PseudoClassAction(PseudoClass pseudoClass, List<Node> nodes) {
        this(pseudoClass, nodes, false);
    }

    /**
     * 为默认的指定节点构造 {@code PseudoClassAction}
     * (无倒入)行为.
     *
     * @param pseudoClass 要切换的伪类
     * @param nodes       要管理的目标节点
     */
    public PseudoClassAction(PseudoClass pseudoClass, Node... nodes) {
        this(pseudoClass, List.of(nodes), false);
    }

    /**
     * 为指定节点构造一个 {@code PseudoClassAction},并带有明确的
     * 倒置设置。
     *
     * @param pseudoClass 要切换的伪类
     * @param nodes       要管理的目标节点
     * @param inverted    是否反转伪类行为
     */
    public PseudoClassAction(PseudoClass pseudoClass, boolean inverted, Node... nodes) {
        this(pseudoClass, List.of(nodes), inverted);
    }

    @Override
    public void apply(Failure failure) {
        if (inverted()) {
            Action.disablePseudoClass(pseudoClass(), nodes());
        } else {
            Action.enablePseudoClass(pseudoClass(), nodes());
        }
    }

    @Override
    public void clear(Descriptor descriptor) {
        if (inverted()) {
            Action.enablePseudoClass(pseudoClass(), nodes());
        } else {
            Action.disablePseudoClass(pseudoClass(), nodes());
        }
    }
}