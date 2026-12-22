/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import java.util.Objects;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.BooleanPropertyBase;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ObjectPropertyBase;
import javafx.beans.value.WritableValue;
import javafx.css.PseudoClass;
import javafx.css.StyleableProperty;
import javafx.geometry.Pos;
import javafx.scene.AccessibleAttribute;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Labeled;
import javafx.scene.control.Skin;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import org.jspecify.annotations.Nullable;

/**
 * {@code ToggleLabel}是公用部件,而不是独立的控制.
 * 它与{@link ToggleButton}类似,但没有按下状态或动作处理器,
 * 让它更像一个 {@code Tab}。它打算被用作控制器的一段,比如:
 * {@link SegmentedControl}.
 */
public class ToggleLabel extends Labeled implements Toggle {

    public static final String INDEX_PROPERTY = "index";
    protected static final PseudoClass PSEUDO_CLASS_SELECTED = PseudoClass.getPseudoClass("selected");

    /**
     * 为标签创建空字符串的切换.
     */
    public ToggleLabel() {
        initialize();
    }

    /**
     * 创建一个带有指定文本的切换符作为其标签.
     *
     * @param text 其标签的文本字符串。
     */
    public ToggleLabel(String text) {
        setText(text);
        initialize();
    }

    /**
     * 为标签创建带有指定文本和图标的切换.
     *
     * @param text    其标签的文本字符串。
     * @param graphic 标签的图标。
     */
    public ToggleLabel(String text, Node graphic) {
        setText(text);
        setGraphic(graphic);
        initialize();
    }

    @SuppressWarnings("RedundantCast")
    protected void initialize() {
        getStyleClass().setAll("toggle-label");
        setAccessibleRole(AccessibleRole.TAB_ITEM);

        // 对齐通过 CSS可样式。 调用 setAlignment () 使其看 CSS
        // like the user set the value and CSS will not override. Initializing alignment by
        // calling set on the CssMetaData ensures that CSS will be able to override the value.
        ((StyleableProperty<Pos>) (WritableValue<Pos>) alignmentProperty()).applyStyle(null, Pos.CENTER);
        setMnemonicParsing(true);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new ToggleLabelSkin(this);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object queryAccessibleAttribute(AccessibleAttribute attribute, Object... parameters) {
        if (Objects.requireNonNull(attribute) == AccessibleAttribute.SELECTED) {
            return isSelected();
        }
        return super.queryAccessibleAttribute(attribute, parameters);
    }

    /**
     * 返回此切换在父文件夹中的索引,
     * 或{@code -1}如果切换没有父母关系.
     */
    public int getIndex() {
        var prop = getProperties().get(INDEX_PROPERTY);
        if (prop instanceof Integer index) {
            return index;
        }
        return -1;
    }

    //=========================================================================
    // 属性
    //=========================================================================

    /**
     * 返回是否选中此切换.
     */
    @Override
    public final BooleanProperty selectedProperty() {
        if (selected == null) {
            selected = new BooleanPropertyBase() {
                @Override
                protected void invalidated() {
                    boolean selected = get();
                    var group = getToggleGroup();
                    pseudoClassStateChanged(PSEUDO_CLASS_SELECTED, selected);
                    notifyAccessibleAttributeChanged(AccessibleAttribute.SELECTED);

                    if (group != null) {
                        if (selected) {
                            group.selectToggle(ToggleLabel.this);
                        } else if (group.getSelectedToggle() == ToggleLabel.this) {
                            if (!group.getSelectedToggle().isSelected()) {
                                for (Toggle toggle : group.getToggles()) {
                                    if (toggle.isSelected()) {
                                        return;
                                    }
                                }
                            }

                            group.selectToggle(null);
                        }
                    }
                }

                @Override
                public Object getBean() {
                    return ToggleLabel.this;
                }

                @Override
                public String getName() {
                    return "selected";
                }
            };
        }
        return selected;
    }

    protected @Nullable BooleanProperty selected;

    @Override
    public boolean isSelected() {
        return selected != null && selected.get();
    }

    @Override
    public void setSelected(boolean selected) {
        selectedProperty().set(selected);
    }

    /**
     * The {@link ToggleGroup} to which this toggle belongs. A toggle can only
     * 如果组合被更改,则切换为
     * 在加入新组之前,从旧组中删除。
     */
    @Override
    public final ObjectProperty<@Nullable ToggleGroup> toggleGroupProperty() {
        if (toggleGroup == null) {
            toggleGroup = new ObjectPropertyBase<>() {
                private @Nullable ToggleGroup old;

                @Override
                protected void invalidated() {
                    final ToggleGroup tg = get();
                    if (tg != null && !tg.getToggles().contains(ToggleLabel.this)) {
                        if (old != null) {
                            old.getToggles().remove(ToggleLabel.this);
                        }
                        tg.getToggles().add(ToggleLabel.this);
                    } else if (tg == null) {
                        if (old != null) {
                            old.getToggles().remove(ToggleLabel.this);
                        }
                    }

                    old = tg;
                }

                @Override
                public Object getBean() {
                    return ToggleLabel.this;
                }

                @Override
                public String getName() {
                    return "toggleGroup";
                }
            };
        }
        return toggleGroup;
    }

    private @Nullable ObjectProperty<@Nullable ToggleGroup> toggleGroup;

    @Override
    public final void setToggleGroup(@Nullable ToggleGroup value) {
        toggleGroupProperty().set(value);
    }

    @Override
    public final @Nullable ToggleGroup getToggleGroup() {
        return toggleGroup == null ? null : toggleGroup.get();
    }
}
