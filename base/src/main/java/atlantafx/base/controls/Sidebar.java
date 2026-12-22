/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.css.*;
import javafx.css.converter.InsetsConverter;
import javafx.css.converter.SizeConverter;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Control;
import javafx.scene.control.SingleSelectionModel;
import javafx.scene.control.Skin;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 侧边导航组件，支持折叠、选择项目、页眉、页脚
 * 及过渡动画。
 *
 * <h6>用法示例</h6>
 *
 * <p>基本设置：
 *
 * <pre>{@code
 * var sidebar = new Sidebar<String>();
 * sidebar.setPrefWidth(250);
 *
 * sidebar.setHeader(new SidebarHeader<>("Acme Corp", new FontIcon(Feather.BOX)));
 * sidebar.setFooter(new SidebarFooter<>("Alex Developer", new FontIcon(Feather.USER)));
 *
 * // create menu items
 * var mainSection = new SidebarSection<String>("Main");
 * var dashboardItem = new SidebarNav<String>("Dashboard", new FontIcon(Feather.GRID));
 * dashboardItem.setValue("DASHBOARD"); // set item's payload
 *
 * var analyticsGroup = new SidebarGroup<String>("Analytics", new FontIcon(Feather.BAR_CHART_2));
 * var realtimeItem = new SidebarNav<String>("Realtime", new FontIcon(Feather.ACTIVITY));
 * var reportsItem = new SidebarNav<String>("Reports", new FontIcon(Feather.FILE_TEXT));
 * analyticsGroup.getItems().addAll(realtimeItem, reportsItem);
 *
 * sidebar.getItems().addAll(mainSection, dashboardItem, analyticsGroup);
 * }</pre>
 *
 * <p>处理事件与选择：
 *
 * <pre>{@code
 * // listen to item click events (including header, footer, and items)
 * sidebar.addEventHandler(SidebarEvent.ITEM_CLICK, event -> {
 *     var item = event.getItem();
 *     System.out.println("Clicked: " + item.getText());
 * });
 *
 * // track selection model changes
 * sidebar.getSelectionModel().selectedItemProperty().addListener((obs, old, val) -> {
 *     if (newVal != null) {
 *         System.out.println("Selected value: " + newVal.getValue());
 *     }
 * });
 * }</pre>
 *
 * <p>动态更新内容：
 *
 * <pre>{@code
 * var statusItem = new SidebarNav<String>("Status", new FontIcon(Feather.INFO));
 *
 * // modify item text or graphic dynamically
 * statusItem.setText("Status: Active");
 * statusItem.setAccessory(new Label("OK"));
 *
 * // notify sidebar UI to reflect changes
 * statusItem.fireEvent(new SidebarItemEvent<>(SidebarItemEvent.itemChanged(), statusItem));
 * }</pre>
 *
 * <p>通过代码选择和滚动：
 *
 * <pre>{@code
 * var targetItem = ...; // any leaf item or group
 *
 * sidebar.getSelectionModel().select(targetItem);
 * sidebar.scrollTo(targetItem); // expands parent groups if necessary and scrolls into view
 * }</pre>
 *
 * <h5>CSS 属性</h5>
 * <p>
 * {@code Sidebar} 控件支持以下 CSS 属性：
 * </p>
 * <table border="1">
 *   <tr>
 *     <th>Property</th>
 *     <th>Type</th>
 *     <th>默认值</th>
 *     <th>Description</th>
 *   </tr>
 *   <tr>
 *     <td>{@code -fx-cell-height}</td>
 *     <td>{@link Number}</td>
 *     <td>24</td>
 *     <td>指定项目单元格内部的内容高度。</td>
 *   </tr>
 *   <tr>
 *     <td>{@code -fx-cell-padding}</td>
 *     <td>{@link Insets}</td>
 *     <td>10 15 10 15</td>
 *     <td>指定项目单元格内的内容边距。</td>
 *   </tr>
 *   <tr>
 *     <td>{@code -fx-cell-spacing}</td>
 *     <td>{@link Number}</td>
 *     <td>10</td>
 *     <td>指定图标、标题与附加节点之间的横向间距。</td>
 *   </tr>
 *   <tr>
 *     <td>{@code -fx-indent}</td>
 *     <td>{@link Number}</td>
 *     <td>15</td>
 *     <td>指定嵌套项目的横向缩进。</td>
 *   </tr>
 *   <tr>
 *     <td>{@code -fx-collapsed-content-width}</td>
 *     <td>{@link Number}</td>
 *     <td>24</td>
 *     <td>指定侧边栏折叠时为内容分配的宽度。<br/>
 *     折叠时，{@code Sidebar} 仅显示图标。此时 {@code Sidebar}<br/>
 *     的总宽度等于 {@code -fx-collapsed-content-width}<br/>
 *     加上 {@code -fx-cell-padding} 的左右边距，因此各图标<br/>
 *     应采用统一尺寸。</td>
 *   </tr>
 * </table>
 *
 * @param <T> 此侧边栏项目所携带值的类型
 */
