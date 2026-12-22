/* SPDX-License-Identifier: MIT */

package atlantafx.decorations;

import java.util.Objects;
import javafx.scene.control.Control;
import javafx.scene.control.Skin;
import javafx.scene.layout.HeaderBar;
import javafx.scene.layout.HeaderButtonType;

/**
 * 代表给定 {@link HeaderButtonType} 的页眉按钮组件。
 */
@SuppressWarnings("deprecation") // 预览功能
public class HeaderButton extends Control {

    private final HeaderButtonType type;

    /**
     * Constructs a HeaderButton with the specified HeaderButtonType.
     *
     * @param type 标题按钮的类型; 不得为 null
     * @throws NullPointerException if the type is null
     */
    public HeaderButton(HeaderButtonType type) {
        super();

        Objects.requireNonNull(type, "HeaderButtonType type must not be null");
        this.type = type;

        getStyleClass().add("header-button");
        HeaderBar.setButtonType(this, type);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Skin<?> createDefaultSkin() {
        return new HeaderButtonSkin(this);
    }

    /**
     * 返回信头按钮的类型。
     */
    public HeaderButtonType getType() {
        return type;
    }
}
