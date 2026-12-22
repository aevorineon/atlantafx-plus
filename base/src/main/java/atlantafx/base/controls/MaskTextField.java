/*
 * SPDX-License-Identifier: MIT
 *
 * Copyright (c) 2013, 2016, Oracle and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation.  Oracle designates this
 * particular file as subject to the "Classpath" exception as provided
 * by Oracle in the LICENSE file that accompanied this code.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 *
 * Please contact Oracle, 500 Oracle Parkway, Redwood Shores, CA 94065 USA
 * or visit www.oracle.com if you need additional information or have any
 * questions.
 */

package atlantafx.base.controls;

import atlantafx.base.util.MaskChar;
import atlantafx.base.util.MaskTextFormatter;
import atlantafx.base.util.SimpleMaskChar;
import java.util.List;
import java.util.Objects;
import javafx.beans.NamedArg;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import org.jspecify.annotations.Nullable;

/**
 * 用于即时 {@link CustomTextField} 并带有以下一词的便利包装器:
 * {@code MaskTextFormatter}. 补充资料请参见:
 * {@link MaskTextFormatter} documentation.
 */
public class MaskTextField extends CustomTextField {

    /**
     * 对可编辑掩码属性所做的这些处理仅为兼容 SceneBuilder
     * 没有无参数构造器就无法工作。它需要使物值可变
     * 而且,这并没有真正经过检验,也从未打算得到支持。
     * 属性不受文字字段对属性的约束,设置
     * 后者可以手动导致内存出漏.
     */
    protected final StringProperty mask = new SimpleStringProperty(this, "mask");

    protected final ReadOnlyObjectWrapper<@Nullable MaskTextFormatter> formatter =
        new ReadOnlyObjectWrapper<>(this, "formatter");

    /**
     * 创建空的 MaskTextField。
     */
    public MaskTextField() {
        super("");
        init();
    }

    /**
     * 使用指定的输入掩码创建空的 MaskTextField。
     *
     * <p> 输入口罩被指定为必须跟随
     * {@link MaskTextFormatter}文件中说明的规则。
     *
     * @param mask 输入口罩.
     */
    public MaskTextField(@NamedArg("mask") String mask) {
        this("", mask);
    }

    /**
     * 使用初始文本及指定的输入掩码创建 MaskTextField。
     *
     * <p> 输入口罩被指定为必须跟随
     * {@link MaskTextFormatter}文件中说明的规则。
     *
     * @param text 用作文本内容的字符串。
     * @param mask 输入口罩.
     */
    private MaskTextField(@NamedArg("text") @Nullable String text,
                          @NamedArg("mask") String mask) {
        super(Objects.requireNonNullElse(text, ""));

        formatter.set(MaskTextFormatter.create(this, mask));
        setMask(mask); // 仅在创建用于校验的前题后设置掩码
        init();
    }

    /**
     * 使用初始文本及指定的输入掩码创建 MaskTextField。
     *
     * <p> 输入口罩被指定为 {@code MaskChar} 的列表。您可以使用
     * 作为默认执行的{@link SimpleMaskChar}。
     *
     * @param text 用作文本内容的字符串。
     * @param mask 输入口罩.
     */
    public MaskTextField(@Nullable String text, List<MaskChar> mask) {
        super(Objects.requireNonNullElse(text, ""));

        formatter.set(MaskTextFormatter.create(this, mask));
        setMask(null);
        init();
    }

    protected void init() {
        mask.addListener((_, _, val) -> {
            // 这将用占位符掩码取代当前文本值,
            // 因此 SceneBuilder 中既不会显示文本，也不会显示提示。
            formatter.set(val != null ? MaskTextFormatter.create(this, val) : null);
        });
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 代表输入口罩.
     *
     * <p>MaskTextField 支持把输入掩码指定为字符串，
     * 也支持指定为 {@code MaskChar} 列表。这两种格式无法相互转换，因此，
     * 如果输入掩码被指定为 {@code MaskChar} 的列表,此属性将返回
     * 值为 null。
     */
    public StringProperty maskProperty() {
        return mask;
    }

    public @Nullable String getMask() {
        return mask.get();
    }

    public void setMask(@Nullable String mask) {
        this.mask.set(mask);
    }
}
