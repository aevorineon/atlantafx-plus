/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.access;

import java.util.Objects;
import java.util.regex.Pattern;

/** 可在路由和应用用例之间共享的权限标识，如 {@code orders.write}。 */
public record Capability(String id) {
    private static final Pattern ID = Pattern.compile("[a-z][a-z0-9]*(?:[._-][a-z0-9]+)*");

    public Capability {
        Objects.requireNonNull(id, "权限标识不能为空");
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("权限标识须以小写字母开头，且仅允许字母、数字、点、下划线和连字符: " + id);
        }
    }
}
