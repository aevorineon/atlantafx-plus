/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.IntConsumer;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;

/** 在同一界面内逐步标示节点，支持模态遮罩和非模态提示。 */
public final class Tour {
    public record Stop(Node target, String heading, String hint) {
        public Stop {
            Objects.requireNonNull(heading);
            Objects.requireNonNull(hint);
        }

        /** 不指向控件的步骤，显示在当前场景中心。 */
        public Stop(String heading, String hint) {
            this(null, heading, hint);
        }
    }

    private static final PseudoClass TARGET = PseudoClass.getPseudoClass("ap-tour-target");
    private final List<Stop> stops;
    private final Label heading = new Label(), hint = new Label(), count = new Label();
    private final Button previous = new Button("上一步"), next = new Button();
    private final Button close = PulsCloseButton.create("退出引导");
    private final StackPane indicator = new StackPane(count);
    private final AnchoredCard popup;
    private boolean changing, modal;
    private int index = -1;
    private Node priorFocus;
    private Scene owner;
    private TourMask mask;
    private Runnable finished = () -> {};
    private Runnable closed = () -> {};
    private IntConsumer changed = _ -> {};
    private Paint maskFill = Color.rgb(12, 18, 30, .55);
    private double maskGap = 5;
    private BiFunction<Integer, Integer, Node> indicatorFactory;
    private boolean hasDisplayed, starting;

