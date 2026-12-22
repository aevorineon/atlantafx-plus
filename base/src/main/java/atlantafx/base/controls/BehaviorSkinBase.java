/*
 * SPDX-License-Identifier: MIT
 *
 * Copyright (c) 2010, 2014, Oracle and/or its affiliates. All rights reserved.
 * ORACLE PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 */

package atlantafx.base.controls;

import javafx.beans.value.ObservableValue;
import javafx.scene.control.Control;
import javafx.scene.control.SkinBase;

import java.util.function.Consumer;

/**
 * 界定用户视觉表现的基本执行类
 * 需要处理平台事件从而能够接受的界面控制
 * advantage of using the Behavior API.
 *
 * <p>Note: This is an excerpt of the private Behavior API from the JavaFX codebase.
 * 它作为实施某些控制的一个兼容层,尽管它
 * 也可以对新的控制有用。
 */
public abstract class BehaviorSkinBase<C extends Control, B extends BehaviorBase<C, ?>> extends SkinBase<C> {

    protected B behavior; // late non-null

    /**
     * Constructor for all BehaviorSkinBase instances.
     *
     * @param control 此皮肤应附加的控件。
     */
    protected BehaviorSkinBase(C control) {
        super(control);
        behavior = createDefaultBehavior();
    }

    /**
     * 一种抽象的方法,用于创建此皮肤使用的行为实例.
     */
    public abstract B createDefaultBehavior();

    /**
     * 获得与此皮肤相联的控制.
     *
     * @return 这皮肤的控制。
     */
    public C getControl() {
        return getSkinnable();
    }

    /**
     * 获得与这皮肤相关的行为.
     *
     * @return 这皮肤的行为。
     */
    public B getBehavior() {
        return behavior;
    }

    /**
     * 解开所有属性,在处理皮肤之前删除任何听众.
     * 不需要删除已注册的监听器
     * {@link SkinBase#registerChangeListener(ObservableValue, Consumer)} method,
     * 因为它将自动从处置方法中完成。
     */
    protected void unregisterListeners() {
        // 遗产
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("ALL")
    public void dispose() {
        unregisterListeners();

        // 未注册的弱听器并删除对控件的引用
        super.dispose();

        // 清理行为
        if (behavior != null) {
            behavior.dispose();
            behavior = null;
        }
    }
}
