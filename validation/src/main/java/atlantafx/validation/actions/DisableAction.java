/* SPDX-License-Identifier: MIT */

package atlantafx.validation.actions;

import javafx.beans.property.BooleanProperty;
import javafx.scene.Node;
import atlantafx.validation.Descriptor;
import atlantafx.validation.Failure;

import java.util.Arrays;
import java.util.List;

/**
 * 管理属性或节点的残缺状态的动作。
 *
 * <p>此动作将目标布尔属性设定为{@code true}当验证失败时
 * ,并在清除后恢复为 {@code false}。如果设置了 {@code inverted} 旗帜
 * 至 {@code true},行为被倒置。
 *
 * @param properties 要管理的布尔属性
 * @param inverted   是否将禁用行为反转
 */
public record DisableAction(List<BooleanProperty> properties, boolean inverted) implements Action {

    public DisableAction {
        properties = List.copyOf(properties);
    }

    /**
     * 为默认的指定属性构造 {@code DisableAction}
     * (无倒入)行为.
     *
     * @param properties 要管理的布尔属性
     */
    public DisableAction(List<BooleanProperty> properties) {
        this(properties, false);
    }

    /**
     * 为默认的指定属性构造 {@code DisableAction}
     * (无倒入)行为.
     *
     * @param properties 要管理的布尔属性
     */
    public DisableAction(BooleanProperty... properties) {
        this(List.of(properties), false);
    }

    /**
     * 为指定属性构造一个 {@code DisableAction},并明确
     * 倒置设置。
     *
     * @param properties 要管理的布尔属性
     * @param inverted   是否将禁用行为反转
     */
    public DisableAction(boolean inverted, BooleanProperty... properties) {
        this(List.of(properties), inverted);
    }

    /**
     * Constructs a {@code DisableAction} targeting the {@link Node#disableProperty()}
     * 的节点。
     *
     * @param nodes 要管理的目标节点
     */
    public DisableAction(Node... nodes) {
        this(Arrays.stream(nodes).map(Node::disableProperty).toList(), false);
    }

    @Override
    public void apply(Failure failure) {
        for (var property : properties) {
            property.set(!inverted());
        }
    }

    @Override
    public void clear(Descriptor descriptor) {
        for (var property : properties) {
            property.set(inverted());
        }
    }
}