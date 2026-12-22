/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ChangeListener;
import javafx.css.PseudoClass;
import javafx.event.EventHandler;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.VPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/**
 * 单一场景内的异步消息弹框。通过显式宿主继承主题和应用服务，不创建新窗口。
 * API 行为参考 Element Plus MessageBox，控件与渲染均为独立 JavaFX 实现。
 */
public final class MessageBox {

    public enum Action { CONFIRM, CANCEL, CLOSE }
    public enum Reason { CONFIRM_BUTTON, CANCEL_BUTTON, CLOSE_BUTTON, BACKDROP, ESCAPE, CONTENT, PROGRAMMATIC, OWNER_REMOVED }
    public enum Tone { NONE, PRIMARY, SUCCESS, WARNING, INFO, ERROR }
    public enum InputType { TEXT, PASSWORD }
    public enum Size { SMALL, DEFAULT, LARGE }
    public enum ButtonTone { DEFAULT, PRIMARY, SUCCESS, WARNING, DANGER, INFO }

    /** 仅确认才带输入值；显式原因不受“区分关闭与取消”开关影响。 */
    public record Result(Action action, Reason reason, Optional<String> value) { }

    /** 异步守卫的参数；仅当操作为确认时提供校验后的输入。 */
    public record Attempt(Action action, Reason reason, Optional<String> value) { }

    /** 阻止关闭可附带说明；校验成功或允许关闭均使用 allow()。 */
    public record Decision(boolean permitted, String explanation) {
        public static Decision allow() { return new Decision(true, ""); }
        public static Decision reject(String explanation) { return new Decision(false, Objects.requireNonNull(explanation)); }
    }

    /** 自定义内容能够调用同样的校验和关闭守卫。 */
    public interface Actions {
        void confirm();
        void cancel();
        void close();
    }

    /** 每次打开的配置快照；复制后才使用，可在同一 FX 线程重用。 */
    public static final class Options implements Cloneable {
        private String title = "", text = "", initial = "", placeholder = "", invalid = "输入的数据不合法。";
        private String confirmText = "确定", cancelText = "取消";
        private String customClass = "", customStyle = "", modalClass = "", confirmClass = "", cancelClass = "";
        private boolean autofocus = true, modal = true, close = true, lockScroll = true;
        private boolean confirm = true, cancel, input, distinguish, center, draggable, overflow, round;
        private boolean backdrop = true, escape = true;
        private Tone tone = Tone.NONE;
        private InputType inputType = InputType.TEXT;
        private Size buttonSize = Size.DEFAULT;
        private ButtonTone confirmTone = ButtonTone.PRIMARY, cancelTone = ButtonTone.DEFAULT;
        private Pattern pattern;
        private Function<String, Decision> validator;
        private Function<Attempt, ? extends CompletionStage<Decision>> beforeClose;
        private Function<Actions, ? extends Node> content;
        private Supplier<? extends Node> icon, closeIcon, confirmLoadingIcon, cancelLoadingIcon;
        private Consumer<Result> callback;

