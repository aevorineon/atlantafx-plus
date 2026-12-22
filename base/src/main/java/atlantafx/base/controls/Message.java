/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.beans.NamedArg;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.Skin;
import org.jspecify.annotations.Nullable;

/**
 * 显示旗帜或提示的控件
 * designed to grab the user’s attention. It is based on the {@link Tile}
 * 并共享其结构。
 */
public class Message extends TileBase {

    /**
     * 创建空信件.
     */
    public Message() {
        this(null, null, null);
    }

    /**
     * 创建新信件,并带有初始标题和描述.
     *
     * @param title       用作标题的字符串。
     * @param description 用作描述的字符串。
     */
    public Message(@Nullable @NamedArg("title") String title,
                   @Nullable @NamedArg("description") String description) {
        this(title, description, null);
    }

    /**
     * 创建新信件,并带有初始标题、描述和图形.
     *
     * @param title       用作标题的字符串。
     * @param description 用作描述的字符串。
     * @param graphic     图形或图标。
     */
    public Message(@Nullable String title,
                   @Nullable String description,
                   @Nullable Node graphic) {
        super(title, description, graphic);
        getStyleClass().add("message");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new MessageSkin(this);
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 代表消息的动作处理器.设置动作处理器
     * 消息交互( 或可点击 )。当用户点击交互时
     * 中,将调用指定的动作处理器。
     */
    public ObjectProperty<@Nullable Runnable> actionHandlerProperty() {
        return actionHandler;
    }

    private final ObjectProperty<@Nullable Runnable> actionHandler = new SimpleObjectProperty<>(this, "actionHandler");

    public @Nullable Runnable getActionHandler() {
        return actionHandler.get();
    }

    public void setActionHandler(@Nullable Runnable actionHandler) {
        this.actionHandler.set(actionHandler);
    }

    /**
     * 代表用户指定的近端处理器,用于关闭
     *.当用户点击信件的关闭按钮时,指定的
     * 近接者将被调用。
     */
    public ObjectProperty<@Nullable EventHandler<? super Event>> onCloseProperty() {
        return onClose;
    }

    protected final ObjectProperty<@Nullable EventHandler<? super Event>> onClose =
        new SimpleObjectProperty<>(this, "onClose");

    public @Nullable EventHandler<? super Event> getOnClose() {
        return onClose.get();
    }

    public void setOnClose(@Nullable EventHandler<? super Event> onClose) {
        this.onClose.set(onClose);
    }
}
