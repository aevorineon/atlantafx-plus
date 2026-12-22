/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import atlantafx.base.shim.event.EventHandlerManager;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.collections.ObservableSet;
import javafx.css.CssMetaData;
import javafx.css.PseudoClass;
import javafx.css.Styleable;
import javafx.event.*;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Tooltip;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;

public class Tab implements EventTarget, Styleable {

    protected static final String DEFAULT_STYLE_CLASS = "tab";

    /**
     * 当标签被选中或未选中时调用.
     */
    public static final EventType<Event> SELECTION_CHANGED_EVENT = new EventType<>(
        // 此事件名及下列事件名不得与 TabPane 所用的事件名相同
        // 否则这两个控制符不能在同一场景图中共存
        Event.ANY, "TAB_LINE$SELECTION_CHANGED_EVENT"
    );

    /**
     * 当用户关闭此标签时调用.
     */
    public static final EventType<Event> CLOSED_EVENT = new EventType<>(
        Event.ANY, "TAB_LINE$TAB_CLOSED"
    );

    /**
     * 当有外部请求关闭此 {@code Tab} 时调用.
     * 因此,已安装的事件处理器可以通过消耗收到的事件来防止标签关闭。
     */
    public static final EventType<Event> TAB_CLOSE_REQUEST_EVENT = new EventType<>(
        Event.ANY, "TAB_LINE$TAB_CLOSE_REQUEST_EVENT"
    );

    /**
     * 创建空标签.
     */
    public Tab() {
        this(null, null, null);
    }

    /**
     * See {@link #Tab(String, String, Node)}.
     */
    public Tab(@Nullable String text) {
        this(null, text, null);
    }

    /**
     * See {@link #Tab(String, String, Node)}.
     */
    public Tab(@Nullable String id, @Nullable String text) {
        this(id, text, null);
    }

    /**
     * 创建标签.
     *
     * @param id      标签页的标识符
     * @param text    标签的标题
     * @param graphic 标签的图形
     */
    public Tab(@Nullable String id, @Nullable String text, @Nullable Node graphic) {
        setId(id);
        setText(text);
        setGraphic(graphic);
        styleClass.addAll(DEFAULT_STYLE_CLASS);
    }

    //=========================================================================
    // 属性
    //=========================================================================

    /**
     * 找到特定标签的简单字符串标识符。
     * 默认值为 {@code null}.
     */
    public final StringProperty idProperty() {
        if (id == null) {
            id = new SimpleStringProperty(this, "id");
        }
        return id;
    }

    protected @Nullable StringProperty id;

    @Override
    public @Nullable String getId() {
        return id != null ? id.get() : null;
    }

    public void setId(@Nullable String value) {
        idProperty().set(value);
    }

    /**
     * 与此标签相关的 CSS 样式字符串.
     */
    public final StringProperty styleProperty() {
        if (style == null) {
            style = new SimpleStringProperty(this, "style");
        }
        return style;
    }

    protected @Nullable StringProperty style;

    @Override
    public @Nullable String getStyle() {
        return style != null ? style.get() : null;
    }

    public void setStyle(@Nullable String value) {
        styleProperty().set(value);
    }

    /**
     * 当前选中的标签.
     */
    public final ReadOnlyBooleanProperty selectedProperty() {
        return selectedPropertyImpl().getReadOnlyProperty();
    }

    protected @Nullable ReadOnlyBooleanWrapper selected;

    protected ReadOnlyBooleanWrapper selectedPropertyImpl() {
        if (selected == null) {
            selected = new ReadOnlyBooleanWrapper() {
                @Override
                protected void invalidated() {
                    if (getOnSelectionChanged() != null) {
                        Event.fireEvent(Tab.this, new Event(SELECTION_CHANGED_EVENT));
                    }
                }

                @Override
                public Object getBean() {
                    return Tab.this;
                }

                @Override
                public String getName() {
                    return "selected";
                }
            };
        }
        return selected;
    }

    public boolean isSelected() {
        return selected != null && selected.get();
    }

    // 只能通过 SelectionModel 选择标签页。
    // 使用不同的名称来避免与典型的公设相混淆.
    protected void updateSelected(boolean value) {
        selectedPropertyImpl().set(value);
    }