        public Options title(String v) { title = Objects.requireNonNull(v); return this; }
        public Options text(String v) { text = Objects.requireNonNull(v); content = null; return this; }
        public Options content(Function<Actions, ? extends Node> v) { content = Objects.requireNonNull(v); return this; }
        public Options autofocus(boolean v) { autofocus = v; return this; }
        public Options modal(boolean v) { modal = v; return this; }
        public Options lockScroll(boolean v) { lockScroll = v; return this; }
        public Options showClose(boolean v) { close = v; return this; }
        public Options showConfirmButton(boolean v) { confirm = v; return this; }
        public Options showCancelButton(boolean v) { cancel = v; return this; }
        public Options showInput(boolean v) { input = v; return this; }
        public Options distinguishCancelAndClose(boolean v) { distinguish = v; return this; }
        public Options closeOnClickModal(boolean v) { backdrop = v; return this; }
        public Options closeOnPressEscape(boolean v) { escape = v; return this; }
        public Options center(boolean v) { center = v; return this; }
        public Options draggable(boolean v) { draggable = v; return this; }
        public Options overflow(boolean v) { overflow = v; return this; }
        public Options roundButton(boolean v) { round = v; return this; }
        public Options buttonSize(Size v) { buttonSize = Objects.requireNonNull(v); return this; }
        public Options type(Tone v) { tone = Objects.requireNonNull(v); return this; }
        public Options icon(Supplier<? extends Node> v) { icon = Objects.requireNonNull(v); return this; }
        public Options closeIcon(Supplier<? extends Node> v) { closeIcon = Objects.requireNonNull(v); return this; }
        public Options customClass(String v) { customClass = Objects.requireNonNull(v); return this; }
        public Options customStyle(String v) { customStyle = Objects.requireNonNull(v); return this; }
        public Options modalClass(String v) { modalClass = Objects.requireNonNull(v); return this; }
        public Options confirmButtonText(String v) { confirmText = Objects.requireNonNull(v); return this; }
        public Options cancelButtonText(String v) { cancelText = Objects.requireNonNull(v); return this; }
        public Options confirmButtonType(ButtonTone v) { confirmTone = Objects.requireNonNull(v); return this; }
        public Options cancelButtonType(ButtonTone v) { cancelTone = Objects.requireNonNull(v); return this; }
        public Options confirmButtonClass(String v) { confirmClass = Objects.requireNonNull(v); return this; }
        public Options cancelButtonClass(String v) { cancelClass = Objects.requireNonNull(v); return this; }
        public Options confirmButtonLoadingIcon(Supplier<? extends Node> v) { confirmLoadingIcon = Objects.requireNonNull(v); return this; }
        public Options cancelButtonLoadingIcon(Supplier<? extends Node> v) { cancelLoadingIcon = Objects.requireNonNull(v); return this; }
        public Options inputType(InputType v) { inputType = Objects.requireNonNull(v); return this; }
        public Options inputValue(String v) { initial = Objects.requireNonNull(v); return this; }
        public Options inputPlaceholder(String v) { placeholder = Objects.requireNonNull(v); return this; }
        public Options inputPattern(Pattern v) { pattern = Objects.requireNonNull(v); return this; }
        public Options inputValidator(Function<String, Decision> v) { validator = Objects.requireNonNull(v); return this; }
        public Options inputErrorMessage(String v) { invalid = Objects.requireNonNull(v); return this; }
        public Options beforeClose(Function<Attempt, ? extends CompletionStage<Decision>> v) { beforeClose = Objects.requireNonNull(v); return this; }
        public Options callback(Consumer<Result> v) { callback = Objects.requireNonNull(v); return this; }
        private Options snapshot() {
            try { return (Options) clone(); }
            catch (CloneNotSupportedException e) { throw new AssertionError(e); }
        }
    }

    private static final Object ACTIVE = new Object();
    private static final PseudoClass DRAGGING = PseudoClass.getPseudoClass("dragging");
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");

    private MessageBox() { }

    public static Session show(Pane owner, Options options) {
        requireFx();
        if (!(owner instanceof StackPane || owner instanceof AnchorPane) || owner.getScene() == null)
            throw new IllegalArgumentException("消息弹框需要已接入场景的 StackPane 或 AnchorPane。");
        var session = new Session(owner, Objects.requireNonNull(options).snapshot());
        session.open();
        return session;
    }

    public static Session alert(Pane owner, String message, String title) {
        return alert(owner, message, title, o -> {});
    }
    public static Session alert(Pane owner, String message, String title, Consumer<Options> options) {
        return shortcut(owner, new Options().text(message).title(title).closeOnClickModal(false).closeOnPressEscape(false), options);
    }
    public static Session confirm(Pane owner, String message, String title) {
        return confirm(owner, message, title, o -> {});
    }
    public static Session confirm(Pane owner, String message, String title, Consumer<Options> options) {
        return shortcut(owner, new Options().text(message).title(title).showCancelButton(true), options);
    }
    public static Session prompt(Pane owner, String message, String title) {
        return prompt(owner, message, title, o -> {});
    }
    public static Session prompt(Pane owner, String message, String title, Consumer<Options> options) {
        return shortcut(owner, new Options().text(message).title(title).showCancelButton(true).showInput(true), options);
    }
    private static Session shortcut(Pane owner, Options initial, Consumer<Options> options) {
        requireFx();
        Objects.requireNonNull(options).accept(initial);
        return show(owner, initial);
    }

