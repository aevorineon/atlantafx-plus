/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.shell;

import atlantafx.orders.scaffold.mvvm.View;
import atlantafx.orders.scaffold.mvvm.ViewModel;
import java.util.Objects;
import javafx.scene.Node;

/** 每次创建路由页时，工厂均须返回独立视图与 ViewModel。 */
public record AdminPage(Node root, ViewModel viewModel) implements View<ViewModel> {
    public AdminPage {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(viewModel, "viewModel");
    }

    public static AdminPage refreshed(Node root, Runnable refresh) {
        return new AdminPage(root, ViewModel.forRefresh(refresh));
    }

    public static AdminPage staticPage(Node root) { return refreshed(root, () -> { }); }
}
