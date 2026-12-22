/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import java.util.Objects;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ContentDisplay;
import javafx.scene.shape.SVGPath;

/** 无文字图标的关闭按钮；自带局部样式，不影响应用内的其他按钮。 */
public final class PlusCloseButton {

    private static final PseudoClass ATLANTA = PseudoClass.getPseudoClass("atlanta");
    private static final String CLASS = "plus-close-button";

    private PlusCloseButton() {}

    /** 创建 28 px 关闭按钮，保留原生 Button 键盘与无障碍行为。 */
    public static Button create(String accessibleText) {
        String label = Objects.requireNonNull(accessibleText, "accessibleText").strip();
        if (label.isEmpty()) {
            throw new IllegalArgumentException("关闭按钮必须提供无障碍名称");
        }
        var glyph = new SVGPath();
        glyph.setContent("M 2 2 L 12 12 M 12 2 L 2 12");
        glyph.getStyleClass().add("plus-close-glyph");
        glyph.setMouseTransparent(true);

        var button = new Button();
        button.setAccessibleText(label);
        button.setGraphic(glyph);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.getStyleClass().add("plus-close-compact");
        return style(button);
    }

    /**
     * 为已有图标按钮应用状态样式，保留它自己的尺寸、图标、动作和无障碍名称。
     * 在 JavaFX 应用线程调用；重复应用不会注册重复监听器。
     */
    public static <T extends ButtonBase> T style(T button) {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("请在 JavaFX 应用线程设置关闭按钮");
        }
        Objects.requireNonNull(button, "button");
        var resource = stylesheet();
        if (!button.getStyleClass().contains(CLASS)) {
            button.getStyleClass().add(CLASS);
        }
        if (!button.getStylesheets().contains(resource)) {
            button.getStylesheets().add(resource);
            trackTheme(button);
        }
        updateTheme(button, button.getScene());
        return button;
    }

    public static String stylesheet() {
        return Objects.requireNonNull(PlusCloseButton.class.getResource("close-button.css")).toExternalForm();
    }

    static void trackTheme(Node node) {
        ChangeListener<String> theme = (_, old, value) -> updateTheme(node, node.getScene());
        ListChangeListener<String> styles = _ -> updateTheme(node, node.getScene());
        node.sceneProperty().addListener((_, old, scene) -> {
            if (old != null) {
                old.userAgentStylesheetProperty().removeListener(theme);
                old.getStylesheets().removeListener(styles);
            }
            if (scene != null) {
                scene.userAgentStylesheetProperty().addListener(theme);
                scene.getStylesheets().addListener(styles);
            }
            updateTheme(node, scene);
        });
        if (node.getScene() != null) {
            node.getScene().userAgentStylesheetProperty().addListener(theme);
            node.getScene().getStylesheets().addListener(styles);
        }
        updateTheme(node, node.getScene());
    }

    private static void updateTheme(Node node, Scene scene) {
        String url = scene == null ? null : scene.getUserAgentStylesheet();
        if (url == null) url = Application.getUserAgentStylesheet();
        node.pseudoClassStateChanged(ATLANTA, url != null && url.contains("/atlantafx/base/theme/"));
    }
}