    /** 仅关闭指定宿主的弹框，逐个返回 PROGRAMMATIC；不影响同场景其他容器。 */
    public static void closeAll(Pane owner) {
        requireFx();
        Objects.requireNonNull(owner);
        Scene scene = owner.getScene();
        if (scene == null) return;
        active(scene).reversed().stream().filter(s -> s.owner == owner).toList()
            .forEach(s -> s.finish(Action.CLOSE, Reason.PROGRAMMATIC, Optional.empty()));
    }

    @SuppressWarnings("unchecked")
    private static List<Session> active(Scene scene) {
        return (List<Session>) scene.getProperties().computeIfAbsent(ACTIVE, k -> new ArrayList<Session>());
    }

    private static void requireFx() {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("请在 JavaFX 应用线程中操作 MessageBox。");
    }

    public static final class Session {
        private final Pane owner;
        private final Scene scene;
        private final Window window;
        private final Options options;
        private final Node previousFocus;
        private final StackPane overlay = new StackPane() {
            @Override protected void layoutChildren() {
                mask.resizeRelocate(0, 0, getWidth(), getHeight());
                // 遮罩填满宿主，短正文则按首选高度布局，不拉伸消息卡片。
                layoutInArea(card, 12, 12, Math.max(0, getWidth() - 24), Math.max(0, getHeight() - 24),
                    -1, Insets.EMPTY, false, false, HPos.CENTER, VPos.CENTER);
            }
        };
        private final Region mask = new Region();
        private final VBox card = new VBox(13);
        private final HBox header = new HBox(10);
        private final Label error = new Label();
        private final Label title = new Label();
        private final Button confirmButton;
        private final Button cancelButton;
        private final Button closeButton = PlusCloseButton.create("关闭消息弹框");
        private final TextField input;
        private final CompletableFuture<Result> result = new CompletableFuture<>();
        private final EventHandler<KeyEvent> keys = this::onKey;
        private final EventHandler<ScrollEvent> scrolling = this::onScroll;
        private final ChangeListener<Node> focus = (p, old, now) -> keepFocus(now);
        private final ChangeListener<String> theme = (p, old, now) -> refreshTheme();
        private final ChangeListener<Boolean> windowShowing = (p, before, showing) -> {
            if (!showing) finish(Action.CLOSE, Reason.OWNER_REMOVED, Optional.empty());
        };
        private boolean pending, closed;
        private double dragOffsetX, dragOffsetY, startX, startY;

        private Session(Pane owner, Options options) {
            this.owner = owner;
            this.scene = owner.getScene();
            this.window = scene.getWindow();
            this.options = options;
            this.previousFocus = sceneFocus();
            this.input = options.input ? options.inputType == InputType.PASSWORD ? new PasswordField() : new TextField() : null;
            confirmButton = createButton(options.confirmText, options.confirmTone, options.confirmClass, "message-box-confirm");
            cancelButton = createButton(options.cancelText, options.cancelTone, options.cancelClass, "message-box-cancel");
        }

        /** 每个关闭路径都正常返回有类型的 Result，而不是用异常传递普通取消。 */
        public CompletionStage<Result> result() { return result.minimalCompletionStage(); }
        public boolean isShowing() { requireFx(); return !closed; }
        /** 经由关闭守卫请求程序化关闭。 */
        public void close() { request(Action.CLOSE, Reason.PROGRAMMATIC); }

