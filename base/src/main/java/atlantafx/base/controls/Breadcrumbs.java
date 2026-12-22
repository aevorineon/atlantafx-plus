/*
 * SPDX-License-Identifier: MIT
 *
 * Copyright (c) 2014, 2020, ControlsFX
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

import java.util.UUID;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ObjectPropertyBase;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.event.EventType;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Control;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Skin;
import javafx.scene.control.TreeItem;
import javafx.scene.layout.Region;
import javafx.util.Callback;
import org.jspecify.annotations.Nullable;

/**
 * 面包屑导航栏。此控件用于显示和浏览
 * 文件系统等具有层级结构的路径。
 *
 * <pre>{@code
 * String[] list = {"Root", "Folder", "file.txt"};
 * BreadCrumbItem<String> selectedCrumb = Breadcrumbs.buildTreeModel(list);
 * Breadcrumbs<String> breadcrumbs = new Breadcrumbs<>(selectedCrumb);
 * }</pre>
 *
 * <p>面包屑包含两种元素：按钮（默认使用
 * {@code Hyperlink}）和分隔符（默认使用 {@code Label}）。可通过
 * 提供相应的工厂自定义这两种元素。
 */
@SuppressWarnings("unused")
public class Breadcrumbs<T> extends Control {

    protected static final String DEFAULT_STYLE_CLASS = "breadcrumbs";

    protected final Callback<BreadCrumbItem<T>, ButtonBase> defaultCrumbNodeFactory =
        item -> new Hyperlink(item.getStringValue());

    protected final Callback<@Nullable BreadCrumbItem<T>, ? extends @Nullable Node> defaultDividerFactory =
        item -> item != null && !item.isLast() ? new Label("/") : null;

    /**
     * 创建空面包屑栏.
     */
    public Breadcrumbs() {
        this(null);
    }

    /**
     * 创建一个面包屑导航栏，将给定的 BreadCrumbItem 用作
     * currently {@link #selectedCrumbProperty()}.
     *
     * @param selectedCrumb 目前选中的 crumb。
     */
    public Breadcrumbs(@Nullable BreadCrumbItem<T> selectedCrumb) {
        getStyleClass().add(DEFAULT_STYLE_CLASS);

        // 面包屑应该是其内容的大小
        setPrefWidth(Region.USE_COMPUTED_SIZE);
        setMaxWidth(Region.USE_PREF_SIZE);
        setPrefHeight(Region.USE_COMPUTED_SIZE);
        setMaxHeight(Region.USE_PREF_SIZE);

        setSelectedCrumb(selectedCrumb);
        setCrumbFactory(defaultCrumbNodeFactory);
        setDividerFactory(defaultDividerFactory);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new BreadcrumbsSkin<>(this);
    }

