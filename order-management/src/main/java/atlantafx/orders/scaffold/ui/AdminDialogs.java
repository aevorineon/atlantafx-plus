/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.ui;

import atlantafx.base.controls.ModalPane;
import atlantafx.base.layout.ModalBox;
import io.github.aevorineon.atlantafxpuls.controls.PulsCloseButton;
import java.util.Objects;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.Effect;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.StageStyle;
import javafx.stage.Window;

/**
 * 工作台的弹窗布局。只绘制一层外框，正文、滚动区与辅助分组按需使用，不再包同尺寸卡片。
 * 所有构建与显示操作均在 JavaFX 应用线程；窗口与模态层宿主始终由调用方提供。
 */
public final class AdminDialogs {
    private static final String CSS = Objects.requireNonNull(
        AdminDialogs.class.getResource("/atlantafx/orders/order-popups.css")).toExternalForm();
    private static final Object BACKDROP = new Object();
    private static final Object CLOSE = new Object();
    private static final String WINDOW_BODY = "commerce-dialog-body";
    private static final String BODY = "admin-dialog-body";
    private static final String HEADING = "admin-dialog-heading";

    private AdminDialogs() { }

    /** 将工作台弹层样式安装到宿主 Scene。重复安装不会添加第二份。 */
    public static void install(Scene scene) {
        FxScope.requireThread();
        var stylesheets = Objects.requireNonNull(scene, "scene").getStylesheets();
        if (!stylesheets.contains(CSS)) stylesheets.add(CSS);
    }

    /**
     * 创建一个未显示的有主窗口。调用方通过 DialogPane 原生按钮类型与事件实现业务验证。
     * 至少应提供一个取消或关闭按钮，让 Esc/X 能遵守 JavaFX Dialog 的关闭契约。
     * 以 Body 叠放图片预览等局部弹层时，可以给 content 的 StackPane 设置业务 ID。
     */
    public static Dialog<ButtonType> window(Window owner, String title, Node content, double width) {
        FxScope.requireThread();
        requireWidth(width);
        String heading = requireTitle(title);
        Objects.requireNonNull(content, "content");
        var dialog = new Dialog<ButtonType>();
        decorate(dialog, owner);
        dialog.setTitle(heading);
        dialog.setResizable(false);
        var pane = dialog.getDialogPane();
        double target = owner != null && owner.getWidth() > 44
            ? Math.min(width, owner.getWidth() - 44) : width;
        pane.setPrefWidth(target);
        pane.setMaxWidth(target);
        var close = close(heading, dialog::close);
        close.setId("commerce-dialog-close");
        pane.setHeader(header(heading, close));
        setBody(dialog, content);
        return dialog;
    }

    /**
     * 创建一个尚未显示的单层模态卡片。标题和关闭按钮同一行，按钮栏独立于正文。
     * 用 show(host, card) 显示；使用 card.close() 关闭。需要滚动时只给正文调用 scrollBody。
     */
    public static ModalBox modal(ModalPane host, String title, Node content, Node actions, double width) {
        FxScope.requireThread();
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(content, "content");
        requireWidth(width);
        String heading = requireTitle(title);
        if (!host.getStyleClass().contains("orders-modal")) host.getStyleClass().add("orders-modal");
        if (!host.getStylesheets().contains(CSS)) host.getStylesheets().add(CSS);
        var body = new StackPane(content);
        body.getStyleClass().add(BODY);
        body.setMinWidth(0);
        body.setMinHeight(0);
        var stack = new VBox();
        stack.setMinWidth(0);
        var card = new ModalBox(host, stack) {
            @Override protected void createLayout() {
                super.createLayout();
                closeButton.setVisible(false);
                closeButton.setManaged(false);
            }
        };
        card.getStyleClass().add("orders-modal-card");
        card.setAccessibleText(heading);
        card.setClearOnClose(true);
        card.setMinWidth(Math.min(width, 220));
        card.setPrefWidth(width);
        card.setMaxSize(width, Region.USE_PREF_SIZE);
        var close = close(heading, card::close);
        card.getProperties().put(CLOSE, close);
        stack.getChildren().addAll(header(heading, close), body);
        VBox.setVgrow(body, Priority.ALWAYS);
        if (actions != null) {
            if (!actions.getStyleClass().contains("orders-modal-actions"))
                actions.getStyleClass().add("orders-modal-actions");
            stack.getChildren().add(actions);
        }
        AnchorPane.setTopAnchor(stack, 0d);
        AnchorPane.setRightAnchor(stack, 0d);
        AnchorPane.setBottomAnchor(stack, 0d);
        AnchorPane.setLeftAnchor(stack, 0d);
        return card;
    }

    /** 已挂载的模态层可能还未完成首个 CSS 脉冲；先初始化皮肤，再显示卡片。 */
    public static void show(ModalPane host, ModalBox card) {
        FxScope.requireAttached(host);
        Objects.requireNonNull(card, "card");
        host.applyCss();
        host.show(card);
    }

    /** 例如为业务自动化或文档测试赋予可识别的关闭按钮 ID。 */
    public static Button closeButton(ModalBox card) {
        FxScope.requireThread();
        Object value = Objects.requireNonNull(card, "card").getProperties().get(CLOSE);
        if (value instanceof Button button) return button;
        throw new IllegalArgumentException("请传入 AdminDialogs.modal 创建的卡片。");
    }

