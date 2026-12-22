/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.ui;

import java.util.Objects;
import javafx.css.PseudoClass;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;

/**
 * 工作区的页面留白、独立分组及操作区。将语义样式应用到原节点，不改变布局树，
 * 也不安装窗口级或全局 CSS。在 JavaFX 应用线程上组装。
 */
public final class AdminSurfaces {
    private static final String CSS = Objects.requireNonNull(
        AdminSurfaces.class.getResource("/atlantafx/orders/admin-surfaces.css")).toExternalForm();
    private static final PseudoClass NARROW = PseudoClass.getPseudoClass("admin-narrow");
    private static final Object TRACK_WIDTH = new Object();

    private AdminSurfaces() { }

    /**
     * 给页面内容加响应式留白（普通 24px，宽度低于 720px 时 18px）。
     * 应应用到实际内容中的 Region，而不是外部滚动容器；不叠加手动 padding。
     */
    public static <T extends Region> T page(T content) {
        return trackWidth(mark(content, "admin-page"));
    }

    /** 应用于已有标题行，底部留白比完整页面小；与 page 同宽时水平对齐。 */
    public static <T extends Region> T heading(T content) {
        return trackWidth(mark(content, "admin-page-heading"));
    }

    /** 应用于固定页脚，和正文水平对齐，并以一条分隔线区别操作区。 */
    public static <T extends Region> T footer(T content) {
        return trackWidth(mark(content, "admin-page-footer"));
    }

    /** 为确有意义的独立分组加一层细边框；不要再包裹已有边框的整个表格或弹窗内容。 */
    public static <T extends Region> T panel(T content) {
        return mark(content, "admin-panel");
    }

    /** 应用于按钮和筛选项所在容器。视觉上不额外增加一个面板。 */
    public static <T extends Region> T toolbar(T content) {
        return mark(content, "admin-toolbar");
    }

    /** 外层滚动仅处理溢出，不能把同一个页面再画一圈。默认横向不滚动。 */
    public static ScrollPane pageScroll(ScrollPane scroll) {
        mark(scroll, "admin-page-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private static <T extends Region> T mark(T content, String style) {
        Objects.requireNonNull(content, "content");
        if (!content.getStyleClass().contains(style)) content.getStyleClass().add(style);
        if (!content.getStylesheets().contains(CSS)) content.getStylesheets().add(CSS);
        return content;
    }

    private static <T extends Region> T trackWidth(T content) {
        if (content.getProperties().putIfAbsent(TRACK_WIDTH, Boolean.TRUE) == null) {
            content.widthProperty().addListener((_, _, width) -> updateWidth(content, width.doubleValue()));
            updateWidth(content, content.getWidth());
        }
        return content;
    }

    private static void updateWidth(Region content, double width) {
        content.pseudoClassStateChanged(NARROW, width > 0 && width < 720);
    }
}
