/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

/**
 * 包含用于调整一些控件视图的额外样式类名称
 * 支持扭矩的原因是允许
 * 用户写入更少的 CSS 代码.
 */
public final class Tweaks {

    private Tweaks() {
        // 默认构造方法
    }

    /**
     * 删除或隐藏下放箭头按钮.
     */
    public static final String NO_ARROW = "no-arrow";

    /**
     * 删除外部控制边框.
     */
    public static final String EDGE_TO_EDGE = "edge-to-edge";

    /**
     * 删除控制头.
     */
    public static final String NO_HEADER = "no-header";

    /**
     * Alignment.
     */
    public static final String ALIGN_LEFT = "align-left";
    public static final String ALIGN_CENTER = "align-center";
    public static final String ALIGN_RIGHT = "align-right";

    /**
     * 如果有的话, 强制控制使用替代图标.
     */
    public static final String ALT_ICON = "alt-icon";
}
