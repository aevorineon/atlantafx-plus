/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import atlantafx.base.shim.event.EventHandlerManager;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.*;
import javafx.scene.Node;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * a 包含在 {@link Sidebar} 内的所有元素的基准类.
 *
 * @param <T> 侧边栏项目所持有的价值有效载荷类型
 * @see SidebarNav
 * @see SidebarGroup
 * @see SidebarSection
 * @see SidebarHeader
 * @see SidebarFooter
 */
public abstract sealed class SidebarItem<T extends @Nullable Object>
    implements EventTarget permits SidebarFooter, SidebarGroup, SidebarHeader, SidebarNav, SidebarSection {

    /**
     * 构造带有指定文本标题的 {@code SidebarItem}.
     *
     * @param text 条目的标题文本，或 {@code null}
     */
    public SidebarItem(@Nullable String text) {
        this(text, null, null);
    }

    /**
     * 构造有指定文本标题和图形的 {@code SidebarItem}.
     *
     * @param text    条目的标题文本，或 {@code null}
     * @param graphic 与文本并列显示的图形节点,或 {@code null}
     */
    public SidebarItem(@Nullable String text,
                       @Nullable Node graphic) {
        this(text, graphic, null);
    }

    /**
     * 构造有文本、图形和附属节点的 {@code SidebarItem}.
     *
     * @param text      条目的标题文本，或 {@code null}
     * @param graphic   图形节点,或 {@code null}
     * @param accessory 后导侧所显示的额外节点,或 {@code null}
     */
    public SidebarItem(@Nullable String text,
                       @Nullable Node graphic,
                       @Nullable Node accessory) {
        this.text.set(text);
        this.graphic.set(graphic);
        this.accessory.set(accessory);

        initPropertyListeners();
    }

    private void initPropertyListeners() {
        text.addListener((_, _, _) ->
            fireEvent(new SidebarItemEvent<>(SidebarItemEvent.textChanged(), this)));
        graphic.addListener((_, _, _) ->
            fireEvent(new SidebarItemEvent<>(SidebarItemEvent.graphicChanged(), this)));
        accessory.addListener((_, _, _) ->
            fireEvent(new SidebarItemEvent<>(SidebarItemEvent.graphicChanged(), this)));
    }

    // ~

    private final ObservableList<String> styleClass = FXCollections.observableArrayList("sidebar-cell");

    /**
     * Returns the list of CSS style classes associated with this item.
     *
     * @return CSS 样式类列表
     */
    public ObservableList<String> getStyleClass() {
        return styleClass;
    }

    // ~

    private final StringProperty text = new SimpleStringProperty(this, "text", "");

    /**
     * 项之标题文本属性.
     *
     * @return 文本属性
     */
    public StringProperty textProperty() {
        return text;
    }

    /**
     * 返回本项目的标题文本.
     *
     * @return 标题文本,或{@code null}
     */
    public @Nullable String getText() {
        return text.get();
    }

    /**
     * 设置本项目的标题文本.
     *
     * @param value 要设定的标题文本
     */
    public void setText(@Nullable String value) {
        text.set(value);
    }

    // ~

    private final ObjectProperty<@Nullable T> value = new SimpleObjectProperty<>(this, "value");

    /**
     * 与此项目相關的自定义值对象( 负载).
     *
     * @return 值属性
     * @see #getValue()
     * @see #setValue(Object)
     */
    public ObjectProperty<@Nullable T> valueProperty() {
        return value;
    }

    /**
     * 返回此项目所附带的有效载荷值.
     *
     * @return 项目值,或 {@code null}
     */
    public @Nullable T getValue() {
        return value.get();
    }

    /**
     * 设置此项目的自定义有效载荷值.
     *
     * @param value 与本项目关联的值
     */
    public void setValue(@Nullable T value) {
        this.value.set(value);
    }

    // ~

    private final ObjectProperty<@Nullable Node> graphic = new SimpleObjectProperty<>(this, "graphic");

    /**
     * 左边的图形节点属性.
     *
     * @return 图形属性
     * @see #getGraphic()
     * @see #setGraphic(Node)
     */
    public ObjectProperty<@Nullable Node> graphicProperty() {
        return graphic;
    }

    /**
     * 返回此项目的左图形节点.
     *
     * @return 图形节点,或 {@code null}
     */
    public @Nullable Node getGraphic() {
        return graphic.get();
    }

    /**
     * 设置与此项目一起显示的左侧图形节点.
     *
     * @param graphic 要设置的图形节点
     */
    public void setGraphic(@Nullable Node graphic) {
        this.graphic.set(graphic);
    }

    // ~

    private final ObjectProperty<@Nullable Node> accessory = new SimpleObjectProperty<>(this, "accessory");

    /**
     * 后继的附属节点地产 (e.g.,徽章,计数器,指示器,菜单).
     *
     * @return 附属财产
     */
    public ObjectProperty<@Nullable Node> accessoryProperty() {
        return accessory;
    }

    /**
     * 返回此项目后端的辅助节点.
     *
     * @return 附属节点,或 {@code null}
     */
    public @Nullable Node getAccessory() {
        return accessory.get();
    }

    /**
     * 设置此项目后端的辅助节点.
     *
     * @param accessory 设置的附属节点
     */
    public void setAccessory(@Nullable Node accessory) {
        this.accessory.set(accessory);
    }

    // ~

    private final Map<String, @Nullable Object> properties = new HashMap<>();

    /**
     * 返回此项目所存储的自定义属性的映射.
     * 用于存储元数据或标准属性外部状态。
     *
     * @return 用于存储自定义密钥值元数据的地图
     */
    public Map<String, @Nullable Object> getProperties() {
        return properties;
    }

    // ~

    private final BooleanProperty selected = new SimpleBooleanProperty(this, "selected", false);

    /**
     * 显示当前是否选中此项目.
     *
     * @return 反映选择状态的属性
     */
    BooleanProperty selectedProperty() {
        return selected;
    }

    /**
     * 返回当前是否在侧边栏中选中此项目.
     *
     * @return {@code true}如果选中,则{@code false}否则
     */
    public boolean isSelected() {
        return selected.get();
    }

    void setSelected(boolean value) {
        selected.set(value);
    }

    // ~

    private final BooleanProperty selectedWithin = new SimpleBooleanProperty(this, "selectedWithin", false);

    /**
     * 说明是否选择了该项目内的任何儿童物品(e.g.在{@link SidebarGroup}之内)。
     *
     * @return 反映嵌入式儿童选择的属性
     */
    BooleanProperty selectedWithinProperty() {
        return selectedWithin;
    }

    /**
     * 返回是否选中此项目的后人.
     *
     * @return {@code true} if a child is selected, {@code false} otherwise
     */
    public boolean isSelectedWithin() {
        return selectedWithin.get();
    }

    void setSelectedWithin(boolean value) {
        selectedWithin.set(value);
    }

    // ~

    private final ObjectProperty<@Nullable SidebarGroup<@Nullable T>> parentGroup = new SimpleObjectProperty<>(this, "parentGroup", null);

    /**
     * 引用包含此项目的母组,如果是嵌入式.
     *
     * @return 父组属性
     */
    ObjectProperty<@Nullable SidebarGroup<T>> parentGroupProperty() {
        return parentGroup;
    }

    /**
     * 返回含有此项目的母 {@link SidebarGroup}.
     *
     * @return the parent group, or {@code null} if this is a top-level item
     */
    public @Nullable SidebarGroup<@Nullable T> getParentGroup() {
        return parentGroup.get();
    }

    void setParentGroup(@Nullable SidebarGroup<@Nullable T> parent) {
        this.parentGroup.set(parent);
    }

    //region EVENT HANDLER
    //*************************************************************************

    private final EventHandlerManager eventHandlerManager = new EventHandlerManager(this);

    /**
     * 为指定类型的事件注册事件处理器.
     *
     * @param <E>          事件类型
     * @param eventType    要处理的事件类型
     * @param eventHandler 事件处理器调用
     */
    @Override
    public <E extends Event> void addEventHandler(
        EventType<E> eventType,
        EventHandler<? super E> eventHandler) {
        eventHandlerManager.addEventHandler(eventType, eventHandler);
    }

    /**
     * 取消给定类型事件的事件处理器的注册.
     *
     * @param <E>          事件类型
     * @param eventType    取消注册的事件类型
     * @param eventHandler 事件处理器调用
     */
    @Override
    public <E extends Event> void removeEventHandler(
        EventType<E> eventType,
        EventHandler<? super E> eventHandler) {
        eventHandlerManager.removeEventHandler(eventType, eventHandler);
    }

    @Override
    public EventDispatchChain buildEventDispatchChain(EventDispatchChain tail) {
        return tail.prepend(new SidebarItemDispatcher(this.eventHandlerManager));
    }

    /**
     * 通过此项目的事件调度链点火.
     *
     * @param event 要开火的事件
     */
    public void fireEvent(Event event) {
        Event.fireEvent(this, event);
    }

    /**
     * Custom event dispatcher implementation for handling event bubbling on {@link SidebarItem}.
     */
    public static class SidebarItemDispatcher implements EventDispatcher {

        private final EventHandlerManager eventHandlerManager;

        public SidebarItemDispatcher(EventHandlerManager eventHandlerManager) {
            this.eventHandlerManager = eventHandlerManager;
        }

        @Override
        public @Nullable Event dispatchEvent(Event event, EventDispatchChain tail) {
            event = tail.dispatchEvent(event);

            if (event != null && !event.isConsumed()) {
                event = eventHandlerManager.dispatchBubblingEvent(event);
            }

            return event;
        }
    }
    //endregion
}