    /**
     * 标签中要显示的文本, 允许用户区分
     * 每个标签的功能.文本总是可见的。
     */
    public final StringProperty textProperty() {
        if (text == null) {
            text = new SimpleStringProperty(this, "text");
        }
        return text;
    }

    protected @Nullable StringProperty text;

    public @Nullable String getText() {
        return text != null ? text.get() : null;
    }

    public void setText(@Nullable String value) {
        textProperty().set(value);
    }

    /**
     * 标签中要显示的图形允许用户区分
     * 每个标签的函数之间.
     */
    public final ObjectProperty<@Nullable Node> graphicProperty() {
        if (graphic == null) {
            graphic = new SimpleObjectProperty<>(this, "graphic");
        }
        return graphic;
    }

    protected @Nullable ObjectProperty<@Nullable Node> graphic;

    public @Nullable Node getGraphic() {
        return graphic != null ? graphic.get() : null;
    }

    public void setGraphic(@Nullable Node value) {
        graphicProperty().set(value);
    }

    /**
     * 标签的上下文菜单.
     */
    public final ObjectProperty<@Nullable ContextMenu> contextMenuProperty() {
        if (contextMenu == null) {
            contextMenu = new SimpleObjectProperty<>(this, "contextMenu");
        }
        return contextMenu;
    }

    protected @Nullable ObjectProperty<@Nullable ContextMenu> contextMenu;

    public @Nullable ContextMenu getContextMenu() {
        return contextMenu != null ? contextMenu.get() : null;
    }

    public void setContextMenu(@Nullable ContextMenu value) {
        contextMenuProperty().set(value);
    }

    /**
     * 此标签的被绑定状态。
     * 默认为{@code false}.
     */
    public final BooleanProperty pinnedProperty() {
        if (pinned == null) {
            pinned = new SimpleBooleanProperty(this, "pinned", false) {
                @Override
                protected void invalidated() {
                    if (getTabLine() != null && !getTabLine().getTabClosingPolicy().canPin(Tab.this)) {
                        setPinned(false);
                    }
                    super.invalidated();
                }
            };
        }
        return pinned;
    }

    protected @Nullable BooleanProperty pinned;

    public boolean isPinned() {
        return pinned != null && pinned.get();
    }

    public void setPinned(boolean value) {
        pinnedProperty().set(value);
    }

    /**
     * 标签上选择的相关事件处理器.
     */
    public final ObjectProperty<@Nullable EventHandler<Event>> onSelectionChangedProperty() {
        if (onSelectionChanged == null) {
            onSelectionChanged = new ObjectPropertyBase<>() {
                @Override
                protected void invalidated() {
                    setEventHandler(SELECTION_CHANGED_EVENT, get());
                }

                @Override
                public Object getBean() {
                    return Tab.this;
                }

                @Override
                public String getName() {
                    return "onSelectionChanged";
                }
            };
        }
        return onSelectionChanged;
    }

    protected @Nullable ObjectProperty<@Nullable EventHandler<Event>> onSelectionChanged;

    public @Nullable EventHandler<Event> getOnSelectionChanged() {
        return onSelectionChanged != null ? onSelectionChanged.get() : null;
    }

    public void setOnSelectionChanged(@Nullable EventHandler<Event> value) {
        onSelectionChangedProperty().set(value);
    }

    /**
     * 关闭标签时与标签相关的事件处理器.
     */
    public final ObjectProperty<@Nullable EventHandler<Event>> onClosedProperty() {
        if (onClosed == null) {
            onClosed = new ObjectPropertyBase<>() {
                @Override
                protected void invalidated() {
                    setEventHandler(CLOSED_EVENT, get());
                }

                @Override
                public Object getBean() {
                    return Tab.this;
                }

                @Override
                public String getName() {
                    return "onClosed";
                }
            };
        }
        return onClosed;
    }

    protected @Nullable ObjectProperty<@Nullable EventHandler<Event>> onClosed;

    public @Nullable EventHandler<Event> getOnClosed() {
        return onClosed != null ? onClosed.get() : null;
    }

    public void setOnClosed(@Nullable EventHandler<Event> value) {
        onClosedProperty().set(value);
    }

    /**
     * 此标签的相关工具提示.
     */
    public final ObjectProperty<@Nullable Tooltip> tooltipProperty() {
        if (tooltip == null) {
            tooltip = new SimpleObjectProperty<>(this, "tooltip");
        }
        return tooltip;
    }

