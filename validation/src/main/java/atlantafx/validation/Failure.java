/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 系包含一项或多项违规行为的不成功验证结果。
 *
 * <p>一个失败可以代表单一的验证结果({@link Single})或集合
 * (b) 审定结果({@link Composite})。
 */
public sealed interface Failure extends Result permits Failure.Single, Failure.Composite {

    /** 空白失败的结果是名称为空而无属性。 */
    Single<?> EMPTY = new Single<>(Descriptor.EMPTY, null, List.of());

    /**
     * Joins all non-null violation messages ({@link Violation#message()}) into a single string
     * 以换行符分隔。
     */
    Function<Failure, String> ALL_VIOLATIONS = failure -> failure.violations().stream()
        .map(Violation::message)
        .filter(Objects::nonNull)
        .collect(Collectors.joining("\n"));

    /**
     * 退回这一失败中包含的所有违规行为。
     *
     * @return 违反情况清单
     */
    List<Violation> violations();

    @Override
    default boolean valid() {
        return false;
    }

    /**
     * 提取第一个非 null {@link Violation#message()},或返回空字符串
     * 如果没有违反规定或有效消息。
     */
    default String message() {
        return violations().stream()
            .map(Violation::message)
            .filter(Objects::nonNull)
            .findFirst()
            .orElse("");
    }

    /**
     * 代表验证失败。
     *
     * @param <T>            被验证的值类型
     * @param descriptor     描述符,表示产生这一结果的规则或规则集
     * @param attemptedValue 验证失败的值
     * @param violations     与失败有关的侵权行为清单
     */
    record Single<T extends @Nullable Object>(Descriptor descriptor,
                                              @Nullable T attemptedValue,
                                              List<Violation> violations) implements Failure {
    }

    /**
     * 代表一组验证失败.
     *
     * @param descriptor 描述符,表示产生验证结果的规则或规则集
     * @param failures   该组中个人失败列表
     */
    record Composite(Descriptor descriptor, List<Failure> failures) implements Failure {

        @Override
        public List<Violation> violations() {
            return failures.stream()
                .flatMap(f -> f.violations().stream())
                .toList();
        }

        /**
         * 检查此复合失败是否包含任何儿童失败。
         */
        public boolean isEmpty() {
            return failures.isEmpty();
        }

        /**
         * 在指定的索引中返回单个失败。
         *
         * @param <T>   尝试值的预期类型
         * @param index 无法获取的索引,或者如果找不到空选项
         */
        @SuppressWarnings("unchecked")
        public <T extends @Nullable Object> Optional<Single<T>> get(int index) {
            return (index >= 0 && index < failures.size() && failures.get(index) instanceof Single<?> single)
                ? Optional.of((Single<T>) single)
                : Optional.empty();
        }

        /**
         * 查找符合指定描述符名称的单一失败。
         *
         * @param <T>  尝试值的预期类型
         * @param name 要查找的描述符名称
         */
        @SuppressWarnings("unchecked")
        public <T extends @Nullable Object> Optional<Single<T>> get(String name) {
            return failures.stream()
                .filter(f -> f instanceof Single<?> && Objects.equals(f.name(), name))
                .map(f -> (Single<T>) f)
                .findFirst();
        }
    }
}