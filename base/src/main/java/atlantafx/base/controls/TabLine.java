/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import atlantafx.base.shim.collections.ReorderableList;
import javafx.beans.property.*;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleableDoubleProperty;
import javafx.css.StyleableProperty;
import javafx.css.converter.SizeConverter;
import javafx.scene.AccessibleAttribute;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * {@code TabLine} 是可定制程度更高的 JavaFX {@link TabPane} 替代控件。
 *
 * <p><h3>移除的功能：</h3>
 * <li>方向：{@code TabLine} 只能水平放置。</li>
 * <li>内容视图：不再使用 {@link javafx.scene.control.Tab#setContent(Node)} 方法。
 * 可监听 {@link SelectionModel} 的变化，并按需切换应用视图，
 * 例如切换 {@link StackPane} 的层。</li>
 * <li>标签页超出视口时不再自动打开下拉菜单；改用
 * {@link TabMenuButton}（或自行选择控件），将其放在两个自定义槽位之一：
 * 标签栏的左侧或右侧。</li>
 *
 * <p><h3>新增的功能：</h3>
 * <li>可通过 {@link Tab#pinnedProperty()} 固定标签页。</li>
 * <li>可通过 {@link TabLine#leftNodeProperty()} 和
 * {@link TabLine#rightNodeProperty()}.</li>
 * <li>关闭策略改为接口而非枚举，可以自行实现策略，
 * 用来判断标签页是否可关闭或固定。参见 {@link Tab.ClosingPolicy}。</li>
 * <li>通过 {@link Tab.ResizePolicy} 定义标签页宽度计算策略，包括超出
 * 视口时的行为。</li>
 * <li>{@link TabContextMenu} 可以复用，同一个右键菜单实例可附加到任意标签页。</li>
 * <li>简化并改善控件布局，以支持更多样式，例如
 * 关闭按钮的悬停效果。</li>
 *
 * <p><h3>示例：</h3>
 * <pre>
 * var tabLine = new TabLine();
 * tabLine.getTabs().setAll(
 *     new Tab("#first", "First"),
 *     new Tab("#second", "Second")
 * );
 * tabLine.setTabDragPolicy(Tab.DragPolicy.REORDER);
 * tabLine.setTabResizePolicy(Tab.ResizePolicy.FIXED_WIDTH);
 * tabLine.setTabClosingPolicy(Tab.ClosingPolicy.SELECTED_TAB);
 *
 * var tabContent1 = new Label("First Tab");
 * var tabContent2 = new Label("Second Tab");
 *
 * var contentArea = new BorderPane(label);
 * tabLine.getSelectionModel().selectedItemProperty().subscribe(tab -> {
 *     var content = switch (tab.getId()) {
 *         case "#first" -> tabContent1;
 *         case "#second" -> tabContent2;
 *         default -> null;
 *     };
 *     contentArea.setCenter(content);
 * });
 * </pre>
 */
public class TabLine extends Control {

    protected static final Duration ANIMATION_SPEED = Duration.millis(150);
    protected static final double DEFAULT_TAB_FIXED_WIDTH = 120;
    protected static final double DEFAULT_TAB_MIN_WIDTH = 40;

    // fo 参考:https://bugs.openjdk.org/browse/JDK-8350921
    protected final ObservableList<Tab> tabs = new ReorderableList<>(new ArrayList<>());

    /**
     * 创建一个没有标签的新 TabLine.
     */
    public TabLine() {
        this((Tab[]) null);
    }

    /**
     * 创建新的 TabLine , 并设定要显示的标签.
     *
     * @param tabs 要在 TabLine 中显示的 {@link Tab tabs}。
     */
    public TabLine(Tab @Nullable ... tabs) {
        setAccessibleRole(AccessibleRole.TAB_PANE);
        getStyleClass().setAll("tab-line");

        if (tabs != null) {
            getTabs().addAll(tabs);
        }
    }

    @Override
    public Skin<?> createDefaultSkin() {
        return new TabLineSkin(this);
    }

    /**
     * 在此 TabLine 中显示的标签。 更改此 {@code ObservableList}
     * 将立即实现 TabLine 更新以显示新内容。
     *
     * <p>如果标签页的 {@code ObservableList} 发生变化，选中项将
     * 选项卡,如果该选项卡仍位于此 {@code ObservableList} 之内。
     * 若原来选中的标签页已从标签页 {@code ObservableList} 中移除，
     * 则选择 {@code ObservableList} 中的第一个标签页。
     */
    public final ObservableList<Tab> getTabs() {
        return tabs;
    }

    //=========================================================================
    // 属性
    //=========================================================================

    /**
     * 选择标签所用的选择模型. 更改模式更改
     * 如何选择标签,哪些标签是第一或最后一页。
     */
    public final ObjectProperty<SingleSelectionModel<Tab>> selectionModelProperty() {
        return selectionModel;
    }

    protected final ObjectProperty<SingleSelectionModel<Tab>> selectionModel = new SimpleObjectProperty<>(
        this, "selectionModel", new TabLineSelectionModel(this)
    );

    public SingleSelectionModel<Tab> getSelectionModel() {
        return selectionModel.get();
    }

    public void setSelectionModel(@Nullable SingleSelectionModel<Tab> value) {
        selectionModel.set(Objects.requireNonNullElse(value, new TabLineSelectionModel(this)));
    }

    /**
     * 指定用户操作时 {@code TabLine} 如何处理标签页关闭。
     * 默认值为 {@code Tab.ClosingPolicy.ALL_TABS}
     *
     * <p> 详见{@link Tab.ClosingPolicy}的列举。
     */
    public final ObjectProperty<Tab.ClosingPolicy> tabClosingPolicyProperty() {
        if (tabClosingPolicy == null) {
            tabClosingPolicy = new SimpleObjectProperty<>(
                this, "tabClosingPolicy", Tab.ClosingPolicy.ALL_TABS
            );
        }
        return tabClosingPolicy;
    }

    protected @Nullable ObjectProperty<Tab.ClosingPolicy> tabClosingPolicy;

    public Tab.ClosingPolicy getTabClosingPolicy() {
        return tabClosingPolicyProperty().get();
    }

    public void setTabClosingPolicy(Tab.@Nullable ClosingPolicy value) {
        tabClosingPolicyProperty().set(Objects.requireNonNullElse(value, Tab.ClosingPolicy.ALL_TABS));
    }

    /**
     * 标签页的拖拽策略决定能否调整标签页顺序。
     */
    public final ObjectProperty<Tab.DragPolicy> tabDragPolicyProperty() {
        if (tabDragPolicy == null) {
            tabDragPolicy = new SimpleObjectProperty<>(this, "tabDragPolicy", Tab.DragPolicy.FIXED);
        }
        return tabDragPolicy;
    }

    protected @Nullable ObjectProperty<Tab.DragPolicy> tabDragPolicy;

    public Tab.DragPolicy getTabDragPolicy() {
        return tabDragPolicyProperty().get();
    }

    public void setTabDragPolicy(Tab.@Nullable DragPolicy value) {
        tabDragPolicyProperty().set(Objects.requireNonNullElse(value, Tab.DragPolicy.FIXED));
    }

    /**
     * 选项卡的调整策略指定了在没有可用时如何调整选项卡的大小
     * {@link TabLine} 中剩余的空间。
     */
    public final ObjectProperty<Tab.ResizePolicy> tabResizePolicyProperty() {
        if (tabResizePolicy == null) {
            tabResizePolicy = new SimpleObjectProperty<>(this, "tabResizePolicy", Tab.ResizePolicy.COMPUTED_WIDTH);
        }
        return tabResizePolicy;
    }

    protected @Nullable ObjectProperty<Tab.ResizePolicy> tabResizePolicy;

    public Tab.ResizePolicy getTabResizePolicy() {
        return tabResizePolicyProperty().get();
    }

    public void setTabResizePolicy(Tab.@Nullable ResizePolicy value) {
        tabResizePolicyProperty().set(Objects.requireNonNullElse(value, Tab.ResizePolicy.COMPUTED_WIDTH));
    }

    /**
     * 指定 {@code TabLine} 在添加和关闭标签页时是否播放动画。
     * 默认值为 {@code true}.
     */
    public final BooleanProperty animatedProperty() {
        if (animated == null) {
            animated = new SimpleBooleanProperty(this, "animated", true);
        }
        return animated;
    }

    protected @Nullable BooleanProperty animated;

    public boolean getAnimated() {
        return animated == null || animatedProperty().get();
    }

    public void setAnimated(boolean value) {
        animatedProperty().set(value);
    }

    /**
     * Specifies the fixed width of a {@code Tab} in the {@code TabLine} that can be used
     * by the {@link #tabResizePolicy}. See {@link Tab.FixedWidthResizePolicy}.
     *
     * <p>This value can also be set via CSS using {@code -fx-tab-fixed-width}.
     */
    public final DoubleProperty tabFixedWidthProperty() {
        if (tabFixedWidth == null) {
            tabFixedWidth = new StyleableDoubleProperty(DEFAULT_TAB_FIXED_WIDTH) {

                @Override
                public CssMetaData<TabLine, Number> getCssMetaData() {
                    return StyleableProperties.TAB_FIXED_WIDTH;
                }

                @Override
                public Object getBean() {
                    return TabLine.this;
                }

                @Override
                public String getName() {
                    return "tabFixedWidth";
                }
            };
        }

        return tabFixedWidth;
    }

    protected @Nullable DoubleProperty tabFixedWidth;

    public double getTabFixedWidth() {
        return tabFixedWidth != null ? tabFixedWidth.getValue() : DEFAULT_TAB_FIXED_WIDTH;
    }

    public void setTabFixedWidth(double value) {
        tabFixedWidthProperty().setValue(value);
    }

    /**
     * Specifies the min width of a {@code Tab} in the {@code TabLine}.
     *
     * <p>This value can also be set via CSS using {@code -fx-tab-min-width}.
     */
    public final DoubleProperty tabMinWidthProperty() {
        if (tabMinWidth == null) {
            tabMinWidth = new StyleableDoubleProperty(DEFAULT_TAB_MIN_WIDTH) {

                @Override
                public CssMetaData<TabLine, Number> getCssMetaData() {
                    return StyleableProperties.TAB_MIN_WIDTH;
                }

                @Override
                public Object getBean() {
                    return TabLine.this;
                }

                @Override
                public String getName() {
                    return "tabMinWidth";
                }
            };
        }

        return tabMinWidth;
    }

    protected @Nullable DoubleProperty tabMinWidth;

    public double getTabMinWidth() {
        return tabMinWidth != null ? tabMinWidth.getValue() : DEFAULT_TAB_MIN_WIDTH;
    }

    public void setTabMinWidth(double value) {
        tabMinWidthProperty().setValue(value);
    }

    /**
     * 显示标签的宽度是否与可用空间相适应.
     */
    public final ReadOnlyBooleanProperty tabsFitProperty() {
        return tabsFitPropertyImpl().getReadOnlyProperty();
    }

    protected @Nullable ReadOnlyBooleanWrapper tabsFit;

    protected ReadOnlyBooleanWrapper tabsFitPropertyImpl() {
        if (tabsFit == null) {
            tabsFit = new ReadOnlyBooleanWrapper(this, "tabsFit", true);
        }
        return tabsFit;
    }

    public boolean isTabsFit() {
        return tabsFit != null && tabsFit.get();
    }

    protected void updateTabsFit(boolean value) {
        tabsFitPropertyImpl().set(value);
    }

    /**
     * 指定在切换标签文本时要显示的椭圆字串.
     * 默认值为空字符串。
     */
    public final StringProperty ellipsisStringProperty() {
        if (ellipsisString == null) {
            ellipsisString = new SimpleStringProperty(this, "ellipsisString", "");
        }
        return ellipsisString;
    }

    protected @Nullable StringProperty ellipsisString;

    public String getEllipsisString() {
        return ellipsisString != null ? ellipsisString.get() : "";
    }

    public void setEllipsisString(@Nullable String value) {
        ellipsisStringProperty().set(Objects.requireNonNullElse(value, ""));
    }

    /**
     * 代表一个自定义节点,该节点位于 TabLine 上方,在所有标签之前.
     */
    public final ObjectProperty<@Nullable Node> leftNodeProperty() {
        return leftNode;
    }

    private final ObjectProperty<@Nullable Node> leftNode = new SimpleObjectProperty<>(this, "leftNode", null);

    public @Nullable Node getLeftNode() {
        return leftNode.getValue();
    }

    public void setLeftNode(@Nullable Node value) {
        leftNode.setValue(value);
    }

    /**
     * 代表一个自定义节点,该节点在所有标签后放在TabLine右侧.
     */
    public final ObjectProperty<@Nullable Node> rightNodeProperty() {
        return rightNode;
    }

    private final ObjectProperty<@Nullable Node> rightNode = new SimpleObjectProperty<>(this, "rightNode", null);

    public void setRightNode(@Nullable Node value) {
        rightNode.setValue(value);
    }

    public @Nullable Node getRightNode() {
        return rightNode.getValue();
    }

    //=========================================================================
    // 辅助方法
    //=========================================================================

    @SuppressWarnings("ConstantValue")
    protected void pinOrUnpin(Tab tab) {
        var selectedTab = getSelectionModel().getSelectedItem();
        int to = getIndexToMovePinedTab(tab);

        if (to >= 0) {
            getTabs().remove(tab);
            getTabs().add(to, tab);

            if (selectedTab != null) {
                getSelectionModel().select(selectedTab);
            }
        }
    }

    protected int getIndexToMovePinedTab(Tab tabToPin) {
        var tabs = getTabs();
        if (tabs.isEmpty()) {
            return -1;
        } else if (tabs.size() == 1) {
            return 0;
        }

        int lastPinnedTabIndex = -1;
        int lastTabIndex = tabs.size() - 1;
        int index = -1;

        for (var tab : tabs) {
            if (tab == tabToPin) {
                continue;
            }

            // 查找第一个未绑定的标签
            if (!tab.isPinned()) {
                lastPinnedTabIndex = index;
                break;
            }

            index++;
        }

        if (lastPinnedTabIndex == -1) {
            return index == -1
                ? 0 // 没有被钉住的标签,请先制作
                : lastTabIndex; // 全部被绑定的标签,最后制成
        }

        return Math.min(lastPinnedTabIndex + 1, lastTabIndex);
    }

    @SuppressWarnings("ConstantValue")
    protected int getNextSelectedTabIndex(int start) {
        int min = 0;
        int max = getTabs().size();

        int index = start % max;
        if (index > min && max < min) {
            index = index + max - min;
        } else if (index < min && max > min) {
            index = index + max - min;
        }

        return index;
    }

    protected void reorderTabs(int fromIndex, int toIndex) {
        var fromTab = getTabs().get(fromIndex);
        var toTab = getTabs().get(toIndex);
        var tabs = getTabs();

        if (!tabs.contains(fromTab) || !tabs.contains(toTab) || fromTab == toTab) {
            return;
        }

        if (tabs instanceof ReorderableList<Tab> list) {
            list.reorder(fromIndex, toIndex);
        } else {
            tabs.remove(fromTab);
            tabs.add(toIndex, fromTab);
        }
    }

    //=========================================================================
    // 样式表处理
    //=========================================================================

    private static class StyleableProperties {

        private static final CssMetaData<TabLine, Number> TAB_FIXED_WIDTH =
            new CssMetaData<>("-fx-tab-fixed-width", SizeConverter.getInstance(), DEFAULT_TAB_FIXED_WIDTH) {

                @Override
                public boolean isSettable(TabLine tabLine) {
                    return tabLine.tabFixedWidth == null || !tabLine.tabFixedWidth.isBound();
                }

                @Override
                @SuppressWarnings("unchecked")
                public StyleableProperty<Number> getStyleableProperty(TabLine tabLine) {
                    return (StyleableProperty<Number>) tabLine.tabFixedWidthProperty();
                }
            };

        private static final CssMetaData<TabLine, Number> TAB_MIN_WIDTH =
            new CssMetaData<>("-fx-tab-min-width", SizeConverter.getInstance(), DEFAULT_TAB_MIN_WIDTH) {

                @Override
                public boolean isSettable(TabLine tabLine) {
                    return tabLine.tabMinWidth == null || !tabLine.tabMinWidth.isBound();
                }

                @Override
                @SuppressWarnings("unchecked")
                public StyleableProperty<Number> getStyleableProperty(TabLine tabLine) {
                    return (StyleableProperty<Number>) tabLine.tabMinWidthProperty();
                }
            };

        private static final List<CssMetaData<? extends Styleable, ?>> STYLEABLES;

        static {
            final List<CssMetaData<? extends Styleable, ?>> styleables = new ArrayList<>(
                Control.getClassCssMetaData()
            );
            styleables.add(TAB_FIXED_WIDTH);
            styleables.add(TAB_MIN_WIDTH);
            STYLEABLES = Collections.unmodifiableList(styleables);
        }
    }

    /**
     * 获得与本类有关的{@code CssMetaData},
     * 可能包括其超级阶级的{@code CssMetaData}.
     */
    public static List<CssMetaData<? extends Styleable, ?>> getClassCssMetaData() {
        return StyleableProperties.STYLEABLES;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<CssMetaData<? extends Styleable, ?>> getControlCssMetaData() {
        return getClassCssMetaData();
    }

    //=========================================================================
    // 支助类
    //=========================================================================

    public static class TabLineSelectionModel extends SingleSelectionModel<Tab> {

        protected TabLine tabLine;
        protected final ListChangeListener<Tab> tabsListener = this::onTabsChange;

        public TabLineSelectionModel(TabLine tabLine) {
            this.tabLine = tabLine;
            tabLine.getTabs().addListener(tabsListener);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void select(int index) {
            var tab = getModelItem(index);
            int size = getItemCount();
            int prevIndex = getSelectedIndex();

            if (index < 0 || (size > 0 && index >= size) || (index == prevIndex && tab != null && tab.isSelected())) {
                return;
            }

            // 取消选择旧标签
            if (prevIndex >= 0 && prevIndex < size) {
                tabLine.getTabs().get(prevIndex).updateSelected(false);
            }

            setSelectedIndex(index);

            if (tab != null) {
                setSelectedItem(tab);
            }

            // 选择新标签
            if (getSelectedIndex() >= 0 && getSelectedIndex() < getItemCount()) {
                tabLine.getTabs().get(getSelectedIndex()).updateSelected(true);
            }

            tabLine.notifyAccessibleAttributeChanged(AccessibleAttribute.FOCUS_ITEM);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void select(Tab tab) {
            int size = getItemCount();

            for (int index = 0; index < size; index++) {
                var item = getModelItem(index);
                if (item != null && item.equals(tab)) {
                    select(index);
                    return;
                }
            }
        }

        /**
         * {@inheritDoc}
         */
        @Override
        protected @Nullable Tab getModelItem(int index) {
            ObservableList<Tab> items = tabLine.getTabs();
            if (index < 0 || index >= items.size()) {
                return null;
            }
            return items.get(index);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        protected int getItemCount() {
            return tabLine.getTabs().size();
        }

        @SuppressWarnings("ConstantValue")
        protected void onTabsChange(ListChangeListener.Change<? extends Tab> change) {
            while (change.next()) {
                for (Tab tab : change.getRemoved()) {
                    // 取消选择已删除的标签
                    if (tab.isSelected()) {
                        tab.updateSelected(false);
                        int index = change.getFrom();

                        // 尝试从关闭标签的位置选择最近的标签
                        selectNearestAvailableTab(index);
                    }
                }

                if (change.wasAdded() || change.wasRemoved()) {
                    // 选中的标签索引可能与标签列表不同步
                    // 如果我们在选中标签之前添加或删除标签
                    if (getSelectedIndex() != tabLine.getTabs().indexOf(getSelectedItem())) {
                        clearAndSelect(tabLine.getTabs().indexOf(getSelectedItem()));
                    }
                }
            }

            if (getSelectedIndex() == -1 && getSelectedItem() == null && !tabLine.getTabs().isEmpty()) {
                selectNearestAvailableTab(0);
            } else if (tabLine.getTabs().isEmpty()) {
                clearSelection();
            }
        }

        protected void selectNearestAvailableTab(int tabIndex) {
            int size = getItemCount();
            int delta = 1;
            Tab bestTab = null;

            while (true) {
                // 向左看。
                int downPos = tabIndex - delta;
                if (downPos >= 0) {
                    Tab tmp = getModelItem(downPos);
                    if (tmp != null) {
                        bestTab = tmp;
                        break;
                    }
                }

                // 向右看,我们从三角洲减去1,因为我们需要考虑
                // 标签被删除。如果我们不这样做,我们就会错过标签
                // 转到标签右侧(因为它已移入已删除的标签位置)。
                int upPos = tabIndex + delta - 1;
                if (upPos < size) {
                    Tab tmp = getModelItem(upPos);
                    if (tmp != null) {
                        bestTab = tmp;
                        break;
                    }
                }

                if (downPos < 0 && upPos >= size) {
                    break;
                }

                delta++;
            }

            if (bestTab != null) {
                select(bestTab);
            }
        }

        @SuppressWarnings("all")
        protected void dispose() {
            tabLine.getTabs().removeListener(tabsListener);
            tabLine = null;
        }
    }
}
