/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.access;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** 本地、无需口令的演示角色。真实部署时移除演示选择器并接入可信身份系统。 */
public final class OrderDemoProfiles {
    private OrderDemoProfiles() {}

    public enum Profile {
        DEMO_ADMIN("demo-admin", "演示管理员",
            Arrays.stream(OrderAccess.values()).collect(Collectors.toUnmodifiableSet())),
        DEMO_OPERATOR("demo-operator", "演示业务员", Set.of(
            OrderAccess.OVERVIEW, OrderAccess.PRODUCTS_READ, OrderAccess.PRODUCTS_WRITE,
            OrderAccess.ORDERS_READ, OrderAccess.ORDERS_WRITE,
            OrderAccess.OPERATIONS_READ, OrderAccess.OPERATIONS_WRITE,
            OrderAccess.REPORTS_READ, OrderAccess.ANALYSIS_READ,
            OrderAccess.SETTINGS_READ, OrderAccess.SETTINGS_WRITE,
            OrderAccess.SUPPLIERS_READ, OrderAccess.SUPPLIERS_WRITE)),
        DEMO_VIEWER("demo-viewer", "演示只读员", Set.of(
            OrderAccess.OVERVIEW, OrderAccess.PRODUCTS_READ, OrderAccess.ORDERS_READ,
            OrderAccess.REPORTS_READ, OrderAccess.ANALYSIS_READ,
            OrderAccess.SETTINGS_READ, OrderAccess.SUPPLIERS_READ));

        private final AccessPrincipal principal;

        Profile(String id, String label, Set<OrderAccess> access) {
            var grants = access.stream().map(OrderAccess::capability).collect(Collectors.toUnmodifiableSet());
            principal = new AccessPrincipal(id, label, Set.of(new AccessRole(id, label, grants)));
        }

        public AccessPrincipal principal() {
            return principal;
        }

        public String label() {
            return principal.displayName();
        }

        @Override
        public String toString() {
            return label();
        }
    }
}
