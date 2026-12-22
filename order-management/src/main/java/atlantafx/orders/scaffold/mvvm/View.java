/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.mvvm;

import java.util.Objects;
import javafx.scene.Node;

/**
 * 视图与 ViewModel 的装配结果。页面可以使用 Java 代码或 FXML 构建；
 * 宿主管理 ViewModel 的可见性、刷新和关闭，不需要知道内部控件。
 */
public interface View<V extends ViewModel> extends ViewController<V> {
    Node root();

    /** 为没有专用 View 类的简短页面组装一次装载结果。 */
    static <V extends ViewModel> View<V> of(Node root, V model) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(model, "model");
        return new View<>() {
            @Override public Node root() { return root; }
            @Override public V viewModel() { return model; }
        };
    }
}
