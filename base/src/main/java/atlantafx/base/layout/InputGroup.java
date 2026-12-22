/* SPDX-License-Identifier: MIT */

package atlantafx.base.layout;

import atlantafx.base.theme.Styles;
import javafx.beans.InvalidationListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;

/**
 * 帮助将多个控件组合成一组外观的布局
 * 就像一个单一的控制。
 *
 * <p>没有它,你必须手动添加". 左倾",". 中倾".
 * 和“.右倾”样式为每个控件的组合。
 * The InputGroup removes this ceremony. Since it inherits from HBox, you can use
 * the same API.
 */
public class InputGroup extends HBox {

    /**
     * Creates a new empty InputGroup.
     */
    public InputGroup() {
        super();
        init();
    }

    /**
     * Creates an InputGroup with the given children.
     *
     * @param children 此窗格初始包含的子节点。
     */
    public InputGroup(Node... children) {
        super(children);
        init();
    }

    protected void init() {
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("input-group");

        updateStyles();
        getChildren().addListener((InvalidationListener) _ -> updateStyles());
    }

    // 如果从输入组中删除一个控件,我们不会清理样式类.
    // 然而,如果在输入组中再次添加相同的控件,它们会被固定.
    protected void updateStyles() {
        for (int i = 0; i < getChildren().size(); i++) {
            Node n = getChildren().get(i);

            n.getStyleClass().removeAll(
                Styles.LEFT_PILL, Styles.CENTER_PILL, Styles.RIGHT_PILL
            );

            if (i == getChildren().size() - 1) {
                if (i != 0) {
                    n.getStyleClass().add(Styles.RIGHT_PILL);
                }
            } else if (i == 0) {
                n.getStyleClass().add(Styles.LEFT_PILL);
            } else {
                n.getStyleClass().add(Styles.CENTER_PILL);
            }
        }
    }
}
