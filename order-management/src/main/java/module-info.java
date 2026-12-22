/* SPDX-License-Identifier: MIT */
/** 与原始采样器独立运行的 AtlantaFX PLUS MVVM 快速开发脚手架。 */
module atlantafx.orders {
    requires javafx.controls;
    requires java.desktop;
    requires atlantafx.base;
    requires atlantafx.spins;
    requires io.github.aevorineon.atlantafxpuls.controls;
    requires java.prefs;

    exports atlantafx.orders;
    exports atlantafx.orders.domain;
    exports atlantafx.orders.scaffold.access;
    exports atlantafx.orders.scaffold.mvvm;
    exports atlantafx.orders.scaffold.shell;
    exports atlantafx.orders.scaffold.ui;
}
