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
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * {@link Spin}的外皮执行,代表了3个栏的垂直比例.
 *
 * <p> 氨基通过将高地插入三角波图案来进行三道圆形垂直条.
 */
public class BarsScaleSpin implements Skin<Spin>, SpinSkin {

    public static final String STYLE_CLASS = "bars-scale-spin";
    public static final double DEFAULT_DURATION = 1.2;
    public static final double DEFAULT_SIZE = 28.0;

    // 相对于 8x12px 基数的几何比例
    protected static final double BAR_WIDTH_RATIO = 1.0 / 8.0;
    protected static final double MIN_HEIGHT_RATIO = 1.0 / 12.0;
    protected static final double SPACING_RATIO = 4.0 / 12.0;

    protected static final int BAR_COUNT = 3; // [0] Left, [1] Center, [2] Right

    // 动画开始前的静态显示高度比 :
    // 中栏=大小 / 2.5,侧栏=大小 / 1.5
    protected static final double CENTER_STATIC_HEIGHT_RATIO = 1.0 / 2.5;
    protected static final double SIDE_STATIC_HEIGHT_RATIO = 1.0 / 1.5;

    // 相对于整个周期期间的相抵(0.6s中的0.3s和0.45s)
    protected static final double[] PHASE_OFFSETS = {0.0, 0.5, 0.75};

    protected Spin spin;
    protected Pane root;
    protected final Rectangle[] bars = new Rectangle[BAR_COUNT];

    protected Subscription subscription = Subscription.EMPTY;
    protected final ObjectProperty<@Nullable Timeline> timeline = new SimpleObjectProperty<>();
    protected boolean autostart = true;

    protected final double size;

    /**
     * 构造有默认大小的新 {@code BarsScaleSpin}。
     *
     * @param spin 使用此皮肤的 {@link Spin} 控件实例
     */
    public BarsScaleSpin(Spin spin) {
        this(spin, DEFAULT_SIZE);
    }

    /**
     * 构造有指定大小的新 {@code BarsEqualizerSpin}。
     *
     * @param spin 使用此皮肤的 {@link Spin} 控件实例
     * @param size 控件的首选尺寸
     */
    public BarsScaleSpin(Spin spin, double size) {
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
        spin.setSkin(new BarsScaleSpin(spin));
        return spin;
    }

    //*************************************************************************

    @SuppressWarnings("UnnecessaryLocalVariable")
    protected void construct() {
        double centerX = size / 2.0;
        double centerY = size / 2.0;

        Paint primaryColor = spin.getPrimaryColor();

        double barWidth = size * BAR_WIDTH_RATIO;
        double cornerRadius = barWidth;
        double spacing = size * SPACING_RATIO; // 页:1

        root = new Pane();
        for (int i = 0; i < BAR_COUNT; i++) {
            var bar = new Rectangle();
            bar.setWidth(barWidth);
            bar.setArcWidth(cornerRadius);
            bar.setArcHeight(cornerRadius);
            bar.setFill(primaryColor);
            bar.setStroke(null);
            bar.setStrokeType(StrokeType.INSIDE);

            // 水平中枢
            double barCenterX = centerX + (i - 1) * spacing;
            bar.setX(barCenterX - (barWidth / 2.0));

            // 动画开始前的静态状态
            double initialH = (i == 1) ? (size * CENTER_STATIC_HEIGHT_RATIO) : (size * SIDE_STATIC_HEIGHT_RATIO);

            bar.setHeight(initialH);
            bar.setY(centerY - (initialH / 2.0));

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

    @SuppressWarnings("UnnecessaryLocalVariable")
    protected Timeline initTimeline() {
        double minH = size * MIN_HEIGHT_RATIO;
        double maxH = size;
        double centerY = size / 2.0;

        var nextTimeline = new Timeline();
        nextTimeline.setCycleCount(Timeline.INDEFINITE);

        for (int i = 0; i < BAR_COUNT; i++) {
            Rectangle bar = bars[i];
            double p = PHASE_OFFSETS[i];

            // 当列到达最大和小分数时(分数为0.1)
            double tMax = p;
            double tMin = (p + 0.5) % 1.0;

            // 按时间顺序收集按键框时间戳
            List<Double> fractions = new ArrayList<>(4);
            fractions.add(0.0);
            if (tMax > 0.0 && tMax < 1.0) {
                fractions.add(tMax);
            }
            if (tMin > 0.0 && tMin < 1.0) {
                fractions.add(tMin);
            }
            fractions.add(1.0);
            Collections.sort(fractions);

            for (double fraction : fractions) {
                // 高度计算(线性三角波)
                double dMax = Math.min(Math.abs(fraction - p), 1.0 - Math.abs(fraction - p));
                double h = maxH - (maxH - minH) * dMax * 2.0;
                double y = centerY - (h / 2.0);

                Duration time = spin.getDuration().multiply(fraction);
                nextTimeline.getKeyFrames().add(new KeyFrame(time,
                    new KeyValue(bar.heightProperty(), h, Interpolator.LINEAR),
                    new KeyValue(bar.yProperty(), y, Interpolator.LINEAR)
                ));
            }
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

        // 强制矩形返回到静态位置
        double centerY = size / 2.0;
        for (int i = 0; i < BAR_COUNT; i++) {
            double initialH = (i == 1) ? (size * CENTER_STATIC_HEIGHT_RATIO) : (size * SIDE_STATIC_HEIGHT_RATIO);
            bars[i].setHeight(initialH);
            bars[i].setY(centerY - (initialH / 2.0));
        }

        updateColors();
    }
}