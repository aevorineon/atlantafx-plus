/*
 * SPDX-License-Identifier: MIT
 *
 * Copyright (c) 2013, 2022 ControlsFX
 * All rights reserved.
 * <p>
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 * * Redistributions of source code must retain the above copyright
 * notice, this list of conditions and the following disclaimer.
 * * Redistributions in binary form must reproduce the above copyright
 * notice, this list of conditions and the following disclaimer in the
 * documentation and/or other materials provided with the distribution.
 * * Neither the name of ControlsFX, any associated website, nor the
 * names of its contributors may be used to endorse or promote products
 * derived from this software without specific prior written permission.
 * <p>
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL CONTROLSFX BE LIABLE FOR ANY
 * DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package atlantafx.base.controls;

import static javafx.scene.input.MouseEvent.MOUSE_CLICKED;

import java.util.Objects;

import atlantafx.base.util.NullSafety;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.event.EventHandler;
import javafx.event.WeakEventHandler;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.PopupControl;
import javafx.scene.control.Skin;
import javafx.scene.layout.StackPane;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;

/**
 * 用于在弹出窗口中显示详细信息的控件，
 * 信息与所属节点相关。弹出窗口采用简洁的外观，
 * 不含默认的窗口边框装饰，并有指向所属节点的箭头。
 * 由于弹出窗口的特性，用户拖动父窗口时
 * Popover 也会跟随移动。
 *
 * <p>将 Popover 拖离所属节点即可使其分离。
 * 分离后不再显示箭头，而是显示标题和关闭
 * icon.
 *
 * <p>示例
 *
 * <pre>{@code
 * var textFlow = new TextFlow(new Text("Some content"));
 * textFlow.setPrefWidth(300);
 *
 * var popover = new Popover(textFlow);
 * popover.setTitle("Title");
 *
 * var ownerLink = new Hyperlink("Show popover");
 * ownerLink.setOnAction(e -> popover.show(ownerLink));
 * }</pre>
 */
public class Popover extends PopupControl {

    private static final String DEFAULT_STYLE_CLASS = "popover";
    private static final Duration DEFAULT_FADE_DURATION = Duration.seconds(.2);

    private final StackPane root = new StackPane();
    private double targetX;
    private double targetY;

    /**
     * 创建带有标签的弹出式,作为内容节点.
     */
    public Popover() {
        super();

        getStyleClass().add(DEFAULT_STYLE_CLASS);

        setAnchorLocation(AnchorLocation.WINDOW_TOP_LEFT);
        setOnHiding(_ -> setDetached(false));

        // 创建一些初始内容
        Label label = new Label("No Content");
        label.setPrefSize(200, 200);
        label.setPadding(new Insets(4));
        setContentNode(label);

        InvalidationListener repositionListener = _ -> {
            if (isShowing() && !isDetached()) {
                show(getOwnerNode(), targetX, targetY);
                adjustWindowLocation();
            }
        };

        arrowSize.addListener(repositionListener);
        cornerRadius.addListener(repositionListener);
        arrowLocation.addListener(repositionListener);
        arrowIndent.addListener(repositionListener);
        headerAlwaysVisible.addListener(repositionListener);

        // 脱衣舞娘当然不应该自动隐藏自己
        detached.addListener(_ -> setAutoHide(!isDetached()));

        setAutoHide(true);
    }

    /**
     * 以给定的节点作为内容节点创建弹出式.
     *
     * @param content 由"弹出"显示的内容.
     */
    public Popover(Node content) {
        this();
        setContentNode(content);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new PopoverSkin(this);
    }

    /**
     * 根面板承载 Popover 的内容节点。
     * 可通过此方法访问根面板以应用样式。
     *
     * <p>示例：
     *
     * <pre>{@code
     * Popover popOver = new Popover();
     * popOver.getRoot().getStylesheets().add(...);
     * }</pre>
     *
     * @return 根面板
     */
    public final StackPane getRoot() {
        return root;
    }