public class Sidebar<T extends @Nullable Object> extends Control {

    private static final Duration DEFAULT_ANIMATION_DURATION = Duration.millis(200);
    private static final PseudoClass COLLAPSED_PSEUDO_CLASS = PseudoClass.getPseudoClass("collapsed");

    /**
     * 创建 {@code Sidebar} 控件，使用默认设置及默认选择模型。
     */
    public Sidebar() {
        getStyleClass().add("sidebar");
        setSelectionModel(new SidebarSelectionModel<>(this));
        setFocusTraversable(true);

        items.addListener((ListChangeListener<SidebarItem<T>>) c -> {
            while (c.next()) {
                if (c.wasRemoved()) {
                    for (var item : c.getRemoved()) {
                        item.setParentGroup(null);
                    }
                }
                if (c.wasAdded()) {
                    for (var item : c.getAddedSubList()) {
                        item.setParentGroup(null);
                    }
                }
            }
        });
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new SidebarSkin<>(this);
    }

    // ~

    private final BooleanProperty collapsed = new SimpleBooleanProperty(this, "collapsed", false) {
        @Override
        protected void invalidated() {
            pseudoClassStateChanged(COLLAPSED_PSEUDO_CLASS, get());
        }
    };

    /**
     * 显示侧边栏是否正在倒塌.
     *
     * @return 持有倒塌状态的财产
     */
    public BooleanProperty collapsedProperty() {
        return collapsed;
    }

    /**
     * 获得 {@link #collapsedProperty()} 的值.
     *
     * @return {@code true}如果侧边栏被倒塌; {@code false}否则
     */
    public boolean isCollapsed() {
        return collapsed.get();
    }

    /**
     * 设置 {@link #collapsedProperty()} 的值.
     *
     * @param value {@code true} 以倒塌侧边栏; {@code false} 以扩展其边栏
     */
    public void setCollapsed(boolean value) {
        collapsed.set(value);
    }

    // ~

    private final ObjectProperty<@Nullable SidebarHeader<@Nullable T>> header = new SimpleObjectProperty<>(this, "header");

    /**
     * 包含位于边栏上方的可选标题组件.
     *
     * @return 边栏页眉的属性
     */
    public ObjectProperty<@Nullable SidebarHeader<@Nullable T>> headerProperty() {
        return header;
    }

    /**
     * 返回 {@link #headerProperty()} 的值.
     *
     * @return 当前头头,或 {@code null}如果没有显示头头
     */
    public @Nullable SidebarHeader<@Nullable T> getHeader() {
        return header.get();
    }

    /**
     * 设置 {@link #headerProperty()} 的值.
     *
     * @param header 要设置的页眉组件, 或去除 {@code null}
     */
    public void setHeader(@Nullable SidebarHeader<@Nullable T> header) {
        this.header.set(header);
    }

    // ~

    private final ObjectProperty<@Nullable SidebarFooter<@Nullable T>> footer = new SimpleObjectProperty<>(this, "footer");

    /**
     * 包含位于边栏下方的可选页脚组件.
     *
     * @return 侧边栏页脚的属性
     */
    public ObjectProperty<@Nullable SidebarFooter<@Nullable T>> footerProperty() {
        return footer;
    }

    /**
     * 返回 {@link #footerProperty()} 的值.
     *
     * @return 当前页脚,或 {@code null}如果没有显示页脚
     */
    public @Nullable SidebarFooter<@Nullable T> getFooter() {
        return footer.get();
    }

    /**
     * 设置 {@link #footerProperty()} 的值.
     *
     * @param footer 要设置的页脚组件, 或去除 {@code null}
     */
    public void setFooter(@Nullable SidebarFooter<@Nullable T> footer) {
        this.footer.set(footer);
    }

    // ~

    private final ObservableList<SidebarItem<@Nullable T>> items = FXCollections.observableArrayList();

    /**
     * 返回在此边栏中显示的可观察项目列表.
     *
     * @return 包含项目的可观察清单
     */
    public ObservableList<SidebarItem<@Nullable T>> getItems() {
        return items;
    }

    // ~

    private final ObjectProperty<SingleSelectionModel<SidebarItem<@Nullable T>>> selectionModel = new SimpleObjectProperty<>(this, "selectionModel");

