/* SPDX-License-Identifier: MIT */

package atlantafx.spins;

import atlantafx.base.controls.Spin;
import atlantafx.base.controls.SpinSkin;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Skin;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeType;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;
import javafx.util.Subscription;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * 以{@link Spin}为代表两个正在扩大和合并的弧的皮肤执行。
 */
public class DoubleArcSpin implements Skin<Spin>, SpinSkin {

    public static final String STYLE_CLASS = "double-arc-spin";
    public static final double DEFAULT_DURATION = 1.0;
    public static final double DEFAULT_RADIUS = 14;
    public static final double DEFAULT_STROKE_WIDTH = 3;

    protected Spin spin;
    protected Pane root;
    protected Group spinningContent;
    protected Circle arcBefore;
    protected Circle arcAfter;
    protected Rotate spinRotate;

    protected Subscription subscription = Subscription.EMPTY;
    protected final ObjectProperty<@Nullable Timeline> timeline = new SimpleObjectProperty<>();
    protected final DoubleProperty primaryArcLength = new SimpleDoubleProperty(0);
    protected final DoubleProperty secondaryArcLength = new SimpleDoubleProperty(0);
    protected boolean autostart = true;

    protected final double radius;
    protected final double strokeWidth;
    protected final double center;
    protected final double totalSize;

    /**
     * 构造有默认尺寸的 {@code DoubleArcSpin} 皮肤。
     *
     * @param spin 使用此皮肤的 {@link Spin} 控件实例
     */
    public DoubleArcSpin(Spin spin) {
        this(spin, DEFAULT_RADIUS, DEFAULT_STROKE_WIDTH);
    }

    /**
     * 构造有自定义半径和中风宽度的 {@code DoubleArcSpin} 皮肤。
     *
     * @param spin        使用此皮肤的 {@link Spin} 控件实例
     * @param radius      内旋转路径的半径
     * @param strokeWidth 旋转弧的厚度
     */
    public DoubleArcSpin(Spin spin, double radius, double strokeWidth) {
        this.spin = spin;
        this.radius = radius > 0 ? radius : DEFAULT_RADIUS;
        this.strokeWidth = strokeWidth > 0 ? strokeWidth : DEFAULT_STROKE_WIDTH;

        this.center = this.radius + (this.strokeWidth / 2.0);
        this.totalSize = this.center * 2.0;

        getSkinnable().getStyleClass().add(STYLE_CLASS);
        construct();
    }

    /** 使用默认时长创建一个 {@link Spin}。 */
    public static Spin create() {
        return create(null);
    }

    /** 使用指定时长创建一个 {@link Spin}。 */
    public static Spin create(@Nullable Duration duration) {
        Spin spin = new Spin(Objects.requireNonNullElse(duration, Duration.seconds(DEFAULT_DURATION)));
        spin.setSkin(new DoubleArcSpin(spin));
        return spin;
    }

    //*************************************************************************

    protected void construct() {
        double circumference = 2 * Math.PI * radius;
        double topOffset = circumference / 4.0; // 由12点位置抵消

        arcBefore = createCircle();
        arcBefore.setStroke(spin.getSecondaryColor());
        arcBefore.setStrokeDashOffset(topOffset);
        arcBefore.setStrokeType(StrokeType.INSIDE);

        arcAfter = createCircle();
        arcAfter.setStroke(spin.getPrimaryColor());
        arcAfter.setStrokeType(StrokeType.INSIDE);

        double minGap = 0.01;

        // 第一弧从12: 00位置开始顺时针生长
        primaryArcLength.addListener((_, _, val) -> {
            double len = val.doubleValue();
            arcBefore.getStrokeDashArray().setAll(len, Math.max(minGap, circumference - len));
        });

        // 第二弧紧跟,与第一弧的末端对齐
        secondaryArcLength.addListener((_, _, val) -> {
            double len = val.doubleValue();
            arcAfter.getStrokeDashArray().setAll(len, Math.max(minGap, circumference - len));
            // 调值器被抵消,以确保平稳连接
            arcAfter.setStrokeDashOffset(topOffset - len);
        });

        spinRotate = new Rotate(0, center, center);

        // 动画内装箱
        spinningContent = new Group(arcBefore, arcAfter);
        spinningContent.getTransforms().add(spinRotate);

        // 将动画容器从父版式计算中排除
        spinningContent.setManaged(false);

        root = new Pane(spinningContent);

        // 在动画开始前初始化静态(全圆)
        resetState();

        subscription = Subscription.combine(
            spin.primaryColorProperty().subscribe(color -> arcAfter.setStroke(color)),
            spin.secondaryColorProperty().subscribe(color -> arcBefore.setStroke(color)),
            spin.sceneProperty().subscribe(scene -> {
                if (scene != null) {
                    if (autostart) {
                        start();
                    }
                } else {
                    stop();
                }
            })
        );
    }

