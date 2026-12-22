/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import org.jspecify.annotations.Nullable;

import java.text.MessageFormat;
import java.util.function.Supplier;

/**
 * 提供描述验证失败的信件。
 *
 * @param <T> 正在验证的值类型
 */
@FunctionalInterface
public interface MessageProvider<T extends @Nullable Object> {

    /**
     * 返回描述给定值和描述符的验证失败的信件。
     *
     * @param value      试图验证失败的值
     * @param descriptor 描述符,表示产生验证结果的规则或规则集
     */
    String apply(T value, Descriptor descriptor);

    /**
     * 使用 {@link MessageFormat} 格式化图案,将 {@code val} 放在 {0},
     * {@code name} at {1}, and additional arguments from {@code args} starting at {2}.
     *
     * @param pattern {@link MessageFormat}图案
     * @param val     尝试值
     * @param name    规则/财产名称
     * @param args    附加参数的可选懒惰供应商
     * @return 格式化信件
     */
    static <T extends @Nullable Object> String formatMessage(String pattern,
                                                             @Nullable T val,
                                                             String name,
                                                             @Nullable Supplier<Object[]> args) {
        Object[] extraArgs = args != null ? args.get() : null;
        if (extraArgs == null || extraArgs.length == 0) {
            return MessageFormat.format(pattern, String.valueOf(val), name);
        }

        Object[] messageArgs = new Object[2 + extraArgs.length];
        messageArgs[0] = String.valueOf(val);
        messageArgs[1] = name;
        System.arraycopy(extraArgs, 0, messageArgs, 2, extraArgs.length);
        return MessageFormat.format(pattern, messageArgs);
    }
}
