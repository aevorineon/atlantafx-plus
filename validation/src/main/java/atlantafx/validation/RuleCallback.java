/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import atlantafx.validation.actions.Action;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 用于定义验证规则的可选回调的中继构建器接口。
 *
 * @param <T> 正在验证的值类型。
 */
public sealed interface RuleCallback<T, F extends Failure> permits RuleOptionsBuilder, RuleSet {

    /**
     * 设置此规则通过验证或跳过时要运行的处理器。
     *
     * @param handler 要执行的处理器
     */
    T onSuccess(Consumer<Result.Success> handler);

    /**
     * 设置在验证过程中发生例外时运行的处理器。
     *
     * @param handler 要执行的处理器
     */
    T onFailure(@Nullable Consumer<F> handler);

    /**
     * 设置一个处理器在验证完成后运行,而不论验证结果如何.
     *
     * @param handler 要执行的处理器
     */
    T onException(Consumer<Result.Abort> handler);

    /**
     * 设置一个处理器在验证完成后运行,而不论验证结果如何.
     *
     * @param handler 要执行的处理器
     */
    T doFinally(Consumer<Descriptor> handler);

    /**
     * 设置一个在验证完成后要执行的动作, 无论是成功还是失败。
     *
     * @param action 拟采取的行动
     */
    @SuppressWarnings("unchecked")
    default T onValidated(Action action) {
        this.onSuccess(r -> action.clear(r.descriptor()));
        this.onFailure(action::apply);
        return (T) this;
    }

    /**
     * 设置一个在验证成败完成时要执行的复合动作。
     *
     * @param actions 执行的综合行动
     */
    default T onValidated(Action... actions) {
        return onValidated(Action.combine(actions));
    }
}