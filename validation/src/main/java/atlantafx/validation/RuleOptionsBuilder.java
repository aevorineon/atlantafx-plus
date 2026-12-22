/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import javafx.beans.value.ObservableValue;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.function.Predicate;

/**
 * 用于定义验证规则的可选配置的中枢构建器接口。
 *
 * @param <T> 正在验证的值类型
 */
public sealed interface RuleOptionsBuilder<T extends @Nullable Object>
    extends Validator<T>, RuleCallback<RuleOptionsBuilder<T>, Failure.Single<T>>
    permits Rule, RuleCheckBuilder {

    /**
     * 配置规则,以便在源属性发生变化时立即重新确认。
     */
    RuleOptionsBuilder<T> immediate();

    /**
     * 设定规则内检查的级联行为。
     *
     * @param cascade 级联行为
     */
    RuleOptionsBuilder<T> cascade(Cascade cascade);

    /**
     * 指定在此规则之后应当重新生效的其他规则。
     *
     * @param rules 儿童规则
     */
    RuleOptionsBuilder<T> childRules(Validator<?>... rules);

    /**
     * 添加一个评价此规则必须满足的先决条件。
     *
     * @param condition 先决条件
     */
    RuleOptionsBuilder<T> given(Condition<T> condition);

    /**
     * 与此规则相关联的自定义密钥值属性.
     *
     * <p> 属性随验证结果一并携带并被曝光
     * 至 {@link RuleCallback} 处理器 ([ e.g. {@code onSuccess}, {@code onFailure})
     * 通过传递给他们的元数据对象。它们不影响验证
     * 逻辑并可用于诊断、记录、与外部的相关性
     * 或任何其他贯穿各领域的关切。
     *
     * @param key   属性密钥
     * @param value 属性值
     */
    RuleOptionsBuilder<T> attribute(String key, @Nullable Object value);

    /**
     * 关联的多自定义密钥-值属性同时使用此规则.
     *
     * <p> 等于为每个条目拨打{@link #attribute(String, Object)}
     * 在给定的地图中。
     *
     * @param attributes 属性图
     */
    default RuleOptionsBuilder<T> attributes(Map<String, Object> attributes) {
        attributes.forEach(this::attribute);
        return this;
    }

    /**
     * 添加一个评价此规则必须满足的先决条件。
     *
     * @param condition 先决条件
     */
    default RuleOptionsBuilder<T> given(Predicate<? super @Nullable T> condition) {
        return given(new Condition<>(condition));
    }

    /**
     * Adds a precondition that must NOT be met for this rule to be evaluated.
     *
     * @param condition 否定的先决条件
     */
    default RuleOptionsBuilder<T> givenNot(Predicate<? super @Nullable T> condition) {
        return given(new Condition<>(condition, true));
    }

    /**
     * 添加对另一个可观察到值的依赖。该规则将仅被评价
     * 如果满足了其他值的条件。
     *
     * @param obs       外部可观测值
     * @param condition 测试外部值的条件
     * @param <D>       外部值的类型
     */
    <D> RuleOptionsBuilder<T> given(ObservableValue<@Nullable D> obs,
                                    Predicate<? super @Nullable D> condition);

    /**
     * 添加对另一个可观察到值的依赖。该规则将仅被评价
     * if the condition on the other value is NOT met.
     *
     * @param obs       外部可观测值
     * @param condition 测试外部值的否定条件
     * @param <D>       外部值的类型
     */
    default <D> RuleOptionsBuilder<T> givenNot(ObservableValue<@Nullable D> obs,
                                               Predicate<? super @Nullable D> condition) {
        return given(obs, condition.negate());
    }
}