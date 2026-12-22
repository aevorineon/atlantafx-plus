/* SPDX-License-Identifier: MIT */

package io.github.aevorineon.atlantafxplus.controls;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 可复用的类型安全配置；调用各控件已有的 JavaFX setter，
 * 不增加字符串属性名或替换实现。配置 UI 对象时遵守 JavaFX 线程规则。
 */
public final class PlusConfig<T> {
    private final Consumer<T> configure;

    private PlusConfig(Consumer<T> configure) {
        this.configure = configure;
    }

    public static <T> PlusConfig<T> of(Class<T> type) {
        Objects.requireNonNull(type, "type");
        return new PlusConfig<>(type::cast);
    }

    /** 依定义顺序追加配置。原配置保持不变，可分别派生多个变体。 */
    public PlusConfig<T> then(Consumer<? super T> action) {
        return new PlusConfig<>(configure.andThen(Objects.requireNonNull(action, "action")));
    }

    /** 通过有类型的 setter 赋值，保留正常的 setter 校验、绑定与事件语义。 */
    public <V> PlusConfig<T> set(BiConsumer<? super T, ? super V> setter, V value) {
        Objects.requireNonNull(setter, "setter");
        return then(target -> setter.accept(target, value));
    }

    /** 在应用配置后返回同一个对象，保留具体子类类型。 */
    public <S extends T> S applyTo(S target) {
        configure.accept(Objects.requireNonNull(target, "target"));
        return target;
    }

    public <S extends T> S create(Supplier<? extends S> factory) {
        return applyTo(Objects.requireNonNull(factory, "factory").get());
    }
}
