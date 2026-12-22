/**
 * SPDX-License-Identifier: MIT
 *
 * <p>This class is based on AnimateFX library, but reduces it to a single
 * factory class and unlike AnimateFX, it allows for configuration of the
 * most important transition parameters.
 *
 * <p>All credits to Loïc Sculier aka typhon0
 * https://github.com/Typhon0/AnimateFX
 */

package atlantafx.base.util;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Point3D;
import javafx.scene.Node;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Transform;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * 提供工厂创建预定义方法的通用类
 * 用于各种效果的动画,如淡出,滑出,旋转,比例等.
 */
public final class Animations {

    /** 在所有动画中使用的默认内插值. */
    public static final Interpolator EASE = Interpolator.ofSpline(0.25, 0.1, 0.25, 1);

    //*************************************************************************
    //  SPECIALS                                                             //
    //*************************************************************************

    /**
     * 将节点不透明改为完全透明,然后恢复到
     * 原始不透明在快速相继,产生闪出效应.
     *
     * @param node 要执行动画的节点。
     */
    public static Timeline flash(Node node) {
        Objects.requireNonNull(node, "Node cannot be null!");

        getOrCreateState(node).storeOpacity(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 1, EASE)
            ),
            new KeyFrame(Duration.millis(250),
                new KeyValue(node.opacityProperty(), 0, EASE)
            ),
            new KeyFrame(Duration.millis(500),
                new KeyValue(node.opacityProperty(), 1, EASE)
            ),
            new KeyFrame(Duration.millis(750),
                new KeyValue(node.opacityProperty(), 0, EASE)
            ),
            new KeyFrame(Duration.millis(1000),
                new KeyValue(node.opacityProperty(), 1, EASE)
            )
        );
    }

    /**
     * See {@link #pulse(Node, double)}.
     */
    public static Timeline pulse(Node node) {
        return pulse(node, 1.05);
    }

    /**
     * 反复地增减了节点的规模,
     * 给它一个能引起注意的脉冲效应.
     *
     * @param node  要执行动画的节点。
     * @param scale 秤因子.
     */
    public static Timeline pulse(Node node, double scale) {
        Objects.requireNonNull(node, "Node cannot be null!");

        getOrCreateState(node).storeScaleX(node).storeScaleY(node).storeScaleZ(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.scaleXProperty(), 1, EASE),
                new KeyValue(node.scaleYProperty(), 1, EASE),
                new KeyValue(node.scaleZProperty(), 1, EASE)
            ),
            new KeyFrame(Duration.millis(500),
                new KeyValue(node.scaleXProperty(), scale, EASE),
                new KeyValue(node.scaleYProperty(), scale, EASE),
                new KeyValue(node.scaleZProperty(), scale, EASE)
            ),
            new KeyFrame(Duration.millis(1000),
                new KeyValue(node.scaleXProperty(), 1, EASE),
                new KeyValue(node.scaleYProperty(), 1, EASE),
                new KeyValue(node.scaleZProperty(), 1, EASE)
            )
        );
    }

    /**
     * See {@link #shakeX(Node, double)}.
     */
    public static Timeline shakeX(Node node) {
        return shakeX(node, 10);
    }

    /**
     * 从侧向水平快速移动节点,
     * 生成震动或震动效应.
     *
     * @param node   要执行动画的节点。
     * @param offset 摇倒了。
     */
    public static Timeline shakeX(Node node, double offset) {
        Objects.requireNonNull(node, "Node cannot be null!");

        getOrCreateState(node).storeTranslateX(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateXProperty(), 0, EASE)
            ),
            new KeyFrame(Duration.millis(100),
                new KeyValue(node.translateXProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(200),
                new KeyValue(node.translateXProperty(), offset, EASE)
            ),
            new KeyFrame(Duration.millis(300),
                new KeyValue(node.translateXProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(400),
                new KeyValue(node.translateXProperty(), offset, EASE)
            ),
            new KeyFrame(Duration.millis(500),
                new KeyValue(node.translateXProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(600),
                new KeyValue(node.translateXProperty(), offset, EASE)
            ),
            new KeyFrame(Duration.millis(700),
                new KeyValue(node.translateXProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(800),
                new KeyValue(node.translateXProperty(), offset, EASE)
            ),
            new KeyFrame(Duration.millis(900),
                new KeyValue(node.translateXProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(1000),
                new KeyValue(node.translateXProperty(), 0, EASE)
            )
        );
    }

    public static Timeline shakeY(Node node) {
        return shakeY(node, 10);
    }

    /**
     * 将节点向上和向下垂直快速移动,创建
     * 震动或发作效应.
     *
     * @param node   要执行动画的节点。
     * @param offset 摇倒了。
     */
    public static Timeline shakeY(Node node, double offset) {
        Objects.requireNonNull(node, "Node cannot be null!");

        getOrCreateState(node).storeTranslateY(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateYProperty(), 0, EASE)
            ),
            new KeyFrame(Duration.millis(100),
                new KeyValue(node.translateYProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(200),
                new KeyValue(node.translateYProperty(), offset, EASE)
            ),
            new KeyFrame(Duration.millis(300),
                new KeyValue(node.translateYProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(400),
                new KeyValue(node.translateYProperty(), offset, EASE)
            ),
            new KeyFrame(Duration.millis(500),
                new KeyValue(node.translateYProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(600),
                new KeyValue(node.translateYProperty(), offset, EASE)
            ),
            new KeyFrame(Duration.millis(700),
                new KeyValue(node.translateYProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(800),
                new KeyValue(node.translateYProperty(), offset, EASE)
            ),
            new KeyFrame(Duration.millis(900),
                new KeyValue(node.translateYProperty(), -offset, EASE)
            ),
            new KeyFrame(Duration.millis(1000),
                new KeyValue(node.translateYProperty(), 0, EASE)
            )
        );
    }

    /**
     * 使节点迅速摇摆,
     * 创建视觉接触效果.
     *
     * @param node 要执行动画的节点。
     */
    public static Timeline wobble(Node node) {
        Objects.requireNonNull(node, "Node cannot be null!");

        getOrCreateState(node).storeTranslateX(node).storeRotate(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateXProperty(), 0, EASE),
                new KeyValue(node.rotateProperty(), -0, EASE)
            ),
            new KeyFrame(Duration.millis(150),
                new KeyValue(node.translateXProperty(), -0.25 * node.getBoundsInParent().getWidth(), EASE),
                new KeyValue(node.rotateProperty(), -5, EASE)
            ),
            new KeyFrame(Duration.millis(300),
                new KeyValue(node.translateXProperty(), 0.2 * node.getBoundsInParent().getWidth(), EASE),
                new KeyValue(node.rotateProperty(), 3, EASE)
            ),
            new KeyFrame(Duration.millis(450),
                new KeyValue(node.translateXProperty(), -0.15 * node.getBoundsInParent().getWidth(), EASE),
                new KeyValue(node.rotateProperty(), -3, EASE)
            ),
            new KeyFrame(Duration.millis(600),
                new KeyValue(node.translateXProperty(), 0.1 * node.getBoundsInParent().getWidth(), EASE),
                new KeyValue(node.rotateProperty(), 2, EASE)
            ),
            new KeyFrame(Duration.millis(750),
                new KeyValue(node.translateXProperty(), -0.05 * node.getBoundsInParent().getWidth(), EASE),
                new KeyValue(node.rotateProperty(), -1, EASE)
            ),
            new KeyFrame(Duration.millis(1000),
                new KeyValue(node.translateXProperty(), 0, EASE),
                new KeyValue(node.rotateProperty(), 0, EASE)
            )
        );
    }

    //*************************************************************************
    //  FADE                                                                 //
    //*************************************************************************

    /**
     * 将节点的不透明度由0逐渐地提升到1,
     * 让它在现场出现, 并有淡出的效果.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeIn(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 1, EASE)
            )
        );
    }

    /**
     * 逐渐将节点的不透明度从 1 降低到 0,
     * making it disappear from the scene with a fading-out effect.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeOut(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 1, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将{@link #fadeIn(Node, Duration)}效应与节点下行合并
     * 移动,从顶端创建出节点的动画出入口.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeInDown(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateY(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateYProperty(), -node.getBoundsInParent().getHeight(), EASE)
            ),

            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateYProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将{@link #fadeOut(Node, Duration)}效应与节点下行合并
     * 移动,创建从节点到下方的动画出站.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeOutDown(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateY(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateYProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateYProperty(), node.getBoundsInParent().getHeight(), EASE)
            )
        );
    }

    /**
     * 将{@link #fadeIn(Node, Duration)}效应与节点左向合并
     * 移动,从左侧创建出节点的动画出入口.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeInLeft(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateX(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateXProperty(), -node.getBoundsInParent().getWidth(), EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateXProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将{@link #fadeOut(Node, Duration)}效应与节点左向合并
     * 移动,创建左侧节点的动画退出.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeOutLeft(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateX(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateXProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateXProperty(), -node.getBoundsInParent().getWidth(), EASE)
            )
        );
    }

    /**
     * 将{@link #fadeIn(Node, Duration)}效应与节点的正向结合
     * 移动,从右侧创建出节点的动画出入口.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeInRight(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateX(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateXProperty(), node.getBoundsInParent().getWidth(), EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateXProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将{@link #fadeOut(Node, Duration)}效应与节点的正向结合
     * 移动,创建向右向节点的动画退出.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeOutRight(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateX(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateXProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateXProperty(), node.getBoundsInParent().getWidth(), EASE)
            )
        );
    }

    /**
     * 将{@link #fadeIn(Node, Duration)}效应与节点向上结合
     * 移动,从下方创建出节点的动画出入口.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeInUp(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateY(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateYProperty(), node.getBoundsInParent().getHeight(), EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateYProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将{@link #fadeOut(Node, Duration)}效应与节点向上结合
     * 移动,创建节点到顶端的动画出场.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline fadeOutUp(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateY(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateYProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateYProperty(), -node.getBoundsInParent().getHeight(), EASE)
            )
        );
    }

    //*************************************************************************
    //  ROLL                                                                 //
    //*************************************************************************

    /**
     * 将动画效果应用到节点上,使其滚入
     * 从左侧看,从一个角度.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rollIn(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateX(node).storeRotate(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateXProperty(), -node.getBoundsInLocal().getWidth(), EASE),
                new KeyValue(node.rotateProperty(), -120, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateXProperty(), 0, EASE),
                new KeyValue(node.rotateProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将动画效果应用到节点上使其出局
     * 从场景到右侧一个角度.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rollOut(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeTranslateX(node).storeRotate(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.opacityProperty(), 1, EASE),
                new KeyValue(node.translateXProperty(), 0, EASE),
                new KeyValue(node.rotateProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.opacityProperty(), 0, EASE),
                new KeyValue(node.translateXProperty(), node.getBoundsInLocal().getWidth(), EASE),
                new KeyValue(node.rotateProperty(), 120, EASE)
            )
        );
    }

    //*************************************************************************
    //  ROTATE                                                               //
    //*************************************************************************

    /**
     * 旋转节点并逐渐增加其不透明度,
     * 给它一个动画入门效果.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateIn(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeRotate(node).storeRotationAxis(node);

        node.setRotationAxis(Rotate.Z_AXIS);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.rotateProperty(), -200, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.rotateProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            )
        );
    }

    /**
     * 旋转节点并逐渐减少其不透明度,
     * 给它一个动画退出效果.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateOut(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeOpacity(node).storeRotate(node).storeRotationAxis(node);

        node.setRotationAxis(Rotate.Z_AXIS);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.rotateProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.rotateProperty(), 200, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将{@link #rotateIn(Node, Duration)}效应与节点下行合并
     * 从左边移动,从上方创建节点的动画入口
     * 左边一角.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateInDownLeft(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        final var rotate = new Rotate(0, 0, node.getBoundsInLocal().getHeight());

        getOrCreateState(node)
            .storeOpacity(node)
            .storeRotate(node)
            .storeRotationAxis(node)
            .storeCustomTransform(node, rotate);

        node.setRotationAxis(Rotate.Z_AXIS);
        node.getTransforms().add(rotate);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(rotate.angleProperty(), -45, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(rotate.angleProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            )
        );
    }

    /**
     * 将{@link #rotateOut(Node, Duration)}效应与节点下行合并
     * 向左移动,创建向下移动节点的动画退出
     * 左边一角.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateOutDownLeft(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        final var rotate = new Rotate(0, 0, node.getBoundsInLocal().getHeight());

        getOrCreateState(node)
            .storeOpacity(node)
            .storeRotate(node)
            .storeRotationAxis(node)
            .storeCustomTransform(node, rotate);

        node.setRotationAxis(Rotate.Z_AXIS);
        node.getTransforms().add(rotate);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(rotate.angleProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(rotate.angleProperty(), 45, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将{@link #rotateIn(Node, Duration)}效应与节点下行合并
     * 从右侧移动,从顶端创建节点的动画入口
     * 右转角.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateInDownRight(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        final var rotate = new Rotate(0,
            node.getBoundsInLocal().getWidth(),
            node.getBoundsInLocal().getHeight()
        );

        getOrCreateState(node)
            .storeOpacity(node)
            .storeRotate(node)
            .storeRotationAxis(node)
            .storeCustomTransform(node, rotate);

        node.setRotationAxis(Rotate.Z_AXIS);
        node.getTransforms().add(rotate);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(rotate.angleProperty(), 45, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(rotate.angleProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            )
        );
    }

    /**
     * 将{@link #rotateOut(Node, Duration)}效应与节点下行合并
     * 向右移动,创建向下移动节点的动画退出
     * 右转角.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateOutDownRight(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        final var rotate = new Rotate(0,
            node.getBoundsInLocal().getWidth(),
            node.getBoundsInLocal().getHeight()
        );

        getOrCreateState(node)
            .storeOpacity(node)
            .storeRotate(node)
            .storeRotationAxis(node)
            .storeCustomTransform(node, rotate);

        node.setRotationAxis(Rotate.Z_AXIS);
        node.getTransforms().add(rotate);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(rotate.angleProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(rotate.angleProperty(), -45, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将{@link #rotateIn(Node, Duration)}效应与节点向上结合
     * 从左侧移动,从左侧创建出节点的动画出入口
     * bottom left corner.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateInUpLeft(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        final var rotate = new Rotate(0, 0, node.getBoundsInLocal().getHeight());

        getOrCreateState(node)
            .storeOpacity(node)
            .storeRotate(node)
            .storeRotationAxis(node)
            .storeCustomTransform(node, rotate);

        node.setRotationAxis(Rotate.Z_AXIS);
        node.getTransforms().add(rotate);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(rotate.angleProperty(), 45, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(rotate.angleProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            )
        );
    }

    /**
     * 将{@link #rotateOut(Node, Duration)}效应与节点向上结合
     * 向左移动,创建一个向上移动节点的动画退出
     * 左边一角.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateOutUpLeft(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        final var rotate = new Rotate(0, 0, node.getBoundsInLocal().getHeight());

        getOrCreateState(node)
            .storeOpacity(node)
            .storeRotate(node)
            .storeRotationAxis(node)
            .storeCustomTransform(node, rotate);

        node.setRotationAxis(Rotate.Z_AXIS);
        node.getTransforms().add(rotate);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(rotate.angleProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(rotate.angleProperty(), -45, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将{@link #rotateIn(Node, Duration)}效应与节点向上结合
     * 从右侧移动,从右侧创建出节点的动画出入口
     * 右下角为相.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateInUpRight(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        final var rotate = new Rotate(0,
            node.getBoundsInLocal().getWidth(),
            node.getBoundsInLocal().getHeight()
        );

        getOrCreateState(node)
            .storeOpacity(node)
            .storeRotate(node)
            .storeRotationAxis(node)
            .storeCustomTransform(node, rotate);

        node.setRotationAxis(Rotate.Z_AXIS);
        node.getTransforms().add(rotate);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(rotate.angleProperty(), -45, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(rotate.angleProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            )
        );
    }

    /**
     * 将{@link #rotateOut(Node, Duration)}效应与节点向上结合
     * 向右移动, 创建向上移动节点的动画退出
     * 右转角.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline rotateOutUpRight(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        final var rotate = new Rotate(0,
            node.getBoundsInLocal().getWidth(),
            node.getBoundsInLocal().getHeight()
        );

        getOrCreateState(node)
            .storeOpacity(node)
            .storeRotate(node)
            .storeRotationAxis(node)
            .storeCustomTransform(node, rotate);

        node.setRotationAxis(Rotate.Z_AXIS);
        node.getTransforms().add(rotate);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(rotate.angleProperty(), 0, EASE),
                new KeyValue(node.opacityProperty(), 1, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(rotate.angleProperty(), 45, EASE),
                new KeyValue(node.opacityProperty(), 0, EASE)
            )
        );
    }

    //*************************************************************************
    //  SLIDE                                                                //
    //*************************************************************************

    /**
     * 将动画效果应用到节点上,使其滑入视图
     * 从上而上.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline slideInDown(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeTranslateY(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateYProperty(), -node.getBoundsInParent().getHeight(), EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.translateYProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将动画效果应用到节点上,使其滑出视图
     * 穿过下方.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline slideOutDown(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeTranslateY(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateYProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.translateYProperty(), node.getBoundsInParent().getHeight(), EASE)
            )
        );
    }

    /**
     * 将动画效果应用到节点上,使其滑入视图
     * 从左侧.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline slideInLeft(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeTranslateX(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateXProperty(), -node.getBoundsInParent().getWidth(), EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.translateXProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将动画效果应用到节点上,使其滑出视图
     * through the left side.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline slideOutLeft(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeTranslateX(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateXProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.translateXProperty(), -node.getBoundsInParent().getWidth(), EASE)
            )
        );
    }

    /**
     * 将动画效果应用到节点上,使其滑入视图
     * 从右侧.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline slideInRight(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeTranslateX(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateXProperty(), node.getBoundsInParent().getWidth(), EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.translateXProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将动画效果应用到节点上,使其滑出视图
     * 穿过右边.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline slideOutRight(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeTranslateX(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateXProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.translateXProperty(), node.getBoundsInParent().getWidth(), EASE)
            )
        );
    }

    /**
     * 将动画效果应用到节点上,使其滑入视图
     * 从下而上.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline slideInUp(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeTranslateY(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateYProperty(), node.getBoundsInParent().getHeight(), EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.translateYProperty(), 0, EASE)
            )
        );
    }

    /**
     * 将动画效果应用到节点上,使其滑出视图
     * through the top side.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     */
    public static Timeline slideOutUp(Node node, Duration duration) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeTranslateY(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.translateYProperty(), 0, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.translateYProperty(), -node.getBoundsInParent().getHeight(), EASE)
            )
        );
    }

    //*************************************************************************
    //  ZOOM                                                                 //
    //*************************************************************************

    /**
     * See {@link #zoomIn(Node, Duration, double)}.
     */
    public static Timeline zoomIn(Node node, Duration duration) {
        return zoomIn(node, duration, 0.3);
    }

    /**
     * 增加节点的规模,从较小的大小开始,并逐步
     * 将其放大到正常大小,强调节点的出入口.
     *
     * @param node       要执行动画的节点。
     * @param duration   动画时长。
     * @param startValue 初始缩放值。
     */
    public static Timeline zoomIn(Node node, Duration duration, double startValue) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeScaleX(node).storeScaleY(node).storeScaleZ(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.scaleXProperty(), startValue, EASE),
                new KeyValue(node.scaleYProperty(), startValue, EASE),
                new KeyValue(node.scaleZProperty(), startValue, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.scaleXProperty(), 1, EASE),
                new KeyValue(node.scaleYProperty(), 1, EASE),
                new KeyValue(node.scaleZProperty(), 1, EASE)
            )
        );
    }

    /**
     * See {@link #zoomOut(Node, Duration, double)}.
     */
    public static Timeline zoomOut(Node node, Duration duration) {
        return zoomOut(node, duration, 0.3);
    }

    /**
     * 减小节点的大小,从而形成从
     * 其原尺寸并逐渐缩放到较小的尺寸,强调
     * 节点的退出.
     *
     * @param node     要执行动画的节点。
     * @param duration 动画时长。
     * @param endValue 目标缩放值。
     */
    public static Timeline zoomOut(Node node, Duration duration, double endValue) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Objects.requireNonNull(duration, "Duration cannot be null!");

        getOrCreateState(node).storeScaleX(node).storeScaleY(node).storeScaleZ(node);

        return new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(node.scaleXProperty(), 1, EASE),
                new KeyValue(node.scaleYProperty(), 1, EASE),
                new KeyValue(node.scaleZProperty(), 1, EASE)
            ),
            new KeyFrame(duration,
                new KeyValue(node.scaleXProperty(), endValue, EASE),
                new KeyValue(node.scaleYProperty(), endValue, EASE),
                new KeyValue(node.scaleZProperty(), endValue, EASE)
            )
        );
    }

    //region RESET

    /**
     * 用于将 {@link ResetState} 实例存储在节点属性图中的密钥.
     */
    public static final String RESET_KEY = "ANIMATION_RESET_STATE";

    /**
     * 一个容器在动画前存储了 {@link Node} 的原始状态.
     */
    public static final class ResetState {

        // @formatter:off

        // 位图旗
        private static final short MASK_OPACITY     = 1;
        private static final short MASK_TRANSLATE_X = 1 << 1;
        private static final short MASK_TRANSLATE_Y = 1 << 2;
        private static final short MASK_TRANSLATE_Z = 1 << 3;
        private static final short MASK_SCALE_X     = 1 << 4;
        private static final short MASK_SCALE_Y     = 1 << 5;
        private static final short MASK_SCALE_Z     = 1 << 6;
        private static final short MASK_ROTATE      = 1 << 7;
        private static final short MASK_ROT_AXIS    = 1 << 8;
        private static final short MASK_TRANSFORM   = 1 << 9;

        // 默认节点值
        private static final double DEFAULT_OPACITY = 1.0;
        private static final double DEFAULT_ZERO    = 0.0;
        private static final double DEFAULT_SCALE   = 1.0;

        private short mask = 0;
        private double opacity    = DEFAULT_OPACITY;
        private double translateX = DEFAULT_ZERO;
        private double translateY = DEFAULT_ZERO;
        private double translateZ = DEFAULT_ZERO;
        private double scaleX     = DEFAULT_SCALE;
        private double scaleY     = DEFAULT_SCALE;
        private double scaleZ     = DEFAULT_SCALE;
        private double rotate     = DEFAULT_ZERO;

        // @formatter:on

        private Point3D rotationAxis = Rotate.Z_AXIS;
        private @Nullable Transform customTransform = null;

        /**
         * 存储指定节点的当前不透明.
         *
         * @param node 目标节点
         */
        public ResetState storeOpacity(Node node) {
            double val = node.getOpacity();
            if (Double.compare(val, DEFAULT_OPACITY) != 0) {
                this.opacity = val;
                this.mask |= MASK_OPACITY;
            } else {
                this.mask &= ~MASK_OPACITY;
            }
            return this;
        }

        /**
         * 存储指定节点的当前X 翻译.
         *
         * @param node 目标节点
         */
        public ResetState storeTranslateX(Node node) {
            double val = node.getTranslateX();
            if (Double.compare(val, DEFAULT_ZERO) != 0) {
                this.translateX = val;
                this.mask |= MASK_TRANSLATE_X;
            } else {
                this.mask &= ~MASK_TRANSLATE_X;
            }
            return this;
        }

        /**
         * 存储指定的节点的当前 Y 翻译.
         *
         * @param node 目标节点
         */
        public ResetState storeTranslateY(Node node) {
            double val = node.getTranslateY();
            if (Double.compare(val, DEFAULT_ZERO) != 0) {
                this.translateY = val;
                this.mask |= MASK_TRANSLATE_Y;
            } else {
                this.mask &= ~MASK_TRANSLATE_Y;
            }
            return this;
        }

        /**
         * 存储指定节点的当前 Z 翻译.
         *
         * @param node 目标节点
         */
        public ResetState storeTranslateZ(Node node) {
            double val = node.getTranslateZ();
            if (Double.compare(val, DEFAULT_ZERO) != 0) {
                this.translateZ = val;
                this.mask |= MASK_TRANSLATE_Z;
            } else {
                this.mask &= ~MASK_TRANSLATE_Z;
            }
            return this;
        }

        /**
         * 存储指定节点的当前X 比例因子.
         *
         * @param node 目标节点
         */
        public ResetState storeScaleX(Node node) {
            double val = node.getScaleX();
            if (Double.compare(val, DEFAULT_SCALE) != 0) {
                this.scaleX = val;
                this.mask |= MASK_SCALE_X;
            } else {
                this.mask &= ~MASK_SCALE_X;
            }
            return this;
        }

        /**
         * 存储指定节点的当前 Y 比例因子.
         *
         * @param node 目标节点
         */
        public ResetState storeScaleY(Node node) {
            double val = node.getScaleY();
            if (Double.compare(val, DEFAULT_SCALE) != 0) {
                this.scaleY = val;
                this.mask |= MASK_SCALE_Y;
            } else {
                this.mask &= ~MASK_SCALE_Y;
            }
            return this;
        }

        /**
         * 存储指定节点的当前 Z 比例因子.
         *
         * @param node 目标节点
         */
        public ResetState storeScaleZ(Node node) {
            double val = node.getScaleZ();
            if (Double.compare(val, DEFAULT_SCALE) != 0) {
                this.scaleZ = val;
                this.mask |= MASK_SCALE_Z;
            } else {
                this.mask &= ~MASK_SCALE_Z;
            }
            return this;
        }

        /**
         * 存储指定节点的当前旋转角度.
         *
         * @param node 目标节点
         */
        public ResetState storeRotate(Node node) {
            double val = node.getRotate();
            if (Double.compare(val, DEFAULT_ZERO) != 0) {
                this.rotate = val;
                this.mask |= MASK_ROTATE;
            } else {
                this.mask &= ~MASK_ROTATE;
            }
            return this;
        }

        /**
         * 存储指定节点的当前旋转轴.
         *
         * @param node 目标节点
         */
        public ResetState storeRotationAxis(Node node) {
            this.rotationAxis = node.getRotationAxis();
            this.mask |= MASK_ROT_AXIS;
            return this;
        }

        /**
         * 注册自定义转换并删除任何先前注册的自定义转换.
         *
         * @param node      目标节点
         * @param transform 用于注册的自定义转换
         */
        public ResetState storeCustomTransform(Node node, Transform transform) {
            // 删除先前的自定义变换, 以防止在 node.getTransforms () 中积累
            if (this.customTransform != null) {
                node.getTransforms().remove(this.customTransform);
            }
            this.customTransform = transform;
            this.mask |= MASK_TRANSFORM;
            return this;
        }

        /**
         * 将指定节点的所有存储属性恢复到保存状态或默认值.
         *
         * @param node 要恢复的目标节点
         */
        public void restore(Node node) {
            // 删除动态添加自定义变换
            if ((mask & MASK_TRANSFORM) != 0 && customTransform != null) {
                node.getTransforms().remove(customTransform);
                customTransform = null;
            }

            // 恢复节点属性
            node.setOpacity((mask & MASK_OPACITY) != 0 ? opacity : DEFAULT_OPACITY);
            node.setTranslateX((mask & MASK_TRANSLATE_X) != 0 ? translateX : DEFAULT_ZERO);
            node.setTranslateY((mask & MASK_TRANSLATE_Y) != 0 ? translateY : DEFAULT_ZERO);
            node.setTranslateZ((mask & MASK_TRANSLATE_Z) != 0 ? translateZ : DEFAULT_ZERO);
            node.setScaleX((mask & MASK_SCALE_X) != 0 ? scaleX : DEFAULT_SCALE);
            node.setScaleY((mask & MASK_SCALE_Y) != 0 ? scaleY : DEFAULT_SCALE);
            node.setScaleZ((mask & MASK_SCALE_Z) != 0 ? scaleZ : DEFAULT_SCALE);
            node.setRotate((mask & MASK_ROTATE) != 0 ? rotate : DEFAULT_ZERO);

            if ((mask & MASK_ROT_AXIS) != 0) {
                node.setRotationAxis(rotationAxis);
            } else {
                node.setRotationAxis(Rotate.Z_AXIS);
            }

            // 恢复后的清晰旗帜
            this.mask = 0;
        }
    }

    /**
     * 获取与节点相关的现有 {@link ResetState},
     * 或创造和附加一个新的,如果它已经不存在.
     *
     * @param node 目标节点
     * @return {@link ResetState}例如,节点
     */
    public static ResetState getOrCreateState(Node node) {
        var properties = node.getProperties();

        ResetState state = (ResetState) properties.get(RESET_KEY);
        if (state == null) {
            state = new ResetState();
            properties.put(RESET_KEY, state);
        }

        return state;
    }

    /**
     * 在任何动画调用之前,将目标节点重新恢复到原来的状态.
     *
     * @param node 要重设的节点
     */
    public static void reset(Node node) {
        Objects.requireNonNull(node, "Node cannot be null!");
        Object o = node.getProperties().remove(RESET_KEY);
        if (o instanceof ResetState state) {
            state.restore(node);
        }
    }
    //endregion
}
