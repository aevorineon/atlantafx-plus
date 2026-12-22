/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.ui;

import io.github.aevorineon.atlantafxpuls.controls.ImageViewPane;
import java.util.List;
import java.util.Objects;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;

/** 使用当前页面的 PLUS 图片查看器；不执行文件读取或远程请求。 */
public final class AdminImages {
    private AdminImages() { }

    public static boolean preview(StackPane host, Image image, String caption) {
        return preview(host, List.of(new ImageViewPane.Item(Objects.requireNonNull(image, "image"), caption)), 0);
    }

    /** 索引从零开始；宿主窗口未显示或已有预览时返回 false。 */
    public static boolean preview(StackPane host, List<ImageViewPane.Item> items, int index) {
        FxScope.requireAttached(host);
        var copy = List.copyOf(items);
        Objects.checkIndex(index, copy.size());
        var viewer = new ImageViewPane(copy);
        viewer.show(index);
        return viewer.showOverlay(host);
    }
}
