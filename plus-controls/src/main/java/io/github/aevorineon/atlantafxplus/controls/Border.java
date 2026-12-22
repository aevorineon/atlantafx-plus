/* SPDX-License-Identifier: MIT */

package io.github.aevorineon.atlantafxplus.controls;

import java.util.Locale;
import java.util.Objects;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/** 随主题变化的分隔线与边框。 */
public final class Border extends StackPane {

    public enum Variant { SOLID, DASHED, DOTTED }

    public enum Caption { LEADING, CENTER, TRAILING }

    public Border(Node content, Variant variant) {
        getStyleClass().addAll("ap-border-frame", style(variant));
        getStylesheets().add(stylesheet());
        getChildren().add(Objects.requireNonNull(content));
    }

    public static String stylesheet() {
        return Objects.requireNonNull(Border.class.getResource("media.css")).toExternalForm();
    }

    public static Node rule(Orientation orientation, Variant variant, String caption, Caption position) {
        Objects.requireNonNull(orientation);
        Objects.requireNonNull(position);
        if (orientation == Orientation.VERTICAL) {
            if (caption != null && !caption.isBlank()) {
                throw new IllegalArgumentException("Vertical rules have no caption");
            }
            return line("ap-border-vertical", variant);
        }
        if (caption == null || caption.isBlank()) {
            return line("ap-border-horizontal", variant);
        }
        var label = new Label(caption);
        label.getStyleClass().add("ap-border-caption");
        var before = line("ap-border-horizontal", variant);
        var after = line("ap-border-horizontal", variant);
        HBox.setHgrow(before, position == Caption.LEADING ? Priority.NEVER : Priority.ALWAYS);
        HBox.setHgrow(after, position == Caption.TRAILING ? Priority.NEVER : Priority.ALWAYS);
        var root = new HBox(9, before, label, after);
        root.getStylesheets().add(stylesheet());
        root.setAlignment(Pos.CENTER);
        return root;
    }

    private static Region line(String kind, Variant variant) {
        var node = new Region();
        node.getStyleClass().addAll(kind, style(variant));
        node.getStylesheets().add(stylesheet());
        node.setMouseTransparent(true);
        return node;
    }

    private static String style(Variant variant) {
        return "ap-border-" + Objects.requireNonNull(variant).name().toLowerCase(Locale.ROOT);
    }
}
