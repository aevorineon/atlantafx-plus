/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import javafx.beans.value.ObservableValue;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/**
 * 系对外部{@link ObservableValue}的依赖,用于验证规则。
 *
 * @param <D>       依赖值的类型
 * @param property  此依赖轨道的可观察属性
 * @param condition the predicate that must be true for the dependency to be met
 */
public record Dependency<D>(ObservableValue<@Nullable D> property,
                            Predicate<? super @Nullable D> condition) {

    /**
     * 测试条件是否与依赖的当前值相符合。
     *
     * @return true如果条件得到满足,false否则
     */
    public boolean test() {
        return condition().test(property.getValue());
    }
}
