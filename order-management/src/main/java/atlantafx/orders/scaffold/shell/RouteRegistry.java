/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.shell;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/** 业务模块只向此注册表贡献路由；启动后由外壳取快照，保持菜单和权限一致。 */
public final class RouteRegistry {
    private final Map<String, AdminRoute> routes = new LinkedHashMap<>();

    public RouteRegistry register(AdminRoute route) {
        Objects.requireNonNull(route, "route");
        if (routes.putIfAbsent(route.id(), route) != null)
            throw new IllegalArgumentException("重复路由：" + route.id());
        return this;
    }

    public RouteRegistry include(Consumer<RouteRegistry> module) {
        Objects.requireNonNull(module, "module").accept(this);
        return this;
    }

    public Optional<AdminRoute> find(String id) { return Optional.ofNullable(routes.get(id)); }

    public List<AdminRoute> routes() { return List.copyOf(routes.values()); }
}
