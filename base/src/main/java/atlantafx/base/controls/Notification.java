/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.beans.NamedArg;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.Control;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Skin;
import javafx.scene.layout.Region;
import org.jspecify.annotations.Nullable;

/**
 * 用于将通知显示为弹出式用户的控件.
 * 它可以自定义,有不同的颜色和图标,可以包含一个图形或图像,
 * 以及用户需采取的信息和额外行动。
 */
public class Notification extends Control {

    /**
     * 创建空通知.
     */
    public Notification() {
        this(null, null);
    }

    /**
     * 创建带有初始信件文本的通知.
     *
     * @param message 通知消息的字符串。
     */
    public Notification(@Nullable @NamedArg("message") String message) {
        this(message, null);
    }

    /**
     * 创建带有初始信件文本和图形的通知.
     *
     * @param message 通知消息的字符串。
     * @param graphic 图形或图标。
     */
    public Notification(@Nullable @NamedArg("message") String message,
                        @Nullable @NamedArg("graphic") Node graphic) {
        super();

        setMessage(message);
        setGraphic(graphic);

        // 设置合理的默认宽度
        setPrefWidth(400);
        setMaxWidth(Region.USE_PREF_SIZE);

        getStyleClass().add("notification");
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new NotificationSkin(this);
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 代表可同时显示的可选图形元件
     * 通知信息.
     */
    public ObjectProperty<@Nullable Node> graphicProperty() {
        return graphic;
    }

    private final ObjectProperty<@Nullable Node> graphic = new SimpleObjectProperty<>(this, "graphic");

    public @Nullable Node getGraphic() {
        return graphic.get();
    }

    public void setGraphic(@Nullable Node graphic) {
        this.graphic.set(graphic);
    }

    /**
     * 存储一个简短的文本消息,当该短消息被显示时会显示给用户.
     * 通知。此属性不支持格式化文本。
     */
    public StringProperty messageProperty() {
        return message;
    }

    private final StringProperty message = new SimpleStringProperty(this, "message");

    public @Nullable String getMessage() {
        return message.get();
    }

    public void setMessage(@Nullable String message) {
        this.message.set(message);
    }

    /**
     * 指定与本通知相关的主要动作。
     *
     * <p>此属性用于存储一个或多个动作按钮, 将
     * 当通知出现时,在通知的底部显示。
     * 按钮将放置在 {@link ButtonBar} 内,并使用对齐
     * that is described in the ButtonBar documentation.
     */
    public ReadOnlyObjectProperty<ObservableList<Button>> primaryActionsProperty() {
        return primaryActions.getReadOnlyProperty();
    }

    private final ReadOnlyObjectWrapper<ObservableList<Button>> primaryActions =
        new ReadOnlyObjectWrapper<>(this, "primaryActions", FXCollections.observableArrayList());

    public ObservableList<Button> getPrimaryActions() {
        return primaryActions.get();
    }

    public void setPrimaryActions(ObservableList<Button> buttons) {
        this.primaryActions.set(buttons);
    }

    public void setPrimaryActions(Button... buttons) {
        getPrimaryActions().setAll(buttons);
    }

    /**
     * 指定与本通知相关的次要动作.
     *
     * <p>此属性用于存储将显示的一个或多个菜单项
     * 当通知出现时,作为通知上角的下放菜单。
     *
     * <p>如果列表为空, 下拉菜单按钮将不会出现。
     */
    public ReadOnlyObjectProperty<ObservableList<MenuItem>> secondaryActionsProperty() {
        return secondaryActions.getReadOnlyProperty();
    }

    private final ReadOnlyObjectWrapper<ObservableList<MenuItem>> secondaryActions =
        new ReadOnlyObjectWrapper<>(this, "secondaryActions", FXCollections.observableArrayList());

    public ObservableList<MenuItem> getSecondaryActions() {
        return secondaryActions.get();
    }

    public void setSecondaryActions(ObservableList<MenuItem> items) {
        this.secondaryActions.set(items);
    }

    public void setSecondaryActions(MenuItem... items) {
        getSecondaryActions().setAll(items);
    }

    /**
     * 指定用于驳回此通知的近端处理器.
     *
     * <p>如果处理器没有为此设定, 关闭按钮将不会出现。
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
