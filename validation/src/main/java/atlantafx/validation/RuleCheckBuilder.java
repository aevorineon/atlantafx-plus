/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import org.jspecify.annotations.Nullable;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * 用于定义验证规则强制检查的中继构建器接口.
 *
 * @param <T> 正在验证的值类型。
 */
public sealed interface RuleCheckBuilder<T extends @Nullable Object>
    extends RuleOptionsBuilder<T>, Validator<T>
    permits Rule {

    /**
     * 添加该值必须满足的上游值。
     *
     * @param predicate 验证逻辑
     */
    RuleCheckBuilder<T> must(Predicate<? super @Nullable T> predicate);

    /**
     * 设置一个条件,对单一规则检查进行评价必须满足。
     *
     * @param condition 执行的前提
     */
    RuleCheckBuilder<T> when(Predicate<? super @Nullable T> condition);

    /**
     * 设置一个条件,防止单项规则检查被评价.
     *
     * @param condition 当{@code true}时跳过评价的上游
     */
    default RuleCheckBuilder<T> unless(Predicate<? super @Nullable T> condition) {
        return when(condition.negate());
    }

    /**
     * 设置违反守则。
     *
     * @param code 违反守则
     */
    RuleCheckBuilder<T> failCode(int code);

    /**
     * 设置一个违反消息提供者。
     *
     * @param provider 违反消息转换器
     * @param args     可选参数供应商
     */
    RuleCheckBuilder<T> failMessage(@Nullable MessageProvider<T> provider,
                                    @Nullable Supplier<Object[]> args);

    /**
     * 设置一个违反消息提供者。
     *
     * @param provider 违反消息转换器
     */
    default RuleCheckBuilder<T> failMessage(@Nullable MessageProvider<T> provider) {
        return failMessage(provider, null);
    }

    /**
     * 设置一个简单违反消息。
     *
     * @param message 违反消息
     */
    default RuleCheckBuilder<T> failMessage(String message) {
        return failMessage((_, _) -> message);
    }

    /**
     * 设置带有位置占位符的已格式化的侵权消息 {0} – 尝试值
     * 和 QQcode {1}— 规则名。
     *
     * @param message 违反消息模式
     */
    default RuleCheckBuilder<T> failMessageFormat(String message) {
        return failMessage((val, d) ->
            MessageFormat.format(message, String.valueOf(val), d.name())
        );
    }

    /**
     * 设置一个带有位置占位符的已格式化的违规消息 {0}} - 尝试值,
     * QQcode {1}— 规则名, 和从 {2} {2} 开始的额外参数。
     *
     * @param message 消息模式
     * @param args    提供从索引 {@code {2}} 开始的附加格式化参数的可选供应器
     */
    default RuleCheckBuilder<T> failMessageFormat(String message, @Nullable Supplier<Object[]> args) {
        return failMessage((v, d) -> MessageProvider.formatMessage(message, v, d.name(), args), args);
    }

    /**
     * 设置一个从给定的 {@link ResourceBundle} 密钥获取的纯违反消息。
     *
     * @param bundle 包含消息的资源捆绑
     * @param key    资源包中的消息键
     */
    default RuleCheckBuilder<T> failMessageKey(ResourceBundle bundle, String key) {
        return failMessage((_, _) -> bundle.getString(key));
    }

    /**
     * Sets a plain violation message fetched lazily from a {@link ResourceBundle} supplier by key.
     *
     * @param bundleSupplier 资源捆绑的供应商
     * @param key            资源包中的消息键
     */
    default RuleCheckBuilder<T> failMessageKey(Supplier<ResourceBundle> bundleSupplier, String key) {
        return failMessage((_, _) -> bundleSupplier.get().getString(key));
    }

    /**
     * 设置一个从资源捆绑中取取的用 {@link Locale#getDefault()} 命名的纯违反消息。
     *
     * @param bundleName 资源包的基础名称
     * @param key        资源包中的消息键
     */
    default RuleCheckBuilder<T> failMessageKey(String bundleName, String key) {
        return failMessageKey(() -> ResourceBundle.getBundle(bundleName, Locale.getDefault()), key);
    }

    /**
     * 设置一个从资源包中获取的按名称和明确区域排列的纯违规消息。
     *
     * @param bundleName 资源包的基础名称
     * @param key        资源包中的消息键
     * @param locale     装入资源捆绑的地盘
     */
    default RuleCheckBuilder<T> failMessageKey(String bundleName, String key, Locale locale) {
        return failMessageKey(() -> ResourceBundle.getBundle(bundleName, locale), key);
    }

    /**
     * 使用本地端供应商设置从资源包中获取的纯侵权消息。
     *
     * @param bundleName 资源包的基础名称
     * @param key        资源包中的消息键
     * @param locale     解决当前地块的供应商
     */
    default RuleCheckBuilder<T> failMessageKey(String bundleName, String key, Supplier<Locale> locale) {
        return failMessageKey(() -> ResourceBundle.getBundle(bundleName, locale.get()), key);
    }

    /**
     * Sets a formatted violation message fetched from the given {@link ResourceBundle} by key
     * 带有位置占位符的 QQ码 {0} —— 尝试值 和 QQ码 {1} —— 规则名。
     *
     * @param bundle 包含消息模式的资源捆绑
     * @param key    资源包中的消息键
     */
    default RuleCheckBuilder<T> failMessageFormatKey(ResourceBundle bundle, String key) {
        return failMessageFormatKey(() -> bundle, key);
    }

    /**
     * Sets a formatted violation message fetched from the given {@link ResourceBundle} by key
     * 位置占位符 {0}} ─ 尝试值 {1}} ─ 规则名,
     * 和在 QQCode {2} 开始的额外参数。
     *
     * @param bundle 包含消息模式的资源捆绑
     * @param key    资源包中的消息键
     * @param args   提供从索引 {@code {2}} 开始的附加格式化参数的可选供应器
     */
    default RuleCheckBuilder<T> failMessageFormatKey(ResourceBundle bundle, String key,
                                                     @Nullable Supplier<Object[]> args) {
        return failMessageFormatKey(() -> bundle, key, args);
    }

    /**
     * Sets a formatted violation message fetched lazily from a {@link ResourceBundle} supplier by key
     * 带有位置占位符的 QQ码 {0} —— 尝试值 和 QQ码 {1} —— 规则名。
     *
     * @param bundleSupplier 资源捆绑的供应商
     * @param key            资源包中的消息键
     */
    default RuleCheckBuilder<T> failMessageFormatKey(Supplier<ResourceBundle> bundleSupplier, String key) {
        return failMessageFormatKey(bundleSupplier, key, null);
    }

    /**
     * Sets a formatted violation message fetched lazily from a {@link ResourceBundle} supplier by key
     * 位置占位符 {0}} ─ 尝试值 {1}} ─ 规则名,
     * 和在 QQCode {2} 开始的额外参数。
     *
     * @param bundleSupplier 资源捆绑的供应商
     * @param key            资源包中的消息键
     * @param args           提供从索引 {@code {2}} 开始的附加格式化参数的可选供应器
     */
    default RuleCheckBuilder<T> failMessageFormatKey(Supplier<ResourceBundle> bundleSupplier, String key,
                                                     @Nullable Supplier<Object[]> args) {
        return failMessage((v, d) -> {
            String pattern = bundleSupplier.get().getString(key);
            return MessageProvider.formatMessage(pattern, v, d.name(), args);
        }, args);
    }

    /**
     * Sets a formatted violation message fetched from a resource bundle by name using {@link Locale#getDefault()}
     * 带有位置占位符的 QQ码 {0} —— 尝试值 和 QQ码 {1} —— 规则名。
     *
     * @param bundleName 资源包的基础名称
     * @param key        资源包中的消息键
     */
    default RuleCheckBuilder<T> failMessageFormatKey(String bundleName, String key) {
        return failMessageFormatKey(() -> ResourceBundle.getBundle(bundleName, Locale.getDefault()), key);
    }

    /**
     * Sets a formatted violation message fetched from a resource bundle by name using {@link Locale#getDefault()}
     * 位置占位符 {0}} ─ 尝试值 {1}} ─ 规则名,
     * 和在 QQCode {2} 开始的额外参数。
     *
     * @param bundleName 资源包的基础名称
     * @param key        资源包中的消息键
     * @param args       提供从索引 {@code {2}} 开始的附加格式化参数的可选供应器
     */
    default RuleCheckBuilder<T> failMessageFormatKey(String bundleName, String key, @Nullable Supplier<Object[]> args) {
        return failMessageFormatKey(() -> ResourceBundle.getBundle(bundleName, Locale.getDefault()), key, args);
    }

    /**
     * 设置一个格式化的侵权消息, 由资源捆绑中按名称和明确的地块获取
     * 位置占位符 {0}} ─ 尝试值 {1}} ─ 规则名,
     * 和在 QQCode {2} 开始的额外参数。
     *
     * @param bundleName 资源包的基础名称
     * @param key        资源包中的消息键
     * @param locale     用于装入资源捆绑的地块
     * @param args       提供从索引 {@code {2}} 开始的附加格式化参数的可选供应器
     */
    default RuleCheckBuilder<T> failMessageFormatKey(String bundleName, String key, Locale locale,
                                                     @Nullable Supplier<Object[]> args) {
        return failMessageFormatKey(() -> ResourceBundle.getBundle(bundleName, locale), key, args);
    }

    /**
     * 使用 locate 供应商从资源捆绑中获取格式化的违规消息
     * 位置占位符 {0}} ─ 尝试值 {1}} ─ 规则名,
     * 和在 QQCode {2} 开始的额外参数。
     *
     * @param bundleName 资源包的基础名称
     * @param key        资源包中的消息键
     * @param locale     解决当前地块的供应商
     * @param args       提供从索引 {@code {2}} 开始的附加格式化参数的可选供应器
     */
    default RuleCheckBuilder<T> failMessageFormatKey(String bundleName, String key, Supplier<Locale> locale,
                                                     @Nullable Supplier<Object[]> args) {
        return failMessageFormatKey(() -> ResourceBundle.getBundle(bundleName, locale.get()), key, args);
    }
    //endregion
}