    /**
     * 包含用于跟踪和管理侧边栏内项目选择的模型.
     *
     * @return 选择模型的属性
     */
    public ObjectProperty<SingleSelectionModel<SidebarItem<@Nullable T>>> selectionModelProperty() {
        return selectionModel;
    }

    /**
     * 返回 {@link #selectionModelProperty()} 的值.
     *
     * @return 活动选择模型
     */
    public SingleSelectionModel<SidebarItem<@Nullable T>> getSelectionModel() {
        return selectionModel.get();
    }

    /**
     * 设置 {@link #selectionModelProperty()} 的值.
     *
     * @param model 用于此侧边栏的选择模型
     */
    public void setSelectionModel(SingleSelectionModel<SidebarItem<@Nullable T>> model) {
        this.selectionModel.set(model);
    }

    // ~

    private final ObjectProperty<Duration> animationDuration = new SimpleObjectProperty<>(this, "animationDuration", DEFAULT_ANIMATION_DURATION);

    /**
     * 包含侧边栏内过渡动画的持续时间.
     *
     * @return 动画持续时间的属性
     */
    public ObjectProperty<Duration> animationDurationProperty() {
        return animationDuration;
    }

    /**
     * 返回 {@link #animationDurationProperty()} 的值.
     *
     * @return 当前动画持续时间
     */
    public Duration getAnimationDuration() {
        return animationDuration.get();
    }

    /**
     * 设置 {@link #animationDurationProperty()} 的值。
     *
     * ]<p>如果指定的期限为{@code null},则默认为200毫秒.
     *
     * @param duration 用于重设为默认的时长,或 {@code null}
     */
    public void setAnimationDuration(@Nullable Duration duration) {
        this.animationDuration.set(Objects.requireNonNullElse(duration, DEFAULT_ANIMATION_DURATION));
    }

    // ~

    private final ObjectProperty<EventHandler<SidebarEvent<T>>> onItemClick = new SimpleObjectProperty<>(this, "onItemClick") {
        @Override
        protected void invalidated() {
            setEventHandler(SidebarEvent.itemClick(), get());
        }
    };

    /**
     * 包含单击边栏中某个项目时触发的事件处理器.
     *
     * @return 单击事件处理器的项目属性
     */
    public final ObjectProperty<EventHandler<SidebarEvent<@Nullable T>>> onItemClickProperty() {
        return onItemClick;
    }

    /**
     * 返回 {@link #onItemClickProperty()} 的值.
     *
     * @return 当前项目单击事件处理器,或者如果没有设置 {@code null}
     */
    public final EventHandler<SidebarEvent<@Nullable T>> getOnItemClick() {
        return onItemClick.get();
    }

    /**
     * 设置 {@link #onItemClickProperty()} 的值.
     *
     * @param value 单击某个项目时要设置的事件处理器
     */
    public final void setOnItemClick(EventHandler<SidebarEvent<@Nullable T>> value) {
        onItemClick.set(value);
    }

    // ~

    private final ObjectProperty<@Nullable ContextMenu> footerMenu = new SimpleObjectProperty<>(this, "footerMenu");

    /**
     * 包含与侧边栏页脚区域相联的上下文菜单.
     *
     * @return 页脚上下文菜单的属性
     */
    public ObjectProperty<@Nullable ContextMenu> footerMenuProperty() {
        return footerMenu;
    }

    /**
     * 获得 {@link #footerMenuProperty()} 的值.
     *
     * @return 当前页脚上下文菜单,或者 {@code null}如果没有设置
     */
    public @Nullable ContextMenu getFooterMenu() {
        return footerMenu.get();
    }

    /**
     * 设置 {@link #footerMenuProperty()} 的值.
     *
     * @param menu 将上下文菜单附加到页脚上,或 {@code null} 以清除它
     */
    public void setFooterMenu(@Nullable ContextMenu menu) {
        this.footerMenu.set(menu);
    }

    /**
     * 滚动视图以显示指定的项目,必要时扩展任何父组.
     * 如果指定项目为{@code null},则不作任何规定。
     *
     * @param item 滚动到视图中的项目
     */
    @SuppressWarnings("unchecked")
    public void scrollTo(@Nullable SidebarItem<@Nullable T> item) {
        if (item == null) {
            return;
        }

        var group = item.getParentGroup();
        while (group != null) {
            if (!group.isExpanded()) {
                group.setExpanded(true);
            }
            group = group.getParentGroup();
        }

        if (getSkin() instanceof SidebarSkin<?> skin) {
            ((SidebarSkin<T>) skin).scrollTo(item);
        }
    }

