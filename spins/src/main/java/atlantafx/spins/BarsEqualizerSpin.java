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
import javafx.scene.Node;
import javafx.scene.control.Skin;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeType;
import javafx.util.Duration;
import javafx.util.Subscription;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Objects;

/**
 * 以{@link Spin}为代表的皮肤执行4巴平分器。
 *
 * <p>通过在中水平轴上插出高地,实现四条圆形垂直条
 */
public class BarsEqualizerSpin implements Skin<Spin>, SpinSkin {

    public static final String STYLE_CLASS = "bars-equalizer-spin";
    public static final double DEFAULT_DURATION = 1.0;
    public static final double DEFAULT_SIZE = 28.0;

    // 相对于62px基数的几何比例
    protected static final double BAR_WIDTH_RATIO = 8.0 / 62.0;
    protected static final double BAR_STEP_RATIO = 18.0 / 62.0;

    // 在静态(开始前)栏中显示高度大小 / 2
    protected static final double STATIC_HEIGHT_RATIO = 0.5;

    protected static final int BAR_COUNT = 4;

    // 每个关键框架步骤4个列的条高矩阵(0%、25%、50%、75%、100%)
    protected static final double[][] HEIGHT_RATIOS = {
        {0.2, 0.6, 1.0, 0.6}, // 0%
        {0.6, 1.0, 0.6, 0.2}, // 25%
        {1.0, 0.6, 0.2, 0.6}, // 50%
        {0.6, 0.2, 0.6, 1.0}, // 75%
        {0.2, 0.6, 1.0, 0.6}  // 100%(无缝循环等于0%)
    };

    protected static final double[] KEY_FRAME_PROGRESSIONS = {0.0, 0.25, 0.50, 0.75, 1.0};

    protected Spin spin;
    protected Pane root;
    protected final Rectangle[] bars = new Rectangle[BAR_COUNT]; // [0], [1], [2], [3]

    protected Subscription subscription = Subscription.EMPTY;
    protected final ObjectProperty<@Nullable Timeline> timeline = new SimpleObjectProperty<>();
    protected boolean autostart = true;

    protected final double size;

    /**
     * 构造有默认大小的新 {@code BarsEqualizerSpin}。
     *
     * @param spin 使用此皮肤的 {@link Spin} 控件实例
     */
    public BarsEqualizerSpin(Spin spin) {
        this(spin, DEFAULT_SIZE);
    }

    /**
     * 构造有指定大小的新 {@code BarsEqualizerSpin}。
     *
     * @param spin 使用此皮肤的 {@link Spin} 控件实例
     * @param size 控件的首选尺寸
     */
    public BarsEqualizerSpin(Spin spin, double size) {
        this.spin = spin;
        this.size = size > 0 ? size : DEFAULT_SIZE;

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
        spin.setSkin(new BarsEqualizerSpin(spin));
        return spin;
    }

    //*************************************************************************

    @SuppressWarnings("UnnecessaryLocalVariable")
    protected void construct() {
        double centerY = size / 2.0;

        double barWidth = size * BAR_WIDTH_RATIO;
        double barStep = size * BAR_STEP_RATIO;
        double cornerRadius = barWidth; // 尾盖圆形
        double staticHeight = size * STATIC_HEIGHT_RATIO;

        root = new Pane();
        for (int i = 0; i < BAR_COUNT; i++) {
            var bar = new Rectangle();
            bar.setWidth(barWidth);
            bar.setArcWidth(cornerRadius);
            bar.setArcHeight(cornerRadius);
            bar.setFill(spin.getPrimaryColor());
            bar.setStroke(null);
            bar.setStrokeType(StrokeType.INSIDE);

            // 根据乘以(0、18、36、54)
            double barX = i * barStep;
            bar.setX(barX);

            // 以 Y 轴为中心初始静态高度( 大小 / 2)
            bar.setHeight(staticHeight);
            bar.setY(centerY - (staticHeight / 2.0));

            bars[i] = bar;
            root.getChildren().add(bar);
        }

        subscription = Subscription.combine(
            spin.primaryColorProperty().subscribe(_ -> updateColors()),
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
        double centerY = size / 2.0;

        var nextTimeline = new Timeline();
        nextTimeline.setCycleCount(Timeline.INDEFINITE);

        for (int frameIdx = 0; frameIdx < KEY_FRAME_PROGRESSIONS.length; frameIdx++) {
            Duration frameTime = spin.getDuration().multiply(KEY_FRAME_PROGRESSIONS[frameIdx]);
            var keyValues = new ArrayList<KeyValue>(BAR_COUNT * 2);

            for (int barIdx = 0; barIdx < BAR_COUNT; barIdx++) {
                double targetHeight = size * HEIGHT_RATIOS[frameIdx][barIdx];
                double targetY = centerY - (targetHeight / 2.0); // 中心相对垂直轴

                keyValues.add(
                    new KeyValue(bars[barIdx].heightProperty(), targetHeight, Interpolator.LINEAR)
                );
                keyValues.add(
                    new KeyValue(bars[barIdx].yProperty(), targetY, Interpolator.LINEAR)
                );
            }

            nextTimeline.getKeyFrames().add(
                new KeyFrame(frameTime, keyValues.toArray(new KeyValue[0]))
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
        return size;
    }

    @Override
    public double computeMaxHeight(double width) {
        return size;
    }

    protected void updateColors() {
        Timeline activeTimeline = timeline.get();
        if (activeTimeline == null || activeTimeline.getStatus() != Timeline.Status.STOPPED) {
            Paint color = spin.getPrimaryColor();
            for (Rectangle bar : bars) {
                bar.setFill(color);
            }
        }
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
            activeTimeline.stop();
        }

        // 将所有条重置为静态
        double centerY = size / 2.0;
        double staticHeight = size * STATIC_HEIGHT_RATIO;
        for (Rectangle bar : bars) {
            bar.setHeight(staticHeight);
            bar.setY(centerY - (staticHeight / 2.0));
        }

        updateColors();
    }
}