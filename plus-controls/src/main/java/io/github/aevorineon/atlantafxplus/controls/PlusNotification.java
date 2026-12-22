/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.beans.value.ChangeListener;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.scene.Group;
import javafx.util.Duration;

import java.util.*;

/** 同一宿主中按四角排列的原生通知。不使用外部窗口，不抢焦点。 */
public final class PlusNotification extends Pane implements AutoCloseable {
    public enum Tone {
        PRIMARY("i"), SUCCESS("✓"), WARNING("!"), INFO("i"), ERROR("×");
        final String icon;
        Tone(String icon) { this.icon = icon; }
    }

    public enum Position {
        TOP_LEFT(false, false), TOP_RIGHT(false, true), BOTTOM_LEFT(true, false), BOTTOM_RIGHT(true, true);
        final boolean bottom, right;
        Position(boolean bottom, boolean right) { this.bottom = bottom; this.right = right; }
    }

    public enum CloseReason { USER, TIMEOUT, PROGRAMMATIC, HOST_REMOVED }

    /** 配置以毫秒语义使用 Duration；零时长表示保留直至手动关闭。 */
    public record Options(String title, String message, Tone tone, Position position, Duration duration,
                          double offset, boolean showClose, Node content, Node icon, String styleClass,
                          Runnable onClick, java.util.function.Consumer<CloseReason> onClose, boolean showProgress) {
        public Options {
            title = Objects.requireNonNullElse(title, "");
            message = Objects.requireNonNullElse(message, "");
            Objects.requireNonNull(tone, "tone");
            Objects.requireNonNull(position, "position");
            requireDuration(duration);
            if (!Double.isFinite(offset) || offset < 0) throw new IllegalArgumentException("偏移必须为有限非负数");
        }

        public Options(String title, String message, Tone tone, Position position, Duration duration) {
            this(title, message, tone, position, duration, 12, true, null, null, null, null, null, false);
        }

        public Options(String title, String message) {
            this(title, message, Tone.INFO, Position.TOP_RIGHT, Duration.millis(4500));
        }
    }

    private static final Object HOST_KEY = new Object();
    private final StackPane host;
    private final EnumMap<Position, VBox> rails = new EnumMap<>(Position.class);
    private final EnumMap<Position, Double> offsets = new EnumMap<>(Position.class);
    private final LinkedHashSet<Handle> active = new LinkedHashSet<>();
    private final ReadOnlyIntegerWrapper activeCount = new ReadOnlyIntegerWrapper(this, "activeCount");
    private boolean disposed;
    private final ChangeListener<Scene> hostSceneListener = (_, old, scene) -> {
        if (old != null && scene == null) closeWith(CloseReason.HOST_REMOVED);
    };

    private PlusNotification(StackPane host) {
        this.host = host;
        setMouseTransparent(true);
        setPickOnBounds(false);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setMinSize(0, 0);
        setPrefSize(0, 0);
        getStyleClass().add("plus-notification-layer");
        getStylesheets().add(stylesheet());
        var clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
        for (var position : Position.values()) {
            var rail = new VBox(9);
            rail.setAlignment(position.right ? Pos.TOP_RIGHT : Pos.TOP_LEFT);
            rail.setManaged(false);
            rail.setPickOnBounds(false);
            rails.put(position, rail);
            getChildren().add(rail);
        }
        host.sceneProperty().addListener(hostSceneListener);
        parentProperty().addListener((_, old, parent) -> {
            if (old != null && parent == null) close();
        });
    }

    /** 多次挂接同一个宿主会返回同一层；已有宿主内容不会被替换。 */
    public static PlusNotification install(StackPane host) {
        requireFx();
        Objects.requireNonNull(host, "host");
        if (host.getProperties().get(HOST_KEY) instanceof PlusNotification stack && !stack.disposed) return stack;
        var stack = new PlusNotification(host);
        host.getProperties().put(HOST_KEY, stack);
        host.getChildren().add(stack);
        return stack;
    }

    public static String stylesheet() {
        return Objects.requireNonNull(PlusNotification.class.getResource("notifications.css")).toExternalForm();
    }

    public Handle show(String title, String message) { return show(new Options(title, message)); }

