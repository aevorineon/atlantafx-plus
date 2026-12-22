/*
 * SPDX-License-Identifier: MIT
 *
 * Copyright (c) 2013, 2015, ControlsFX
 * All rights reserved.
 * <p>
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 * * Redistributions of source code must retain the above copyright
 * notice, this list of conditions and the following disclaimer.
 * * Redistributions in binary form must reproduce the above copyright
 * notice, this list of conditions and the following disclaimer in the
 * documentation and/or other materials provided with the distribution.
 * * Neither the name of ControlsFX, any associated website, nor the
 * names of its contributors may be used to endorse or promote products
 * derived from this software without specific prior written permission.
 * <p>
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL CONTROLSFX BE LIABLE FOR ANY
 * DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package atlantafx.base.controls;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.Skin;
import javafx.scene.control.TextField;
import org.jspecify.annotations.Nullable;

/**
 * 一个基础课,人们想要定制一个{@link TextField}
 * 在文本框本身内包含节点,而不放在顶端
 * 输入文本的用户.
 */
public class CustomTextField extends TextField {

    /**
     * 创建一个空的 CustomTextField.
     */
    public CustomTextField() {
        getStyleClass().add("custom-text-field");
    }

    /**
     * 创建带有初始文本的 CustomTextField.
     *
     * @param text 用作文本内容的字符串。
     */
    public CustomTextField(@Nullable String text) {
        this();
        setText(text);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new CustomTextFieldSkin(this) {
            @Override
            public ObjectProperty<@Nullable Node> leftProperty() {
                return CustomTextField.this.leftProperty();
            }

            @Override
            public ObjectProperty<@Nullable Node> rightProperty() {
                return CustomTextField.this.rightProperty();
            }
        };
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 表示放置在文本框左侧的 {@link Node}.
     */
    public final ObjectProperty<@Nullable Node> leftProperty() {
        return left;
    }

    private final ObjectProperty<@Nullable Node> left = new SimpleObjectProperty<>(this, "left");

    /**
     * 返回文本框左侧的 {@link Node}.
     */
    public final @Nullable Node getLeft() {
        return left.get();
    }

    /**
     * 设置放置在文本框左侧的 {@link Node}.
     */
    public final void setLeft(@Nullable Node value) {
        left.set(value);
    }

    /**
     * 表示放置在文本框右侧的 {@link Node}.
     */
    public final ObjectProperty<@Nullable Node> rightProperty() {
        return right;
    }

    private final ObjectProperty<@Nullable Node> right = new SimpleObjectProperty<>(this, "right");

    /**
     * 返回文本框右侧的 {@link Node}.
     */
    public final @Nullable Node getRight() {
        return right.get();
    }

    /**
     * 设置放置在文本框右侧的 {@link Node}.
     */
    public final void setRight(@Nullable Node value) {
        right.set(value);
    }
}
