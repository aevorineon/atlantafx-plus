/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.beans.NamedArg;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Skin;
import javafx.util.StringConverter;
import org.jspecify.annotations.Nullable;

/**
 * A ProgressIndicator that displays progress value as a ring that gradually
 * 空出作为任务完成.
 */
public class RingProgressIndicator extends ProgressIndicator {

    /**
     * Creates a new indeterminate ProgressIndicator.
     */
    public RingProgressIndicator() {
        super();
    }

    /**
     * Creates a new ProgressIndicator with the given progress value.
     *
     * @param progress 进步值为0至1。
     */
    public RingProgressIndicator(@NamedArg("progress") double progress) {
        this(progress, false);
    }

    /**
     * Creates a new ProgressIndicator with the given progress value and type.
     *
     * @param progress 进步值为0至1。
     * @param reverse  A flag to indicate whether the indicator is reversed or not.
     */
    public RingProgressIndicator(@NamedArg("progress") double progress,
                                 @NamedArg("reverse") boolean reverse) {
        super(progress);
        this.reverse.set(reverse);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new RingProgressIndicatorSkin(this);
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * Represents the node to be displayed within the progress indicator. If null,
     * 它会回到标签,整数的进度值从1到100。
     */
    public ObjectProperty<@Nullable Node> graphicProperty() {
        return graphic;
    }

    protected final ObjectProperty<@Nullable Node> graphic = new SimpleObjectProperty<>(this, "graphic", null);

    public @Nullable Node getGraphic() {
        return graphicProperty().get();
    }

    public void setGraphic(@Nullable Node graphic) {
        graphicProperty().set(graphic);
    }

    /**
     * 代表一个可选的转换器,将进度值转换为字符串.
     * 只有在未设置自定义图形节点时才使用。
     *
     * @see #graphicProperty()
     */
    public ObjectProperty<@Nullable StringConverter<Double>> stringConverterProperty() {
        return stringConverter;
    }

    protected final ObjectProperty<@Nullable StringConverter<Double>> stringConverter =
        new SimpleObjectProperty<>(this, "converter", null);

    public @Nullable StringConverter<Double> getStringConverter() {
        return stringConverterProperty().get();
    }

    public void setStringConverter(@Nullable StringConverter<Double> stringConverter) {
        this.stringConverterProperty().set(stringConverter);
    }

    /**
     * 将进度指标尺度反转.对于不确定的变量,
     * 这意味着它会逆时针旋转。
     */
    public ReadOnlyBooleanProperty reverseProperty() {
        return reverse.getReadOnlyProperty();
    }

    protected final ReadOnlyBooleanWrapper reverse = new ReadOnlyBooleanWrapper(this, "reverse", false);

    public boolean isReverse() {
        return reverse.get();
    }
}
