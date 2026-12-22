/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * 围绕 {@link Supplier} 的包件,可延后并缓存一次计算。
 *
 * <p> 包裹值在第一次呼叫时计算至{@link #get()}和
 * reused on every subsequent call.
 *
 * <p>如果供应商生产{@code null},结果不可区分
 * 从“尚未计算”开始——{@link #empty()}将不断返回{@code true},
 * 并且{@link #get()}将在每次通话中再次援引供应商。
 *
 * <p> 以身份比较各种因素。不要覆盖{@code hashCode()}。
 * 或{@code equals()},因为两种情形是包装相当的供应商
 * 不一定可以互换,特别是在初始化之前。
 */
public class Lazy<T> implements Supplier<T> {

    protected final Supplier<T> supplier;
    protected @Nullable T value = null;

    public Lazy(Supplier<T> supplier) {
        this.supplier = Objects.requireNonNull(supplier, "supplier");
    }

    /**
     * 返回被包值,在第一次访问时通过供应商计算.
     *
     * @return 价值(可能为新计算)
     */
    @Override
    public T get() {
        if (value == null) {
            value = supplier.get();
        }
        return value;
    }

    /**
     * 检查是否没有包裹值。
     *
     * <p>Returns {@code true} both when {@link #get()} has never been called
     * 当供应商返回{@code null}时,这两种情况不能
     * 分别.
     *
     * @return {@code true} if there is currently no cached value, {@code false} otherwise
     */
    public boolean empty() {
        return value == null;
    }

    /**
     * 返回当前缓存值的字符串表达式,
     * 而不触发初始化.
     *
     * @return {@code "null"} if the value is currently absent (see {@link #empty()}),
     *         以其他方式计算缓存值的 {@code String.valueOf}
     */
    @Override
    public String toString() {
        return String.valueOf(value);
    }
}