/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import java.util.List;
import java.util.function.Supplier;

/**
 * A lazy arguments holder for parameterized message formatting.
 *
 * <p>Acts as an argument adapter, allowing static values, dynamic suppliers, or a mixture of both
 * to be passed for message formatting. Any elements implementing {@link Supplier} are executed
 * dynamically (at validation time), while static elements are evaluated as-is (at instantiation time).
 *
 * <p><b>Usage Examples:</b>
 *
 * <pre>{@code
 * // Static arguments
 * rule.failMessageFormat("Range must be between {2} and {3}", Args.of(50, 100));
 *
 * // Dynamic arguments
 * rule.failMessageFormat("Range must be between {2} and {3}", Args.of(min::get, max::get));
 *
 * // Mixed
 * rule.failMessageFormat("Value must be > {2} at {3}", Args.of(10, Args.cast(context::get)));
 * }</pre>
 *
 * @param args the raw array of arguments, which may contain static objects or {@link Supplier} instances
 */
public record Args(List<Object> args) implements Supplier<Object[]> {

    public Args {
        args = List.copyOf(args);
    }

    /**
     * 为指定的参数数组构造 {@code Args}。
     *
     * @param args 参数的原始数组
     */
    public Args(Object... args) {
        this(List.of(args));
    }

    /**
     * 将所有参数收集到目标对象阵列中。
     *
     * @return 包含所有评价参数的新 {@code Object[]} 阵列
     */
    @Override
    public Object[] get() {
        var result = new Object[args.size()];
        for (int i = 0; i < args.size(); i++) {
            if (args.get(i) instanceof Supplier<?> supplier) {
                result[i] = supplier.get();
            } else {
                result[i] = args.get(i);
            }
        }
        return result;
    }

    /**
     * 创建静态或混合参数值的 {@code Args} 实例。
     *
     * @param args 静态论点或供应商
     */
    public static Args of(Object... args) {
        return new Args(args);
    }

    /**
     * 为动态参数值创建 {@code Args} 实例。
     *
     * @param suppliers 供应商在信息格式化时进行评估
     */
    public static Args of(Supplier<?>... suppliers) {
        return new Args((Object[]) suppliers);
    }

    /**
     * 混合静态值时用于包接单 {@link Supplier} 的类型帮助方法
     * and lambdas in the {@link #of(Object...)} overload.
     *
     * @param supplier 供应商实例通过
     * @return 同一供应商实例,并推断出目标类型
     */
    public static <T> Supplier<T> cast(Supplier<T> supplier) {
        return supplier;
    }
}
