/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import javafx.animation.*;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.stage.*;
import javafx.util.Duration;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * 轻量的桌面角落通知。使用独立 JavaFX Stage，不依赖系统托盘。
 * 不应与系统通知中心消息或应用内 PulsNotification 混用。
 */
public final class PlusTrayNotification implements AutoCloseable {
    public enum Animation { SLIDE, FADE, POPUP, NONE }
    private final Stage stage;
    private final StackPane shell;
    private final StackPane card;
    private static final double PREFERRED_WIDTH = 416;
    private final Circle semanticHalo = new Circle(18);
    private final Circle customAccent = new Circle(18);
    private final PauseTransition timer = new PauseTransition();
    private final ReadOnlyBooleanWrapper showing = new ReadOnlyBooleanWrapper(this, "showing");
    private Animation animation = Animation.SLIDE;
    private javafx.animation.Animation motion;
    private Runnable onShown;
    private Consumer<PulsNotification.CloseReason> onDismissed;
    private PulsNotification.CloseReason currentReason;
    private double inset = 20;

    public PlusTrayNotification(Window owner, String title, String message, PulsNotification.Tone tone) {
        this(owner, title, message, tone, null);
    }

    public PlusTrayNotification(Window owner, String title, String message, PulsNotification.Tone tone, Node graphic) {
        PulsNotification.requireFx();
        stage = new Stage(StageStyle.TRANSPARENT);
        if (owner != null) stage.initOwner(owner);
        stage.setAlwaysOnTop(true);
        stage.setResizable(false);
        stage.setTitle(Objects.requireNonNullElse(title, "桌面通知"));
        card = createDesktopCard(stage.getTitle(), Objects.requireNonNullElse(message, ""),
            Objects.requireNonNull(tone), graphic);
        shell = new StackPane(card);
        shell.getStyleClass().add("puls-tray-shell");
        var scene = new Scene(shell);
        scene.setFill(Color.TRANSPARENT);
        if (owner != null && owner.getScene() != null) scene.getStylesheets().addAll(owner.getScene().getStylesheets());
        if (!scene.getStylesheets().contains(PulsNotification.stylesheet())) scene.getStylesheets().add(PulsNotification.stylesheet());
        stage.setScene(scene);
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) { hide(PulsNotification.CloseReason.USER, true); e.consume(); }
        });
        stage.setOnCloseRequest(e -> { e.consume(); hide(PulsNotification.CloseReason.USER, true); });
        stage.setOnHidden(e -> {
            stage.getScene().userAgentStylesheetProperty().unbind();
            clearWork();
            showing.set(false);
            var reason = currentReason == null ? PulsNotification.CloseReason.HOST_REMOVED : currentReason;
            currentReason = null;
            if (onDismissed != null) onDismissed.accept(reason);
        });
        timer.setOnFinished(_ -> hide(PulsNotification.CloseReason.TIMEOUT, true));
        card.setOnMouseEntered(_ -> timer.pause());
        card.setOnMouseExited(_ -> {
            if (stage.isShowing() && currentReason == null && timer.getStatus() == javafx.animation.Animation.Status.PAUSED) timer.play();
        });
    }

    public boolean isShowing() { return showing.get(); }
    public ReadOnlyBooleanProperty showingProperty() { return showing.getReadOnlyProperty(); }
    public Window getWindow() { return stage; }
    public Animation getAnimation() { return animation; }
    public void setAnimation(Animation animation) { PulsNotification.requireFx(); this.animation = Objects.requireNonNull(animation); }
    public void setAlwaysOnTop(boolean value) { PulsNotification.requireFx(); stage.setAlwaysOnTop(value); }
    public void setOnShown(Runnable listener) { PulsNotification.requireFx(); onShown = listener; }
    public void setOnDismissed(Consumer<PulsNotification.CloseReason> listener) { PulsNotification.requireFx(); onDismissed = listener; }
    public void setInset(double inset) {
        PulsNotification.requireFx();
        if (!Double.isFinite(inset) || inset < 0) throw new IllegalArgumentException("边距必须为有限非负数");
        this.inset = inset;
    }

    /** 为左侧局部状态徽标设定强调色；null 恢复语义色。不会给整个卡片着色。 */
    public void setAccent(Paint accent) {
        PulsNotification.requireFx();
        customAccent.setFill(accent);
        customAccent.setVisible(accent != null);
        semanticHalo.setVisible(accent == null);
    }

    private StackPane createDesktopCard(String title, String message, PulsNotification.Tone tone, Node graphic) {
        semanticHalo.getStyleClass().add("puls-tray-semantic-halo");
        customAccent.setVisible(false);
        customAccent.getStyleClass().add("puls-tray-custom-halo");
        var symbol = graphic == null ? PulsNotification.semanticIcon(tone, 22) : graphic;
        if (symbol instanceof javafx.scene.image.ImageView image) {
            image.setPreserveRatio(true);
            image.setFitWidth(26);
            image.setFitHeight(26);
        }
        var graphicSlot = new StackPane(semanticHalo, customAccent, symbol);
        graphicSlot.getStyleClass().add("puls-tray-icon-slot");
        // 定制图标的尺寸不参与卡片的宽高计算。
        var graphicClip = new Rectangle();
        graphicClip.widthProperty().bind(graphicSlot.widthProperty());
        graphicClip.heightProperty().bind(graphicSlot.heightProperty());
        graphicSlot.setClip(graphicClip);

        var titleLabel = new Label(title);
        titleLabel.setWrapText(true);
        titleLabel.getStyleClass().add("puls-notification-title");
        var text = new Label(message);
        text.setWrapText(true);
        text.getStyleClass().add("puls-notification-text");
        text.setVisible(!message.isBlank());
        text.managedProperty().bind(text.visibleProperty());
        var body = new VBox(4, titleLabel, text);
        body.setMinWidth(0);
        titleLabel.setMinWidth(0);
        text.setMinWidth(0);
        body.getStyleClass().add("puls-tray-body");
        HBox.setHgrow(body, Priority.ALWAYS);
        var row = new HBox(11, graphicSlot, body);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("puls-tray-row");
        var close = PulsCloseButton.create("关闭通知");
        close.getStyleClass().add("puls-notification-close");
        close.setOnAction(_ -> hide(PulsNotification.CloseReason.USER, true));
        StackPane.setAlignment(close, Pos.TOP_RIGHT);
        StackPane.setMargin(close, new Insets(6, 7, 0, 0));

        var panel = new StackPane(row, close);
        panel.getStyleClass().addAll("puls-notification-card", "puls-tray-card",
            "puls-notification-" + tone.name().toLowerCase(java.util.Locale.ROOT));
        PulsCloseButton.trackTheme(panel);
        return panel;
    }

    /** 立即返回，不进入阻塞事件循环；保持显示直到明确关闭。 */
    public void showPersistent() { showFor(Duration.ZERO); }

    /** 时长从入场结束开始；零时长表示不自动关闭。 */
    public void showFor(Duration duration) {
        PulsNotification.requireFx();
        PulsNotification.requireDuration(duration);
        if (stage.isShowing()) return;
        var owner = stage.getOwner();
        if (owner != null && owner.getScene() != null) {
            stage.getScene().userAgentStylesheetProperty().bind(owner.getScene().userAgentStylesheetProperty());
        } else {
            stage.getScene().setUserAgentStylesheet(null);
        }
        var bounds = screenBounds();
        double usableInset = Math.min(inset, Math.min(bounds.getWidth(), bounds.getHeight()) / 5);
        double width = Math.min(PREFERRED_WIDTH, Math.max(1, bounds.getWidth() - 2 * usableInset));
        shell.setPrefWidth(width);
        shell.applyCss();
        double height = Math.min(bounds.getHeight() - 2 * usableInset, shell.prefHeight(width));
        stage.setX(bounds.getMaxX() - width - usableInset);
        stage.setY(bounds.getMaxY() - height - usableInset);
        stage.setWidth(width);
        stage.setHeight(height);
        setPose(false);
        stage.show();
        showing.set(true);
        Runnable after = () -> {
            if (!stage.isShowing() || currentReason != null) return;
            if (!Duration.ZERO.equals(duration)) { timer.setDuration(duration); timer.playFromStart(); }
            if (onShown != null) onShown.run();
        };
        transition(true, after);
    }

    public void dismiss() { PulsNotification.requireFx(); hide(PulsNotification.CloseReason.PROGRAMMATIC, true); }
    @Override public void close() { PulsNotification.requireFx(); hide(PulsNotification.CloseReason.PROGRAMMATIC, false); }

    private Rectangle2D screenBounds() {
        var owner = stage.getOwner();
        if (owner != null && owner.getWidth() > 0 && owner.getHeight() > 0) {
            var screens = Screen.getScreensForRectangle(owner.getX() + owner.getWidth() / 2,
                owner.getY() + owner.getHeight() / 2, 1, 1);
            if (!screens.isEmpty()) return screens.getFirst().getVisualBounds();
        }
        return Screen.getPrimary().getVisualBounds();
    }

    private void hide(PulsNotification.CloseReason reason, boolean animated) {
        if (!stage.isShowing()) return;
        if (currentReason != null) {
            if (!animated) { clearWork(); stage.hide(); }
            return;
        }
        currentReason = reason;
        clearWork();
        if (animated) transition(false, stage::hide);
        else stage.hide();
    }

    private void clearWork() {
        timer.stop();
        if (motion != null) { motion.stop(); motion = null; }
    }

    private void setPose(boolean entered) {
        shell.setTranslateX(!entered && animation == Animation.SLIDE ? 38 : 0);
        shell.setOpacity(entered || animation == Animation.NONE ? 1 : 0);
        shell.setScaleX(!entered && animation == Animation.POPUP ? .86 : 1);
        shell.setScaleY(!entered && animation == Animation.POPUP ? .86 : 1);
    }

    private void transition(boolean entered, Runnable done) {
        if (animation == Animation.NONE) { setPose(entered); done.run(); return; }
        var duration = Duration.millis(entered ? 185 : 150);
        var fade = new FadeTransition(duration, shell);
        fade.setToValue(entered ? 1 : 0);
        var effect = new ParallelTransition(fade);
        if (animation == Animation.SLIDE) {
            var slide = new TranslateTransition(duration, shell);
            slide.setToX(entered ? 0 : 38);
            effect.getChildren().add(slide);
        } else if (animation == Animation.POPUP) {
            var scale = new ScaleTransition(duration, shell);
            scale.setToX(entered ? 1 : .86);
            scale.setToY(entered ? 1 : .86);
            effect.getChildren().add(scale);
        }
        motion = effect;
        effect.setOnFinished(_ -> { motion = null; done.run(); });
        effect.play();
    }
}
