/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.shell;

import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.Capability;
import java.util.Objects;
import java.util.function.Supplier;

/** 代码注册的页面工厂；菜单文本或外部数据不能提供 Java 类名。 */
public record AdminRoute(String id, String title, String icon, String group,
                         Capability permission, boolean retainWhenHidden, Supplier<AdminPage> factory) {
    public AdminRoute {
        Objects.requireNonNull(id, "id");
        if (!id.matches("[a-z][a-z0-9-]*")) throw new IllegalArgumentException("无效路由：" + id);
        title = Objects.requireNonNull(title, "title").strip();
        if (title.isEmpty()) throw new IllegalArgumentException("页面名称不得留空");
        icon = Objects.requireNonNull(icon, "icon");
        group = Objects.requireNonNull(group, "group").strip();
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(factory, "factory");
    }

    public AdminRoute(String id, String title, String icon, String group,
                      Capability permission, Supplier<AdminPage> factory) {
        this(id, title, icon, group, permission, true, factory);
    }

    public boolean permitted(AccessSession session) { return session.allows(permission); }
}
