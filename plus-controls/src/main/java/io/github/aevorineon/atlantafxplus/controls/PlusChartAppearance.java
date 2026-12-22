/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import java.util.List;
import java.util.Objects;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.paint.Paint;

/**
 * 可复用的图表外观快照。未指定的颜色跟随 AtlantaFX CSS；所有数值均为 JavaFX 逻辑像素。
 * 更换配置使用 {@link PlusChart#setAppearance(PlusChartAppearance)}，不修改系列或选择。
 */
public record PlusChartAppearance(Layout layout, Legend legend, Axes axes, Marks marks, List<Paint> palette) {
    public PlusChartAppearance {
        Objects.requireNonNull(layout, "layout");
        Objects.requireNonNull(legend, "legend");
        Objects.requireNonNull(axes, "axes");
        Objects.requireNonNull(marks, "marks");
        palette = List.copyOf(Objects.requireNonNull(palette, "palette"));
    }

    public static PlusChartAppearance defaults() {
        return new PlusChartAppearance(Layout.defaults(), Legend.defaults(), Axes.defaults(), Marks.defaults(), List.of());
    }

    public PlusChartAppearance withLayout(Layout value) { return new PlusChartAppearance(value, legend, axes, marks, palette); }
    public PlusChartAppearance withLegend(Legend value) { return new PlusChartAppearance(layout, value, axes, marks, palette); }
    public PlusChartAppearance withAxes(Axes value) { return new PlusChartAppearance(layout, legend, value, marks, palette); }
    public PlusChartAppearance withMarks(Marks value) { return new PlusChartAppearance(layout, legend, axes, value, palette); }
    public PlusChartAppearance withPalette(List<Paint> value) { return new PlusChartAppearance(layout, legend, axes, marks, value); }

    /** contentInsets 为 CSS/Region 内边距之外的附加留白，不用于绘制背景和描边。 */
    public record Layout(Insets contentInsets, double headingGap, double legendGap, boolean titleVisible,
                         boolean subtitleVisible) {
        public Layout {
            Objects.requireNonNull(contentInsets, "contentInsets");
            bounded(contentInsets.getTop(), 0, 128, "contentInsets.top");
            bounded(contentInsets.getRight(), 0, 128, "contentInsets.right");
            bounded(contentInsets.getBottom(), 0, 128, "contentInsets.bottom");
            bounded(contentInsets.getLeft(), 0, 128, "contentInsets.left");
            bounded(headingGap, 0, 48, "headingGap");
            bounded(legendGap, 0, 48, "legendGap");
        }
        public static Layout defaults() { return new Layout(Insets.EMPTY, 2, 3, true, true); }
        public Layout withContentInsets(Insets value) { return new Layout(value, headingGap, legendGap, titleVisible, subtitleVisible); }
        public Layout withSpacing(double heading, double legend) { return new Layout(contentInsets, heading, legend, titleVisible, subtitleVisible); }
        public Layout withHeadings(boolean title, boolean subtitle) { return new Layout(contentInsets, headingGap, legendGap, title, subtitle); }
    }

    public record Legend(Pos alignment, double horizontalGap, double verticalGap, double swatchRadius,
                         double maxPlotFraction) {
        public Legend {
            Objects.requireNonNull(alignment, "alignment");
            bounded(horizontalGap, 0, 48, "horizontalGap");
            bounded(verticalGap, 0, 48, "verticalGap");
            bounded(swatchRadius, 1, 24, "swatchRadius");
            bounded(maxPlotFraction, .05, .65, "maxPlotFraction");
        }
        public static Legend defaults() { return new Legend(Pos.TOP_LEFT, 6, 4, 4, .29); }
        public Legend withAlignment(Pos value) { return new Legend(value, horizontalGap, verticalGap, swatchRadius, maxPlotFraction); }
        public Legend withSpacing(double horizontal, double vertical) {
            return new Legend(alignment, horizontal, vertical, swatchRadius, maxPlotFraction);
        }
        public Legend withSwatchRadius(double value) { return new Legend(alignment, horizontalGap, verticalGap, value, maxPlotFraction); }
        public Legend withMaxPlotFraction(double value) { return new Legend(alignment, horizontalGap, verticalGap, swatchRadius, value); }
    }

    /** 刻度段数的默认值为 4（两端在内共 5 个值）。null 颜色表示取当前主题。 */
    public record Axes(int tickIntervals, boolean labelsVisible, double categoryLabelMinSpacing,
                       Paint axisPaint, Paint gridPaint, Paint referencePaint) {
        public Axes {
            if (tickIntervals < 1 || tickIntervals > 24) throw new IllegalArgumentException("tickIntervals 要在 1 到 24 之间");
            bounded(categoryLabelMinSpacing, 8, 128, "categoryLabelMinSpacing");
        }
        public static Axes defaults() { return new Axes(4, true, 38, null, null, null); }
        public Axes withTickIntervals(int value) {
            return new Axes(value, labelsVisible, categoryLabelMinSpacing, axisPaint, gridPaint, referencePaint);
        }
        public Axes withLabelsVisible(boolean value) {
            return new Axes(tickIntervals, value, categoryLabelMinSpacing, axisPaint, gridPaint, referencePaint);
        }
        public Axes withCategoryLabelMinSpacing(double value) {
            return new Axes(tickIntervals, labelsVisible, value, axisPaint, gridPaint, referencePaint);
        }
        public Axes withPaints(Paint axis, Paint grid, Paint reference) {
            return new Axes(tickIntervals, labelsVisible, categoryLabelMinSpacing, axis, grid, reference);
        }
    }

    /** 共享标记尺寸及不透明度；各类型的专用属性仍由对应组件配置。 */
    public record Marks(double pointRadius, double barCorner, double columnFill, double areaOpacity, double bubbleOpacity) {
        public Marks {
            bounded(pointRadius, 1, 24, "pointRadius");
            bounded(barCorner, 0, 24, "barCorner");
            bounded(columnFill, .05, 1, "columnFill");
            bounded(areaOpacity, 0, 1, "areaOpacity");
            bounded(bubbleOpacity, 0, 1, "bubbleOpacity");
        }
        public static Marks defaults() { return new Marks(4.5, 4, .73, .19, .68); }
        public Marks withPointRadius(double value) { return new Marks(value, barCorner, columnFill, areaOpacity, bubbleOpacity); }
        public Marks withBarCorner(double value) { return new Marks(pointRadius, value, columnFill, areaOpacity, bubbleOpacity); }
        public Marks withColumnFill(double value) { return new Marks(pointRadius, barCorner, value, areaOpacity, bubbleOpacity); }
        public Marks withAreaOpacity(double value) { return new Marks(pointRadius, barCorner, columnFill, value, bubbleOpacity); }
        public Marks withBubbleOpacity(double value) { return new Marks(pointRadius, barCorner, columnFill, areaOpacity, value); }
    }

    static void bounded(double value, double minimum, double maximum, String field) {
        if (!Double.isFinite(value) || value < minimum || value > maximum)
            throw new IllegalArgumentException(field + " 要在 " + minimum + " 到 " + maximum + " 之间");
    }
}
