/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.event.Event;
import javafx.event.EventType;
import org.jspecify.annotations.Nullable;

/**
 * An {@link Event} that represents state changes occurring within a {@link SidebarItem},
 * 例如修改其文本、图形或附属节点.
 *
 * <p> 这些事件是由个人{@link SidebarItem} 事件引发的,以通知皮肤
 * 执行或应用程序的听器,显示项目的视觉属性已经改变
 * ,并需要布局或渲染更新。
 *
 * @param <T> 相关侧边栏项目所持有的价值有效载荷类型
 * @see SidebarItem
 */
public class SidebarItemEvent<T extends @Nullable Object> extends Event {

    /**
     * 所有{@code SidebarItemEvent}型的常见超型.
     */
    public static final EventType<SidebarItemEvent<?>> ANY = new EventType<>(
        Event.ANY, "SIDEBAR_ITEM_ANY"
    );

    /**
     * 当一个{@link SidebarItem}的任何视觉或结构属性发生变化时,事件类型被触发.
     * 用作像 {@link #TEXT_CHANGED} 这样的特定属性更改事件的母事件类型
     * and {@link #GRAPHIC_CHANGED}.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final EventType<SidebarItemEvent<?>> ITEM_CHANGED = new EventType<>(
        (EventType) ANY, "SIDEBAR_ITEM_CHANGED"
    );

    /**
     * 当 {@link SidebarItem} 的文本属性被修改时触发的事件类型.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final EventType<SidebarItemEvent<?>> TEXT_CHANGED = new EventType<>(
        (EventType) ITEM_CHANGED, "SIDEBAR_ITEM_TEXT_CHANGED"
    );

    /**
     * 当一个 {@link SidebarItem} 的图形或附属节点时触发的事件类型
     * 已修改.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final EventType<SidebarItemEvent<?>> GRAPHIC_CHANGED = new EventType<>(
        (EventType) ITEM_CHANGED, "SIDEBAR_ITEM_GRAPHIC_CHANGED"
    );

    private final SidebarItem<T> item;

    /**
     * 以指定的事件类型和源项构造一个新的 {@code SidebarItemEvent}.
     *
     * @param eventType 特定事件类型
     * @param item      与此事件相關的侧边栏项目
     */
    public SidebarItemEvent(EventType<? extends SidebarItemEvent<?>> eventType,
                            SidebarItem<T> item) {
        super(eventType);
        this.item = item;
    }

    /**
     * 返回与此事件相关的 {@link SidebarItem}.
     *
     * @return 事件发生时的项目
     */
    public SidebarItem<T> getItem() {
        return item;
    }

    /**
     * 帮助将{@link #ITEM_CHANGED}投放到类型安全 {@link EventType}实例.
     *
     * @param <T> 条目的负载类型
     * @return 一般项目更改的 类型安全事件类型
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> EventType<SidebarItemEvent<T>> itemChanged() {
        return (EventType) ITEM_CHANGED;
    }

    /**
     * 帮助将{@link #TEXT_CHANGED}投放到类型安全 {@link EventType}实例.
     *
     * @param <T> 条目的负载类型
     * @return 用于文本更改的 类型安全事件类型
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> EventType<SidebarItemEvent<T>> textChanged() {
        return (EventType) TEXT_CHANGED;
    }

    /**
     * 帮助将{@link #GRAPHIC_CHANGED}投放到类型安全 {@link EventType}实例.
     *
     * @param <T> 条目的负载类型
     * @return 用于图形或辅助修改的类型安全事件类型
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> EventType<SidebarItemEvent<T>> graphicChanged() {
        return (EventType) GRAPHIC_CHANGED;
    }
}