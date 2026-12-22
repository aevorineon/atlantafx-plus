/* SPDX-License-Identifier: MIT */

package atlantafx.base.layout;

import atlantafx.base.controls.ModalPane;
import java.util.Objects;
import javafx.beans.NamedArg;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import org.jspecify.annotations.Nullable;

/**
 * 专门控制器(或布局),用于控制{@link ModalPane}
 * 对话框内容。它包括关闭按钮出框并允许
 * 增加任意儿童。
 *
 * <p>The ModalBox is derived from the {@link AnchorPane}, so it inherits the same API.
 * 只要确定你没有在使用时删除关闭按钮.
 */
public class ModalBox extends AnchorPane {

    protected final StackPane closeButton = new StackPane();
    protected final StackPane closeButtonIcon = new StackPane();
    protected final @Nullable String selector;
    protected @Nullable ModalPane modalPane;

    /**
     * 创建 ModalBox 版式.
     */
    public ModalBox() {
        this((String) null);
    }

    /**
     * 与给定的孩子创建 ModalBox 版式.
     *
     * @param children 此窗格初始包含的子节点。
     */
    public ModalBox(Node... children) {
        this((String) null, children);
    }

    /**
     * 创建带有给定子的 ModalBox 版式并绑定
     * the close handler to a ModalPane via CSS selector. When user clicks
     * 在关闭按钮上,它通过指定的程序进行 ModalPane 搜索
     * 选择器和自动调用 {@link ModalPane#hide()} 方法。
     *
     * @param selector ModalPane平面 CSS 选择器.
     * @param children 此窗格初始包含的子节点。
     */
    public ModalBox(@Nullable @NamedArg("selector") String selector, Node... children) {
        super(children);

        this.selector = selector;
        this.modalPane = null;

        createLayout();
    }

    /**
     * 创建带有给定子的 ModalBox 版式并绑定
     * 关闭处理器到 ModalPane.当用户点击关闭按钮时,
     * 它自动称为 {@link ModalPane#hide()} 方法。
     *
     * @param modalPane ModalPane平面 CSS 选择器.
     * @param children  此窗格初始包含的子节点。
     */
    public ModalBox(@Nullable ModalPane modalPane, Node... children) {
        super(children);

        this.selector = null;
        this.modalPane = modalPane;

        createLayout();
    }

    /**
     * 在关闭按钮前添加指定节点到 ModalBox.
     *
     * <p>否则,如果添加的节点占用了 ModalBox 的全部大小
     * 和 {@link Node#isMouseTransparent()}是 false,然后关闭按钮
     * 将不会接收鼠标事件,因此将无法点击。
     *
     * @param node 所要加之节点.
     */
    public void addContent(Node node) {
        Objects.requireNonNull(node, "Node cannot be null.");
        getChildren().add(getChildren().indexOf(closeButton), node);
    }

    /**
     * 手动关闭 ModalBox 以防有人需要使用它们
     * 拥有关闭按钮.
     */
    public void close() {
        handleClose();
    }

    protected void createLayout() {
        closeButton.getStyleClass().add("close-button");
        closeButton.getChildren().setAll(closeButtonIcon);
        closeButton.setOnMouseClicked(_ -> handleClose());

        closeButtonIcon.getStyleClass().add("icon");

        getStyleClass().add("modal-box");
        getChildren().add(closeButton);
        setCloseButtonPosition();
    }

    protected void setCloseButtonPosition() {
        setTopAnchor(closeButton, 10d);
        setRightAnchor(closeButton, 10d);
    }

    protected void handleClose() {
        if (modalPane != null) {
            modalPane.hide(clearOnClose.get());
        } else if (selector != null && getScene() != null) {
            if (getScene().lookup(selector) instanceof ModalPane mp) {
                // 缓存模态窗格, 以便只执行一次搜索
                modalPane = mp;
                modalPane.hide(clearOnClose.get());
            }
        }

        // 呼叫用户指定的近端处理器
        var handler = onClose.get();
        if (handler != null) {
            handler.handle(new Event(Event.ANY));
        }
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 代表用户的属性指定了近端处理器.
     *
     * <p> 注意,如果您还指定了 ModalPane 实例或 CSS 选择器,
     * 此处理器将在默认的关闭处理器后执行。因此,您
     * 可以使用它来执行对话框关闭时的任意动作。
     */
    public ObjectProperty<@Nullable EventHandler<? super Event>> onCloseProperty() {
        return onClose;
    }

    protected final ObjectProperty<@Nullable EventHandler<? super Event>> onClose =
        new SimpleObjectProperty<>(this, "onClose");

    public @Nullable EventHandler<? super Event> getOnClose() {
        return onClose.get();
    }

    public void setOnClose(EventHandler<? super Event> onClose) {
        this.onClose.set(onClose);
    }

    /**
     * 指定关闭后是否删除(清除) ModalPane 内容.
     *
     * @see ModalPane#hide(boolean)
     */
    public BooleanProperty clearOnCloseProperty() {
        return clearOnClose;
    }

    protected final BooleanProperty clearOnClose = new SimpleBooleanProperty(this, "clearOnClose");

    public boolean isClearOnClose() {
        return clearOnClose.get();
    }

    public void setClearOnClose(boolean clearOnClose) {
        this.clearOnClose.set(clearOnClose);
    }
}
