/* SPDX-License-Identifier: MIT */

package io.github.aevorineon.atlantafxplus.controls;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.text.TextAlignment;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** 水平或垂直的流程指示器，支持当前、失败及完成状态。 */
public final class Steps extends Region {

    public record Step(String title, String description) {
        public Step {
            Objects.requireNonNull(title);
        }
    }

    private static final PseudoClass ACTIVE = PseudoClass.getPseudoClass("active");
    private static final PseudoClass DONE = PseudoClass.getPseudoClass("done");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");

    private final ReadOnlyIntegerWrapper active = new ReadOnlyIntegerWrapper(this, "activeIndex");
    private final List<Step> items;
    private final Orientation orientation;
    private Pane layout;
    private boolean failed;
    private boolean centered;
    private boolean simple;
    private double gap;
    private BiFunction<Integer, Step, Node> markerFactory;

    public Steps(Orientation orientation, List<Step> values) {
        this.orientation = Objects.requireNonNull(orientation);
        items = List.copyOf(values);
        getStyleClass().add("ap-steps");
        getStylesheets().add(Border.stylesheet());
        setAccessibleRole(AccessibleRole.PARENT);
        replaceLayout();
        active.set(items.isEmpty() ? -1 : 0);
        render();
    }

    public int getActiveIndex() {
        return active.get();
    }

    public ReadOnlyIntegerProperty activeIndexProperty() {
        return active.getReadOnlyProperty();
    }

    public boolean isFailed() {
        return failed;
    }

    public boolean isComplete() {
        return getActiveIndex() == items.size();
    }

    public void setProgress(int index, boolean failure) {
        if (items.isEmpty() ? index != -1 : index < 0 || index > items.size()) {
            throw new IndexOutOfBoundsException(index);
        }
        if (failure && (index < 0 || index == items.size())) {
            throw new IllegalArgumentException("只有当前步骤可设为失败状态");
        }
        failed = failure;
        active.set(index);
        render();
    }

    public Orientation getOrientation() {
        return orientation;
    }

    public boolean isCentered() {
        return centered;
    }

    public void setCentered(boolean value) {
        if (centered != value) {
            centered = value;
            render();
        }
    }

    public boolean isSimple() {
        return simple;
    }

    /** 简洁模式横向排列步骤，忽略说明、居中和自定义间距。 */
    public void setSimple(boolean value) {
        if (simple != value) {
            simple = value;
            pseudoClassStateChanged(PseudoClass.getPseudoClass("simple"), value);
            replaceLayout();
            render();
        }
    }

    public double getGap() {
        return gap;
    }

    public void setGap(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("间距必须是有限的非负数字");
        }
        gap = value;
        replaceLayout();
        render();
    }

    /** 工厂接收从零开始的索引和步骤资料；每次返回新的节点或 null 以保留默认标记。 */
    public void setMarkerFactory(BiFunction<Integer, Step, Node> factory) {
        markerFactory = factory;
        render();
    }

    private boolean isVertical() {
        return orientation == Orientation.VERTICAL && !simple;
    }

    private void replaceLayout() {
        if (isVertical()) {
            layout = new VBox(gap);
        } else {
            var row = new HBox(simple ? 5 : gap);
            row.setAlignment(Pos.TOP_CENTER);
            layout = row;
        }
        getChildren().setAll(layout);
    }

    private void render() {
        List<Node> rows = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            var item = items.get(i);
            boolean done = i < active.get(), current = i == active.get(), last = i == items.size() - 1;
            var customMarker = markerFactory == null ? null : markerFactory.apply(i, item);
            var mark = new Label(customMarker == null
                ? done ? "✓" : current && failed ? "!" : Integer.toString(i + 1) : null, customMarker);
            mark.getStyleClass().add("ap-step-marker");
            if (customMarker != null) {
                mark.getStyleClass().add("ap-step-custom-marker");
                customMarker.getStyleClass().add("ap-step-marker-glyph");
            }
            var title = new Label(item.title());
            title.setWrapText(true);
            title.getStyleClass().add("ap-step-title");
            var words = new VBox(4, title);
            words.getStyleClass().add("ap-step-words");
            if (!simple && item.description() != null && !item.description().isBlank()) {
                var desc = new Label(item.description());
                desc.setWrapText(true);
                desc.getStyleClass().add("ap-step-description");
                words.getChildren().add(desc);
            }

            Pane row;
            if (simple) {
                var line = new HBox(6, mark, words);
                line.setAlignment(Pos.CENTER_LEFT);
                row = line;
            } else if (isVertical()) {
                var tail = track(true, done, !last);
                var column = new VBox(mark, tail);
                column.setAlignment(Pos.TOP_CENTER);
                VBox.setVgrow(tail, Priority.ALWAYS);
                HBox.setHgrow(words, Priority.ALWAYS);
                var line = new HBox(12, column, words);
                line.getStyleClass().add("ap-step-vertical-row");
                line.setAlignment(Pos.TOP_LEFT);
                row = line;
            } else {
                var tail = track(false, done, !last);
                var head = new HBox(mark, tail);
                HBox.setHgrow(tail, Priority.ALWAYS);
                if (centered) {
                    var before = track(false, i - 1 < active.get(), i > 0);
                    head.getChildren().addFirst(before);
                    HBox.setHgrow(before, Priority.ALWAYS);
                    words.setAlignment(Pos.TOP_CENTER);
                    for (var child : words.getChildren()) ((Label) child).setTextAlignment(TextAlignment.CENTER);
                }
                head.setAlignment(centered ? Pos.CENTER : Pos.CENTER_LEFT);
                var column = new VBox(8, head, words);
                column.setAlignment(centered ? Pos.TOP_CENTER : Pos.TOP_LEFT);
                column.setPrefWidth(104); // 在窗口宽度内均分列宽；内容按该列宽换行。
                row = column;
            }
            row.getStyleClass().add("ap-step-row");
            row.pseudoClassStateChanged(ACTIVE, current);
            row.pseudoClassStateChanged(DONE, done);
            row.pseudoClassStateChanged(FAILED, current && failed);
            row.setAccessibleText(item.title() + (done ? "（已完成）"
                : current ? failed ? "（失败）" : "（当前）" : "（未开始）"));
            HBox.setHgrow(row, Priority.ALWAYS);
            rows.add(row);
            if (simple && !last) {
                var arrow = new Label("›");
                arrow.getStyleClass().add("ap-step-next");
                rows.add(arrow);
            }
        }
        layout.getChildren().setAll(rows);
        requestLayout();
    }

    /** 连接线保留端点布局，即使这一侧并不绘制。 */
    private static Region track(boolean vertical, boolean done, boolean visible) {
        var track = new Region();
        track.getStyleClass().addAll("ap-step-track", vertical ? "ap-step-track-vertical" : "ap-step-track-horizontal");
        track.pseudoClassStateChanged(DONE, done);
        track.setVisible(visible);
        return track;
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computePrefWidth(double h) {
        return snappedLeftInset() + layout.prefWidth(h) + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double w) {
        double width = w < 0 ? -1 : Math.max(0, w - snappedLeftInset() - snappedRightInset());
        return snappedTopInset() + layout.prefHeight(width) + snappedBottomInset();
    }

    @Override
    protected double computeMinHeight(double w) {
        return computePrefHeight(w);
    }

    @Override
    protected void layoutChildren() {
        layout.resizeRelocate(snappedLeftInset(), snappedTopInset(),
            Math.max(0, getWidth() - snappedLeftInset() - snappedRightInset()),
            Math.max(0, getHeight() - snappedTopInset() - snappedBottomInset()));
    }
}
