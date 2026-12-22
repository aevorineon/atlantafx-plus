/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.control.Skin;
import org.jspecify.annotations.Nullable;

/**
 * 可在各种情况下使用的多功能容器,例如标题,
 * 文本、对话框等。它包括一个标题,以提供简短的概览
 * 或信息的背景。
 * 更详细的内容,而页脚可能包含附加动作或
 * information.
 */
public class Card extends Control {

    /**
     * 创建一个空的 Card.
     */
    public Card() {
        super();
        getStyleClass().add("card");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new CardSkin(this);
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 代表卡片头节点.
     */
    public ObjectProperty<@Nullable Node> headerProperty() {
        return header;
    }

    private final ObjectProperty<@Nullable Node> header = new SimpleObjectProperty<>(this, "header");

    public @Nullable Node getHeader() {
        return header.get();
    }

    public void setHeader(@Nullable Node header) {
        this.header.set(header);
    }

    /**
     * 代表卡片的副标题节点.
     */
    public final ObjectProperty<@Nullable Node> subHeaderProperty() {
        return subHeader;
    }

    private final ObjectProperty<@Nullable Node> subHeader = new SimpleObjectProperty<>(this, "subHeader");

    public @Nullable Node getSubHeader() {
        return subHeader.get();
    }

    public void setSubHeader(@Nullable Node subHeader) {
        this.subHeader.set(subHeader);
    }

    /**
     * 代表卡片的正文节点.
     */
    public ObjectProperty<@Nullable Node> bodyProperty() {
        return body;
    }

    private final ObjectProperty<@Nullable Node> body = new SimpleObjectProperty<>(this, "body");

    public @Nullable Node getBody() {
        return body.get();
    }

    public void setBody(@Nullable Node body) {
        this.body.set(body);
    }

    /**
     * 代表卡片的页脚节点.
     */
    public ObjectProperty<@Nullable Node> footerProperty() {
        return footer;
    }

    private final ObjectProperty<@Nullable Node> footer = new SimpleObjectProperty<>(this, "footer");

    public @Nullable Node getFooter() {
        return footer.get();
    }

    public void setFooter(@Nullable Node footer) {
        this.footer.set(footer);
    }
}