    //*************************************************************************
    // Listeners                                                             //
    //*************************************************************************

    private final InvalidationListener hideListener = _ -> {
        if (!isDetached()) {
            hide(Duration.ZERO);
        }
    };

    private final WeakInvalidationListener weakHideListener = new WeakInvalidationListener(hideListener);

    private final ChangeListener<Number> xListener = (_, oldX, newX) -> {
        if (!isDetached()) {
            setAnchorX(getAnchorX() + (newX.doubleValue() - oldX.doubleValue()));
        }
    };

    private final WeakChangeListener<Number> weakXListener = new WeakChangeListener<>(xListener);

    private final ChangeListener<Number> yListener = (_, oldY, newY) -> {
        if (!isDetached()) {
            setAnchorY(getAnchorY() + (newY.doubleValue() - oldY.doubleValue()));
        }
    };

    private final WeakChangeListener<Number> weakYListener = new WeakChangeListener<>(yListener);

    private @Nullable Window ownerWindow;

    private final EventHandler<WindowEvent> closePopoverOnOwnerWindowCloseLambda
        = _ -> ownerWindowHiding();

    private final WeakEventHandler<WindowEvent> closePopoverOnOwnerWindowClose =
        new WeakEventHandler<>(closePopoverOnOwnerWindowCloseLambda);

    //*************************************************************************
    // API                                                                   //
    //*************************************************************************

    /**
     * 相对于给定所有者边缘的位置显示弹出器
     * 节点。位置取决于箭头位置。如果箭头是
     * 指向右边然后弹出器将放在左边
     * 如果箭头指向上方, 弹出器将被放置
     * 在给定的所有者节点下方。箭头将略微与
     * 拥有主节点.
     *
     * @param owner 弹出道会的主人.
     */
    public final void show(Node owner) {
        show(owner, 4);
    }

