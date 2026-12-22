/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import java.util.List;
import javafx.beans.InvalidationListener;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

/** 移动到另外一个 Scene 的浮层仍跟随宿主的主题；关闭时解除监听。 */
final class PlusPopupTheme {
    private PlusPopupTheme() {}

    static void follow(Window floating, Scene source) {
        if (source == null || floating.getScene() == null) return;
        Scene target = floating.getScene();
        InvalidationListener update = _ -> {
            List<String> styles = source.getStylesheets().stream().distinct().toList();
            if (!target.getStylesheets().equals(styles)) target.getStylesheets().setAll(styles);
            String theme = source.getUserAgentStylesheet();
            if (!java.util.Objects.equals(target.getUserAgentStylesheet(), theme))
                target.setUserAgentStylesheet(theme);
        };
        update.invalidated(source.userAgentStylesheetProperty());
        source.getStylesheets().addListener(update);
        source.userAgentStylesheetProperty().addListener(update);
        floating.addEventHandler(WindowEvent.WINDOW_HIDDEN, new EventHandler<>() {
            @Override public void handle(WindowEvent event) {
                source.getStylesheets().removeListener(update);
                source.userAgentStylesheetProperty().removeListener(update);
                floating.removeEventHandler(WindowEvent.WINDOW_HIDDEN, this);
            }
        });
    }
}
