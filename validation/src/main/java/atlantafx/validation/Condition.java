/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * 表示一个带有可选布尔否定的前提。
 *
 * <p>Note: Two {@code Condition} instances are considered equal if their underlying
 * 上游为等分,而不论其{@code negated}旗国.
 *
 * @param <T>       要测试的值类型
 * @param predicate 要评价的上游
 * @param negated   是否颠倒评价结果
 */
public record Condition<T extends @Nullable Object>(Predicate<? super @Nullable T> predicate,
                                                    boolean negated) {

    /**
     * 构造有默认(非阴性)行为的 {@code Condition}。
     *
     * @param predicate 要评价的上游
     */
    public Condition(Predicate<? super @Nullable T> predicate) {
        this(predicate, false);
    }

    /**
     * 以给定值来评价此条件。
     *
     * @param value 测试的值
     * @return {@code true}如果评价成功,同时考虑到否定
     */
    public boolean test(T value) {
        boolean result = predicate.test(value);
        return negated != result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Condition<?> that)) {
            return false;
        }
        return Objects.equals(predicate, that.predicate);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(predicate);
    }
}