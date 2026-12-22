/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Utility class providing helper methods for null-safety handling and bridging gaps
 * 在静态无效性分析工具中.
 */
public final class NullSafety {

    private NullSafety() {
        // 工具类
    }

    /**
     * 接受 {@code @Nullable T} 并返回平原 {@code T},压制
     * 无效警告而不进行任何运行的安全检查。
     *
     * <p>See <a href="https://github.com/jspecify/jspecify/issues/300">jspecify/issues/300</a>.
     *
     * @param <T> 对象的类型
     * @param t   the potentially null value
     * @return the same value, unsafely asserted as non-null to the compiler
     */
    @SuppressWarnings("ALL")
    public static <T extends @Nullable Object> T permitNullUnsafe(@Nullable T t) {
        return t;
    }

    /**
     * 允许在实际操作时将 {@code @NonNull} 字段初始化为 {@code null}
     * 初始化发生在生命周期后期(e.g.),在依赖性注射期间
     * 或设置方法)。
     *
     * @param <T> the expected non-null type
     * @return {@code null} cast to a non-null type to satisfy static analysis
     */
    @SuppressWarnings("ALL")
    public static <T> @NonNull T lateNonNull() {
        return (T) permitNullUnsafe(null);
    }

    /**
     * 确认指定对象的引用不是{@code null}.
     *
     * @param <T> 引用类型
     * @param t   检查无效对象的引用
     * @throws NullPointerException 如果{@code t}为{@code null}
     * @see #assertNonNull(Object, String)
     */
    public static <T> void assertNonNull(@Nullable T t) {
        assertNonNull(t, null);
    }

    /**
     * 确定指定对象的引用不是{@code null},投掷
     * a {@link NullPointerException}如果是的话。
     *
     * <p>This is used to bypass overly aggressive IDE warnings for non-null values
     * where an explicit runtime null-check is still required.
     *
     * @param <T>      引用类型
     * @param t        检查无效对象的引用
     * @param property 用于构建的可选属性或参数名称
     *                 除外信息 (e.g., {@code "username cannot be null!"})
     * @throws NullPointerException 如果{@code t}为{@code null}
     */
    public static <T> void assertNonNull(@Nullable T t, @Nullable String property) {
        if (t == null) {
            String name = (property != null) ? property : "Object";
            throw new NullPointerException(name + " cannot be null!");
        }
    }
}
