/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.access;

import java.util.Objects;
import javafx.scene.Node;

/** 授权呈现快捷调用。不写禁用状态，也不代替应用操作入口处的校验。 */
public final class PermissionView {
    private PermissionView() {}

    /**
     * 权限撤销时移除显示、布局占位和 Tab 焦点。绑定后由此工具管理相关属性，
     * 若还需判断数据是否可编辑，可另行绑定 disableProperty。
     */
    public static void showWhen(Node node, AccessSession session, Capability capability) {
        Objects.requireNonNull(node, "节点不能为空");
        Objects.requireNonNull(session, "会话不能为空");
        if (node.visibleProperty().isBound() || node.managedProperty().isBound()
                || node.focusTraversableProperty().isBound()) {
            throw new IllegalArgumentException("节点显隐、布局与焦点属性不能已被占用");
        }
        boolean wasTraversable = node.isFocusTraversable();
        node.visibleProperty().bind(session.allowedBinding(capability));
        node.managedProperty().bind(node.visibleProperty());
        if (wasTraversable) node.focusTraversableProperty().bind(node.visibleProperty());
    }
}
