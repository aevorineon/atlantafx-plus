/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import atlantafx.base.util.Animations;
import java.util.Objects;
import java.util.function.Function;
import javafx.animation.Animation;
import javafx.beans.NamedArg;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.control.Skin;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;

/**
 * 在当前场景上显示应用对话框的容器，
 * 无需打开模态 {@link Stage}。它是一块半透明的玻璃面板，
 * 可承载任意内容，并为内容的出现添加动画。
 *
 * <p>当 {@link #displayProperty()} 的值变化时，模态面板会相应调整自己的
 * {@link #viewOrderProperty()}，从而移至父容器的上方或退回原来的
 * 层级。可通过构造器参数设置面板层级目标值。
 * 这也意味着 <b>不能</b>手动更改模态面板的
 * {@link #viewOrderProperty()} 属性。
 *
 * <p>示例：
 *
 * <pre>{@code
 * public class ModalPaneExample extends Application {
 *
 *     @Override
 *     public void start(Stage primaryStage) {
 *         setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
 *
 *         class Dialog extends VBox {
 *
 *             public Dialog(int width, int height, Runnable closeHandler) {
 *                 super();
 *
 *                 setMinSize(width, height);
 *                 setMaxSize(width, height);
 *                 setSpacing(10);
 *                 setStyle("-fx-background-color: -color-bg-default;");
 *
 *                 var closeBtn = new Button("Close");
 *                 closeBtn.setOnAction(e -> closeHandler.run());
 *                 getChildren().setAll(closeBtn);
 *             }
 *         }
 *
 *         var modalPane = new ModalPane();
 *         modalPane.setAlignment(Pos.CENTER);
 *
 *         var dialogOpenBtn = new Button("Open Dialog");
 *         dialogOpenBtn.setOnAction(e ->
 *             modalPane.show(new Dialog(300, 300, () -> modalPane.hide(true)))
 *         );
 *
 *         var root = new StackPane();
 *         root.getChildren().addAll(new VBox(dialogOpenBtn), modalPane);
 *
 *         primaryStage.setScene(new Scene(root, 600, 600));
 *         primaryStage.show();
 *     }
 * }
 * }</pre>
 */
public class ModalPane extends Control {

    /**
     * 设置到模态窗格的默认值
     * 当它必须是在其他节点上方.
     */
    public static final int Z_FRONT = -10;

    /**
     * 设置到模态窗格的默认值
     * 当它必须低于其他节点时.
     */
    public static final int Z_BACK = 10;

    /**
     * 对模式内容应用的默认动画持续时间
     * 输入用户视图时.
     */
    public static final Duration DEFAULT_DURATION_IN = Duration.millis(200);

    /**
     * 对模式内容应用的默认动画持续时间
     * 当它离开用户视图时.
     */
    public static final Duration DEFAULT_DURATION_OUT = Duration.millis(100);

    private final int topViewOrder;

    /**
     * 创建一个带有默认 {@code topViewOrder} 的新模态窗格
     * 属性值.
     */
    public ModalPane() {
        this(Z_FRONT);
    }

    /**
     * 创建一个带有指定 {@code topViewOrder} 属性的新模态窗格.
     *
     * @param topViewOrder {@link #viewOrderProperty()} 值将按顺序设置
     *                     在母容器上方显示 ModalPane。
     */
    public ModalPane(@NamedArg("topViewOrder") int topViewOrder) {
        super();
        this.topViewOrder = topViewOrder;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new ModalPaneSkin(this);
    }

