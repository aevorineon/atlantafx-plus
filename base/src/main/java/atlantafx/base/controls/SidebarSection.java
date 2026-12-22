/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.scene.Node;
import org.jspecify.annotations.Nullable;

/**
 * 一个不可选可视类标题,用于在 {@link Sidebar} 内组合相关项目.
 *
 * <p> 显示类别标题或分隔符,不触发选择状态.
 *
 * @param <T> 值负载的类型
 */
public final class SidebarSection<T extends @Nullable Object> extends SidebarItem<T> {

    /**
     * 构造带有文本标签的 {@code SidebarSection}.
     *
     * @param text 类别标题
     */
    public SidebarSection(@Nullable String text) {
        super(text);
    }

    /**
     * 构造有文本标签和附属节点的 {@code SidebarSection}.
     *
     * @param text      类别标题
     * @param accessory 在末端显示的附加节点
     */
    public SidebarSection(@Nullable String text,
                          @Nullable Node accessory) {
        super(text, null, accessory);
    }
}