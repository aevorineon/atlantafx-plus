/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * 应适合的默认{@link MaskChar}执行
 * 除了繁多的自定义逻辑之外,其他任何东西都是如此.
 */
public final class SimpleMaskChar implements MaskChar {

    private final Predicate<Character> matchExpr;
    private final UnaryOperator<Character> transform;
    private final char placeholder;
    private final boolean fixed;

    /**
     * Creates a SimpleMaskChar.
     *
     * @param matchExpr 用于判断哪些字符应被遮蔽的匹配谓词。
     * @see #SimpleMaskChar(Predicate, UnaryOperator, char, boolean)
     */
    public SimpleMaskChar(Predicate<Character> matchExpr) {
        this(matchExpr, UnaryOperator.identity(), UNDERSCORE, false);
    }

    /**
     * Creates a SimpleMaskChar.
     *
     * @param matchExpr 用于判断哪些字符应被遮蔽的匹配谓词。
     * @param transform 用于输入字符的转换函数。
     * @see #SimpleMaskChar(Predicate, UnaryOperator, char, boolean)
     */
    public SimpleMaskChar(Predicate<Character> matchExpr,
                          UnaryOperator<Character> transform) {
        this(matchExpr, transform, UNDERSCORE, false);
    }

    /**
     * Creates a SimpleMaskChar.
     *
     * @param matchExpr   用于判断哪些字符应被遮蔽的匹配谓词。
     * @param transform   用于输入字符的转换函数。
     * @param placeholder 用于蒙面的占位符字符.
     * @see #SimpleMaskChar(Predicate, UnaryOperator, char, boolean)
     */
    public SimpleMaskChar(Predicate<Character> matchExpr,
                          UnaryOperator<Character> transform,
                          char placeholder) {
        this(matchExpr, transform, placeholder, false);
    }

    /**
     * Creates a SimpleMaskChar.
     *
     * @param matchExpr   用于判断哪些字符应被遮蔽的匹配谓词。
     * @param transform   用于输入字符的转换函数。
     *                    默认情况下不应用变换。
     * @param placeholder 用于蒙面的占位符字符.
     *                    默认替换为下划线字符。
     * @param fixed       Boolean value indicating if the character is fixed or not.
     *                    默认为 false.
     */
    public SimpleMaskChar(Predicate<Character> matchExpr,
                          UnaryOperator<Character> transform,
                          char placeholder,
                          boolean fixed) {
        this.matchExpr = Objects.requireNonNull(matchExpr);
        this.transform = Objects.requireNonNull(transform);
        this.placeholder = placeholder;
        this.fixed = fixed;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isAllowed(final char ch) {
        return matchExpr.test(ch);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public char transform(final char ch) {
        return transform.apply(ch);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public char getPlaceholder() {
        return placeholder;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isFixed() {
        return fixed;
    }

    /**
     * 创建固定字符的效用方法 - 即用来代表的字符.
     * 输入口罩的固定部分(前缀或后缀)。
     */
    public static SimpleMaskChar fixed(char ch) {
        return new SimpleMaskChar(c -> c == ch, UnaryOperator.identity(), ch, true);
    }
}
