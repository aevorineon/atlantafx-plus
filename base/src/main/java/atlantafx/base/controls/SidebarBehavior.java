/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import atlantafx.base.controls.SidebarSkin.SidebarItemCell;
import atlantafx.base.util.Disposable;
import javafx.beans.value.ChangeListener;
import javafx.event.EventHandler;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * {@link Sidebar} 控件的默认行为.
 */
public class SidebarBehavior<T extends @Nullable Object> implements Disposable {

    private final Sidebar<@Nullable T> sidebar;
    private final EventHandler<KeyEvent> keyHandler;
    private final ChangeListener<Boolean> focusListener;

    private @Nullable SidebarItemCell<@Nullable T> focusedCell;

    public SidebarBehavior(Sidebar<@Nullable T> sidebar) {
        this.sidebar = sidebar;

        this.keyHandler = this::handleKeyPress;
        this.focusListener = (_, _, isFocused) -> {
            if (isFocused && focusedCell == null) {
                var cells = getSkin().getInteractiveCells();
                if (!cells.isEmpty()) {
                    setFocusedCell(cells.getFirst());
                }
            } else if (!isFocused && focusedCell != null) {
                focusedCell.setFocusedState(false);
            } else if (isFocused) {
                focusedCell.setFocusedState(true);
            }
        };

        this.sidebar.addEventHandler(KeyEvent.KEY_PRESSED, keyHandler);
        this.sidebar.focusedProperty().addListener(focusListener);
    }

    @SuppressWarnings("unchecked")
    private SidebarSkin<@Nullable T> getSkin() {
        return (SidebarSkin<T>) sidebar.getSkin();
    }

    public void handleItemClick(SidebarItem<@Nullable T> item,
                                SidebarItemCell<@Nullable T> cell) {
        // 页脚菜单具有优先级
        if (item == sidebar.getFooter() && sidebar.getFooterMenu() != null) {
            return;
        }

        setFocusedCell(cell);
        sidebar.requestFocus();

        if (item instanceof SidebarGroup<T> group) {
            if (group.isNotEmpty() && !sidebar.isCollapsed()) {
                group.setExpanded(!group.isExpanded());
            }
        } else if (item instanceof SidebarNav<T>) {
            sidebar.getSelectionModel().select(item);
        }

        sidebar.fireEvent(new SidebarEvent<>(SidebarEvent.ITEM_CLICK, item));
    }

