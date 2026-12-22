/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import io.github.aevorineon.atlantafxpuls.controls.PulsChart.AxisRange;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.CrosshairAxes;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.CrosshairOptions;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.CrosshairPosition;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.CrosshairSnap;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Selection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Shape;

/** 本地绘图区的十字线；不改变鼠标拾取、选择或键盘导航。 */
final class ChartCrosshair {
    record Frame(double left, double top, double width, double height, AxisRange xRange, AxisRange yRange,
                 List<String> categories, DoubleFunction<String> xFormat, DoubleFunction<String> yFormat) {
        double right() { return left + width; }
        double bottom() { return top + height; }
        boolean contains(double x, double y) {
            return x >= left && x <= right() && y >= top && y <= bottom();
        }
        int category(double ratio) {
            return categories.isEmpty() ? 0 : Math.max(0, Math.min(categories.size() - 1, (int) (ratio * categories.size())));
        }
        String categoryLabel(int index) { return categories.isEmpty() ? "" : categories.get(index); }
    }

    record Point(Shape shape, Selection key, double x, double y) { }

    private static final String CSS = Objects.requireNonNull(
        ChartCrosshair.class.getResource("chart-crosshair.css")).toExternalForm();
    private final Pane plot;
    private final Consumer<CrosshairPosition> publisher;
    private final Group layer = new Group();
    private final Line vertical = line("puls-chart-crosshair-vertical");
    private final Line horizontal = line("puls-chart-crosshair-horizontal");
    private final Label xLabel = label("puls-chart-crosshair-x");
    private final Label yLabel = label("puls-chart-crosshair-y");
    private final Map<Shape, Point> anchors = new IdentityHashMap<>();
    private CrosshairOptions options = CrosshairOptions.disabled();
    private Frame frame;
    private List<Point> points = List.of();
    private boolean mouseActive;
    private CrosshairPosition shown;