    /**
     * 返回要设置的 {@link #viewOrderProperty()} 值以显示
     * ModalPane 位于其母容器上方.这是一个构造参数
     * 在ModalPane被即时处理后无法改变。
     */
    public int getTopViewOrder() {
        return topViewOrder;
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 指定模态窗格内要显示的内容节点.
     */
    public ObjectProperty<@Nullable Node> contentProperty() {
        return content;
    }

    protected final ObjectProperty<@Nullable Node> content = new SimpleObjectProperty<>(this, "content", null);

    public @Nullable Node getContent() {
        return content.get();
    }

    public void setContent(@Nullable Node node) {
        this.content.set(node);
    }

    /**
     * 指示模态面板是否移至最上层。
     * 更改后,将相应修改{@link #viewOrderProperty()}值.
     * 见{@link #getTopViewOrder()}.
     */
    public BooleanProperty displayProperty() {
        return display;
    }

    protected final BooleanProperty display = new SimpleBooleanProperty(this, "display", false);

    public boolean isDisplay() {
        return display.get();
    }

    public void setDisplay(boolean display) {
        this.display.set(display);
    }

    /**
     * 指定内容节点的对齐.
     */
    public ObjectProperty<Pos> alignmentProperty() {
        return alignment;
    }

    protected final ObjectProperty<Pos> alignment = new SimpleObjectProperty<>(this, "alignment", Pos.CENTER);

    public Pos getAlignment() {
        return alignment.get();
    }

    public void setAlignment(Pos alignment) {
        this.alignment.set(alignment);
    }

    /**
     * 在内容外观上提供过渡功能的工厂,
     * 即 {@link #displayProperty()} 设为 true 时。
     */
    public ObjectProperty<@Nullable Function<Node, Animation>> inTransitionFactoryProperty() {
        return inTransitionFactory;
    }

    protected final ObjectProperty<@Nullable Function<Node, Animation>> inTransitionFactory = new SimpleObjectProperty<>(
        this, "inTransitionFactory", node -> Animations.zoomIn(node, DEFAULT_DURATION_IN)
    );

    public @Nullable Function<Node, Animation> getInTransitionFactory() {
        return inTransitionFactory.get();
    }

    public void setInTransitionFactory(@Nullable Function<Node, Animation> inTransitionFactory) {
        this.inTransitionFactory.set(inTransitionFactory);
    }

    /**
     * 提供转换的工厂 用于播放内容消失,
     * 即 {@link #displayProperty()} 设为 false 时。
     */
    public ObjectProperty<@Nullable Function<Node, Animation>> outTransitionFactoryProperty() {
        return outTransitionFactory;
    }

    protected final ObjectProperty<@Nullable Function<Node, Animation>> outTransitionFactory = new SimpleObjectProperty<>(
        this, "outTransitionFactory", node -> Animations.zoomOut(node, DEFAULT_DURATION_OUT)
    );

    public @Nullable Function<Node, Animation> getOutTransitionFactory() {
        return outTransitionFactory.get();
    }

    public void setOutTransitionFactory(@Nullable Function<Node, Animation> outTransitionFactory) {
        this.outTransitionFactory.set(outTransitionFactory);
    }

    /**
     * 指定内容是否应保持显示。
     *
     * <p> 默认情况下,当按下 ESC 按钮时或当
     * 鼠标在内容区域外单击。此属性防止
     * 不执行此操作，改为播放弹跳动画。
     */
    public BooleanProperty persistentProperty() {
        return persistent;
    }

    protected final BooleanProperty persistent = new SimpleBooleanProperty(this, "persistent", false);

    public boolean getPersistent() {
        return persistent.get();
    }

    public void setPersistent(boolean persistent) {
        this.persistent.set(persistent);
    }

    //*************************************************************************
    // Public API                                                            //
    //*************************************************************************

    /**
     * 用于设定窗格格式内容的方便方法
     * 并同时触发其显示状态.
     */
    public void show(Node node) {
        // 调用没有指定内容的显示方法没有任何意义
        Objects.requireNonNull(content, "Content cannot be null.");
        setContent(node);
        setDisplay(true);
    }

    /**
     * 清理窗格内容的方便方法
     * 并同时触发其显示状态.
     */
    public void hide(boolean clear) {
        setDisplay(false);
        if (clear) {
            setContent(null);
        }
    }

    /**
     * See {@link #hide(boolean)}.
     */
    public void hide() {
        hide(false);
    }

    /**
     * See {@link #usePredefinedTransitionFactories(Side, Duration, Duration)}.
     */
    public void usePredefinedTransitionFactories(@Nullable Side side) {
        usePredefinedTransitionFactories(side, DEFAULT_DURATION_IN, DEFAULT_DURATION_OUT);
    }

    /**
     * 为 {@link #inTransitionFactoryProperty()} 和
     * {@link #outTransitionFactoryProperty()}基于内容位置.
     */
    public void usePredefinedTransitionFactories(@Nullable Side side,
                                                 @Nullable Duration inDuration,
                                                 @Nullable Duration outDuration) {
        Duration durIn = Objects.requireNonNullElse(inDuration, DEFAULT_DURATION_IN);
        Duration durOut = Objects.requireNonNullElse(outDuration, DEFAULT_DURATION_OUT);

        if (side == null) {
            setInTransitionFactory(node -> Animations.zoomIn(node, durIn));
            setOutTransitionFactory(node -> Animations.fadeOut(node, durOut));
        } else {
            switch (side) {
                case TOP -> {
                    setInTransitionFactory(node -> Animations.slideInDown(node, durIn));
                    setOutTransitionFactory(node -> Animations.slideOutUp(node, durOut));
                }
                case RIGHT -> {
                    setInTransitionFactory(node -> Animations.slideInRight(node, durIn));
                    setOutTransitionFactory(node -> Animations.slideOutRight(node, durOut));
                }
                case BOTTOM -> {
                    setInTransitionFactory(node -> Animations.slideInUp(node, durIn));
                    setOutTransitionFactory(node -> Animations.slideOutDown(node, durOut));
                }
                case LEFT -> {
                    setInTransitionFactory(node -> Animations.slideInLeft(node, durIn));
                    setOutTransitionFactory(node -> Animations.slideOutLeft(node, durOut));
                }
            }
        }
    }
}