    protected @Nullable ObjectProperty<@Nullable Tooltip> tooltip;

    public @Nullable Tooltip getTooltip() {
        return tooltip != null ? tooltip.getValue() : null;
    }

    public void setTooltip(@Nullable Tooltip value) {
        tooltipProperty().setValue(value);
    }

    /**
     * 当外部请求关闭此标签时, 调用的事件处理器.
     * 已安装的事件处理器可以通过消耗收到的事件来防止标签关闭。
     */
    public final ObjectProperty<@Nullable EventHandler<Event>> onCloseRequestProperty() {
        if (onCloseRequest == null) {
            onCloseRequest = new ObjectPropertyBase<>() {
                @Override
                protected void invalidated() {
                    setEventHandler(TAB_CLOSE_REQUEST_EVENT, get());
                }

                @Override
                public Object getBean() {
                    return Tab.this;
                }

                @Override
                public String getName() {
                    return "onCloseRequest";
                }
            };
        }
        return onCloseRequest;
    }

    protected @Nullable ObjectProperty<@Nullable EventHandler<Event>> onCloseRequest;

    public @Nullable EventHandler<Event> getOnCloseRequest() {
        if (onCloseRequest == null) {
            return null;
        }
        return onCloseRequest.get();
    }

    public void setOnCloseRequest(@Nullable EventHandler<Event> value) {
        onCloseRequestProperty().set(value);
    }

    /**
     * 包含此标签的 TabLine.
     */
    public final ReadOnlyObjectProperty<@Nullable TabLine> tabLineProperty() {
        return tabLinePropertyImpl().getReadOnlyProperty();
    }

    private @Nullable ReadOnlyObjectWrapper<@Nullable TabLine> tabLine;

    private ReadOnlyObjectWrapper<@Nullable TabLine> tabLinePropertyImpl() {
        if (tabLine == null) {
            tabLine = new ReadOnlyObjectWrapper<>(this, "tabLine");
        }
        return tabLine;
    }

    public @Nullable TabLine getTabLine() {
        return tabLine != null ? tabLine.get() : null;
    }

    protected void updateTabLine(@Nullable TabLine value) {
        tabLinePropertyImpl().set(value);
    }

    //=========================================================================
    // 用户数据
    //=========================================================================

    protected static final Object USER_DATA_KEY = new Object();

    // 包含此标签的一组属性的映射
    protected @Nullable ObservableMap<Object, Object> properties;

    /**
     * 返回此标签上的可观察属性映射,主要用于
     * 由应用程序开发者进行.
     */
    public final ObservableMap<Object, Object> getProperties() {
        if (properties == null) {
            properties = FXCollections.observableMap(new HashMap<>());
        }
        return properties;
    }

    /**
     * 测试此 Tab 是否具有属性.
     */
    public boolean hasProperties() {
        return properties != null && !properties.isEmpty();
    }

    /**
     * 返回之前设置的对象属性；没有该属性则返回 null.
     * 已使用{@link Tab#setUserData(Object)}方法设置。
     */
    public Object getUserData() {
        return getProperties().get(USER_DATA_KEY);
    }

    /**
     * 设置单个对象属性的方便方法
     * 稍后检索。这在功能上等同于呼叫
     * getProperties (). put(Object key, Object value) 方法。这可以稍后使用。
     * 可通过拨打{@link Tab#getUserData()}检索。
     */
    public void setUserData(Object value) {
        getProperties().put(USER_DATA_KEY, value);
    }

    //=========================================================================
    // 事件
    //=========================================================================

    protected final EventHandlerManager eventHandlerManager = new EventHandlerManager(this);

    @Override
    public EventDispatchChain buildEventDispatchChain(EventDispatchChain chain) {
        return chain.prepend(eventHandlerManager);
    }

    @Override
    public final <E extends Event> void addEventHandler(EventType<E> eventType,
                                                        EventHandler<? super E> eventHandler) {
        eventHandlerManager.addEventHandler(eventType, eventHandler);
    }

    @Override
    public final <E extends Event> void removeEventHandler(EventType<E> eventType,
                                                           EventHandler<? super E> eventHandler) {
        eventHandlerManager.removeEventHandler(eventType, eventHandler);
    }

