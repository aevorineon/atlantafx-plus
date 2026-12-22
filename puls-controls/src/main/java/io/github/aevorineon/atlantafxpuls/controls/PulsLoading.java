/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.util.Objects;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.input.InputEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Paint;

/** 加载服务：显式指定局部或整窗宿主，不更换 Scene 根节点。只在 JavaFX 应用线程使用。 */
public final class PulsLoading implements AutoCloseable {
    private static final Object ACTIVE = new Object();

    /** spinner 提供未挂载的节点；background=null 使用主题色；cancelText 为空则仅由调用方关闭。 */
    public record Options(String text, boolean lock, Supplier<? extends Node> spinner, Paint background,
                          String cancelText, Runnable onClosed) {
        public static Options defaults(String text) { return new Options(text, true, null, null, null, null); }
    }

    private final StackPane target;
    private final StackPane mask = new StackPane() {
        // 遮罩不能影响宿主或其真实内容的最小/首选尺寸。
        @Override protected double computeMinWidth(double h) { return 0; }
        @Override protected double computeMinHeight(double w) { return 0; }
        @Override protected double computePrefWidth(double h) { return 0; }
        @Override protected double computePrefHeight(double w) { return 0; }
    };
    private final Label label;
    private final Node focus;
    private final Node oldFocus;
    private final Scene scene;
    private final Runnable onClosed;
    private final boolean lock;
    private boolean showing = true;
    private final EventHandler<InputEvent> inputGuard = this::guard;
    private final ChangeListener<Scene> attachmentGuard = (_, old, now) -> close();
    private final ChangeListener<Node> focusGuard = (_, old, now) -> focusChanged(now);

    private void focusChanged(Node now) {
        if (now != null && within(now, target) && !within(now, mask)) restoreMaskFocus();
    }

    /** 同一宿主重复调用返回现有句柄；局部表格和整窗可以使用不同宿主。 */
    public static PulsLoading show(StackPane target, Options options) {
        requireFxThread();
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(options, "options");
        if (target.getProperties().get(ACTIVE) instanceof PulsLoading active) return active;
        return new PulsLoading(target, options);
    }

    private PulsLoading(StackPane target, Options options) {
        this.target = target;
        scene = Objects.requireNonNull(target.getScene(), "加载宿主须已挂载到场景");
        oldFocus = scene.getFocusOwner();
        lock = options.lock();
        onClosed = options.onClosed();
        Node spinner;
        if (options.spinner() == null) {
            var nativeSpinner = new ProgressIndicator(ProgressIndicator.INDETERMINATE_PROGRESS);
            nativeSpinner.setMaxSize(34, 34);
            nativeSpinner.setPrefSize(34, 34);
            spinner = nativeSpinner;
        } else {
            spinner = Objects.requireNonNull(options.spinner().get(), "spinner");
            if (spinner.getParent() != null || spinner.getScene() != null) {
                throw new IllegalArgumentException("spinner must not belong to a scene or parent");
            }
        }
        spinner.getStyleClass().add("ap-loading-spinner");
        var spinnerHost = new StackPane(spinner);
        spinnerHost.setPickOnBounds(false);
        spinnerHost.setMouseTransparent(true);
        label = new Label();
        label.getStyleClass().add("ap-loading-text");
        label.setWrapText(true);
        label.setMouseTransparent(true);
        var card = new VBox(11, spinnerHost, label);
        card.getStyleClass().add("ap-loading-card");
        card.setAlignment(Pos.CENTER);
        card.setMinWidth(0);
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        card.setPickOnBounds(false);
        if (options.cancelText() != null && !options.cancelText().isBlank()) {
            var cancel = new Button(options.cancelText());
            cancel.getStyleClass().add("ap-loading-cancel");
            cancel.setOnAction(_ -> close());
            card.getChildren().add(cancel);
            focus = cancel;
            mask.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ESCAPE) {
                    event.consume();
                    close();
                }
            });
        } else {
            focus = mask;
            mask.setFocusTraversable(true);
        }
        mask.getStyleClass().add("ap-loading-mask");
        mask.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        mask.setPickOnBounds(lock);
        // Unlocked：背景仅为视觉效果。允许未被取消按钮命中的鼠标事件继续落到下层。
        if (!lock) {
            mask.setMouseTransparent(focus == mask);
        }
        var scrim = new Region();
        scrim.setMouseTransparent(true);
        if (options.background() == null) {
            scrim.getStyleClass().add("ap-loading-scrim");
        } else {
            scrim.setBackground(new Background(new BackgroundFill(options.background(), null, null)));
        }
        mask.getChildren().setAll(scrim, card);
        if (!scene.getStylesheets().contains(PulsStyles.stylesheet(PulsStyles.Area.LOADING))) {
            PulsStyles.install(mask, PulsStyles.Area.LOADING);
        }
        setText(options.text());
        target.getProperties().put(ACTIVE, this);
        StackPane.setAlignment(mask, Pos.CENTER);
        target.getChildren().add(mask);
        target.sceneProperty().addListener(attachmentGuard);
        if (lock) {
            target.addEventFilter(InputEvent.ANY, inputGuard);
            scene.focusOwnerProperty().addListener(focusGuard);
            if (oldFocus == null || within(oldFocus, target)) restoreMaskFocus();
        }
    }

    /** 返回遮罩节点以便添加样式类、测试或设置标识符，不应手动移除。 */
    public StackPane mask() { return mask; }

    public boolean isShowing() { return showing; }

    public void setText(String value) {
        requireFxThread();
        String text = Objects.toString(value, "");
        label.setText(text);
        label.setVisible(!text.isBlank());
        label.setManaged(!text.isBlank());
        mask.setAccessibleText(text.isBlank() ? "正在加载" : text);
    }

    private void guard(InputEvent event) {
        boolean insideMask = event.getTarget() instanceof Node node && within(node, mask);
        if (!insideMask || event instanceof ScrollEvent
            || event instanceof KeyEvent key && key.getCode() == KeyCode.TAB) {
            event.consume();
        }
    }

    private void restoreMaskFocus() {
        Platform.runLater(() -> {
            // 不抢走局部宿主之外的焦点。
            Node current = scene.getFocusOwner();
            if (showing && target.getScene() == scene && (current == null
                || within(current, target) && !within(current, mask))) focus.requestFocus();
        });
    }

    /** 幂等关闭；不改绑在内容上的 disable/滚动属性。脱离场景也会自动关闭。 */
    @Override public void close() {
        requireFxThread();
        if (!showing) return;
        showing = false;
        boolean restore = lock && within(scene.getFocusOwner(), mask);
        target.sceneProperty().removeListener(attachmentGuard);
        if (lock) {
            scene.focusOwnerProperty().removeListener(focusGuard);
            target.removeEventFilter(InputEvent.ANY, inputGuard);
        }
        target.getProperties().remove(ACTIVE, this);
        target.getChildren().remove(mask);
        try {
            if (onClosed != null) onClosed.run();
        } finally {
            if (restore && oldFocus != null && oldFocus.getScene() == scene && !oldFocus.isDisabled()
                && !target.getProperties().containsKey(ACTIVE)) oldFocus.requestFocus();
        }
    }

    private static boolean within(Node node, Node ancestor) {
        for (Node cursor = node; cursor != null; cursor = cursor.getParent()) {
            if (cursor == ancestor) return true;
        }
        return false;
    }

    private static void requireFxThread() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("Loading must be used on the JavaFX application thread");
        }
    }
}
