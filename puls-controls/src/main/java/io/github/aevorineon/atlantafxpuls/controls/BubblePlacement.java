/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import javafx.geometry.Side;

/** 气泡相对锚点的优先位置；位置不足时可向对边翻转。 */
public enum BubblePlacement {
    AUTO(Side.BOTTOM, .5),
    ABOVE(Side.TOP, .5),
    BELOW(Side.BOTTOM, .5),
    ABOVE_START(Side.TOP, 0),
    ABOVE_END(Side.TOP, 1),
    BELOW_START(Side.BOTTOM, 0),
    BELOW_END(Side.BOTTOM, 1),
    LEFT(Side.LEFT, .5),
    LEFT_START(Side.LEFT, 0),
    LEFT_END(Side.LEFT, 1),
    RIGHT(Side.RIGHT, .5),
    RIGHT_START(Side.RIGHT, 0),
    RIGHT_END(Side.RIGHT, 1);

    final Side side;
    final double alignment;

    BubblePlacement(Side side, double alignment) {
        this.side = side;
        this.alignment = alignment;
    }
}
