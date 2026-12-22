/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * 确定产生审定结果的规则或规则集,以及
 * 任何附带的自定义属性。
 *
 * @param name       规则或规则的名称设置此描述符属于
 * @param attributes 自定义密钥值属性
 */
public record Descriptor(String name, Map<String, @Nullable Object> attributes) {

    /**
     * 名空而无属性的描述符.
     */
    public static final Descriptor EMPTY = new Descriptor("", Map.of());

    /**
     * 创建带有给定名称和给定属性不可改变副本的描述符。
     */
    public static Descriptor of(String name, @Nullable Map<String, @Nullable Object> attributes) {
        return new Descriptor(name, attributes != null ? Map.copyOf(attributes) : Map.of());
    }
}
