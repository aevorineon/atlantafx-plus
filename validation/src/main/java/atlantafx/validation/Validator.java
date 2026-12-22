/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.util.Subscription;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 定义一个接口来触发验证并观察其结果。
 *
 * @param <T> 需要验证的值类型
 */
public sealed interface Validator<T extends @Nullable Object> permits
    RuleCheckBuilder, RuleOptionsBuilder, Rule {

    String SUPPRESS_INIT_CHECK_PROPERTY = "atlantafx.validation.suppressInitCheck";

    /**
     * 返回可观察到的验证结果。
     */
    ReadOnlyObjectProperty<Result> resultProperty();

    /**
     * 触发手动再验证.
     */
    Result revalidate();

    /**
     * 返回验证结果。
     */
    default Result result() {
        return resultProperty().get();
    }

    /**
     * 当验证时创建可观测布尔绑定值为 {@code true}
     * 结果有效。
     */
    default ObservableValue<Boolean> observeValid() {
        return Bindings.createBooleanBinding(() -> result().valid(), resultProperty());
    }

    /**
     * 当验证时创建可观测布尔绑定值为 {@code true}
     * 结果无效。
     */
    default ObservableValue<Boolean> observeInvalid() {
        return Bindings.createBooleanBinding(() -> result().invalid(), resultProperty());
    }

    /**
     * 当验证结果改变时, 注册要执行的回调。
     *
     * @param consumer 执行结果变化的动作
     * @return 可用于取消订阅的订阅
     */
    default Subscription subscribe(Consumer<Result> consumer) {
        return resultProperty().subscribe(consumer);
    }

    /**
     * 将这个验证器倒置为混凝土 {@link Rule}.
     *
     * @return 规则实例
     */
    default Rule<T> asRule() {
        return switch (this) {
            case Rule<T> r -> r;
        };
    }
}