    @Override
    public final <E extends Event> void addEventFilter(EventType<E> eventType,
                                                       EventHandler<? super E> eventFilter) {
        eventHandlerManager.addEventFilter(eventType, eventFilter);
    }

    @Override
    public final <E extends Event> void removeEventFilter(EventType<E> eventType,
                                                          EventHandler<? super E> eventFilter) {
        eventHandlerManager.removeEventFilter(eventType, eventFilter);
    }

    protected <E extends Event> void setEventHandler(EventType<E> eventType,
                                                     @Nullable EventHandler<E> eventHandler) {
        eventHandlerManager.setEventHandler(eventType, eventHandler);
    }

    //=========================================================================
    // 样式表处理
    //=========================================================================

    protected final ObservableList<String> styleClass = FXCollections.observableArrayList();

    /**
     * {@inheritDoc}
     */
    @Override
    public String getTypeSelector() {
        return "Tab";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ObservableList<String> getStyleClass() {
        return styleClass;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final ObservableSet<PseudoClass> getPseudoClassStates() {
        return FXCollections.emptyObservableSet();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<CssMetaData<? extends Styleable, ?>> getCssMetaData() {
        return getClassCssMetaData();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public @Nullable Styleable getStyleableParent() {
        return getTabLine();
    }

    /**
     * 获得与本类有关的{@code CssMetaData},
     * 可能包括其超级阶级的{@code CssMetaData}.
     */
    public static List<CssMetaData<? extends Styleable, ?>> getClassCssMetaData() {
        return Collections.emptyList();
    }

    //=========================================================================
    // 支助类
    //=========================================================================

    /**
     * 描述标签的拖动策略.
     */
    public enum DragPolicy {

        /**
         * 标签仍固定在位置上,不能被拖走.
         */
        FIXED,

        /**
         * 标签可以被拖取来重新排序.
         */
        REORDER
    }

    /**
     * 描述标签的关闭策略.
     */
    public interface ClosingPolicy {

        /**
         * 全部分页都可以关闭.
         */
        ClosingPolicy ALL_TABS = new AllTabsClosingPolicy();

        /**
         * 只有选中的标签可以关闭.
         */
        ClosingPolicy SELECTED_TAB = new SelectedTabClosingPolicy();

        /**
         * 标签无法关闭.
         */
        ClosingPolicy NO_TABS = new NoTabsClosingPolicy();

        /**
         * 指定是否可关闭标签.
         *
         * @param tab 要检查的标签
         * @return true如果标签可以关闭; false否则
         */
        boolean canClose(Tab tab);

        /**
         * 指定标签是否可被绑定.
         *
         * @param tab 要检查的标签
         * @return true如果标签可以被绑起; false否则
         */
        boolean canPin(Tab tab);

        /**
         * 返回此收尾策略的样式类将设置为 {@link TabsContainer}.
         *
         * @return 样式类为字符串
         */
        String getStyleClass();
    }

    public static class AllTabsClosingPolicy implements ClosingPolicy {

        @Override
        public boolean canClose(Tab tab) {
            return true;
        }

        @Override
        public boolean canPin(Tab tab) {
            return true;
        }

        @Override
        public String getStyleClass() {
            return "all-tabs-closable";
        }
    }

    public static class SelectedTabClosingPolicy implements ClosingPolicy {

        @Override
        public boolean canClose(Tab tab) {
            return tab.isSelected();
        }

        @Override
        public boolean canPin(Tab tab) {
            return true;
        }

        @Override
        public String getStyleClass() {
            return "selected-tab-closable";
        }
    }

    public static class NoTabsClosingPolicy implements ClosingPolicy {

        @Override
        public boolean canClose(Tab tab) {
            return false;
        }

        @Override
        public boolean canPin(Tab tab) {
            return false;
        }

        @Override
        public String getStyleClass() {
            return "no-tabs-closable";
        }
    }

    /**
     * {@link ResizePolicy} 接口定义标签页的宽度计算策略，
     * 用于 {@link TabLine} 控件。该接口的实现负责
     * 根据可用的空间确定每个标签的宽度。
     */
    public interface ResizePolicy {

        /**
         * 指定标签宽度由
         * {@code -fx-fixed-tab-width} CSS property.
         */
        double USE_FIXED_SIZE = -1;

        /**
         * 指定标签宽度应当基于计算的内容宽度.
         */
        double USE_COMPUTED_SIZE = Double.NEGATIVE_INFINITY;

        /**
         * See {@link FixedWidthResizePolicy}.
         */
        ResizePolicy FIXED_WIDTH = new FixedWidthResizePolicy();

        /**
         * See {@link ComputedWidthResizePolicy}.
         */
        ResizePolicy COMPUTED_WIDTH = new ComputedWidthResizePolicy();

        /**
         * See {@link AdaptiveResizePolicy}.
         */
        ResizePolicy ADAPTIVE = new AdaptiveResizePolicy();

        /**
         * See {@link StretchingResizePolicy}.
         */
        ResizePolicy STRETCH = new StretchingResizePolicy();

        /**
         * 计算标签宽度.
         *
         * @param availableWidth {@link TabLine} 的可见宽度
         * @param tabCount       {@link TabLine} 中的分页数
         * @param isTabsFit      汇总标签宽度是否与 {@link TabLine} 的可见宽度相匹配
         */
        double computePrefWidth(double availableWidth, int tabCount, boolean isTabsFit);

        boolean isScrollable();
    }

    /**
     * 将标签大小调整到固定宽度, 要求用户水平滚动
     * 如果总宽度超过标签行的可见宽度.
     * <ul>
     * ]<li>每个标签都有固定的宽度. </li>
     * <li>如果标签的内容超过固定宽度,则会被剪接. </li>
     * <li>如果标签的总宽超过标签行的可见宽度,
     * 每个标签的宽度将不会被缩小。 </li>
     * <li> 用户可以水平滚动以查看特定标签,并带有标签行
     * 作相应滚动。 </li>
     * </ul>
     */
    public static class FixedWidthResizePolicy implements ResizePolicy {

        @Override
        public double computePrefWidth(double availableWidth, int tabCount, boolean isTabsFit) {
            return ResizePolicy.USE_FIXED_SIZE;
        }

        @Override
        public boolean isScrollable() {
            return true;
        }
    }

    /**
     * 将标签大小调整为计算宽度, 要求用户水平滚动
     * 如果总宽度超过标签行的可见宽度.
     *
     * <ul>
     * <li>每个标签的计算宽度等于其内容的首选宽度。 </li>
     * <li>每个标签的内容不剪接. </li>
     * <li>如果标签的总宽超过标签行的可见宽度,则宽度
     * 每个标签将保持不变。 </li>
     * <li>用户可以横向滚动来查看特定的分页,分页行也相应滚动. </li>
     * </ul>
     */
    public static class ComputedWidthResizePolicy implements ResizePolicy {

        @Override
        public double computePrefWidth(double availableWidth, int tabCount, boolean isTabsFit) {
            return ResizePolicy.USE_COMPUTED_SIZE;
        }

        @Override
        public boolean isScrollable() {
            return true;
        }
    }

    /**
     * 当有空格时, 将标签大小调整为固定宽度;否则,它
     * 按比例收缩标签宽度.
     *
     * <ul>
     * <li>当有可用的空间时,每个标签都有固定的宽度. </li>
     * <li>如果没有空格,每个标签的宽度将减少
     * 比例基于分页数。 </li>
     * </ul>
     */
    public static class AdaptiveResizePolicy implements ResizePolicy {

        @Override
        public double computePrefWidth(double availableWidth, int tabCount, boolean isTabsFit) {
            return isTabsFit
                ? ResizePolicy.USE_FIXED_SIZE
                : availableWidth / tabCount;
        }

        @Override
        public boolean isScrollable() {
            return false;
        }
    }

    /**
     * 调整标签大小以按比例填充所有可用的空格.
     *
     * <ul>
     * <li>每个标签的宽度与可用的宽度和标签数量成正比. </li>
     * <li>如果标签的首选总宽度超过标签行的可见宽度,
     * 根据标签页数量按比例缩小各标签页的宽度。</li>
     * </ul>
     */
    public static class StretchingResizePolicy implements ResizePolicy {

        @Override
        public double computePrefWidth(double availableWidth, int tabCount, boolean isTabsFit) {
            return availableWidth / tabCount;
        }

        @Override
        public boolean isScrollable() {
            return false;
        }
    }
}
