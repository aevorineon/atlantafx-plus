/* SPDX-License-Identifier: MIT */

package atlantafx.decorations;

import javafx.scene.Node;
import javafx.scene.layout.HeaderBar;

/**
 * Represents the alignment of the {@link HeaderButtonGroup} in the {@link HeaderBar}.
 */
@SuppressWarnings("deprecation") // 预览功能
public enum Alignment {

    /**
     * 校正以操作系统为基础.
     * 左为 macOS ,而右为 (相去相去相去相去也.
     */
    AUTO,

    /**
     * 使用 {@link HeaderBar#setLeft(Node)} 方法对左边的按钮组进行对齐。
     */
    LEADING,

    /**
     * 使用 {@link HeaderBar#setRight(Node)} 方法对右边的按钮组进行对齐。
     */
    TRAILING
}