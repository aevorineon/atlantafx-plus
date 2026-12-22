/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.access;

import java.util.Objects;
import java.util.Set;

/** 不可变的角色快照。仅包含显式赋予的权限，不支持通配符隐式放行。 */
public record AccessRole(String id, String label, Set<Capability> capabilities) {
    public AccessRole {
        id = requiredText(id, "角色标识");
        label = requiredText(label, "角色名称");
        capabilities = Set.copyOf(capabilities);
    }

    static String requiredText(String value, String field) {
        Objects.requireNonNull(value, field + "不能为空");
        if (value.isBlank()) throw new IllegalArgumentException(field + "不能为空白");
        return value;
    }
}
