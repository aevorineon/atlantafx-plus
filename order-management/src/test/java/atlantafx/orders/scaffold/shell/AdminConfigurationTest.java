/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.shell;

import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.Capability;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AdminConfigurationTest {
    @Test void customBrandGeometryAndFeatureFlagsAreReadAsText() throws Exception {
        var configuration = AdminConfiguration.load(new StringReader("""
            app.name=示例仓管
            app.window-title=示例仓管 · 桌面端
            app.home=dashboard
            app.disabled-routes= orders , suppliers, ,
            window.width=1024
            window.height=760
            window.confirm-close=true
            """));
        assertEquals("示例仓管", configuration.name());
        assertEquals("示例仓管 · 桌面端", configuration.windowTitle());
        assertEquals("dashboard", configuration.homeRoute());
        assertEquals(Set.of("orders", "suppliers"), configuration.disabledRoutes());
        assertEquals(1024, configuration.width());
        assertEquals(760, configuration.height());
        assertTrue(configuration.confirmClose());
    }

    @Test void externalOverridesKeepUnspecifiedDefaults() throws Exception {
        var configuration = AdminConfiguration.load(
            new StringReader("app.name=默认品牌\napp.profile=settings\napp.home=overview"),
            new StringReader("app.name=扩展工作区\napp.home=suppliers"));
        assertEquals("扩展工作区", configuration.name());
        assertEquals("suppliers", configuration.homeRoute());
        assertEquals("settings", configuration.profileRoute());
    }

    @Test void impossibleWindowAndDisabledHomeAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> load("window.min-width=1300"));
        assertThrows(IllegalArgumentException.class, () -> load("window.height=Infinity"));
        assertThrows(IllegalArgumentException.class, () -> load("window.confirm-close=unknown"));
        assertThrows(IllegalArgumentException.class, () -> load("app.disabled-routes=overview"));
        assertThrows(IllegalArgumentException.class, () -> load("app.disabled-routes=../../outside"));
    }

    @Test void modulesContributeOrderedLazyRoutesAndDefaultDenyApplies() {
        var registry = new RouteRegistry();
        var read = new Capability("demo.read");
        var home = new AdminRoute("overview", "经营概览", "▦", "", read,
            () -> fail("注册阶段不能加载业务界面"));
        var extension = new AdminRoute("suppliers", "供应商", "▧", "基础数据", read,
            () -> fail("未授权不能加载业务界面"));
        registry.register(home).include(routes -> routes.register(extension));
        assertEquals(List.of(home, extension), registry.routes());
        assertSame(extension, registry.find("suppliers").orElseThrow());
        assertFalse(extension.permitted(new AccessSession()));
        assertThrows(IllegalArgumentException.class, () -> registry.register(extension));
        assertThrows(IllegalArgumentException.class, () -> new AdminRoute("bad/name", "标题", "▧", "", read,
            () -> fail("无效路由不能加载")));
        assertEquals(List.of(home, extension), registry.routes());
    }

    private static AdminConfiguration load(String text) throws Exception {
        return AdminConfiguration.load(new StringReader(text));
    }
}
