/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.beans.NamedArg;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.Skin;
import org.jspecify.annotations.Nullable;

/**
 * 一个可在对话框等各种场合使用的多功能容器
 * 标题、列表项目和卡片.它可以包含图形、标题、描述、
 * 和任择行动。
 */
public class Tile extends TileBase {

    /**
     * 创建新的空平面.
     */
    public Tile() {
        this(null, null, null);
    }

    /**
     * 创建新的带有初始标题和描述的平板.
     *
     * @param title       用作标题的字符串。
     * @param description 用作描述的字符串。
     */
    public Tile(@Nullable @NamedArg("title") String title,
                @Nullable @NamedArg("description") String description) {
        this(title, description, null);
    }

    /**
     * 创建新平板电脑,其初始标题、描述和图形.
     *
     * @param title       用作标题的字符串。
     * @param description 用作描述的字符串。
     * @param graphic     图形或图标。
     */
    public Tile(@Nullable String title,
                @Nullable String description,
                @Nullable Node graphic) {
        super(title, description, graphic);
        getStyleClass().add("tile");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new TileSkin(this);
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 表示要放置在平板的动作槽中的节点。通常情况下
     * 用于放置与瓦片相联的动作控制.
     */
    public ObjectProperty<Node> actionProperty() {
        return action;
    }

    private final ObjectProperty<Node> action = new SimpleObjectProperty<>(this, "action");

    public Node getAction() {
        return action.get();
    }

    public void setAction(Node action) {
        this.action.set(action);
    }

    /**
     * 代表了平板的操作处理器。
     *
     * <p> 设置动作处理器会使平板交互(或可点击).
     * 当用户点击交互式平板时,将调用指定的动作处理器。
     */
    public ObjectProperty<@Nullable Runnable> actionHandlerProperty() {
        return actionHandler;
    }

    private final ObjectProperty<@Nullable Runnable> actionHandler
        = new SimpleObjectProperty<>(this, "actionHandler");

    public @Nullable Runnable getActionHandler() {
        return actionHandler.get();
    }

    public void setActionHandler(@Nullable Runnable actionHandler) {
        this.actionHandler.set(actionHandler);
    }
}
