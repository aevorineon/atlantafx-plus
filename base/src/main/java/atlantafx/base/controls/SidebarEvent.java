/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.event.Event;
import javafx.event.EventType;
import org.jspecify.annotations.Nullable;

/**
 * An {@link Event} representing user interactions with elements inside a {@link Sidebar},
 * 如单击导航项目、页眉或页脚.
 *
 * @param <T> 侧边栏内物品所持有的价值有效载荷类型
 * @see Sidebar
 * @see SidebarItem
 */
public class SidebarEvent<T extends @Nullable Object> extends Event {

    /**
     * 所有{@code SidebarEvent}型的常见超型.
     */
    public static final EventType<SidebarEvent<?>> ANY = new EventType<>(
        Event.ANY, "SIDEBAR_ANY"
    );

    /**
     * 当用户点击侧边栏内的项目时, 事件类型已交付.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final EventType<SidebarEvent<?>> ITEM_CLICK = new EventType<>(
        (EventType) ANY, "SIDEBAR_ITEM_CLICK"
    );

    private final SidebarItem<T> item;

    /**
     * 以指定的事件类型构建一个新的 {@code SidebarEvent}并单击项目.
     *
     * @param eventType 事件类型
     * @param item      与此事件相關的侧边栏项目
     */
    public SidebarEvent(EventType<? extends SidebarEvent<?>> eventType,
                        SidebarItem<T> item) {
        super(eventType);
        this.item = item;
    }

    /**
     * Returns the {@link SidebarItem} that was targeted by this event.
     *
     * @return 边栏项目
     */
    public SidebarItem<T> getItem() {
        return item;
    }

    /**
     * 帮助将{@link #ITEM_CLICK}投放到类型安全 {@link EventType}实例.
     *
     * @param <T> 条目的负载类型
     * @return 项目点击时的 类型安全事件类型
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> EventType<SidebarEvent<T>> itemClick() {
        return (EventType) ITEM_CLICK;
    }
}