    /** 创建一条通知；Node 类型的内容或图标由宿主负责为每条通知分别创建。 */
    public Handle show(Options options) {
        requireFx();
        if (disposed) throw new IllegalStateException("通知层已关闭");
        Objects.requireNonNull(options, "options");
        if (options.icon() != null && options.icon() == options.content()) throw new IllegalArgumentException("图标与内容必须是不同节点");
        var rail = rails.get(options.position());
        var handle = new Handle(options, rail);
        active.add(handle);
        if (options.position().bottom) rail.getChildren().addFirst(handle.card);
        else rail.getChildren().add(handle.card);
        setMouseTransparent(false);
        activeCount.set(active.size());
        requestLayout();
        if (!options.duration().equals(Duration.ZERO)) handle.timer.play();
        return handle;
    }

    public int getActiveCount() { return activeCount.get(); }
    public ReadOnlyIntegerProperty activeCountProperty() { return activeCount.getReadOnlyProperty(); }

    /** 设置指定方向当前及后续通知的边缘距离。 */
    public void updateOffsets(Position position, double offset) {
        requireFx();
        if (!Double.isFinite(offset) || offset < 0) throw new IllegalArgumentException("偏移必须为有限非负数");
        offsets.put(Objects.requireNonNull(position), offset);
        requestLayout();
    }

    public void closeAll() { requireFx(); closeWith(CloseReason.PROGRAMMATIC); }

    @Override public void close() {
        requireFx();
        if (disposed) return;
        disposed = true;
        try { closeWith(CloseReason.HOST_REMOVED); } finally {
            host.sceneProperty().removeListener(hostSceneListener);
            host.getProperties().remove(HOST_KEY, this);
            host.getChildren().remove(this);
        }
    }

    private void closeWith(CloseReason reason) {
        // 先建立快照，允许关闭回调启动其他宿主中的流程。
        RuntimeException failure = null;
        for (var handle : List.copyOf(active)) {
            try { handle.finish(reason); }
            catch (RuntimeException error) {
                if (failure == null) failure = error;
                else if (failure != error) failure.addSuppressed(error);
            }
        }
        if (failure != null) throw failure;
    }

    @Override protected void layoutChildren() {
        boolean twoSides = rails.entrySet().stream().anyMatch(e -> e.getKey().right && !e.getValue().getChildren().isEmpty())
            && rails.entrySet().stream().anyMatch(e -> !e.getKey().right && !e.getValue().getChildren().isEmpty());
        for (var position : Position.values()) {
            var rail = rails.get(position);
            if (rail.getChildren().isEmpty()) continue;
            double requested = offsets.getOrDefault(position, active.stream()
                .filter(h -> h.options.position() == position).findFirst().orElseThrow().options.offset());
            double edge = Math.min(requested, Math.max(0, getHeight() * .25));
            double width = Math.min(340, Math.max(0, (twoSides ? getWidth() / 2 - 20 : getWidth() - 24)));
            double height = rail.prefHeight(width);
            double x = position.right ? getWidth() - width - 12 : 12;
            double y = position.bottom ? getHeight() - height - edge : edge;
            rail.resizeRelocate(x, y, width, height);
        }
    }

    public final class Handle implements AutoCloseable {
        private final Options options;
        private final VBox rail;
        private final HBox card;
        private final PauseTransition timer;
        private final ReadOnlyBooleanWrapper showing = new ReadOnlyBooleanWrapper(this, "showing", true);

        private Handle(Options options, VBox rail) {
            this.options = options;
            this.rail = rail;
            card = createCard(options.title(), options.message(), options.tone(), options.content(), options.icon(),
                options.showClose(), options.styleClass(), options.onClick(), () -> finish(CloseReason.USER));
            timer = new PauseTransition(options.duration());
            timer.setOnFinished(_ -> finish(CloseReason.TIMEOUT));
            if (options.showProgress() && !Duration.ZERO.equals(options.duration())) {
                var remaining = new ProgressBar(1);
                remaining.setMaxWidth(Double.MAX_VALUE);
                remaining.getStyleClass().add("plus-notification-progress");
                remaining.setAccessibleText("通知保留时间");
                timer.currentTimeProperty().addListener((_, old, now) ->
                    remaining.setProgress(Math.clamp(1 - now.toMillis() / options.duration().toMillis(), 0, 1)));
                ((VBox) card.getChildren().get(1)).getChildren().add(remaining);
            }
            card.setOnMouseEntered(_ -> timer.pause());
            card.setOnMouseExited(_ -> { if (isShowing() && !options.duration().equals(Duration.ZERO)) timer.play(); });
        }

