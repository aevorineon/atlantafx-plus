/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import java.util.Arrays;
import java.util.Objects;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Control;
import javafx.scene.control.Skin;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleGroup;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;

/**
 * {@code SegmentedControl}是一组标签,它们被组合在一起
 * 在一个组中,通过{@link #toggleGroupProperty()}保持选择模型.
 *
 * <p>此组件为{@link TabLine}或{@link TabPane}提供了替代口味,但
 * 它不支持关闭标签（分段）或处理标签溢出。
 */
public class SegmentedControl extends Control {

    protected static final Duration DEFAULT_ANIMATION_DURATION = Duration.millis(150);

    public SegmentedControl() {
        super();

        getStyleClass().add("segmented-control");
        setFocusTraversable(false);
    }

    public SegmentedControl(String @Nullable... segments) {
        this();

        if (segments != null) {
            this.segments.setAll(
                Arrays.stream(segments).map(ToggleLabel::new).toList()
            );
        }
    }

    public SegmentedControl(ToggleLabel @Nullable... segments) {
        this();

        if (segments != null) {
            this.segments.setAll(segments);
        }
    }

    /**
     * 创建 SegmentedButton 并加入传入的分段项.
     */
    public SegmentedControl(@Nullable ObservableList<ToggleLabel> segments) {
        this();

        if (segments != null && !segments.isEmpty()) {
            this.segments.setAll(segments);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new SegmentedControlSkin(this);
    }

    //=========================================================================
    // 属性
    //=========================================================================

    /**
     * 返回组成此 SegmentedButton 的按钮列表.
     */
    public final ObservableList<ToggleLabel> getSegments() {
        return segments;
    }

    protected final ObservableList<ToggleLabel> segments = FXCollections.observableArrayList();

    /**
     * 内部用于维护选中状态的 ToggleGroup.
     */
    public ObjectProperty<ToggleGroup> toggleGroupProperty() {
        return toggleGroup;
    }

    protected final ObjectProperty<ToggleGroup> toggleGroup = new SimpleObjectProperty<>(
        this, "toggleGroup", new ToggleGroup()
    );

    public ToggleGroup getToggleGroup() {
        return toggleGroupProperty().getValue();
    }

    public void setToggleGroup(ToggleGroup toggleGroup) {
        toggleGroupProperty().setValue(toggleGroup);
    }

    /**
     * 指定选中项之间过渡动画的持续时间。
     * Setting this value to zero or null disables the animation.
     */
    public ObjectProperty<Duration> animationDurationProperty() {
        return animationDuration;
    }

    protected final ObjectProperty<Duration> animationDuration = new SimpleObjectProperty<>(
        this, "animationDuration", DEFAULT_ANIMATION_DURATION
    );

    public Duration getAnimationDuration() {
        return animationDurationProperty().getValue();
    }

    public void setAnimationDuration(@Nullable Duration duration) {
        animationDurationProperty().setValue(Objects.requireNonNullElse(duration, Duration.ZERO));
    }
}