    /**
     * 从平面列表构造一个树型,然后可以设置
     * 作为要显示的 {@code selectedCrumb} 节点.
     *
     * @param crumbs 用于构建树型的平面值列表
     */
    @SafeVarargs
    public static @Nullable <T> BreadCrumbItem<T> buildTreeModel(T... crumbs) {
        BreadCrumbItem<T> subRoot = null;
        for (T crumb : crumbs) {
            BreadCrumbItem<T> currentNode = new BreadCrumbItem<>(crumb);
            if (subRoot != null) {
                subRoot.getChildren().add(currentNode);
            }
            subRoot = currentNode;
        }
        return subRoot;
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 代表最下端路径节点(最右侧的节点在
     * 面包屑条的条件。然后正在构建完整的路径。
     * 使用树项的 getParent ()。
     *
     * <p>考虑到以下等级:
     * [Root] &gt; [Folder] &gt; [SubFolder] &gt; [file.txt]
     *
     * <p>要显示上面的面包屑条,你必须设置 [file.txt]
     * 树节点为所选的 crumb。
     */
    public final ObjectProperty<@Nullable BreadCrumbItem<T>> selectedCrumbProperty() {
        return selectedCrumb;
    }

    protected final ObjectProperty<@Nullable BreadCrumbItem<T>> selectedCrumb =
        new SimpleObjectProperty<>(this, "selectedCrumb");

    public final @Nullable BreadCrumbItem<T> getSelectedCrumb() {
        return selectedCrumb.get();
    }

    public final void setSelectedCrumb(@Nullable BreadCrumbItem<T> selectedCrumb) {
        this.selectedCrumb.set(selectedCrumb);
    }

    /**
     * 启用或禁用自动导航( 默认被启用).
     * 如果启用自动导航,它将自动导航到
     * 被用户点击的 crumb 表示它将设置
     * {@link #selectedCrumbProperty()} 点击时。
     */
    public final BooleanProperty autoNavigationEnabledProperty() {
        return autoNavigation;
    }

    protected final BooleanProperty autoNavigation =
        new SimpleBooleanProperty(this, "autoNavigationEnabled", true);

    public final boolean isAutoNavigationEnabled() {
        return autoNavigation.get();
    }

    public final void setAutoNavigationEnabled(boolean enabled) {
        autoNavigation.set(enabled);
    }

    /**
     * 面包屑工厂用于创建自定义的面包屑项目。
     * 不接受 null；传入时改用默认工厂。
     * <ul>
     * <li><code>BreadCrumbItem&lt;T&gt;</code> specifies the tree item for creating bread crumb.</li>
     * <li><code>ButtonBase</code> stands for resulting bread crumb node.</li>
     * </ul>
     *
     * <p>使用 {@link BreadCrumbItem#isFirst()} 和 {@link BreadCrumbItem#isLast()}
     * 根据项目的位置创建面包屑。
     */
    public final ObjectProperty<Callback<BreadCrumbItem<T>, ButtonBase>> crumbFactoryProperty() {
        return crumbFactory;
    }

    protected final ObjectProperty<Callback<BreadCrumbItem<T>, ButtonBase>> crumbFactory =
        new SimpleObjectProperty<>(this, "crumbFactory");

    public final void setCrumbFactory(@Nullable Callback<BreadCrumbItem<T>, @Nullable ButtonBase> value) {
        if (value == null) {
            value = defaultCrumbNodeFactory;
        }
        crumbFactoryProperty().set(value);
    }

    public final Callback<BreadCrumbItem<T>, ButtonBase> getCrumbFactory() {
        return crumbFactory.get();
    }

    /**
     * 分隔符工厂用于创建自定义的分隔符实例。
     * 不接受 null；传入时改用默认工厂。
     *
     * <ul>
     * <li><code>BreadCrumbItem&lt;T&gt;</code> specifies the preceding tree item.
     * 此处可为 null，以便在第一项面包屑之前插入分隔符；
     * 例如构建 Unix 路径时。</li>
     * <li><code>? extends Node</code> stands for resulting divider node. It can also be null,
     * 表示不在指定面包屑之后插入分隔符。</li>
     * </ul>
     *
     * <p>使用 {@link BreadCrumbItem#isFirst()} 和 {@link BreadCrumbItem#isLast()}
     * 根据项目的位置创建面包屑。
     */
    public final ObjectProperty<Callback<BreadCrumbItem<T>, ? extends @Nullable Node>> dividerFactoryProperty() {
        return dividerFactory;
    }

    protected final ObjectProperty<Callback<BreadCrumbItem<T>, ? extends @Nullable Node>> dividerFactory =
        new SimpleObjectProperty<>(this, "dividerFactory");

    public final void setDividerFactory(@Nullable Callback<BreadCrumbItem<T>, ? extends @Nullable Node> value) {
        if (value == null) {
            value = defaultDividerFactory;
        }
        dividerFactoryProperty().set(value);
    }

    public final Callback<@Nullable BreadCrumbItem<T>, ? extends @Nullable Node> getDividerFactory() {
        return dividerFactory.get();
    }

    /**
     * 用户选中面包屑时调用的 EventHandler。
     */
    public final ObjectProperty<EventHandler<BreadCrumbActionEvent<T>>> onCrumbActionProperty() {
        return onCrumbAction;
    }

    protected final ObjectProperty<EventHandler<BreadCrumbActionEvent<T>>> onCrumbAction = new ObjectPropertyBase<>() {

        @SuppressWarnings({ "unchecked", "rawtypes" })
        @Override
        protected void invalidated() {
            setEventHandler(BreadCrumbActionEvent.CRUMB_ACTION, (EventHandler<BreadCrumbActionEvent>) (Object) get());
        }

        @Override
        public Object getBean() {
            return Breadcrumbs.this;
        }

        @Override
        public String getName() {
            return "onCrumbAction";
        }
    };

    public final void setOnCrumbAction(EventHandler<BreadCrumbActionEvent<T>> value) {
        onCrumbActionProperty().set(value);
    }

    public final EventHandler<BreadCrumbActionEvent<T>> getOnCrumbAction() {
        return onCrumbActionProperty().get();
    }

    //*************************************************************************

    /**
     * {@code BreadCrumbItem} 扩展{@link TreeItem},提供支持
     * 用于导航分级结构.
     *
     * @param <T> BreadCrumbItem 的值属性类型。
     */
    public static class BreadCrumbItem<T> extends TreeItem<@Nullable T> {

        protected boolean first;
        protected boolean last;

        /**
         * 创建 BreadCrumbItem，并将其值属性设为提供的对象。
         *
         * @param value 用作此 BreadCrumbItem 的值的对象。
         */
        public BreadCrumbItem(@Nullable T value) {
            super(value);
        }

        /**
         * 使用此方法来确定此项是否在开头,
         * 这样你就可以相应地生成面包屑导航.
         */
        public boolean isFirst() {
            return first;
        }

        /**
         * 使用此方法来确定此项目是否在末尾,
         * 这样你就可以相应生成面包屑导航了.
         */
        public boolean isLast() {
            return last;
        }

        protected void setFirst(boolean first) {
            this.first = first;
        }

        protected void setLast(boolean last) {
            this.last = last;
        }

        protected String getStringValue() {
            return getValue() != null ? getValue().toString() : "";
        }
    }

    /**
     * 当一个面包屑被激活时发射的{@code Event}.
     */
    public static class BreadCrumbActionEvent<T> extends Event {

        /**
         * Represents the event type that should be listened to by people who are
         * interested in knowing when the selected crumb has changed. This is accomplished
         * through listening to the {@link Breadcrumbs#selectedCrumbProperty() selected crumb
         * property}.
         */
        public static final EventType<BreadCrumbActionEvent<?>> CRUMB_ACTION
            = new EventType<>("CRUMB_ACTION" + UUID.randomUUID());

        private final BreadCrumbItem<T> selectedCrumb;

        /**
         * 创建可以随后被发射的新事件.
         *
         * @param selectedCrumb 目前选中的 crumb。
         */
        public BreadCrumbActionEvent(BreadCrumbItem<T> selectedCrumb) {
            super(CRUMB_ACTION);
            this.selectedCrumb = selectedCrumb;
        }

        public BreadCrumbItem<T> getSelectedCrumb() {
            return selectedCrumb;
        }
    }
}
