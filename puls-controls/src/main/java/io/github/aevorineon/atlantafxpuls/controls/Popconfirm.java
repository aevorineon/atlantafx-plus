/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/** 锚定任意 JavaFX 节点的确认气泡，确认、取消与关闭是三个不同结果。 */
public final class Popconfirm {
    public enum Result { CONFIRMED, CANCELLED, DISMISSED }

    public enum ButtonTone { DEFAULT, PRIMARY, SUCCESS, WARNING, DANGER, TEXT }

    /** 自定义按钮可调用相同的确认、取消操作。 */
    public record Actions(Runnable confirm, Runnable cancel) {}

    private final Button confirm = new Button("确认");
    private final Button cancel = new Button("取消");
    private final Label title = new Label();
    private final Label defaultIcon = new Label("❔");
    private final StackPane iconSlot = new StackPane(defaultIcon);
    private final FlowPane defaultActions = new FlowPane(8, 6, cancel, confirm);
    private final StackPane actionSlot = new StackPane(defaultActions);
    private final AnchoredCard popup;
    private Consumer<Result> onResult = _ -> {};
    private Runnable onConfirm = () -> {};
    private Runnable onCancel = () -> {};
    private Result result;
    private Node initialFocus = cancel;

    public Popconfirm(String question) {
        setTitle(question);
        title.setWrapText(true);
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        defaultIcon.setText("●");
        defaultIcon.setTextFill(Color.web("#e79216"));
        var questionMark = new Label("?");
        questionMark.setTextFill(Color.WHITE);
        questionMark.setStyle("-fx-font-size:9px;-fx-font-weight:bold;");
        iconSlot.getChildren().add(questionMark);
        HBox body = new HBox(8, iconSlot, title);
        body.setAlignment(Pos.CENTER_LEFT);
        iconSlot.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        iconSlot.managedProperty().bind(iconSlot.visibleProperty());
        defaultActions.setAlignment(Pos.CENTER_RIGHT);
        defaultActions.setPrefWrapLength(100);
        cancel.setMinWidth(Region.USE_PREF_SIZE);
        confirm.setMinWidth(Region.USE_PREF_SIZE);
        actionSlot.setAlignment(Pos.CENTER_RIGHT);
        setConfirmTone(ButtonTone.PRIMARY);
        setCancelTone(ButtonTone.TEXT);
        var root = new VBox(13, body, actionSlot);
        root.getStyleClass().add("ap-anchored-card");
        popup = new AnchoredCard(root, true, () -> {
            var outcome = result == null ? Result.DISMISSED : result;
            try {
                if (outcome == Result.CONFIRMED) onConfirm.run();
                if (outcome == Result.CANCELLED) onCancel.run();
            } finally {
                onResult.accept(outcome);
            }
        });
        popup.minimumBodyWidth = () -> {
            var action = actionSlot.getChildren().getFirst();
            double actionWidth = action == defaultActions
                ? cancel.prefWidth(-1) + confirm.prefWidth(-1) + defaultActions.getHgap()
                : action.prefWidth(-1);
            return Math.ceil(actionWidth + root.getInsets().getLeft() + root.getInsets().getRight());
        };
        setWidth(150);
        confirm.setOnAction(e -> finish(Result.CONFIRMED));
        cancel.setOnAction(e -> finish(Result.CANCELLED));
    }

    public void setTitle(String value) { title.setText(Objects.requireNonNull(value)); }
    public String getTitle() { return title.getText(); }
    public void setConfirmText(String value) { confirm.setText(Objects.requireNonNull(value)); }
    public void setCancelText(String value) { cancel.setText(Objects.requireNonNull(value)); }
    public void setConfirmTone(ButtonTone tone) { tone(confirm, tone); }
    public void setCancelTone(ButtonTone tone) { tone(cancel, tone); }

    /** 设置默认问号底色；使用自定义 Node 时由宿主给该节点着色。 */
    public void setIconColor(Color value) { defaultIcon.setTextFill(Objects.requireNonNull(value)); }

    /** 替换原生图标节点；业务控件可以自行使用 Ikonli 等图标库。 */
    public void setIcon(Node value) { iconSlot.getChildren().setAll(Objects.requireNonNull(value)); }
    public void setHideIcon(boolean value) { iconSlot.setVisible(!value); }
    public boolean isHideIcon() { return !iconSlot.isVisible(); }

    /** 首选宽度（JavaFX 逻辑像素）；动作区需要时自动扩宽，较窄屏幕上默认按钮可换行。 */
    public void setWidth(double value) {
        if (!Double.isFinite(value) || value <= 0) throw new IllegalArgumentException("宽度必须为有限正值");
        popup.preferredWidth = Math.max(150, value);
    }

    public double getWidth() { return popup.preferredWidth; }

    /**
     * 创建自定义操作区。传 null 恢复默认按钮。
     * 初始焦点优先落到自定义树的第一个可交互节点。
     */
    public void setActionsFactory(Function<Actions, Node> factory) {
        if (factory == null) {
            actionSlot.getChildren().setAll(defaultActions);
            initialFocus = cancel;
        } else {
            Node actions = Objects.requireNonNull(factory.apply(
                new Actions(() -> finish(Result.CONFIRMED), () -> finish(Result.CANCELLED))));
            actionSlot.getChildren().setAll(actions);
            initialFocus = firstInteractive(actions);
            if (initialFocus == null) {
                actionSlot.setFocusTraversable(true);
                initialFocus = actionSlot;
            }
        }
    }

    public boolean show(Node anchor) {
        if (popup.isShowing()) return false;
        result = null;
        return popup.show(anchor, initialFocus);
    }

    public boolean isShowing() { return popup.isShowing(); }
    public void dismiss() { popup.hide(false); }
    public void hide() { dismiss(); }
    public void setOnResult(Consumer<Result> handler) { onResult = Objects.requireNonNull(handler); }
    public void setOnConfirm(Runnable handler) { onConfirm = Objects.requireNonNull(handler); }
    public void setOnCancel(Runnable handler) { onCancel = Objects.requireNonNull(handler); }
    public void setPlacement(BubblePlacement value) { popup.placement = Objects.requireNonNull(value); }

    private void finish(Result value) {
        if (!popup.isShowing()) return;
        result = value;
        popup.hide(true);
    }

    private static Node firstInteractive(Node node) {
        if (node.isFocusTraversable() && !node.isDisabled() && node.isVisible()) return node;
        if (node instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                Node result = firstInteractive(child);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static void tone(Button button, ButtonTone value) {
        button.getStyleClass().removeAll("accent", "success", "warning", "danger", "flat");
        switch (Objects.requireNonNull(value)) {
            case PRIMARY -> button.getStyleClass().add("accent");
            case SUCCESS -> button.getStyleClass().add("success");
            case WARNING -> button.getStyleClass().add("warning");
            case DANGER -> button.getStyleClass().add("danger");
            case TEXT -> button.getStyleClass().add("flat");
            case DEFAULT -> { }
        }
    }
}
