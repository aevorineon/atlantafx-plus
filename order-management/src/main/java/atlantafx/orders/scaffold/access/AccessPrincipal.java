/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.access;

import java.util.Objects;
import java.util.Set;

/** 已由本地演示或实际身份系统解析的身份快照；不含口令、令牌或凭据。 */
public record AccessPrincipal(String id, String displayName, Set<AccessRole> roles) {
    public AccessPrincipal {
        id = AccessRole.requiredText(id, "身份标识");
        displayName = AccessRole.requiredText(displayName, "显示名称");
        roles = Set.copyOf(roles);
    }

    public boolean allows(Capability capability) {
        Objects.requireNonNull(capability, "权限不能为空");
        return roles.stream().anyMatch(role -> role.capabilities().contains(capability));
    }
}