        private void open() {
            overlay.setId("message-box-overlay");
            overlay.getStyleClass().add("ap-message-box-overlay");
            refreshTheme();
            overlay.getStylesheets().add(Objects.requireNonNull(MessageBox.class.getResource("message-box.css")).toExternalForm());
            overlay.setPickOnBounds(false);
            // 保证遮罩盖住当前宿主内容；同级更晚创建的弹框自然在最前。
            overlay.setViewOrder(-100);
            if (owner instanceof AnchorPane) {
                AnchorPane.setTopAnchor(overlay, 0d);
                AnchorPane.setRightAnchor(overlay, 0d);
                AnchorPane.setBottomAnchor(overlay, 0d);
                AnchorPane.setLeftAnchor(overlay, 0d);
            }
            mask.setId("message-box-mask");
            mask.getStyleClass().add("ap-message-box-mask");
            addClasses(mask, options.modalClass);
            mask.setVisible(options.modal);
            // 记住从遮罩按下的位置，避免从弹框内拖出时误关闭。
            mask.setOnMousePressed(e -> e.consume());
            mask.setOnMouseClicked(e -> {
                if (isTop() && options.backdrop && e.getButton() == MouseButton.PRIMARY && e.isStillSincePress())
                    request(Action.CLOSE, Reason.BACKDROP);
                e.consume();
            });
            card.setId("message-box-card");
            card.getStyleClass().add("ap-message-box-card");
            addClasses(card, options.customClass);
            card.setStyle(options.customStyle);
            card.setMinWidth(0);
            card.setPrefWidth(420);
            card.setMaxWidth(420);
            card.setMinHeight(0);
            card.setAlignment(options.center ? Pos.TOP_CENTER : Pos.TOP_LEFT);
            card.setFocusTraversable(true);
            card.setAccessibleText(options.title.isBlank() ? "消息弹框" : options.title);
            card.maxHeightProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(1, overlay.getHeight() - 24), overlay.heightProperty()));

            title.setText(options.title);
            title.setWrapText(true);
            title.getStyleClass().add("ap-message-box-title");
            title.setMaxWidth(Double.MAX_VALUE);
            title.setAlignment(options.center ? Pos.CENTER : Pos.CENTER_LEFT);
            title.setMinWidth(0);
            closeButton.setId("message-box-close");
            closeButton.getStyleClass().add("ap-message-box-close");
            closeButton.setOnAction(e -> request(Action.CLOSE, Reason.CLOSE_BUTTON));
            if (options.closeIcon != null) {
                closeButton.setGraphic(Objects.requireNonNull(options.closeIcon.get()));
            }
            var placeholder = new Region();
            placeholder.minWidthProperty().bind(closeButton.widthProperty());
            header.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(title, Priority.ALWAYS);
            if (options.center && options.close) header.getChildren().add(placeholder);
            header.getChildren().add(title);
            if (options.close) header.getChildren().add(closeButton);
            if (options.draggable) enableDrag();
            if (!options.title.isBlank() || options.close || options.draggable) card.getChildren().add(header);

            var actions = new Actions() {
                @Override public void confirm() { request(Action.CONFIRM, Reason.CONTENT); }
                @Override public void cancel() { request(Action.CANCEL, Reason.CONTENT); }
                @Override public void close() { request(Action.CLOSE, Reason.CONTENT); }
            };
            Node main = options.content == null ? textLabel(options.text) : Objects.requireNonNull(options.content.apply(actions));
            if (main.getParent() != null || main.getScene() != null)
                throw new IllegalArgumentException("自定义内容必须提供未挂载的新节点。");
            Node icon = options.icon == null ? toneIcon() : Objects.requireNonNull(options.icon.get());
            var content = new VBox(9);
            content.setAlignment(options.center ? Pos.CENTER : Pos.CENTER_LEFT);
            if (icon != null && options.center) content.getChildren().addAll(icon, main);
            else if (icon != null) {
                var row = new HBox(10, icon, main);
                row.setAlignment(Pos.CENTER_LEFT);
                HBox.setHgrow(main, Priority.ALWAYS);
                content.getChildren().add(row);
            } else content.getChildren().add(main);
            if (input != null) {
                input.setId("message-box-input");
                input.setText(options.initial);
                input.setPromptText(options.placeholder);
                input.setAccessibleText(options.placeholder.isBlank() ? "输入内容" : options.placeholder);
                input.textProperty().addListener((p, old, text) -> showError(""));
                input.setOnAction(e -> request(Action.CONFIRM, Reason.CONFIRM_BUTTON));
                content.getChildren().add(input);
            }
            error.getStyleClass().add("ap-message-box-error");
            error.setId("message-box-error");
            error.setWrapText(true);
            error.setVisible(false);
            error.managedProperty().bind(error.visibleProperty());
            content.getChildren().add(error);
            var scroll = new ScrollPane(content);
            scroll.getStyleClass().add("ap-message-box-body");
            scroll.setFitToWidth(true);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.setMinHeight(0);
            scroll.setPannable(false);
            scroll.setFocusTraversable(false);
            scroll.prefViewportHeightProperty().bind(content.layoutBoundsProperty().map(bounds -> bounds.getHeight()));
            VBox.setVgrow(scroll, Priority.SOMETIMES);
            card.getChildren().add(scroll);

