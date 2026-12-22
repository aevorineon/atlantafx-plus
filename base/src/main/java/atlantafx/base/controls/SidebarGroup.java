/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import atlantafx.base.util.Disposable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import org.jspecify.annotations.Nullable;

/**
 * A collapsible container item within a {@link Sidebar} that groups multiple {@link SidebarNav}
 * sub-items.
 *
 * @param <T> 组内物品持有的价值有效载荷类型
 * @see SidebarNav
 */
public final class SidebarGroup<T extends @Nullable Object>
    extends SidebarItem<T> implements Disposable {

    private final ObservableList<SidebarNav<@Nullable T>> items = FXCollections.observableArrayList();
    private final BooleanProperty expanded = new SimpleBooleanProperty(this, "expanded", false);
    private final ChangeListener<Boolean> childListener = (_, _, _) -> updateSelectedWithinState();

    /**
     * 以文字构造 {@code SidebarGroup}.
     *
     * @param text 组的显示标签
     */
    public SidebarGroup(@Nullable String text) {
        this(text, null, null);
    }

    /**
     * 构造有文字和图形的 {@code SidebarGroup}.
     *
     * @param text    组的显示标签
     * @param graphic 组头的图形节点
     */
    public SidebarGroup(@Nullable String text,
                        @Nullable Node graphic) {
        this(text, graphic, null);
    }

    /**
     * 构造有文本、图形和附属节点的 {@code SidebarGroup}.
     *
     * @param text      组的显示标签
     * @param graphic   组头的图形节点
     * @param accessory 在末端显示的附加节点
     */
    public SidebarGroup(@Nullable String text,
                        @Nullable Node graphic,
                        @Nullable Node accessory) {
        super(text, graphic, accessory);

        items.addListener((ListChangeListener<SidebarNav<T>>) c -> {
            while (c.next()) {
                if (c.wasRemoved()) {
                    for (var item : c.getRemoved()) {
                        item.setParentGroup(null);
                        item.selectedProperty().removeListener(childListener);
                        item.selectedWithinProperty().removeListener(childListener);
                    }
                }
                if (c.wasAdded()) {
                    for (var item : c.getAddedSubList()) {
                        item.setParentGroup(this);
                        item.selectedProperty().removeListener(childListener);
                        item.selectedWithinProperty().removeListener(childListener);

                        item.selectedProperty().addListener(childListener);
                        item.selectedWithinProperty().addListener(childListener);
                    }
                }
            }

            updateSelectedWithinState();
        });
    }

    /**
     * 返回该组中可观察到的儿童物品清单.
     *
     * @return 儿童项目清单
     */
    public ObservableList<SidebarNav<T>> getItems() {
        return items;
    }

    /**
     * 说明该组的儿童物品目前是否可见.
     *
     * @return 扩建的财产
     */
    public BooleanProperty expandedProperty() {
        return expanded;
    }

    /**
     * 返回是否扩展此组.
     *
     * @return {@code true}如被扩大,{@code false}如被倒塌
     */
    public boolean isExpanded() {
        return expanded.get();
    }

    /**
     * 设定该组是扩展还是崩溃.
     *
     * @param value {@code true}去扩张,{@code false}去倒塌
     */
    public void setExpanded(boolean value) {
        expanded.set(value);
    }

    /**
     * 检查此组是否包含至少一个孩子项目.
     *
     * @return {@code true}如果项目列表是非空的,{@code false}否则
     */
    public boolean isNotEmpty() {
        return !items.isEmpty();
    }

    @Override
    public void dispose() {
        for (var item : items) {
            detachChildListeners(item);
        }
    }

    //*************************************************************************

    private void updateSelectedWithinState() {
        var hasSelectedChild = false;
        for (var child : items) {
            if (child.isSelected() || child.isSelectedWithin()) {
                hasSelectedChild = true;
                break;
            }
        }

        setSelectedWithin(hasSelectedChild);
    }

    private void detachChildListeners(SidebarNav<T> item) {
        item.selectedProperty().removeListener(childListener);
        item.selectedWithinProperty().removeListener(childListener);
    }
}
