/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import javafx.animation.AnimationTimer;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Paint;
import java.util.function.BooleanSupplier;

/** 引导遮罩留下视觉开口，整块玻璃层仍拦截背景鼠标与键盘。 */
final class TourMask {
    private final Pane host;
    private final Scene scene;
    private final Canvas glass = new Canvas();
    private final Runnable dismiss;
    private final BooleanSupplier closeOnEscape;
    private final Paint fill;
    private final double gap;
    private Node anchor;
    private final javafx.event.EventHandler<KeyEvent> keys = event -> {
        if (event.getCode() == KeyCode.ESCAPE && event.getEventType() == KeyEvent.KEY_PRESSED) dismissFromKey();
        event.consume();
    };
    private final AnimationTimer timer = new AnimationTimer() {
        @Override public void handle(long now) { redraw(); }
    };

    TourMask(Pane host, Runnable dismiss, BooleanSupplier closeOnEscape, Paint fill, double gap) {
        this.host = host;
        this.scene = host.getScene();
        this.dismiss = dismiss;
        this.closeOnEscape = closeOnEscape;
        this.fill = fill;
        this.gap = gap;
        glass.setId("ap-tour-mask");
        glass.setManaged(false);
        glass.setPickOnBounds(true);
        glass.setViewOrder(-10_000);
    }
    void open(Node target) {
        this.anchor = target;
        host.getChildren().add(glass);
        scene.addEventFilter(KeyEvent.ANY, keys);
        redraw();
        timer.start();
    }
    void retarget(Node target) { anchor = target; redraw(); }
    void close() {
        timer.stop();
        scene.removeEventFilter(KeyEvent.ANY, keys);
        // 锚点被移除时，Popup 的隐藏回调可能发生在同一子节点列表的变更中。
        glass.setVisible(false);
        glass.setId(null);
        javafx.application.Platform.runLater(() -> {
            if (glass.getParent() == host) host.getChildren().remove(glass);
        });
        anchor = null;
    }
    private void dismissFromKey() { if (closeOnEscape.getAsBoolean()) dismiss.run(); }
    private void redraw() {
        if (host.getScene() != scene || (anchor != null && anchor.getScene() != scene) || scene.getWindow() == null ||
            !scene.getWindow().isShowing()) { dismiss.run(); return; }
        double width = host.getWidth(), height = host.getHeight();
        if (glass.getWidth() != width) glass.setWidth(width);
        if (glass.getHeight() != height) glass.setHeight(height);
        var ctx = glass.getGraphicsContext2D();
        ctx.clearRect(0, 0, width, height);
        ctx.setFill(fill);
        if (anchor == null) {
            ctx.fillRect(0, 0, width, height);
            return;
        }
        var box = host.sceneToLocal(anchor.localToScene(anchor.getBoundsInLocal()));
        double left = Math.clamp(box.getMinX() - gap, 0, width);
        double right = Math.clamp(box.getMaxX() + gap, left, width);
        double top = Math.clamp(box.getMinY() - gap, 0, height);
        double bottom = Math.clamp(box.getMaxY() + gap, top, height);
        ctx.fillRect(0, 0, width, top);
        ctx.fillRect(0, bottom, width, height - bottom);
        ctx.fillRect(0, top, left, bottom - top);
        ctx.fillRect(right, top, width - right, bottom - top);
    }
}