    /**
     * 相对于给定所有者边缘的位置显示弹出器
     * 节点。位置取决于箭头位置。如果箭头是
     * 指向右边然后弹出器将放在左边
     * 如果箭头指向上方, 弹出器将被放置
     * 位于给定的拥有者节点下方.
     *
     * @param owner  弹出道会的主人.
     * @param offset 如果负数指定到所有者节点的距离或何时
     *               正向指定箭头将显示的像素数量
     *               与所有者节点相重叠(建议数值为正值)。
     */
    public final void show(Node owner, double offset) {
        Objects.requireNonNull(owner, "Owner node cannot be null!");

        Bounds bounds = owner.localToScreen(owner.getBoundsInLocal());
        if (bounds == null) {
            throw new IllegalStateException(
                "The owner node is not added to the scene. It cannot be used as a popover anchor."
            );
        }

        switch (getArrowLocation()) {
            case BOTTOM_CENTER, BOTTOM_LEFT, BOTTOM_RIGHT -> show(
                owner, bounds.getMinX() + bounds.getWidth() / 2, bounds.getMinY() + offset
            );
            case LEFT_BOTTOM, LEFT_CENTER, LEFT_TOP -> show(
                owner, bounds.getMaxX() - offset, bounds.getMinY() + bounds.getHeight() / 2
            );
            case RIGHT_BOTTOM, RIGHT_CENTER, RIGHT_TOP -> show(
                owner, bounds.getMinX() + offset, bounds.getMinY() + bounds.getHeight() / 2
            );
            case TOP_CENTER, TOP_LEFT, TOP_RIGHT -> show(
                owner, bounds.getMinX() + bounds.getWidth() / 2, bounds.getMinY() + bounds.getHeight() - offset
            );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void show(Window owner) {
        super.show(owner);
        ownerWindow = owner;

        if (isAnimated()) {
            showFadeInAnimation(getFadeInDuration());
        }

        ownerWindow.addEventFilter(WindowEvent.WINDOW_HIDING, closePopoverOnOwnerWindowClose);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void show(Window ownerWindow, double anchorX, double anchorY) {
        super.show(ownerWindow, anchorX, anchorY);
        this.ownerWindow = ownerWindow;

        if (isAnimated()) {
            showFadeInAnimation(getFadeInDuration());
        }

        ownerWindow.addEventFilter(WindowEvent.WINDOW_HIDING, closePopoverOnOwnerWindowClose);
    }

    /**
     * 使弹出器在给定地点可见 并与之关联
     *.x和y坐标将是目标位置
     * 箭头,而不是窗口的位置。
     *
     * @param owner 所自有之节.
     * @param x     弹出式箭头尖端的x坐标.
     * @param y     弹层箭头尖端的 y 坐标。
     */
    @Override
    public final void show(Node owner, double x, double y) {
        show(owner, x, y, getFadeInDuration());
    }

    /**
     * 使弹出器在给定地点可见 并与之关联
     *.x和y坐标将是目标位置
     * 箭头,而不是窗口的位置。
     *
     * @param owner          所自有之节.
     * @param x              弹出式箭头尖端的x坐标.
     * @param y              弹层箭头尖端的 y 坐标。
     * @param fadeInDuration 弹出器要花时间才能完全可见.
     *                       这一期限优先于未设定的已淡出地产。
     */
    public final void show(Node owner, double x, double y, @Nullable Duration fadeInDuration) {

        // 调用节目( ) 第二次,不首先关闭弹出器
        // 使其放置在错误的位置。
        if (ownerWindow != null && isShowing()) {
            super.hide();
        }

        targetX = x;
        targetY = y;

        NullSafety.assertNonNull(owner, "Owner Node");

        // 这都是需要的,因为孩子的窗口没有获得他们的x和y
        // 当自有窗口被用户移动时, 坐标会更新
        if (ownerWindow != null) {
            ownerWindow.xProperty().removeListener(weakXListener);
            ownerWindow.yProperty().removeListener(weakYListener);
            ownerWindow.widthProperty().removeListener(weakHideListener);
            ownerWindow.heightProperty().removeListener(weakHideListener);
        }

        ownerWindow = owner.getScene().getWindow();
        ownerWindow.xProperty().addListener(weakXListener);
        ownerWindow.yProperty().addListener(weakYListener);
        ownerWindow.widthProperty().addListener(weakHideListener);
        ownerWindow.heightProperty().addListener(weakHideListener);

        setOnShown(_ -> {
            // 用户点击到透明背景的某处,
            // 如果是这样的话,请隐藏窗口(当附加时)
            getScene().addEventHandler(MOUSE_CLICKED, mouseEvent -> {
                if (mouseEvent.getTarget().equals(getScene().getRoot()) && !isDetached()) {
                    hide();
                }
            });

            // 移动窗口,使箭头最终指向目标坐标
            adjustWindowLocation();

            // FIXME:弹出式闪烁
            // 闪烁的原因是,计算弹出界限()的方法必须
            // 它会在修正窗口位置之前被调用，因此会短暂看到
            // 窗口在初始位置。理想情况下,我们必须拨打 adjustWindowLocation ()对
            // 窗口被添加到场景中后,但在它被渲染之前,这是不可能的
            // 这与 JavaFX 的异步机制有关。可以试着让弹层起初不可见（而非不透明），
            // 然后恢复其能见度以隐藏窗口重定位。
            // 仍不能完全保证，但至少可以减少这种情况。
            int delay = Math.min(
                (int) Objects.requireNonNullElse(fadeInDuration, DEFAULT_FADE_DURATION).toMillis() / 2, 250
            );

            var timer = new Timeline(new KeyFrame(Duration.millis(delay)));
            timer.setOnFinished(_ -> getSkin().getNode().setVisible(true));
            timer.play();
        });

        super.show(owner, x, y);

        if (isAnimated()) {
            showFadeInAnimation(Objects.requireNonNullElse(fadeInDuration, DEFAULT_FADE_DURATION));
        }

        ownerWindow.addEventFilter(WindowEvent.WINDOW_HIDING, closePopoverOnOwnerWindowClose);
    }

    private void showFadeInAnimation(Duration fadeInDuration) {
        // 渐渐地消失
        Node skinNode = getSkin().getNode();
        skinNode.setOpacity(0);

        FadeTransition fadeIn = new FadeTransition(fadeInDuration, skinNode);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();
    }

    private void ownerWindowHiding() {
        hide(Duration.ZERO);
        if (ownerWindow != null) {
            // 移除 EventFilter，避免内存泄漏
            ownerWindow.removeEventFilter(WindowEvent.WINDOW_HIDING, closePopoverOnOwnerWindowClose);
        }
    }

    /**
     * 通过将不透明迅速更改为 0来隐藏弹出.
     *
     * @see #hide(Duration)
     */
    @Override
    public final void hide() {
        hide(getFadeOutDuration());
    }

    /**
     * 通过将不透明迅速更改为 0来隐藏弹出.
     *
     * @param fadeOutDuration 正在用于
     *                        改变弹出式的不透明性。
     */
    public final void hide(@Nullable Duration fadeOutDuration) {
        if (fadeOutDuration == null) {
            fadeOutDuration = DEFAULT_FADE_DURATION;
        }

        if (isShowing()) {
            if (isAnimated()) {
                // 淡出
                Node skinNode = getSkin().getNode();

                FadeTransition fadeOut = new FadeTransition(fadeOutDuration, skinNode);
                fadeOut.setFromValue(skinNode.getOpacity());
                fadeOut.setToValue(0);
                fadeOut.setOnFinished(_ -> super.hide());
                fadeOut.play();
            } else {
                super.hide();
            }
            getSkin().getNode().setVisible(false);
        }
    }

    private void adjustWindowLocation() {
        Bounds bounds = getSkin().getNode().getBoundsInParent();
        switch (getArrowLocation()) {
            case TOP_CENTER, TOP_LEFT, TOP_RIGHT -> {
                setAnchorX(getAnchorX() + bounds.getMinX() - computeXOffset());
                setAnchorY(getAnchorY() + bounds.getMinY() + getArrowSize());
            }
            case LEFT_TOP, LEFT_CENTER, LEFT_BOTTOM -> {
                setAnchorX(getAnchorX() + bounds.getMinX() + getArrowSize());
                setAnchorY(getAnchorY() + bounds.getMinY() - computeYOffset());
            }
            case BOTTOM_CENTER, BOTTOM_LEFT, BOTTOM_RIGHT -> {
                setAnchorX(getAnchorX() + bounds.getMinX() - computeXOffset());
                setAnchorY(getAnchorY() - bounds.getMinY() - bounds.getMaxY() - 1);
            }
            case RIGHT_TOP, RIGHT_BOTTOM, RIGHT_CENTER -> {
                setAnchorX(getAnchorX() - bounds.getMinX() - bounds.getMaxX() - 1);
                setAnchorY(getAnchorY() + bounds.getMinY() - computeYOffset());
            }
        }
    }

    private double computeXOffset() {
        return switch (getArrowLocation()) {
            case TOP_LEFT, BOTTOM_LEFT -> (
                getCornerRadius() + getArrowIndent() + getArrowSize()
            );
            case TOP_CENTER, BOTTOM_CENTER -> (
                getContentNode().prefWidth(-1) / 2
            );
            case TOP_RIGHT, BOTTOM_RIGHT -> (
                getContentNode().prefWidth(-1) - getArrowIndent() - getCornerRadius() - getArrowSize()
            );
            default -> 0;
        };
    }

    private double computeYOffset() {
        double prefContentHeight = getContentNode().prefHeight(-1);

        return switch (getArrowLocation()) {
            case LEFT_TOP, RIGHT_TOP -> getCornerRadius() + getArrowIndent() + getArrowSize();
            case LEFT_CENTER, RIGHT_CENTER -> Math.max(
                prefContentHeight, 2 * (getCornerRadius() + getArrowIndent() + getArrowSize())
            ) / 2;
            case LEFT_BOTTOM, RIGHT_BOTTOM -> Math.max(
                prefContentHeight - getCornerRadius() - getArrowIndent() - getArrowSize(),
                getCornerRadius() + getArrowIndent() + getArrowSize()
            );
            default -> 0;
        };
    }

    /**
     * 从自有节点中切除弹出,弹出将不再
     * 显示指向所有者节点的箭头.
     */
    public final void detach() {
        if (isDetachable()) {
            setDetached(true);
        }
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 指定弹出式显示的内容.
     */
    public final ObjectProperty<Node> contentNodeProperty() {
        return contentNode;
    }

    private final ObjectProperty<Node> contentNode = new SimpleObjectProperty<>(this, "contentNode") {
        @Override
        public void setValue(Node node) {
            NullSafety.assertNonNull(node, "Node Node");
            this.set(node);
        }
    };

    /**
     * 返回内容属性的值.
     *
     * @return 内容节点。
     * @see #contentNodeProperty()
     */
    public final Node getContentNode() {
        return contentNodeProperty().get();
    }

    /**
     * 设置内容属性的值.
     *
     * @param content 新内容节点值。
     * @see #contentNodeProperty()
     */
    public final void setContentNode(Node content) {
        contentNodeProperty().set(content);
    }

    /**
     * 决定 {@link Popover} 的标题栏是否保持可见，
     * 即使弹层仍附着于所属节点。
     */
    public final BooleanProperty headerAlwaysVisibleProperty() {
        return headerAlwaysVisible;
    }

    private final BooleanProperty headerAlwaysVisible = new SimpleBooleanProperty(this, "headerAlwaysVisible");

    /**
     * 设置 headerAlwaysVisible 属性的值.
     *
     * @param visible 如果"true",则标题在附着时甚至可见.
     * @see #headerAlwaysVisibleProperty()
     */
    public final void setHeaderAlwaysVisible(boolean visible) {
        headerAlwaysVisible.setValue(visible);
    }

    /**
     * 返回可拆卸财产的价值.
     *
     * @return “true”如果信头在附着时仍可见
     * @see #headerAlwaysVisibleProperty()
     */
    public final boolean isHeaderAlwaysVisible() {
        return headerAlwaysVisible.getValue();
    }

    /**
     * 决定标题栏是否显示关闭按钮。
     */
    public final BooleanProperty closeButtonEnabledProperty() {
        return closeButtonEnabled;
    }

    private final BooleanProperty closeButtonEnabled = new SimpleBooleanProperty(this, "closeButtonEnabled", true);

    /**
     * 设置 closeButtonEnabled 属性的值.
     *
     * @param enabled 如果"false",弹出会无法被信头的关闭按钮所关闭.
     * @see #closeButtonEnabledProperty()
     */
    public final void setCloseButtonEnabled(boolean enabled) {
        closeButtonEnabled.setValue(enabled);
    }

    /**
     * 返回 closeButtonEnabled 财产的值.
     *
     * @return “ true ”如果启用了信头的关闭按钮
     * @see #closeButtonEnabledProperty()
     */
    public final boolean isCloseButtonEnabled() {
        return closeButtonEnabled.getValue();
    }

    /**
     * 确定弹出器是否完全可以拆分.
     */
    public final BooleanProperty detachableProperty() {
        return detachable;
    }

    private final BooleanProperty detachable = new SimpleBooleanProperty(this, "detachable", true);

    /**
     * 设置可拆卸属性的值.
     *
     * @param detachable 如果"true",则用户可以拆分/撕去弹出.
     * @see #detachableProperty()
     */
    public final void setDetachable(boolean detachable) {
        detachableProperty().set(detachable);
    }

    /**
     * 返回可拆卸财产的价值.
     *
     * @return "true"如果用户被允许拆卸/撕去弹出器
     * @see #detachableProperty()
     */
    public final boolean isDetachable() {
        return detachableProperty().get();
    }

    /**
     * 决定弹出窗口是否与所属节点分离。
     * 一个脱落的弹出器 不再显示一箭指着主人
     * 具有它自己的标题栏。
     */
    public final BooleanProperty detachedProperty() {
        return detached;
    }

    private final BooleanProperty detached = new SimpleBooleanProperty(this, "detached", false);

    /**
     * 设置已剥离属性的值.
     *
     * @param detached 如果"true"弹出会将外观更改为"被分解"模式.
     * @see #detachedProperty()
     */
    public final void setDetached(boolean detached) {
        detachedProperty().set(detached);
    }

    /**
     * 返回拆分属性的值.
     *
     * @return "true"如果弹出器目前脱落
     * @see #detachedProperty()
     */
    public final boolean isDetached() {
        return detachedProperty().get();
    }

    /**
     * 控制箭头的大小。
     * 默认值为"12".
     */
    public final DoubleProperty arrowSizeProperty() {
        return arrowSize;
    }

    private final DoubleProperty arrowSize = new SimpleDoubleProperty(this, "arrowSize", 12);

    /**
     * 返回箭头大小属性的值.
     *
     * @return 箭头大小属性值
     * @see #arrowSizeProperty()
     */
    public final double getArrowSize() {
        return arrowSizeProperty().get();
    }

    /**
     * 设置箭头大小属性的值.
     *
     * @param size 箭头大小属性的新值。
     * @see #arrowSizeProperty()
     */
    public final void setArrowSize(double size) {
        arrowSizeProperty().set(size);
    }

    /**
     * 控制箭头和弹出器角之间的距离。
     * 默认值为"12".
     */
    public final DoubleProperty arrowIndentProperty() {
        return arrowIndent;
    }

    private final DoubleProperty arrowIndent = new SimpleDoubleProperty(this, "arrowIndent", 12);

    /**
     * 返回箭头缩进属性的值.
     *
     * @return 箭头缩进值
     * @see #arrowIndentProperty()
     */
    public final double getArrowIndent() {
        return arrowIndentProperty().get();
    }

    /**
     * 设定箭头缩进属性的值.
     *
     * @param size 箭头缩入值.
     * @see #arrowIndentProperty()
     */
    public final void setArrowIndent(double size) {
        arrowIndentProperty().set(size);
    }

    /**
     * 返回弹出器的角半径属性。
     * 默认值为"6".
     */
    public final DoubleProperty cornerRadiusProperty() {
        return cornerRadius;
    }

    private final DoubleProperty cornerRadius = new SimpleDoubleProperty(this, "cornerRadius", 6);

    /**
     * 返回角半径属性的值.
     *
     * @return 转角半径
     * @see #cornerRadiusProperty()
     */
    public final double getCornerRadius() {
        return cornerRadiusProperty().get();
    }

    /**
     * 设置角半径属性的值.
     *
     * @param radius 转角半径.
     * @see #cornerRadiusProperty()
     */
    public final void setCornerRadius(double radius) {
        cornerRadiusProperty().set(radius);
    }

    /**
     * 在波波弗头中存储要显示的标题.
     */
    public final StringProperty titleProperty() {
        return title;
    }

    private final StringProperty title = new SimpleStringProperty(this, "title", "Info");

    /**
     * 返回产权财产的值.
     *
     * @return 独立窗口的标题
     * @see #titleProperty()
     */
    public final String getTitle() {
        return titleProperty().get();
    }

    /**
     * 设置所有权属性的值.
     *
     * @param title 脱出后所取之名.
     * @see #titleProperty()
     */
    public final void setTitle(String title) {
        NullSafety.assertNonNull(title, "Title");
        titleProperty().set(title);
    }

    /**
     * 存储首选箭头位置. 可能不是实际
     * 如果启用自动修正,则箭头的位置。
     *
     * @see #setAutoFix(boolean)
     */
    public final ObjectProperty<ArrowLocation> arrowLocationProperty() {
        return arrowLocation;
    }

    private final ObjectProperty<ArrowLocation> arrowLocation =
        new SimpleObjectProperty<>(this, "arrowLocation", ArrowLocation.LEFT_TOP);

    /**
     * 设定箭头位置属性的值.
     *
     * @param location 请求的位置。
     * @see #arrowLocationProperty()
     */
    public final void setArrowLocation(ArrowLocation location) {
        arrowLocationProperty().set(location);
    }

    /**
     * 返回箭头位置属性的值.
     *
     * @return 首选箭头位置
     * @see #arrowLocationProperty()
     */
    public final ArrowLocation getArrowLocation() {
        return arrowLocationProperty().get();
    }

    /**
     * 所有可能的箭头位置.
     */
    public enum ArrowLocation {
        LEFT_TOP,
        LEFT_CENTER,
        LEFT_BOTTOM,
        RIGHT_TOP,
        RIGHT_CENTER,
        RIGHT_BOTTOM,
        TOP_LEFT,
        TOP_CENTER,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_CENTER,
        BOTTOM_RIGHT
    }

    /**
     * Stores the fade-in duration. This should be set before calling <code>Popover.show(..)</code>.
     */
    public final ObjectProperty<Duration> fadeInDurationProperty() {
        return fadeInDuration;
    }

    private final ObjectProperty<Duration> fadeInDuration = new SimpleObjectProperty<>(DEFAULT_FADE_DURATION);

    /**
     * 返回已淡出期间属性的值.
     *
     * @return 淡出时间
     * @see #fadeInDurationProperty()
     */
    public final Duration getFadeInDuration() {
        return fadeInDurationProperty().get();
    }

    /**
     * 设置已淡出的持续时间属性的值。在调用前应当设定该属性
     * Popover.show(...).
     *
     * @param duration 请求的淡出时间。
     * @see #fadeInDurationProperty()
     */
    public final void setFadeInDuration(Duration duration) {
        fadeInDurationProperty().setValue(duration);
    }

    /**
     * 存储淡出时间.
     */
    public final ObjectProperty<Duration> fadeOutDurationProperty() {
        return fadeOutDuration;
    }

    private final ObjectProperty<Duration> fadeOutDuration = new SimpleObjectProperty<>(DEFAULT_FADE_DURATION);

    /**
     * 返回已淡出期间属性的值.
     *
     * @return 淡出动画的持续时间
     * @see #fadeOutDurationProperty()
     */
    public final Duration getFadeOutDuration() {
        return fadeOutDurationProperty().get();
    }

    /**
     * 设置已淡出持续时间属性的值.
     *
     * @param duration 请求的淡出时间。
     * @see #fadeOutDurationProperty()
     */
    public final void setFadeOutDuration(Duration duration) {
        fadeOutDurationProperty().setValue(duration);
    }

    /**
     * 记录 animated 标志。若为 true，Popover 会用一段简短的
     * 淡出/出动画.
     */
    public final BooleanProperty animatedProperty() {
        return animated;
    }

    private final SimpleBooleanProperty animated = new SimpleBooleanProperty(true);

    /**
     * 返回“动”属性的值.
     *
     * @return "true",如果"波波佛"将用一出短暂的淡出动画来显示并隐藏.
     * @see #animatedProperty()
     */
    public final boolean isAnimated() {
        return animatedProperty().get();
    }

    /**
     * 设置“动”属性的值.
     *
     * @param animated 如果"true""会用一出短暂的淡出动画来显示并隐藏".
     * @see #animatedProperty()
     */
    public final void setAnimated(boolean animated) {
        animatedProperty().set(animated);
    }
}
