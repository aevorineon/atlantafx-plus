/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.scene.Node;
import org.jspecify.annotations.Nullable;

/**
 * {@link Sidebar} 以内的叶子导航器.
 *
 * <p> 代表可选择的导航目的地或动作触发点。可直接添加
 * 到边栏,或在 {@link SidebarGroup} 内组合。
 *
 * @param <T> 导航器所持有的价值有效载荷类型
 * @see SidebarGroup
 * @see Sidebar
 */
public final class SidebarNav<T extends @Nullable Object> extends SidebarItem<T> {

    /**
     * 以文字构造 {@code SidebarNav}.
     *
     * @param text 显示标签
     */
    public SidebarNav(@Nullable String text) {
        this(text, null, null);
    }

    /**
     * 构造有文字和图形的 {@code SidebarNav}.
     *
     * @param text    显示标签
     * @param graphic 图形节点
     */
    public SidebarNav(@Nullable String text,
                      @Nullable Node graphic) {
        this(text, graphic, null);
    }

    /**
     * 构造有文本、图形和附属节点的 {@code SidebarNav}.
     *
     * @param text      显示标签
     * @param graphic   图形节点
     * @param accessory 在末端显示的附加节点
     */
    public SidebarNav(@Nullable String text,
                      @Nullable Node graphic,
                      @Nullable Node accessory) {
        super(text, graphic, accessory);
    }
}