    public void handleKeyPress(KeyEvent event) {
        var currentCell = focusedCell;
        var cells = getSkin().getInteractiveCells();

        if (cells.isEmpty()) {
            return;
        }

        if (currentCell == null || !cells.contains(currentCell)) {
            setFocusedCell(cells.getFirst());
            currentCell = cells.getFirst();
        }

        var item = currentCell.getItem();

        if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
            handleItemClick(item, currentCell);
            event.consume();
        } else if (event.getCode() == KeyCode.RIGHT) {
            if (item instanceof SidebarGroup<T> group && group.isNotEmpty()
                && !group.isExpanded() && !sidebar.isCollapsed()) {

                group.setExpanded(true);
                event.consume();
            }
        } else if (event.getCode() == KeyCode.LEFT) {
            if (item instanceof SidebarGroup<T> group && group.isNotEmpty()
                && group.isExpanded() && !sidebar.isCollapsed()) {

                group.setExpanded(false);
                event.consume();
            } else if (item.getParentGroup() != null) {
                // 如果我们在儿童元素中, 移动左转移焦点到家长组
                var parentCell = getSkin().findCellForItem(item.getParentGroup());
                if (parentCell != null) {
                    setFocusedCell(parentCell);
                }
                event.consume();
            }
        } else if (event.getCode() == KeyCode.DOWN) {
            var nextItem = getNextVisibleItem(item);
            if (nextItem != null) {
                var cell = getSkin().findCellForItem(nextItem);
                if (cell != null) {
                    setFocusedCell(cell);
                }
            }
            event.consume();
        } else if (event.getCode() == KeyCode.UP) {
            var prevItem = getPreviousVisibleItem(item);
            if (prevItem != null) {
                var cell = getSkin().findCellForItem(prevItem);
                if (cell != null) {
                    setFocusedCell(cell);
                }
            }
            event.consume();
        }
    }

    @Override
    public void dispose() {
        sidebar.removeEventHandler(KeyEvent.KEY_PRESSED, keyHandler);
        sidebar.focusedProperty().removeListener(focusListener);
    }

    //*************************************************************************

    // VisibleForTesting
    @Nullable SidebarItemCell<@Nullable T> getFocusedCell() {
        return focusedCell;
    }

    // VisibleForTesting
    void setFocusedCell(@Nullable SidebarItemCell<@Nullable T> cell) {
        var cells = getSkin().getInteractiveCells();

        if (cell != null && !cells.contains(cell)) {
            cell = cells.isEmpty() ? null : cells.getFirst();
        }

        var oldCell = focusedCell;
        if (oldCell != null) {
            oldCell.setFocusedState(false);
        }

        focusedCell = cell;

        if (cell != null) {
            if (sidebar.isFocused()) {
                cell.setFocusedState(true);
            }
            getSkin().scrollTo(cell);
        }
    }

    private boolean isFocusable(SidebarItem<@Nullable T> item) {
        // 使用箭头键时, 标题不应被聚焦
        return !(item instanceof SidebarSection);
    }

    private @Nullable SidebarItem<@Nullable T> getNextVisibleItem(@Nullable SidebarItem<@Nullable T> current) {
        if (current == null) {
            return getFirstFocusableItem();
        }

        var candidate = getNextTreeNode(current);

        // 向上/向下穿行到找到交互元素为止
        while (candidate != null && candidate != current) {
            if (isFocusable(candidate)) {
                return candidate;
            }
            candidate = getNextTreeNode(candidate);
        }

        // 如果我们到达尽头,却一无所获(或返回起点),
        // 绕到开始
        var first = getFirstFocusableItem();
        return (first != null && !first.equals(current)) ? first : null;
    }

    private @Nullable SidebarItem<@Nullable T> getPreviousVisibleItem(@Nullable SidebarItem<@Nullable T> current) {
        if (current == null) {
            return getLastFocusableItem();
        }

        var candidate = getPreviousTreeNode(current);

        while (candidate != null && candidate != current) {
            if (isFocusable(candidate)) {
                return candidate;
            }
            candidate = getPreviousTreeNode(candidate);
        }

        // 如果我们到达顶端—— 包裹到名单的末尾
        var last = getLastFocusableItem();
        return (last != null && !last.equals(current)) ? last : null;
    }

    private @Nullable SidebarItem<@Nullable T> getFirstFocusableItem() {
        for (var item : sidebar.getItems()) {
            if (isFocusable(item)) {
                return item;
            }

            if (item instanceof SidebarGroup<T> group && group.isExpanded() && !sidebar.isCollapsed()) {
                for (var child : group.getItems()) {
                    if (isFocusable(child)) {
                        return child;
                    }
                }
            }
        }
        return null;
    }

    private @Nullable SidebarItem<@Nullable T> getLastFocusableItem() {
        var items = sidebar.getItems();
        for (int i = items.size() - 1; i >= 0; i--) {
            var lastLeaf = getLastVisibleDescendant(items.get(i));
            if (isFocusable(lastLeaf)) {
                return lastLeaf;
            }
        }
        return null;
    }

    private @Nullable SidebarItem<@Nullable T> getNextTreeNode(SidebarItem<@Nullable T> current) {
        // 如果这是一个有孩子的扩大群体,则向内一步
        if (current instanceof SidebarGroup<T> group && group.isExpanded()
            && !group.getItems().isEmpty() && !sidebar.isCollapsed()) {

            return group.getItems().getFirst();
        }

        // 向上或向上移动
        SidebarItem<T> candidate = current;
        while (candidate != null) {
            var parent = candidate.getParentGroup();
            List<? extends SidebarItem<T>> siblings = (parent != null) ? parent.getItems() : sidebar.getItems();

            int idx = siblings.indexOf(candidate);
            if (idx >= 0 && idx < siblings.size() - 1) {
                return siblings.get(idx + 1);
            }
            candidate = parent; // 移动到父方并寻找它的下个兄弟
        }

        // 如果我们到达根元素的末尾 - 返回 null 以进行包装
        return null;
    }

    private @Nullable SidebarItem<@Nullable T> getPreviousTreeNode(SidebarItem<@Nullable T> current) {
        var parent = current.getParentGroup();
        List<? extends SidebarItem<T>> siblings = (parent != null) ? parent.getItems() : sidebar.getItems();

        int idx = siblings.indexOf(current);
        if (idx > 0) {
            var prevSibling = siblings.get(idx - 1);
            return getLastVisibleDescendant(prevSibling);
        }

        // 如果我们是孩子的第一要素——将父母群体本身归还
        return parent;
    }

    private SidebarItem<@Nullable T> getLastVisibleDescendant(SidebarItem<@Nullable T> item) {
        if (item instanceof SidebarGroup<T> group && group.isExpanded()
            && !group.getItems().isEmpty() && !sidebar.isCollapsed()) {

            return getLastVisibleDescendant(group.getItems().getLast());
        }
        return item;
    }
}