        public boolean isShowing() { return showing.get(); }
        public ReadOnlyBooleanProperty showingProperty() { return showing.getReadOnlyProperty(); }
        public Options getOptions() { return options; }
        @Override public void close() { requireFx(); finish(CloseReason.PROGRAMMATIC); }

        private void finish(CloseReason reason) {
            if (!active.remove(this)) return;
            timer.stop();
            rail.getChildren().remove(card);
            showing.set(false);
            activeCount.set(active.size());
            setMouseTransparent(active.isEmpty());
            requestLayout();
            if (options.onClose() != null) options.onClose().accept(reason);
        }
    }

    static HBox createCard(String title, String message, Tone tone, Node content, Node icon, boolean showClose,
                          String styleClass, Runnable onClick, Runnable onDismiss) {
        if ((content != null && content.getParent() != null) || (icon != null && icon.getParent() != null))
            throw new IllegalArgumentException("通知节点不得已挂接到其他父节点");
        var card = new HBox(10);
        PlusCloseButton.trackTheme(card);
        card.getStyleClass().addAll("plus-notification-card", "plus-notification-" + tone.name().toLowerCase(Locale.ROOT));
        if (styleClass != null && !styleClass.isBlank()) card.getStyleClass().add(styleClass);
        var glyph = icon == null ? semanticIcon(tone, 18) : icon;
        glyph.getStyleClass().add("plus-notification-icon");
        var body = new VBox(5);
        body.setMinWidth(0);
        HBox.setHgrow(body, Priority.ALWAYS);
        if (!title.isEmpty()) {
            var head = new Label(title);
            head.getStyleClass().add("plus-notification-title");
            head.setWrapText(true);
            body.getChildren().add(head);
        }
        if (content != null) body.getChildren().add(content);
        else if (!message.isEmpty()) {
            var text = new Label(message);
            text.getStyleClass().add("plus-notification-text");
            text.setWrapText(true);
            body.getChildren().add(text);
        }
        card.getChildren().addAll(glyph, body);
        var close = showClose ? PlusCloseButton.create("关闭通知") : null;
        if (close != null) {
            close.getStyleClass().add("plus-notification-close");
            close.setOnAction(_ -> onDismiss.run());
            card.getChildren().add(close);
        }
        if (onClick != null) card.setOnMouseClicked(e -> {
            if (e.getButton() != MouseButton.PRIMARY) return;
            Node target = e.getTarget() instanceof Node n ? n : null;
            for (Node n = target; n != null && n != card; n = n.getParent()) if (n == close) return;
            onClick.run();
        });
        return card;
    }

    /** 内部语义图标由矢量轮廓组成，不依赖字体中的符号。 */
    static Node semanticIcon(Tone tone, double size) {
        String outline = switch (tone) {
            case PRIMARY, INFO -> "M12 15 L12 10 M12 6.5 L12 6.6";
            case SUCCESS -> "M6 12 L10 16 L18 8";
            case WARNING -> "M12 6 L12 13 M12 17 L12 17.1";
            case ERROR -> "M8 8 L16 16 M16 8 L8 16";
        };
        var disk = new Circle(12, 12, 12);
        disk.getStyleClass().add("plus-notification-icon-disk");
        var mark = new SVGPath();
        mark.setContent(outline);
        mark.getStyleClass().add("plus-notification-icon-mark");
        var artwork = new Group(disk, mark);
        artwork.setScaleX(size / 24);
        artwork.setScaleY(size / 24);
        var slot = new StackPane(artwork);
        slot.setMinSize(size, size);
        slot.setPrefSize(size, size);
        slot.setMaxSize(size, size);
        slot.setMouseTransparent(true);
        slot.getStyleClass().addAll("plus-notification-round-icon", "plus-notification-symbol-" + tone.name().toLowerCase(Locale.ROOT));
        return slot;
    }

    static void requireFx() {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("请在 JavaFX 应用线程调用");
    }

    static void requireDuration(Duration value) {
        Objects.requireNonNull(value, "duration");
        if (value.isUnknown() || value.isIndefinite() || value.lessThan(Duration.ZERO))
            throw new IllegalArgumentException("时长必须为有限非负数");
    }
}
