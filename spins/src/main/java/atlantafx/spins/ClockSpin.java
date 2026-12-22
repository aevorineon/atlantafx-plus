/* SPDX-License-Identifier: MIT */

package atlantafx.spins;

import atlantafx.base.controls.Spin;
import atlantafx.base.controls.SpinSkin;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Skin;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeType;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;
import javafx.util.Subscription;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * {@link Spin}的皮肤执行表示一个模拟时钟指标。
 *
 * <p> 将钟面以中针,一小时手,一分手相接而成.
 */
public class ClockSpin implements Skin<Spin>, SpinSkin {

    public static final String STYLE_CLASS = "clock-spin";
    public static final double DEFAULT_DURATION = 1.0;
    public static final double DEFAULT_RADIUS = 16.0;
    public static final double DEFAULT_OPACITY = 0.95;

    // 相对于48px基数的几何比例
    protected static final double PIN_RADIUS_RATIO = 10.0 / 48.0;
    protected static final double HOUR_WIDTH_RATIO = 8.0 / 48.0;
    protected static final double HOUR_HEIGHT_RATIO = 32.0 / 48.0;
    protected static final double MINUTE_WIDTH_RATIO = 4.0 / 48.0;
    protected static final double MINUTE_HEIGHT_RATIO = 44.0 / 48.0;

    protected Spin spin;
    protected Pane root;
    protected Circle faceCircle;
    protected Circle centerPin;
    protected Rectangle hourHand;
    protected Rectangle minuteHand;
    protected Rotate hourRotate;
    protected Rotate minuteRotate;

    protected Subscription subscription = Subscription.EMPTY;
    protected final ObjectProperty<@Nullable Timeline> timeline = new SimpleObjectProperty<>();
    protected boolean autostart = true;

    protected final double radius;

    /**
     * 构造有默认半径的新 {@code ClockSpin}。
     *
     * @param spin 使用此皮肤的 {@link Spin} 控件实例
     */
    public ClockSpin(Spin spin) {
        this(spin, DEFAULT_RADIUS);
    }

    /**
     * 构造有指定半径的新 {@code ClockSpin}。
     *
     * @param spin   使用此皮肤的 {@link Spin} 控件实例
     * @param radius 钟面的环半径
     */
    public ClockSpin(Spin spin, double radius) {
        this.spin = spin;
        this.radius = radius > 0 ? radius : DEFAULT_RADIUS;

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
        spin.setSkin(new ClockSpin(spin));
        return spin;
    }

    //*************************************************************************

    protected void construct() {
        root = new Pane();

        // 时钟面 (背景)
        faceCircle = new Circle(radius);
        faceCircle.setCenterX(radius);
        faceCircle.setCenterY(radius);
        faceCircle.setFill(spin.getPrimaryColor());
        faceCircle.setStrokeWidth(2.0);
        faceCircle.setStroke(spin.getSecondaryColor());
        faceCircle.setStrokeType(StrokeType.INSIDE);

        // 中针
        double pinRadius = radius * PIN_RADIUS_RATIO;
        centerPin = new Circle(pinRadius);
        centerPin.setCenterX(radius);
        centerPin.setCenterY(radius);
        centerPin.setFill(spin.getTertiaryColor());
        centerPin.setStroke(null);
        centerPin.setStrokeType(StrokeType.INSIDE);

        // 小时手
        double hourWidth = radius * HOUR_WIDTH_RATIO;
        double hourHeight = radius * HOUR_HEIGHT_RATIO;
        hourHand = createHand(hourWidth, hourHeight, spin.getTertiaryColor());

        // 从正中央向上位置(向上12:00)
        hourHand.setX(radius - hourWidth / 2.0);
        hourHand.setY(radius - hourHeight);

        hourRotate = new Rotate(0.0, radius, radius);
        hourHand.getTransforms().add(hourRotate);

        // 分钟手
        double minuteWidth = radius * MINUTE_WIDTH_RATIO;
        double minuteHeight = radius * MINUTE_HEIGHT_RATIO;
        minuteHand = createHand(minuteWidth, minuteHeight, spin.getTertiaryColor());

        // 从正中央向上位置(向上12:00)
        minuteHand.setX(radius - minuteWidth / 2.0);
        minuteHand.setY(radius - minuteHeight);

        minuteRotate = new Rotate(0.0, radius, radius);
        minuteHand.getTransforms().add(minuteRotate);

        // 顺序物质(面-> 小时手-> 分钟手-> 中针)
        var clockGroup = new Group(faceCircle, hourHand, minuteHand, centerPin);
        root.getChildren().add(clockGroup);

        subscription = Subscription.combine(
            spin.primaryColorProperty().subscribe(_ -> updateColors()),
            spin.secondaryColorProperty().subscribe(_ -> updateColors()),
            spin.tertiaryColorProperty().subscribe(_ -> updateColors()),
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
        // 定义分钟手完全旋转的时间
        Duration minuteDuration = spin.getDuration();

        var nextTimeline = new Timeline();
        nextTimeline.setCycleCount(Timeline.INDEFINITE);

        // 初始位置( 0度 / 12: 00)
        nextTimeline.getKeyFrames().add(
            new KeyFrame(Duration.ZERO,
                new KeyValue(hourRotate.angleProperty(), 0.0, Interpolator.LINEAR),
                new KeyValue(minuteRotate.angleProperty(), 0.0, Interpolator.LINEAR)
            )
        );

        // 生成12个全旋转分钟手的键框
        for (int i = 1; i <= 12; i++) {
            Duration frameTime = minuteDuration.multiply(i);
            double minuteAngle = 360 * i;
            double hourAngle = 360.0 / 12 * i;

            nextTimeline.getKeyFrames().add(
                new KeyFrame(frameTime,
                    new KeyValue(minuteRotate.angleProperty(), minuteAngle, Interpolator.LINEAR),
                    new KeyValue(hourRotate.angleProperty(), hourAngle, Interpolator.LINEAR)
                )
            );
        }

        return nextTimeline;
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
        return radius * 2.0;
    }

    @Override
    public double computeMaxHeight(double width) {
        return radius * 2.0;
    }

    protected Rectangle createHand(double width, double height, Paint fill) {
        var hand = new Rectangle(width, height);
        hand.setFill(fill);
        hand.setStroke(null);
        hand.setStrokeType(StrokeType.INSIDE);
        return hand;
    }

    protected void updateColors() {
        faceCircle.setFill(spin.getPrimaryColor());
        faceCircle.setStroke(spin.getSecondaryColor());
        centerPin.setFill(spin.getTertiaryColor());
        hourHand.setFill(spin.getTertiaryColor());
        minuteHand.setFill(spin.getTertiaryColor());
    }

    protected Timeline doStart() {
        Timeline activeTimeline = timeline.get();
        if (activeTimeline != null) {
            activeTimeline.stop();
        }
        Timeline nextTimeline = initTimeline();
        nextTimeline.playFromStart();
        return nextTimeline;
    }

    protected void doStop() {
        Timeline activeTimeline = timeline.get();
        if (activeTimeline != null) {
            activeTimeline.jumpTo(Duration.ZERO);
            activeTimeline.stop();
        }

        // 将双手重放回12点方向
        hourRotate.setAngle(0.0);
        minuteRotate.setAngle(0.0);

        updateColors();
    }
}