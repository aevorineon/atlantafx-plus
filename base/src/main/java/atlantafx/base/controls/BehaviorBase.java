/*
 * SPDX-License-Identifier: MIT
 *
 * Copyright (c) 2010, 2014, Oracle and/or its affiliates. All rights reserved.
 * ORACLE PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 */

package atlantafx.base.controls;

import javafx.scene.control.Control;
import javafx.scene.control.SkinBase;

/**
 * 包含皮肤的行为交互逻辑。主要功能
 * in BehaviorBase revolves around infrastructure for resolving events into
 * function calls. A BehaviorBase implementation will usually contain logic for
 * 基于主机平台处理关键事件,以及针对特定视图
 * 用于处理鼠标和密钥及其他输入事件的函数。
 *
 * <p>Although BehaviorBase is typically used as a base class, it is not abstract and
 * several skins instantiate an instance of BehaviorBase directly.
 *
 * <p>Note: This is an excerpt of the private Behavior API from the JavaFX codebase.
 * 它作为实施某些控制的一个兼容层,尽管它
 * 也可以对新的控制有用。
 */
public class BehaviorBase<C extends Control, S extends SkinBase<C>> {

    private C control;
    private S skin;

    /**
     * Constructor for all BehaviorBase instances.
     *
     * @param control 此皮肤应附加的控件。
     * @param skin    控制器所用的皮肤.
     */
    protected BehaviorBase(C control, S skin) {
        this.control = control;
        this.skin = skin;
    }

    /**
     * 获得与此行为相关的控制.
     *
     * @return 对这种行为的控制。
     */
    public C getControl() {
        return control;
    }

    /**
     * 得到与这种行为相关的皮肤.
     *
     * @return 对这种行为的控制。
     */
    public S getSkin() {
        return skin;
    }

    /**
     * 由 {@link SkinBase#dispose()} 调用，用于清理交互行为状态.
     */
    @SuppressWarnings("ALL")
    public void dispose() {
        this.control = null;
        this.skin = null;
    }
}
