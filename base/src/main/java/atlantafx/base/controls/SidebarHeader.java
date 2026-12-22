/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.scene.Node;
import org.jspecify.annotations.Nullable;

/**
 * 被钉在 {@link Sidebar} 头部区域上的专业物品。
 *
 * <p> 用于品牌,标志显示,或应用程序标题标题标题的打字.
 *
 * @param <T> 值负载的类型
 * @see Sidebar#headerProperty()
 */
public final class SidebarHeader<T extends @Nullable Object> extends SidebarItem<T> {

    /**
     * 构造有文字和图形的 {@code SidebarHeader}.
     *
     * @param text    标题文本
     * @param graphic 图形节点
     */
    public SidebarHeader(@Nullable String text,
                         @Nullable Node graphic) {
        super(text, graphic, null);
    }

    /**
     * 构造有文本、图形和附属节点的 {@code SidebarHeader}.
     *
     * @param text      标题文本
     * @param graphic   图形节点
     * @param accessory 在末端显示的附加节点
     */
    public SidebarHeader(@Nullable String text,
                         @Nullable Node graphic,
                         @Nullable Node accessory) {
        super(text, graphic, accessory);
    }
}