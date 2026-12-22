/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.util.Locale;
import java.util.Objects;
import javafx.scene.paint.Color;

/** 由色板选择稳定标签颜色，并保证覆盖背景上的文字对比度。 */
public record PulsTagPalette(Color background, Color foreground, Color border) {
    public PulsTagPalette {
        Objects.requireNonNull(background); Objects.requireNonNull(foreground); Objects.requireNonNull(border);
        if (background.getOpacity() != 1 || foreground.getOpacity() != 1
            || contrast(background, foreground) < 4.5) {
            throw new IllegalArgumentException("标签背景与文字需为不透明颜色，且对比度至少为 4.5:1");
        }
    }

    public static PulsTagPalette on(Color background, Color border) {
        return new PulsTagPalette(background, contrast(background, Color.BLACK) >= contrast(background, Color.WHITE)
            ? Color.BLACK : Color.WHITE, border);
    }

    /** 标签文字一样则配色一样；改变顺序不会改变颜色。 */
    public static PulsTagPalette automatic(String tag) {
        double[] hues = {214, 154, 38, 269, 340, 185, 13, 90};
        double hue = hues[Math.floorMod(Objects.requireNonNull(tag).hashCode(), hues.length)];
        return on(Color.hsb(hue, .22, .96), Color.hsb(hue, .49, .71));
    }

    public static double contrast(Color a, Color b) {
        double one = luminance(a), two = luminance(b);
        return (Math.max(one,two)+.05)/(Math.min(one,two)+.05);
    }

    static String css(Color c) {
        return String.format(Locale.ROOT, "rgba(%d,%d,%d,%.3f)", Math.round(c.getRed()*255),
            Math.round(c.getGreen()*255), Math.round(c.getBlue()*255), c.getOpacity());
    }

    private static double luminance(Color c) {
        return .2126 * linear(c.getRed()) + .7152 * linear(c.getGreen()) + .0722 * linear(c.getBlue());
    }

    private static double linear(double n) {
        return n <= .04045 ? n / 12.92 : Math.pow((n+.055)/1.055, 2.4);
    }
}