    ChartCrosshair(Pane plot, Consumer<CrosshairPosition> publisher) {
        this.plot = plot;
        this.publisher = publisher;
        layer.getStyleClass().add("puls-chart-crosshair");
        layer.setManaged(false);
        layer.setAutoSizeChildren(false);
        layer.setMouseTransparent(true);
        layer.setVisible(false);
        layer.getChildren().addAll(vertical, horizontal, xLabel, yLabel);
        plot.getStylesheets().add(CSS);
        plot.addEventHandler(MouseEvent.MOUSE_MOVED, this::follow);
        plot.addEventHandler(MouseEvent.MOUSE_DRAGGED, this::follow);
        plot.addEventHandler(MouseEvent.MOUSE_EXITED, _ -> losePointer());
        plot.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) { mouseActive = false; clear(); }
        });
        plot.sceneProperty().addListener((_, _, scene) -> {
            if (scene == null) { mouseActive = false; clear(); }
        });
    }

    void options(CrosshairOptions value) {
        options = value;
        if (value.axes() == CrosshairAxes.NONE) clear();
        for (var line : List.of(vertical, horizontal)) {
            var style = value.lineStyle();
            line.setStroke(style.paint() == null ? Color.SLATEGRAY : style.paint());
            if (style.paint() == null) {
                if (!line.getStyleClass().contains("puls-chart-crosshair-theme-stroke"))
                    line.getStyleClass().add("puls-chart-crosshair-theme-stroke");
            } else line.getStyleClass().remove("puls-chart-crosshair-theme-stroke");
            line.setStrokeWidth(style.width());
            line.setStrokeLineCap(style.lineCap());
            line.getStrokeDashArray().setAll(style.dashes());
            line.setStrokeDashOffset(style.dashOffset());
        }
    }

    void reset() {
        mouseActive = false;
        frame = null;
        points = List.of();
        anchors.clear();
        clear();
    }

    void attach(Frame geometry, List<Point> marks) {
        frame = geometry;
        points = marks;
        for (var point : points) {
            anchors.put(point.shape(), point);
            point.shape().focusVisibleProperty().addListener((_, _, visible) -> focus(point.shape(), visible));
        }
        plot.getChildren().add(layer);
    }

    void focus(Shape shape, boolean visible) {
        if (frame == null || mouseActive) return;
        var point = anchors.get(shape);
        if (visible) {
            if (point != null && frame.contains(point.x(), point.y())) show(point.x(), point.y(), point);
        } else if (shown != null && point != null && Objects.equals(point.key(), shown.selection())) {
            clear();
        }
    }

    private void follow(MouseEvent event) {
        if (frame == null || options.axes() == CrosshairAxes.NONE) return;
        var local = plot.sceneToLocal(event.getSceneX(), event.getSceneY());
        if (local == null || !frame.contains(local.getX(), local.getY())) { losePointer(); return; }
        mouseActive = true;
        double x = local.getX(), y = local.getY();
        Point target = null;
        if (options.snap() != CrosshairSnap.FREE) {
            double best = Double.POSITIVE_INFINITY;
            double bestTie = Double.POSITIVE_INFINITY;
            for (var point : points) {
                if (!frame.contains(point.x(), point.y())) continue;
                double dx = Math.abs(point.x() - x);
                double dy = Math.abs(point.y() - y);
                double score = options.snap() == CrosshairSnap.NEAREST_X ? dx : Math.hypot(dx, dy);
                if (score < best || score == best && dy < bestTie) { target = point; best = score; bestTie = dy; }
            }
        }
        show(target == null ? x : target.x(), target == null ? y : target.y(), target);
    }

    private void losePointer() {
        mouseActive = false;
        for (var point : points) {
            if (point.shape().isFocusVisible() && frame != null && frame.contains(point.x(), point.y())) {
                show(point.x(), point.y(), point);
                return;
            }
        }
        clear();
    }

    private void show(double x, double y, Point target) {
        double xr = (x - frame.left()) / frame.width(), yr = (y - frame.top()) / frame.height();
        int xi = frame.category(xr), yi = frame.category(yr);
        String forced = target == null ? null : target.key().datum().category();
        int categoryIndex = forced == null ? -1 : frame.categories().indexOf(forced);
        if (categoryIndex >= 0) { xi = categoryIndex; yi = categoryIndex; }
        double xv = frame.xRange() == null ? xi : interpolate(frame.xRange(), xr);
        double yv = frame.yRange() == null ? yi : interpolate(frame.yRange(), 1 - yr);
        String xt = frame.xRange() == null ? frame.categoryLabel(xi) : format(frame.xFormat(), xv);
        String yt = frame.yRange() == null ? frame.categoryLabel(yi) : format(frame.yFormat(), yv);
        var position = new CrosshairPosition(xv, yv, xt, yt, target == null ? null : target.key());
        boolean v = options.axes() == CrosshairAxes.VERTICAL || options.axes() == CrosshairAxes.BOTH;
        boolean h = options.axes() == CrosshairAxes.HORIZONTAL || options.axes() == CrosshairAxes.BOTH;
        vertical.setVisible(v);
        horizontal.setVisible(h);
        vertical.setStartX(x); vertical.setEndX(x); vertical.setStartY(frame.top()); vertical.setEndY(frame.bottom());
        horizontal.setStartX(frame.left()); horizontal.setEndX(frame.right()); horizontal.setStartY(y); horizontal.setEndY(y);
        layer.setVisible(true);
        xLabel.setVisible(v && options.readouts() && !xt.isBlank());
        yLabel.setVisible(h && options.readouts() && !yt.isBlank());
        arrangeLabels(x, y, xt, yt);
        shown = position;
        publisher.accept(position);
    }

    private void arrangeLabels(double x, double y, String xt, String yt) {
        double right = frame.right(), bottom = frame.bottom();
        if (xLabel.isVisible()) {
            xLabel.setText(xt);
            xLabel.applyCss();
            double w = Math.min(frame.width(), Math.min(118, xLabel.prefWidth(-1)));
            double h = xLabel.prefHeight(w);
            xLabel.resizeRelocate(Math.max(frame.left(), Math.min(right - w, x - w / 2)), bottom - h - 2, w, h);
        }
        if (yLabel.isVisible()) {
            yLabel.setText(yt);
            yLabel.applyCss();
            double w = Math.min(frame.width(), Math.min(118, yLabel.prefWidth(-1)));
            double h = yLabel.prefHeight(w);
            double py = Math.max(frame.top(), Math.min(bottom - h - 2, y - h / 2));
            if (xLabel.isVisible() && py + h >= xLabel.getLayoutY() && xLabel.getLayoutX() + xLabel.getWidth() > right - w - 1)
                py = Math.max(frame.top(), xLabel.getLayoutY() - h - 2);
            yLabel.resizeRelocate(right - w, py, w, h);
        }
    }

    private void clear() {
        layer.setVisible(false);
        if (shown == null) return;
        shown = null;
        publisher.accept(null);
    }

    private static double interpolate(AxisRange range, double ratio) {
        return range.minimum() + Math.max(0, Math.min(1, ratio)) * (range.maximum() - range.minimum());
    }
    private static String format(DoubleFunction<String> formatter, double value) {
        return Objects.requireNonNullElse(formatter.apply(value), "");
    }
    private static Line line(String style) {
        var line = new Line();
        line.getStyleClass().addAll("puls-chart-crosshair-line", style);
        return line;
    }
    private static Label label(String style) {
        var label = new Label();
        label.getStyleClass().addAll("puls-chart-crosshair-label", style);
        label.setAlignment(Pos.CENTER);
        label.setTextOverrun(OverrunStyle.ELLIPSIS);
        return label;
    }
}
