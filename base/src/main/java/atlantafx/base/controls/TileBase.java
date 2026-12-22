/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import atlantafx.base.util.BBCodeParser;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.Node;
import javafx.scene.control.Control;
import org.jspecify.annotations.Nullable;

/**
 * 用于实施以瓦片为基础的控制的共同类别,特别是:
 * {@link Message} 和 {@link Tile}.
 */
public abstract class TileBase extends Control {

    public TileBase() {
        this(null, null, null);
    }

    public TileBase(@Nullable String title,
                    @Nullable String description) {
        this(title, description, null);
    }

    public TileBase(@Nullable String title,
                    @Nullable String description,
                    @Nullable Node graphic) {
        super();

        setTitle(title);
        setDescription(description);
        setGraphic(graphic);
        getStyleClass().add("tile-base");
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 代表平板的图形节点。它通常用于添加图像或图标
     * that are associated with the tile.
     */
    public ObjectProperty<@Nullable Node> graphicProperty() {
        return graphic;
    }

    private final ObjectProperty<@Nullable Node> graphic = new SimpleObjectProperty<>(this, "graphic");

    public @Nullable Node getGraphic() {
        return graphic.get();
    }

    public void setGraphic(@Nullable Node graphic) {
        this.graphic.set(graphic);
    }

    /**
     * 代表平板电脑的标题( 或页眉).
     */
    public StringProperty titleProperty() {
        return title;
    }

    private final StringProperty title = new SimpleStringProperty(this, "title");

    public @Nullable String getTitle() {
        return title.get();
    }

    public void setTitle(@Nullable String title) {
        this.title.set(title);
    }

    /**
     * 代表了平板的描述(或可选文本).
     *
     * <p>This property supports BBCode formatted text. Refer to the {@link BBCodeParser}
     * 以获取更多信息。
     */
    public StringProperty descriptionProperty() {
        return description;
    }

    private final StringProperty description = new SimpleStringProperty(this, "description");

    public @Nullable String getDescription() {
        return description.get();
    }

    public void setDescription(@Nullable String description) {
        this.description.set(description);
    }
}