    protected Timeline initTimeline() {
        arcBefore.setStroke(spin.getSecondaryColor());
        arcAfter.setStroke(spin.getPrimaryColor());

        double circumference = 2 * Math.PI * radius;
        double quarterCircumference = circumference / 4.0; // 90 degrees
        double halfCircumference = circumference / 2.0;    // 180 degrees

        Duration totalDuration = spin.getDuration();
        Duration halfDuration = totalDuration.divide(2);
        Duration threeQuarterDuration = totalDuration.multiply(0.75);

        var timeline = new Timeline(
            // 0%:两个弧从零开始长度
            new KeyFrame(Duration.ZERO,
                new KeyValue(primaryArcLength, 0),
                new KeyValue(secondaryArcLength, 0),
                new KeyValue(spinRotate.angleProperty(), 0)
            ),
            // 50%:一级弧到180;二级弧到90
            new KeyFrame(halfDuration,
                new KeyValue(primaryArcLength, halfCircumference),
                new KeyValue(secondaryArcLength, quarterCircumference)
            ),
            // 75%:二次弧捕获到180克
            new KeyFrame(threeQuarterDuration,
                new KeyValue(primaryArcLength, halfCircumference),
                new KeyValue(secondaryArcLength, halfCircumference)
            ),
            // 100%:两个弧都各有180德克,进行了完整的360德克旋转
            new KeyFrame(totalDuration,
                new KeyValue(primaryArcLength, halfCircumference),
                new KeyValue(secondaryArcLength, halfCircumference),
                new KeyValue(spinRotate.angleProperty(), 360.0)
            )
        );

        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.setAutoReverse(false);

        return timeline;
    }

    @Override
    public Spin getSkinnable() {
        return spin;
    }

    @Override
    public Node getNode() {
        return root;
    }

    @Override
    @SuppressWarnings("all")
    public void dispose() {
        getSkinnable().getStyleClass().remove(STYLE_CLASS);
        subscription.unsubscribe();
        doStop();
        timeline.set(null);
        spin = null;
    }

    @Override
    public void autostart(boolean autostart) {
        this.autostart = autostart;
    }

    @Override
    public void start() {
        Platform.runLater(() -> timeline.set(doStart()));
    }

    @Override
    public void stop() {
        Platform.runLater(() -> {
            doStop();
            timeline.set(null);
        });
    }

    @Override
    public double computeMaxWidth(double height) {
        return totalSize;
    }

    @Override
    public double computeMaxHeight(double width) {
        return totalSize;
    }

    protected Circle createCircle() {
        var circle = new Circle(center, center, radius);
        circle.setFill(Color.TRANSPARENT);
        circle.setStrokeWidth(strokeWidth);
        return circle;
    }

    protected Timeline doStart() {
        var t = initTimeline();
        t.playFromStart();
        return t;
    }

    protected void doStop() {
        var t = timeline.get();
        if (t != null) {
            t.stop();
        }
        resetState();
    }

    protected void resetState() {
        double halfCircumference = Math.PI * radius;
        primaryArcLength.set(halfCircumference);
        secondaryArcLength.set(halfCircumference);
        spinRotate.setAngle(0);
    }
}