    public Tour(List<Stop> stops) {
        this.stops = List.copyOf(stops);
        heading.setWrapText(true);
        hint.setWrapText(true);
        heading.getStyleClass().add("title-4");
        count.getStyleClass().add("text-muted");
        next.getStyleClass().add("accent");
        var headingRow = new HBox(8, heading, close);
        HBox.setHgrow(heading, Priority.ALWAYS);
        heading.setMaxWidth(Double.MAX_VALUE);
        headingRow.setAlignment(Pos.CENTER_LEFT);
        close.managedProperty().bind(close.visibleProperty());
        var row = new HBox(8, previous, next);
        row.setAlignment(Pos.CENTER_RIGHT);
        indicator.setAlignment(Pos.CENTER_LEFT);
        var body = new VBox(10, headingRow, hint, indicator, row);
        body.getStyleClass().add("ap-anchored-card");
        body.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (!modal || event.getCode() != KeyCode.TAB) return;
            var buttons = List.of(close, previous, next).stream().filter(b -> b.isVisible() && !b.isDisabled()).toList();
            int focused = buttons.indexOf(body.getScene().getFocusOwner());
            if (focused < 0) focused = event.isShiftDown() ? 0 : buttons.size() - 1;
            buttons.get(Math.floorMod(focused + (event.isShiftDown() ? -1 : 1), buttons.size())).requestFocus();
            event.consume();
        });
        popup = new AnchoredCard(body, false, () -> {
            if (index >= 0 && stops.get(index).target() != null) {
                stops.get(index).target().pseudoClassStateChanged(TARGET, false);
            }
            if (!changing) finishSession();
        });
        previous.setOnAction(e -> show(index - 1));
        next.setOnAction(e -> {
            if (index + 1 < this.stops.size()) show(index + 1);
            else {
                var completed = finished;
                dismiss();
                completed.run();
            }
        });
        close.setOnAction(e -> dismiss());
    }

    public int getIndex() { return index; }
    public void setOnFinished(Runnable handler) { finished = Objects.requireNonNull(handler); }
    public void setOnClosed(Runnable handler) { closed = Objects.requireNonNull(handler); }
    public void setOnStepChanged(IntConsumer handler) { changed = Objects.requireNonNull(handler); }
    public boolean isShowing() { return popup.isShowing(); }
    public void setShowClose(boolean value) { close.setVisible(value); }
    public void setCloseGraphic(Node graphic) {
        Objects.requireNonNull(graphic);
        if (graphic.getParent() != null || graphic.getScene() != null)
            throw new IllegalArgumentException("关闭图必须是尚未挂载的节点");
        close.setGraphic(graphic);
    }
    public void setCloseOnPressEscape(boolean value) { popup.closeOnEscape = value; }

    /** 设置下一次显示的箭头；无锚点的步骤始终不显示箭头。 */
    public void setShowArrow(boolean value) { popup.showArrow = value; }

    /** 自定义遮罩颜色与高亮区域留白；下次开始时生效。 */
    public void setMaskAppearance(Paint fill, double gap) {
        if (!Double.isFinite(gap) || gap < 0) throw new IllegalArgumentException("遮罩间距必须是有限非负数");
        maskFill = Objects.requireNonNull(fill);
        maskGap = gap;
    }

    /** 步骤索引从零开始；工厂为每一步提供尚未挂载的新节点。 */
    public void setIndicatorFactory(BiFunction<Integer, Integer, Node> factory) { indicatorFactory = factory; }

    public boolean isModal() { return modal; }

    /** 在开启前设置模式。模态引导中背景不可操作，目标开口仅用于辨认。 */
    public void setModal(boolean value) {
        if (popup.isShowing()) throw new IllegalStateException("请先关闭当前引导");
        modal = value;
    }

    /** 选择优先出现的方向，仍可根据当前屏幕边缘自动调整。 */
    public void setPlacement(BubblePlacement value) { popup.placement = Objects.requireNonNull(value); }

    public boolean start() {
        return stops.stream().map(Stop::target).filter(Objects::nonNull)
            .findFirst().map(this::start).orElse(false);
    }

    /** 为没有锚点的引导显式指定场景；所有有锚点的步骤必须位于该场景。 */
    public boolean start(Node sceneHost) {
        if (stops.isEmpty() || popup.isShowing() || sceneHost == null) return false;
        var scene = sceneHost.getScene();
        if (scene == null || (modal && !(scene.getRoot() instanceof Pane))) return false;
        if (modal && scene.getRoot().lookup("#ap-tour-mask") != null) return false;
        owner = scene;
        priorFocus = scene.getFocusOwner();
        starting = true;
        try {
            if (!show(0)) { finishSession(); return false; }
        } finally { starting = false; }
        if (!popup.isShowing()) return false;
        if (modal) {
            mask = new TourMask((Pane) owner.getRoot(), this::dismiss, () -> popup.closeOnEscape, maskFill, maskGap);
            mask.open(stops.getFirst().target());
        }
        changed.accept(0);
        return popup.isShowing();
    }

    public void dismiss() {
        if (popup.isShowing()) popup.hide(false);
        else finishSession();
    }

    private boolean show(int i) {
        if (i < 0 || i >= stops.size()) return false;
        var stop = stops.get(i);
        if (owner == null) return false;
        var target = stop.target();
        if (target != null && (target.getScene() != owner || !target.isVisible())) return false;
        Node progress = indicatorFactory == null ? count : Objects.requireNonNull(indicatorFactory.apply(i, stops.size()));
        if (progress != count && (progress.getParent() != null || progress.getScene() != null))
            throw new IllegalArgumentException("步骤指示需要尚未挂载的新节点");
        changing = true;
        try { popup.hide(false); } finally { changing = false; }
        index = i;
        heading.setText(stop.heading());
        hint.setText(stop.hint());
        count.setText("步骤 " + (i + 1) + " / " + stops.size());
        indicator.getChildren().setAll(progress);
        previous.setDisable(i == 0);
        next.setText(i == stops.size() - 1 ? "完成" : "下一步");
        boolean shown = target == null ? popup.showCentered(owner.getRoot(), next) : popup.show(target, next);
        if (!shown) { finishSession(); return false; }
        if (target != null) target.pseudoClassStateChanged(TARGET, true);
        if (mask != null) mask.retarget(target);
        hasDisplayed = true;
        if (!starting) changed.accept(i);
        return true;
    }

    private void finishSession() {
        index = -1;
        if (mask != null) { mask.close(); mask = null; }
        if (priorFocus != null && priorFocus.getScene() == owner) priorFocus.requestFocus();
        priorFocus = null;
        owner = null;
        if (hasDisplayed) {
            hasDisplayed = false;
            closed.run();
        }
    }
}