    // 皮肤接合器
    double getCellHeight() {
        return cellHeight.get();
    }

    Insets getCellPadding() {
        return cellPadding.get();
    }

    double getCellSpacing() {
        return cellSpacing.get();
    }

    double getIndent() {
        return indent.get();
    }

    double getCollapsedWidth() {
        var padding = getCellPadding();
        return padding.getLeft() + collapsedContentWidth.get() + padding.getRight();
    }

    //region STYLEABLE
    //*************************************************************************

    private final StyleableDoubleProperty cellHeight = new SimpleStyleableDoubleProperty(
        StyleableProperties.CELL_HEIGHT, this, "cellHeight", 24.0);

    private final StyleableObjectProperty<Insets> cellPadding = new SimpleStyleableObjectProperty<>(
        StyleableProperties.CELL_PADDING, this, "cellPadding", new Insets(10, 15, 10, 15));

    private final StyleableDoubleProperty cellSpacing = new SimpleStyleableDoubleProperty(
        StyleableProperties.CELL_SPACING, this, "cellSpacing", 10.0);

    private final StyleableDoubleProperty indent = new SimpleStyleableDoubleProperty(
        StyleableProperties.INDENT, this, "indent", 15.0);

    private final StyleableDoubleProperty collapsedContentWidth = new SimpleStyleableDoubleProperty(
        StyleableProperties.COLLAPSED_CONTENT_WIDTH, this, "collapsedContentWidth", 24.0);

    private static class StyleableProperties {

        private static final CssMetaData<Sidebar<?>, Number> CELL_HEIGHT =
            new CssMetaData<>("-fx-cell-height", SizeConverter.getInstance(), 24.0) {
                @Override
                public boolean isSettable(Sidebar<?> sidebar) {
                    return !sidebar.cellHeight.isBound();
                }

                @Override
                public StyleableProperty<Number> getStyleableProperty(Sidebar<?> sidebar) {
                    return sidebar.cellHeight;
                }
            };

        private static final CssMetaData<Sidebar<?>, Insets> CELL_PADDING =
            new CssMetaData<>("-fx-cell-padding", InsetsConverter.getInstance(), new Insets(10, 15, 10, 15)) {
                @Override
                public boolean isSettable(Sidebar<?> sidebar) {
                    return !sidebar.cellPadding.isBound();
                }

                @Override
                public StyleableProperty<Insets> getStyleableProperty(Sidebar<?> n) {
                    return n.cellPadding;
                }
            };

        private static final CssMetaData<Sidebar<?>, Number> CELL_SPACING =
            new CssMetaData<>("-fx-cell-spacing", SizeConverter.getInstance(), 10.0) {
                @Override
                public boolean isSettable(Sidebar<?> sidebar) {
                    return !sidebar.cellSpacing.isBound();
                }

                @Override
                public StyleableProperty<Number> getStyleableProperty(Sidebar<?> sidebar) {
                    return sidebar.cellSpacing;
                }
            };

        private static final CssMetaData<Sidebar<?>, Number> INDENT =
            new CssMetaData<>("-fx-indent", SizeConverter.getInstance(), 15.0) {
                @Override
                public boolean isSettable(Sidebar<?> sidebar) {
                    return !sidebar.indent.isBound();
                }

                @Override
                public StyleableProperty<Number> getStyleableProperty(Sidebar<?> n) {
                    return n.indent;
                }
            };

        private static final CssMetaData<Sidebar<?>, Number> COLLAPSED_CONTENT_WIDTH =
            new CssMetaData<>("-fx-collapsed-content-width", SizeConverter.getInstance(), 24.0) {
                @Override
                public boolean isSettable(Sidebar<?> sidebar) {
                    return !sidebar.collapsedContentWidth.isBound();
                }

                @Override
                public StyleableProperty<Number> getStyleableProperty(Sidebar<?> sidebar) {
                    return sidebar.collapsedContentWidth;
                }
            };

        private static final List<CssMetaData<? extends Styleable, ?>> STYLEABLES;

        static {
            var list = new ArrayList<>(Control.getClassCssMetaData());
            list.add(CELL_HEIGHT);
            list.add(CELL_PADDING);
            list.add(CELL_SPACING);
            list.add(INDENT);
            list.add(COLLAPSED_CONTENT_WIDTH);
            STYLEABLES = Collections.unmodifiableList(list);
        }
    }

    /**
     * 返回 {@code Sidebar} 类的 CSS 元数据。
     *
     * @return 不可修改的 CSS 元数据条目列表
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
    //endregion
}