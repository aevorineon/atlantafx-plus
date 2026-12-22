/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import javafx.geometry.Orientation;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * 用于分配剩余宽度的间隔组件
 * 父母的子女构成。
 *
 * <p>在儿童部件之前或之后放置一个空间器时,
 * 部件将推到容器的左右
 * 用于水平方向的空间器,或垂直到上下
 * 方向空间人。
 *
 * <p>You can also specify the `Spacer` size. In this case, it will not be
 * 扩展并会像给定的大小一样在兄弟姐妹的组件之间工作。
 *
 * <p>Note that this control is not intended to be used in FXML unless SceneBuilder
 * 支持构造参数,因为上述属性都不是
 * observable.
 */
public class Spacer extends Region {

    /**
     * 创建新的面向水平的空间器,以扩展
     * 以填补剩余空间.
     */
    public Spacer() {
        this(Orientation.HORIZONTAL);
    }

    /**
     * 创建新的空间器,其方向为扩展
     * 以填补剩余空间.
     *
     * @param orientation 航天员的取向.
     */
    public Spacer(Orientation orientation) {
        super();

        switch (orientation) {
            case HORIZONTAL -> HBox.setHgrow(this, Priority.ALWAYS);
            case VERTICAL -> VBox.setVgrow(this, Priority.ALWAYS);
        }
    }

    /**
     * 创建一个具有固定大小的新空间器.
     *
     * @param size The size of the spacer.
     */
    public Spacer(double size) {
        this(size, Orientation.HORIZONTAL);
    }

    /**
     * 创建一个具有固定大小和方向的新空间器.
     *
     * @param size        The size of the spacer.
     * @param orientation 航天员的取向.
     */
    public Spacer(double size, Orientation orientation) {
        super();

        switch (orientation) {
            case HORIZONTAL -> {
                setMinWidth(size);
                setPrefWidth(size);
                setMaxWidth(size);
            }
            case VERTICAL -> {
                setMinHeight(size);
                setPrefHeight(size);
                setMaxHeight(size);
            }
        }
    }
}
