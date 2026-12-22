/* SPDX-License-Identifier: MIT */

package io.github.aevorineon.atlantafxplus.controls;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.UnaryOperator;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * 在不替换原有控件或皮肤的情况下，逐层装饰未挂载的 JavaFX 节点。
 * 构建顺序由内向外。请把最终结果加入父容器，而不是把原节点重复挂载。
 */
public final class Borders {
    private Borders() {
    }

    public static Builder wrap(Node content) {
        return new Builder(Objects.requireNonNull(content, "content"));
    }

    public static final class Builder {
        private final Node content;
        private final List<UnaryOperator<Node>> layers = new ArrayList<>();
        private boolean built;

        private Builder(Node content) {
            this.content = content;
        }

        /** 添加一层主题线框；颜色、样式、线宽与圆角均可覆盖。 */
        public LineBuilder lineBorder() {
            checkOpen();
            return new LineBuilder(this);
        }

        /** 添加一层透明留白，不禁用内容节点的鼠标或键盘操作。 */
        public SpaceBuilder emptyBorder() {
            checkOpen();
            return new SpaceBuilder(this);
        }

        /** 生成包装节点。一次构建器只挂载一个节点一次。 */
        public Node build() {
            checkOpen();
            if (content.getParent() != null || content.getScene() != null) {
                throw new IllegalStateException("请先从原页面移除要装饰的节点");
            }
            Node result = content;
            for (var layer : layers) {
                result = layer.apply(result);
            }
            built = true;
            return result;
        }

        private void checkOpen() {
            if (built) {
                throw new IllegalStateException("边框已生成，请为下一个节点创建新构建器");
            }
        }

        private Builder add(UnaryOperator<Node> layer) {
            checkOpen();
            layers.add(layer);
            return this;
        }
    }

    public static final class LineBuilder {
        private final Builder owner;
        private Border.Variant variant = Border.Variant.SOLID;
        private Color color;
        private Insets thickness = new Insets(1);
        private Insets padding = new Insets(8);
        private double radius = 6;
        private String title = "";

        private LineBuilder(Builder owner) {
            this.owner = owner;
        }

        public LineBuilder style(Border.Variant value) {
            variant = Objects.requireNonNull(value, "style");
            return this;
        }

        public LineBuilder color(Color value) {
            color = Objects.requireNonNull(value, "color");
            return this;
        }

        public LineBuilder width(double value) {
            return width(new Insets(value));
        }

        public LineBuilder width(Insets value) {
            thickness = checked(value);
            return this;
        }

        public LineBuilder radius(double value) {
            radius = checked(value);
            return this;
        }

        public LineBuilder padding(double value) {
            return padding(new Insets(value));
        }

        public LineBuilder padding(Insets value) {
            padding = checked(value);
            return this;
        }

        public LineBuilder title(String value) {
            title = Objects.requireNonNull(value, "title");
            return this;
        }

        /** 保存这一层的配置，返回外层构建器。 */
        public Builder build() {
            final var label = title;
            final var space = padding;
            String css = "-fx-border-width:" + cssInsets(thickness)
                + ";-fx-border-radius:" + radius + "px"
                + ";-fx-border-style:" + variant.name().toLowerCase(Locale.ROOT)
                + ";-fx-padding:" + cssInsets(space)
                + (color == null ? "" : ";-fx-border-color:" + cssColor(color)) + ";";
            return owner.add(child -> {
                var frame = new Border(child, Border.Variant.SOLID);
                frame.setStyle(css);
                if (label.isBlank()) {
                    return frame;
                }
                var caption = new Label(label);
                caption.setWrapText(true);
                caption.setLabelFor(child);
                return new VBox(4, caption, frame);
            });
        }
    }

    public static final class SpaceBuilder {
        private final Builder owner;
        private Insets padding = new Insets(8);

        private SpaceBuilder(Builder owner) {
            this.owner = owner;
        }

        public SpaceBuilder padding(double value) {
            return padding(new Insets(value));
        }

        public SpaceBuilder padding(Insets value) {
            padding = checked(value);
            return this;
        }

        public Builder build() {
            final var space = padding;
            return owner.add(child -> {
                var frame = new StackPane(child);
                frame.setPadding(space);
                return frame;
            });
        }
    }

    private static Insets checked(Insets value) {
        Objects.requireNonNull(value, "insets");
        checked(value.getTop());
        checked(value.getRight());
        checked(value.getBottom());
        checked(value.getLeft());
        return value;
    }

    private static double checked(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("边框尺寸必须是有限非负数");
        }
        return value;
    }

    private static String cssInsets(Insets value) {
        return value.getTop() + "px " + value.getRight() + "px "
            + value.getBottom() + "px " + value.getLeft() + "px";
    }

    private static String cssColor(Color value) {
        return String.format(Locale.ROOT, "rgba(%d,%d,%d,%.6f)",
            Math.round(value.getRed() * 255), Math.round(value.getGreen() * 255),
            Math.round(value.getBlue() * 255), value.getOpacity());
    }
}