            var footer = new FlowPane(8, 6);
            footer.setAlignment(options.center ? Pos.CENTER : Pos.CENTER_RIGHT);
            confirmButton.setOnAction(e -> request(Action.CONFIRM, Reason.CONFIRM_BUTTON));
            cancelButton.setOnAction(e -> request(Action.CANCEL, Reason.CANCEL_BUTTON));
            if (options.cancel) footer.getChildren().add(cancelButton);
            if (options.confirm) footer.getChildren().add(confirmButton);
            if (!footer.getChildren().isEmpty()) card.getChildren().add(footer);

            overlay.getChildren().addAll(mask, card);
            overlay.sceneProperty().addListener((p, old, now) -> {
                if (old == scene && now != scene) finish(Action.CLOSE, Reason.OWNER_REMOVED, Optional.empty());
            });
            active(scene).add(this);
            owner.getChildren().add(overlay);
            if (window != null) window.showingProperty().addListener(windowShowing);
            scene.addEventFilter(KeyEvent.KEY_PRESSED, keys);
            scene.addEventFilter(ScrollEvent.ANY, scrolling);
            scene.focusOwnerProperty().addListener(focus);
            scene.userAgentStylesheetProperty().addListener(theme);
            if (options.autofocus) Platform.runLater(() -> { if (isTop()) focusInside(); });
        }

        private void refreshTheme() {
            String source = scene.getUserAgentStylesheet();
            if (source == null) source = Application.getUserAgentStylesheet();
            boolean atlanta = source != null && source.contains("/atlantafx/base/theme/");
            overlay.pseudoClassStateChanged(PseudoClass.getPseudoClass("atlanta"), atlanta);
        }

        private Button createButton(String description, ButtonTone tone, String classes, String id) {
            var button = new Button(description);
            button.setId(id);
            button.setWrapText(true);
            button.setMaxWidth(230);
            button.getStyleClass().addAll("ap-message-box-action",
                "ap-message-box-" + options.buttonSize.name().toLowerCase(java.util.Locale.ROOT));
            if (tone != ButtonTone.DEFAULT) {
                var style = tone == ButtonTone.PRIMARY ? "accent" : tone.name().toLowerCase(java.util.Locale.ROOT);
                button.getStyleClass().addAll(style, "ap-message-box-action-" + style);
            }
            if (options.round) button.getStyleClass().add("ap-message-box-rounded");
            addClasses(button, classes);
            return button;
        }

        private static Label textLabel(String text) {
            var label = new Label(text);
            label.setWrapText(true);
            label.setMinWidth(0);
            return label;
        }

        private Node toneIcon() {
            if (options.tone == Tone.NONE) return null;
            var icon = new Label(switch (options.tone) {
                case SUCCESS -> "✓";
                case WARNING -> "!";
                case ERROR -> "×";
                case PRIMARY, INFO -> "i";
                case NONE -> throw new AssertionError("NONE 不创建图标");
            });
            icon.getStyleClass().addAll("ap-message-box-icon",
                "ap-message-box-icon-" + options.tone.name().toLowerCase(java.util.Locale.ROOT));
            icon.setAccessibleText(switch (options.tone) {
                case SUCCESS -> "成功"; case WARNING -> "警告"; case ERROR -> "错误";
                case PRIMARY -> "主要信息"; case INFO -> "信息"; case NONE -> "";
            });
            return icon;
        }

        private void enableDrag() {
            header.getStyleClass().add("ap-message-box-drag-handle");
            header.setOnMousePressed(e -> {
                if (e.getButton() != MouseButton.PRIMARY || (e.getTarget() instanceof Node n && contains(closeButton, n))) return;
                dragOffsetX = card.getTranslateX();
                dragOffsetY = card.getTranslateY();
                var point = overlay.sceneToLocal(e.getSceneX(), e.getSceneY());
                startX = point.getX();
                startY = point.getY();
            });
            header.setOnMouseDragged(e -> {
                if (!e.isPrimaryButtonDown() || (e.getTarget() instanceof Node n && contains(closeButton, n))) return;
                var point = overlay.sceneToLocal(e.getSceneX(), e.getSceneY());
                card.setTranslateX(dragOffsetX + point.getX() - startX);
                card.setTranslateY(dragOffsetY + point.getY() - startY);
                card.pseudoClassStateChanged(DRAGGING, true);
                clamp();
                e.consume();
            });
            header.setOnMouseReleased(e -> card.pseudoClassStateChanged(DRAGGING, false));
            overlay.widthProperty().addListener(p -> clamp());
            overlay.heightProperty().addListener(p -> clamp());
        }

        private void clamp() {
            if (options.overflow || card.getWidth() <= 0) return;
            double dx = Math.max(0, (overlay.getWidth() - card.getWidth()) / 2 - 10);
            double dy = Math.max(0, (overlay.getHeight() - card.getHeight()) / 2 - 10);
            card.setTranslateX(Math.clamp(card.getTranslateX(), -dx, dx));
            card.setTranslateY(Math.clamp(card.getTranslateY(), -dy, dy));
        }

        private void onScroll(ScrollEvent event) {
            if (isTop() && options.lockScroll && event.getTarget() instanceof Node n && !contains(card, n)) event.consume();
        }

        private void keepFocus(Node now) {
            if (now != null && isTop() && options.modal && !contains(card, now)) Platform.runLater(() -> {
                if (isTop() && !contains(card, sceneFocus())) focusInside();
            });
        }

        private void onKey(KeyEvent event) {
            if (!isTop()) return;
            var code = event.getCode();
            boolean inCard = event.getTarget() instanceof Node n && contains(card, n);
            if (code == KeyCode.ESCAPE && (options.modal || inCard)) {
                if (options.escape) request(Action.CLOSE, Reason.ESCAPE);
                event.consume();
            } else if (code == KeyCode.TAB && options.modal) {
                var order = new ArrayList<Node>();
                focusable(card, order);
                if (order.isEmpty()) card.requestFocus();
                else {
                    int current = order.indexOf(sceneFocus());
                    int next = current == -1 ? event.isShiftDown() ? order.size() - 1 : 0
                        : Math.floorMod(current + (event.isShiftDown() ? -1 : 1), order.size());
                    order.get(next).requestFocus();
                }
                event.consume();
            } else if (options.modal && !inCard) event.consume();
        }

        private void focusInside() {
            if (input != null && !input.isDisabled()) input.requestFocus();
            else if (options.confirm && !confirmButton.isDisabled()) confirmButton.requestFocus();
            else {
                var order = new ArrayList<Node>();
                focusable(card, order);
                if (order.isEmpty()) card.requestFocus();
                else order.getFirst().requestFocus();
            }
        }

        private Node sceneFocus() { return scene.getFocusOwner(); }

        private boolean isTop() {
            if (closed) return false;
            var sessions = active(scene);
            return !sessions.isEmpty() && sessions.getLast() == this;
        }

        private void request(Action action, Reason reason) {
            requireFx();
            if (closed || pending || overlay.getScene() != scene) return;
            Optional<String> value = Optional.empty();
            if (action == Action.CONFIRM && input != null) {
                var candidate = input.getText();
                try {
                    if (options.pattern != null && !options.pattern.matcher(candidate).find()) { invalid(options.invalid); return; }
                    if (options.validator != null) {
                        var validation = Objects.requireNonNull(options.validator.apply(candidate));
                        if (!validation.permitted) { invalid(message(validation.explanation, options.invalid)); return; }
                    }
                } catch (RuntimeException ex) {
                    invalid(options.invalid);
                    return;
                }
                value = Optional.of(candidate);
            }
            if (options.beforeClose == null) { finish(action, reason, value); return; }

            var attempt = new Attempt(action, reason, value);
            pending = true;
            showError("");
            try {
                busy(actButton(action), true);
                Objects.requireNonNull(options.beforeClose.apply(attempt)).whenComplete((decision, failure) -> {
                    Runnable update = () -> afterGuard(attempt, decision, failure);
                    if (Platform.isFxApplicationThread()) update.run(); else Platform.runLater(update);
                });
            } catch (RuntimeException ex) {
                afterGuard(attempt, null, ex);
            }
        }

        private void afterGuard(Attempt attempt, Decision decision, Throwable failure) {
            if (closed || !pending) return;
            pending = false;
            busy(actButton(attempt.action), false);
            if (failure != null || decision == null) showError("操作未完成，请重试。");
            else if (decision.permitted) finish(attempt.action, attempt.reason, attempt.value);
            else showError(message(decision.explanation, "暂时无法关闭，请重试。"));
        }

        private Button actButton(Action action) {
            return switch (action) {
                case CONFIRM -> options.confirm ? confirmButton : null;
                case CANCEL -> options.cancel ? cancelButton : null;
                case CLOSE -> options.close ? closeButton : null;
            };
        }

        private void busy(Button target, boolean running) {
            confirmButton.setDisable(running);
            cancelButton.setDisable(running);
            closeButton.setDisable(running);
            if (input != null) input.setDisable(running);
            card.pseudoClassStateChanged(PseudoClass.getPseudoClass("busy"), running);
            if (running && options.modal && !contains(card, sceneFocus())) card.requestFocus();
            if (target != null && target != closeButton) {
                Supplier<? extends Node> factory = target == confirmButton ? options.confirmLoadingIcon : options.cancelLoadingIcon;
                if (running) {
                    Node icon = factory == null ? null : factory.get();
                    if (icon == null) {
                        var spinner = new ProgressIndicator();
                        spinner.setMaxSize(16, 16);
                        spinner.setPrefSize(16, 16);
                        icon = spinner;
                    }
                    target.setGraphic(icon);
                } else target.setGraphic(null);
            }
        }

        private void invalid(String message) {
            showError(message);
            if (input != null) {
                input.pseudoClassStateChanged(INVALID, true);
                input.requestFocus();
            }
        }

        private void showError(String message) {
            error.setText(message);
            error.setVisible(!message.isBlank());
            if (input != null) input.pseudoClassStateChanged(INVALID, false);
        }

        private void finish(Action action, Reason reason, Optional<String> value) {
            if (closed) return;
            boolean wasTop = isTop();
            closed = true;
            scene.removeEventFilter(KeyEvent.KEY_PRESSED, keys);
            scene.removeEventFilter(ScrollEvent.ANY, scrolling);
            scene.focusOwnerProperty().removeListener(focus);
            scene.userAgentStylesheetProperty().removeListener(theme);
            if (window != null) window.showingProperty().removeListener(windowShowing);
            var sessions = active(scene);
            sessions.remove(this);
            owner.getChildren().remove(overlay);
            card.maxHeightProperty().unbind();
            if (wasTop) {
                if (previousFocus != null && previousFocus.getScene() == scene && !previousFocus.isDisabled())
                    previousFocus.requestFocus();
                else if (!sessions.isEmpty()) sessions.getLast().focusInside();
            }
            if (sessions.isEmpty()) scene.getProperties().remove(ACTIVE);
            if (input != null) input.clear();
            var resolution = new Result(action == Action.CLOSE && !options.distinguish ? Action.CANCEL : action, reason, value);
            result.complete(resolution);
            if (options.callback != null) options.callback.accept(resolution);
        }
    }

    private static String message(String text, String fallback) {
        return text == null || text.isBlank() ? fallback : text;
    }

    private static boolean contains(Node parent, Node candidate) {
        for (Node node = candidate; node != null; node = node.getParent()) if (node == parent) return true;
        return false;
    }

    private static void focusable(Parent parent, List<Node> into) {
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (!child.isVisible() || child.isDisabled() || !child.isManaged()) continue;
            if (child.isFocusTraversable()) into.add(child);
            else if (child instanceof Parent nested) focusable(nested, into);
        }
    }

    private static void addClasses(Node node, String names) {
        if (!names.isBlank()) node.getStyleClass().addAll(names.strip().split("\\s+"));
    }
}
