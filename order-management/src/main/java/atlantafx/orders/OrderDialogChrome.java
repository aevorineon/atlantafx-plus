/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.scaffold.ui.AdminDialogs;
import java.util.Objects;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** 订单业务的弹窗器件；共用工作台外壳，详情分组只在需要时画边界。 */
final class OrderDialogChrome {
    static final String CSS = Objects.requireNonNull(
        OrderDialogChrome.class.getResource("order-popups.css")).toExternalForm();

    private OrderDialogChrome() { }

    static Dialog<ButtonType> dialog(Window owner, String title, Node body, double width) {
        return AdminDialogs.window(owner, title, body, width);
    }

    static void install(Dialog<?> dialog, Window owner) {
        AdminDialogs.decorate(dialog, owner);
    }

    static StackPane setBody(Dialog<?> dialog, Node body) {
        return AdminDialogs.setBody(dialog, body);
    }

    static ScrollPane scrollBody(Node body, Window owner, double viewportLimit) {
        return AdminDialogs.scrollBody(body, owner, viewportLimit);
    }

    /** 语义相关的概要才用浅边；标题可以从页面级层叠样式表继承字号与配色。 */
    static VBox detailSection(String title, Node... nodes) {
        var heading = new Label(title);
        heading.getStyleClass().add("commerce-detail-heading");
        var group = new VBox(8, heading);
        group.getStyleClass().add("commerce-detail-section");
        group.getChildren().addAll(nodes);
        group.setMinWidth(0);
        return group;
    }
}
