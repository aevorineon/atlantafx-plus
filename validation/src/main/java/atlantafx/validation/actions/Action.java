/* SPDX-License-Identifier: MIT */

package atlantafx.validation.actions;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import atlantafx.validation.Descriptor;
import atlantafx.validation.Failure;

import java.util.ArrayList;
import java.util.List;

/**
 * 响应验证状态的变化.
 *
 * <p>当验证失败时, 动作处理一个 {@link Failure},当失败时清理
 *。执行可以更新 UI 组件,也可以触发背景逻辑,如日志。
 */
public interface Action {

    /**
     * 毫无作用的行动。
     */
    Action EMPTY = new Action() {
        @Override
        public void apply(Failure failure) { }

        @Override
        public void clear(Descriptor descriptor) { }
    };

    /**
     * 应用验证失败.
     *
     * @param failure 处理失败的细节
     */
    void apply(Failure failure);

    /**
     * 清除先前应用的失败。
     *
     * @param descriptor 描述符,表示产生验证结果的规则或规则集
     */
    void clear(Descriptor descriptor);

    //*************************************************************************

    /**
     * 将多个动作组合为一个动作.
     *
     * <p> 返回的行动按顺序执行所有提供的行动。
     * 嵌入式复合活性被平整.
     *
     * @param actions 结合的行动
     * @return 执行所有指定行动的单一行动,或{@link #EMPTY}如果没有积极行动,则
     */
    static Action combine(Action... actions) {
        if (actions.length == 0) {
            return EMPTY;
        }
        if (actions.length == 1) {
            return actions[0];
        }

        var result = new ArrayList<Action>(actions.length);
        for (var action : actions) {
            if (action == EMPTY) {
                continue;
            }
            if (action instanceof CompositeAction composite) {
                result.addAll(composite.unwrap());
            } else {
                result.add(action);
            }
        }

        if (result.isEmpty()) {
            return EMPTY;
        }
        if (result.size() == 1) {
            return result.getFirst();
        }

        record CompositeActionImpl(List<Action> unwrap) implements CompositeAction {

            @Override
            public void apply(Failure failure) {
                for (var action : unwrap()) {
                    action.apply(failure);
                }
            }

            @Override
            public void clear(Descriptor descriptor) {
                for (var action : unwrap()) {
                    action.clear(descriptor);
                }
            }
        }

        return new CompositeActionImpl(List.copyOf(result));
    }

    /**
     * 在目标节点上添加样式类。
     *
     * @param styleClass 样式类名称
     * @param nodes      要更新的节点
     */
    static void addStylesClass(String styleClass, Node... nodes) {
        for (var node : nodes) {
            if (node.getStyleClass().contains(styleClass)) {
                continue;
            }
            node.getStyleClass().add(styleClass);
        }
    }

    /**
     * 在目标节点上添加样式类。
     *
     * @param styleClass 样式类名称
     * @param nodes      要更新的节点
     */
    static void addStylesClass(String styleClass, List<Node> nodes) {
        for (var node : nodes) {
            if (node.getStyleClass().contains(styleClass)) {
                continue;
            }
            node.getStyleClass().add(styleClass);
        }
    }

    /**
     * 从目标节点中删除样式类。
     *
     * @param styleClass 样式类名称
     * @param nodes      要更新的节点
     */
    static void removeStylesClass(String styleClass, Node... nodes) {
        for (var node : nodes) {
            node.getStyleClass().remove(styleClass);
        }
    }

    /**
     * 从目标节点中删除样式类。
     *
     * @param styleClass 样式类名称
     * @param nodes      要更新的节点
     */
    static void removeStylesClass(String styleClass, List<Node> nodes) {
        for (var node : nodes) {
            node.getStyleClass().remove(styleClass);
        }
    }

    /**
     * 启用目标节点的伪类。
     *
     * @param pseudoClass 要打开的伪类
     * @param nodes       要更新的节点
     */
    static void enablePseudoClass(PseudoClass pseudoClass, Node... nodes) {
        for (var node : nodes) {
            node.pseudoClassStateChanged(pseudoClass, true);
        }
    }

    /**
     * 启用目标节点的伪类。
     *
     * @param pseudoClass 要打开的伪类
     * @param nodes       要更新的节点
     */
    static void enablePseudoClass(PseudoClass pseudoClass, List<Node> nodes) {
        for (var node : nodes) {
            node.pseudoClassStateChanged(pseudoClass, true);
        }
    }

    /**
     * 禁用目标节点的伪类。
     *
     * @param pseudoClass 要关闭的伪类
     * @param nodes       要更新的节点
     */
    static void disablePseudoClass(PseudoClass pseudoClass, Node... nodes) {
        for (var node : nodes) {
            node.pseudoClassStateChanged(pseudoClass, false);
        }
    }

    /**
     * 禁用目标节点的伪类。
     *
     * @param pseudoClass 要关闭的伪类
     * @param nodes       要更新的节点
     */
    static void disablePseudoClass(PseudoClass pseudoClass, List<Node> nodes) {
        for (var node : nodes) {
            node.pseudoClassStateChanged(pseudoClass, false);
        }
    }
}
