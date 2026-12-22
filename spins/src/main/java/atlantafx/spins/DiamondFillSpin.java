/* SPDX-License-Identifier: MIT */

package atlantafx.spins;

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
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import javafx.util.Subscription;
import atlantafx.base.controls.Spin;
import atlantafx.base.controls.SpinSkin;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

import static javafx.animation.Timeline.*;

/**
 * 由四个部门组成的钻石(硬通货车)的{@link Spin}皮肤执行。
 * 在动画期间,扇区以分步顺序填入并空出.
 */
public class DiamondFillSpin implements Skin<Spin>, SpinSkin {

    public static final String STYLE_CLASS = "diamond-fill-spin";
    public static final double DEFAULT_DURATION = 2.0;
    public static final double DEFAULT_SIZE = 28.0; // 钻石对角

    protected Spin spin;
    protected Pane root;
    protected final Rectangle[] sectors = new Rectangle[4]; // [0] top, [1] right, [2] bottom, [3] left

    protected Subscription subscription = Subscription.EMPTY;
    protected final ObjectProperty<@Nullable Timeline> timeline = new SimpleObjectProperty<>();
    protected boolean autostart = true;

    protected final double size;

    /**
     * 构造有默认大小的新 {@code DiamondFillSpin}。
     *
     * @param spin 使用此皮肤的 {@link Spin} 控件实例
     */
    public DiamondFillSpin(Spin spin) {
        this(spin, DEFAULT_SIZE);
    }

    /**
     * 构造有指定大小的新 {@code DiamondFillSpin}。
     *
     * @param spin 使用此皮肤的 {@link Spin} 控件实例
     * @param size 控件的首选尺寸
     */
    public DiamondFillSpin(Spin spin, double size) {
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
        spin.setSkin(new DiamondFillSpin(spin));
        return spin;
    }

    //*************************************************************************

    protected void construct() {
        double bigSide = size / Math.sqrt(2.0); // 钻石的侧长
        double smallSide = bigSide / 2.0; // 每个内平方扇形的侧长

        var grid = new Group();

        var rectTop = new Rectangle(smallSide, smallSide);
        var rectRight = new Rectangle(smallSide, smallSide);
        var rectBottom = new Rectangle(smallSide, smallSide);
        var rectLeft = new Rectangle(smallSide, smallSide);

        rectTop.setX(0.0);
        rectTop.setY(0.0);

        rectRight.setX(smallSide);
        rectRight.setY(0.0);

        rectBottom.setX(smallSide);
        rectBottom.setY(smallSide);

        rectLeft.setX(0.0);
        rectLeft.setY(smallSide);

        sectors[0] = rectTop;
        sectors[1] = rectRight;
        sectors[2] = rectBottom;
        sectors[3] = rectLeft;

        // 默认状态:所有带有主色调的可见扇区
        Paint primaryColor = spin.getPrimaryColor();
        for (var rect : sectors) {
            rect.setFill(primaryColor);
            rect.setStroke(null);
            grid.getChildren().add(rect);
        }

        // 围绕局部中心旋转45度组
        grid.setRotate(45.0);

        // 边框内中心组
        double offset = (size - bigSide) / 2.0;
        grid.setLayoutX(offset);
        grid.setLayoutY(offset);

        root = new Pane(grid);

        subscription = Subscription.combine(
            spin.primaryColorProperty().subscribe(_ -> updateTimeline()),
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
        Duration duration = spin.getDuration();
        Color transparent = Color.TRANSPARENT;
        Paint primaryColor = spin.getPrimaryColor();

        var nextTimeline = new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(sectors[0].fillProperty(), transparent),
                new KeyValue(sectors[1].fillProperty(), transparent),
                new KeyValue(sectors[2].fillProperty(), transparent),
                new KeyValue(sectors[3].fillProperty(), transparent)
            ),
            new KeyFrame(duration.multiply(0.125),
                new KeyValue(sectors[0].fillProperty(), primaryColor),
                new KeyValue(sectors[1].fillProperty(), transparent),
                new KeyValue(sectors[2].fillProperty(), transparent),
                new KeyValue(sectors[3].fillProperty(), transparent)
            ),
            new KeyFrame(duration.multiply(0.250),
                new KeyValue(sectors[0].fillProperty(), primaryColor),
                new KeyValue(sectors[1].fillProperty(), primaryColor),
                new KeyValue(sectors[2].fillProperty(), transparent),
                new KeyValue(sectors[3].fillProperty(), transparent)
            ),
            new KeyFrame(duration.multiply(0.375),
                new KeyValue(sectors[0].fillProperty(), primaryColor),
                new KeyValue(sectors[1].fillProperty(), primaryColor),
                new KeyValue(sectors[2].fillProperty(), primaryColor),
                new KeyValue(sectors[3].fillProperty(), transparent)
            ),
            new KeyFrame(duration.multiply(0.500),
                new KeyValue(sectors[0].fillProperty(), primaryColor),
                new KeyValue(sectors[1].fillProperty(), primaryColor),
                new KeyValue(sectors[2].fillProperty(), primaryColor),
                new KeyValue(sectors[3].fillProperty(), primaryColor)
            ),
            new KeyFrame(duration.multiply(0.625),
                new KeyValue(sectors[0].fillProperty(), transparent),
                new KeyValue(sectors[1].fillProperty(), primaryColor),
                new KeyValue(sectors[2].fillProperty(), primaryColor),
                new KeyValue(sectors[3].fillProperty(), primaryColor)
            ),
            new KeyFrame(duration.multiply(0.750),
                new KeyValue(sectors[0].fillProperty(), transparent),
                new KeyValue(sectors[1].fillProperty(), transparent),
                new KeyValue(sectors[2].fillProperty(), primaryColor),
                new KeyValue(sectors[3].fillProperty(), primaryColor)
            ),
            new KeyFrame(duration.multiply(0.875),
                new KeyValue(sectors[0].fillProperty(), transparent),
                new KeyValue(sectors[1].fillProperty(), transparent),
                new KeyValue(sectors[2].fillProperty(), transparent),
                new KeyValue(sectors[3].fillProperty(), primaryColor)
            ),
            new KeyFrame(duration,
                new KeyValue(sectors[0].fillProperty(), transparent),
                new KeyValue(sectors[1].fillProperty(), transparent),
                new KeyValue(sectors[2].fillProperty(), transparent),
                new KeyValue(sectors[3].fillProperty(), transparent)
            )
        );

        nextTimeline.setCycleCount(INDEFINITE);
        nextTimeline.setAutoReverse(false);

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

    protected void updateTimeline() {
        Timeline activeTimeline = timeline.get();
        if (activeTimeline != null) {
            boolean isRunning = activeTimeline.getStatus() == Status.RUNNING;
            Duration currentTime = activeTimeline.getCurrentTime();

            activeTimeline.stop();
            var nextTimeline = initTimeline();
            timeline.set(nextTimeline);

            if (isRunning) {
                nextTimeline.playFrom(currentTime);
            } else {
                updateColors();
            }
        } else {
            updateColors();
        }
    }

    protected void updateColors() {
        Paint color = spin.getPrimaryColor();
        for (Rectangle sector : sectors) {
            sector.setFill(color);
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
        updateColors();
    }
}