    /** 为长内容设置高度上限而非固定高度；短表单不再强制填满滚动区。 */
    public static ScrollPane scrollBody(Node body, Window owner, double viewportLimit) {
        FxScope.requireThread();
        requireWidth(viewportLimit);
        double cap = owner == null || owner.getHeight() <= 0 ? viewportLimit
            : Math.min(viewportLimit, Math.max(112, owner.getHeight() - 164));
        var scroll = new ScrollPane(Objects.requireNonNull(body, "body"));
        scroll.getStyleClass().add("order-dialog-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(0);
        // Region 的 StackPane/VBox 会用此上限约束子项；不把 viewport 首选高度硬设成上限。
        scroll.setMaxHeight(cap);
        return scroll;
    }

    /** 为已有 Dialog 增加同一个窗口外框，兼容先自定义 pane 后再显示的调用。 */
    public static void decorate(Dialog<?> dialog, Window owner) {
        FxScope.requireThread();
        Objects.requireNonNull(dialog, "dialog");
        boolean rounded = Platform.isSupported(ConditionalFeature.TRANSPARENT_WINDOW);
        if (owner != null) {
            dialog.initOwner(owner);
            dialog.initModality(Modality.WINDOW_MODAL);
        }
        dialog.initStyle(rounded ? StageStyle.TRANSPARENT : StageStyle.UNDECORATED);
        var pane = dialog.getDialogPane();
        pane.getStyleClass().add("commerce-dialog");
        pane.headerProperty().addListener((_, previous, value) -> {
            if (previous != null) previous.getStyleClass().remove("commerce-dialog-heading");
            if (value != null) value.getStyleClass().add("commerce-dialog-heading");
        });
        if (pane.getHeader() != null) pane.getHeader().getStyleClass().add("commerce-dialog-heading");
        if (rounded) pane.getStyleClass().add("commerce-dialog-rounded");

        applyScene(pane.getScene(), owner, rounded);
        pane.sceneProperty().addListener((_, previous, scene) -> applyScene(scene, owner, rounded));
        var backdrop = new BackdropLease();
        dialog.showingProperty().addListener((_, previous, showing) -> {
            if (showing) {
                applyScene(pane.getScene(), owner, rounded);
                backdrop.show(owner);
            } else {
                backdrop.clear();
            }
        });
    }

    /** 以一个透明留白容器挂载内容，返回它以便叠放预览，外框仍由 DialogPane 负责。 */
    public static StackPane setBody(Dialog<?> dialog, Node content) {
        FxScope.requireThread();
        var body = new StackPane(Objects.requireNonNull(content, "content"));
        body.getStyleClass().add(WINDOW_BODY);
        body.setMinWidth(0);
        body.setMinHeight(0);
        Objects.requireNonNull(dialog, "dialog").getDialogPane().setContent(body);
        return body;
    }

    private static HBox header(String heading, Button close) {
        var title = new Label(heading);
        title.getStyleClass().add("admin-dialog-title");
        title.setWrapText(true);
        title.setMinWidth(0);
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        var header = new HBox(10, title, close);
        header.getStyleClass().add(HEADING);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private static Button close(String title, Runnable close) {
        var button = PulsCloseButton.create("关闭 " + title);
        button.getStyleClass().add("admin-dialog-close");
        button.setOnAction(_ -> close.run());
        return button;
    }

    private static String requireTitle(String title) {
        String result = Objects.requireNonNull(title, "title").strip();
        if (result.isEmpty()) throw new IllegalArgumentException("弹窗标题不能为空。");
        return result;
    }

    private static void requireWidth(double size) {
        if (!Double.isFinite(size) || size <= 0) throw new IllegalArgumentException("弹窗尺寸必须为有限正数。");
    }

    private static void applyScene(Scene scene, Window owner, boolean rounded) {
        if (scene == null) return;
        if (rounded) scene.setFill(Color.TRANSPARENT);
        if (owner != null && owner.getScene() != null) {
            var source = owner.getScene();
            scene.setUserAgentStylesheet(source.getUserAgentStylesheet());
            for (String stylesheet : source.getStylesheets()) {
                if (!scene.getStylesheets().contains(stylesheet)) scene.getStylesheets().add(stylesheet);
            }
        }
        install(scene);
    }

    private static final class BackdropLease {
        private Region root;
        private Backdrop active;

        void show(Window owner) {
            clear();
            if (owner == null || owner.getScene() == null
                || !(owner.getScene().getRoot() instanceof Region next)) return;
            root = next;
            if (root.getProperties().get(BACKDROP) instanceof Backdrop prior) {
                active = prior;
            } else {
                active = new Backdrop(root);
                root.getProperties().put(BACKDROP, active);
            }
            active.leases++;
        }

        void clear() {
            if (active == null) return;
            if (--active.leases == 0) {
                active.restore(root);
                root.getProperties().remove(BACKDROP, active);
            }
            root = null;
            active = null;
        }
    }

    /** 同宿主无论多少有主窗口都只加一道遮罩；嵌套 DialogPane 保留自身原有效果。 */
    private static final class Backdrop {
        private final Region mask;
        private final Effect saved;
        private final ColorAdjust dimmed;
        private int leases;

        Backdrop(Region root) {
            if (root instanceof StackPane stack) {
                mask = new Region();
                mask.getStyleClass().add("orders-dialog-scrim");
                mask.setMouseTransparent(true);
                mask.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                stack.getChildren().add(mask);
                saved = null;
                dimmed = null;
            } else if (!root.effectProperty().isBound()) {
                mask = null;
                saved = root.getEffect();
                dimmed = new ColorAdjust();
                dimmed.setInput(saved);
                dimmed.setBrightness(-0.28);
                root.setEffect(dimmed);
            } else {
                mask = null;
                saved = null;
                dimmed = null;
            }
        }

        void restore(Region root) {
            if (mask != null && root instanceof StackPane stack) stack.getChildren().remove(mask);
            if (dimmed != null && root.getEffect() == dimmed && !root.effectProperty().isBound()) {
                root.setEffect(saved);
            }
        }
    }
}
