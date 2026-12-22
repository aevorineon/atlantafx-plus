/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.util.EnumMap;
import java.util.Objects;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Bounds;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

/** 轻量原生消息，与可堆叠的 Notification 分离；每个窗口九个位置各最多一条。 */
public final class PulsMessageToast {
    public enum Tone {
        INFO("提示", "i"), SUCCESS("成功", "✓"), WARNING("警告", "!"), DANGER("错误", "×"),
        PRIMARY("主要信息", "i");
        private final String description;
        private final String symbol;
        Tone(String description, String symbol) { this.description = description; this.symbol = symbol; }
    }

    public enum Position {
        TOP_LEFT(Pos.TOP_LEFT), TOP_CENTER(Pos.TOP_CENTER), TOP_RIGHT(Pos.TOP_RIGHT),
        CENTER_LEFT(Pos.CENTER_LEFT), CENTER(Pos.CENTER), CENTER_RIGHT(Pos.CENTER_RIGHT),
        BOTTOM_LEFT(Pos.BOTTOM_LEFT), BOTTOM_CENTER(Pos.BOTTOM_CENTER), BOTTOM_RIGHT(Pos.BOTTOM_RIGHT);

        private final Pos alignment;
        Position(Pos alignment) { this.alignment = alignment; }
    }

    private static final Object ACTIVE = new Object();
    private static final double INSET = 14;

    private PulsMessageToast() { }

    /**
     * 在 scope 所在的场景内显示消息。新消息替换同位置旧消息；0 为持续显示；
     * 窗口关闭、场景切换或 scope 脱离时自动清理。只能在 JavaFX 应用线程使用。
     */
    public static Handle show(Node scope, String message, Tone tone, Position position, Duration duration) {
        requireFxThread();
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(tone, "tone");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(duration, "duration");
        if (message.isBlank() || duration.isUnknown() || duration.isIndefinite() || duration.lessThan(Duration.ZERO)) {
            throw new IllegalArgumentException("消息必须非空，持续时间必须是有限的非负数");
        }
        var scene = scope.getScene();
        if (scene == null || scene.getWindow() == null || !scene.getWindow().isShowing()) {
            throw new IllegalStateException("消息需要已显示的场景");
        }
        @SuppressWarnings("unchecked")
        var active = (EnumMap<Position, Handle>) scene.getProperties()
            .computeIfAbsent(ACTIVE, _ -> new EnumMap<Position, Handle>(Position.class));

        var handle = new Handle(scope, scene, active, message, tone, position, duration);
        var prior = active.put(position, handle);
        if (prior != null) prior.close();
        try {
            handle.open();
            return handle;
        } catch (RuntimeException failure) {
            handle.close();
            throw failure;
        }
    }

    public static final class Handle implements AutoCloseable {
        private final Popup popup = new Popup();
        private final HBox card;
        private final Node scope;
        private final Scene scene;
        private final Window host;
        private final EnumMap<Position, Handle> active;
        private final Position position;
        private final PauseTransition timeout;
        private final InvalidationListener track = _ -> reposition();
        private final InvalidationListener sceneChanged = _ -> close();
        private final ChangeListener<Boolean> windowVisibility = (_, old, visible) -> {
            if (!visible) close();
        };
        private boolean disposed;

