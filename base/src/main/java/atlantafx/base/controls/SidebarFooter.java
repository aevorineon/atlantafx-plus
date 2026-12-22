/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.scene.Node;
import org.jspecify.annotations.Nullable;

/**
 * 被钉在 {@link Sidebar} 下脚部区域上的专门物品.
 *
 * @param <T> 值负载的类型
 * @see Sidebar#footerProperty()
 */
public final class SidebarFooter<T extends @Nullable Object> extends SidebarItem<T> {

    /**
     * 构造有文字和图形的 {@code SidebarFooter}.
     *
     * @param text    显示文本
     * @param graphic 图形节点
     */
    public SidebarFooter(@Nullable String text,
                         @Nullable Node graphic) {
        super(text, graphic, null);
    }

    /**
     * 构造有文本、图形和附属节点的 {@code SidebarFooter}.
     *
     * @param text      显示文本
     * @param graphic   图形节点
     * @param accessory 在末端显示的附加节点
     */
    public SidebarFooter(@Nullable String text,
                         @Nullable Node graphic,
                         @Nullable Node accessory) {
        super(text, graphic, accessory);
    }
}