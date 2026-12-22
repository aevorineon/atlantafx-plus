/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.access;

/** 示例业务声明的权限。新业务可自行声明 Capability，不需要修改会话实现。 */
public enum OrderAccess {
    OVERVIEW("overview.read"),
    PRODUCTS_READ("products.read"),
    PRODUCTS_WRITE("products.write"),
    ORDERS_READ("orders.read"),
    ORDERS_WRITE("orders.write"),
    OPERATIONS_READ("operations.read"),
    OPERATIONS_WRITE("operations.write"),
    REPORTS_READ("reports.read"),
    REPORTS_EXPORT("reports.export"),
    ANALYSIS_READ("analysis.read"),
    SETTINGS_READ("settings.read"),
    SETTINGS_WRITE("settings.write"),
    DESIGN_LAB("design-lab.read"),
    SUPPLIERS_READ("suppliers.read"),
    SUPPLIERS_WRITE("suppliers.write");

    private final Capability capability;

    OrderAccess(String id) {
        capability = new Capability(id);
    }

    public Capability capability() {
        return capability;
    }
}