        private Handle(Node scope, Scene scene, EnumMap<Position, Handle> active, String text,
                       Tone tone, Position position, Duration duration) {
            this.scope = scope;
            this.scene = scene;
            host = scene.getWindow();
            this.active = active;
            this.position = position;
            var glyph = new Label(tone.symbol);
            glyph.getStyleClass().add("ap-message-toast-symbol");
            glyph.setAccessibleText(tone.description);
            var words = new Label(text);
            words.setWrapText(true);
            words.getStyleClass().add("ap-message-toast-text");
            var dismiss = PulsCloseButton.create("关闭消息");
            dismiss.setOnAction(_ -> close());
            card = new HBox(9, glyph, words, dismiss);
            PulsCloseButton.trackTheme(card);
            card.setAlignment(Pos.CENTER_LEFT);
            card.setId("puls-message-toast");
            card.setAccessibleRole(AccessibleRole.PARENT);
            card.setAccessibleText(tone.description + "：" + text);
            card.getStyleClass().addAll("ap-message-toast", "ap-message-toast-" + tone.name().toLowerCase(java.util.Locale.ROOT));
            card.getStylesheets().add(PulsMessageToast.class.getResource("message-toast.css").toExternalForm());
            popup.getContent().add(card);
            popup.setAutoFix(false);
            popup.setAutoHide(false);
            popup.setHideOnEscape(false);
            popup.setOnHidden(_ -> close());
            timeout = duration.equals(Duration.ZERO) ? null : new PauseTransition(duration);
            if (timeout != null) timeout.setOnFinished(_ -> close());
        }

        private void open() {
            var area = windowArea();
            if (area == null) throw new IllegalStateException("窗口尚未完成布局");
            scene.widthProperty().addListener(track);
            scene.heightProperty().addListener(track);
            host.xProperty().addListener(track);
            host.yProperty().addListener(track);
            popup.widthProperty().addListener(track);
            popup.heightProperty().addListener(track);
            scope.sceneProperty().addListener(sceneChanged);
            scene.windowProperty().addListener(sceneChanged);
            host.showingProperty().addListener(windowVisibility);
            fitWidth(area.getWidth());
            popup.show(host, area.getMinX() + INSET, area.getMinY() + INSET);
            PulsPopupTheme.follow(popup, scene);
            card.applyCss();
            card.autosize();
            card.layout();
            reposition();
            if (timeout != null) timeout.play();
        }

        private Bounds windowArea() {
            var root = scene.getRoot();
            return root.localToScreen(root.getLayoutBounds());
        }

        private void fitWidth(double sceneWidth) {
            card.setMaxWidth(Math.max(75, Math.min(410, sceneWidth - 2 * INSET)));
        }

        private void reposition() {
            if (!popup.isShowing() || disposed) return;
            var area = windowArea();
            if (area == null) return;
            fitWidth(area.getWidth());
            var h = position.alignment.getHpos();
            var v = position.alignment.getVpos();
            double width = Math.max(card.getWidth(), popup.getWidth());
            double height = Math.max(card.getHeight(), popup.getHeight());
            double horizontalInset = Math.min(INSET, Math.max(0, (area.getWidth() - width) / 2));
            double verticalInset = Math.min(INSET, Math.max(0, (area.getHeight() - height) / 2));
            popup.setX(h == HPos.LEFT ? area.getMinX() + horizontalInset
                : h == HPos.RIGHT ? area.getMaxX() - width - horizontalInset : area.getCenterX() - width / 2);
            popup.setY(v == VPos.TOP ? area.getMinY() + verticalInset
                : v == VPos.BOTTOM ? area.getMaxY() - height - verticalInset : area.getCenterY() - height / 2);
        }

        public boolean isShowing() { return popup.isShowing(); }

        @Override public void close() {
            requireFxThread();
            if (disposed) return;
            disposed = true;
            if (timeout != null) timeout.stop();
            scene.widthProperty().removeListener(track);
            scene.heightProperty().removeListener(track);
            host.xProperty().removeListener(track);
            host.yProperty().removeListener(track);
            popup.widthProperty().removeListener(track);
            popup.heightProperty().removeListener(track);
            scope.sceneProperty().removeListener(sceneChanged);
            scene.windowProperty().removeListener(sceneChanged);
            host.showingProperty().removeListener(windowVisibility);
            active.remove(position, this);
            if (active.isEmpty()) scene.getProperties().remove(ACTIVE, active);
            popup.hide();
        }
    }

    private static void requireFxThread() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("消息必须在 JavaFX 应用线程上操作");
        }
    }
}
