/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;

import atlantafx.orders.scaffold.access.Capability;
import java.util.List;
import org.junit.jupiter.api.Test;

class RouteSearchTest {
    private static final Capability READ = new Capability("test.read");
    private static final List<AdminRoute> ROUTES = List.of(
        route("overview", "经营概览", ""),
        route("suppliers", "供应商管理", "商品与订单"),
        route("analysis", "图表分析", "运营"));

    @Test void matchesByTitleIdAndGroupWithoutCreatingPage() {
        assertEquals(List.of(ROUTES.get(1)), RouteSearch.matches(ROUTES, "  SUPPLIERS　商品  "));
        assertEquals(List.of(ROUTES.get(2)), RouteSearch.matches(ROUTES, "分析 运营"));
        assertEquals(List.of(ROUTES.get(0)), RouteSearch.matches(ROUTES, "OVERVIEW"));
        assertEquals(List.of(), RouteSearch.matches(ROUTES, "分组不存在"));
        assertEquals(ROUTES, RouteSearch.matches(ROUTES, " "));
        assertEquals(List.of(), RouteSearch.matches(List.of(), ""));
    }

    private static AdminRoute route(String id, String title, String group) {
        return new AdminRoute(id, title, "", group, READ, () -> { throw new AssertionError("不能打开页面"); });
    }
}
