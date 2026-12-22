/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.scaffold.access.AccessDeniedException;
import atlantafx.orders.scaffold.access.AccessPrincipal;
import atlantafx.orders.scaffold.access.AccessRole;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.Capability;
import atlantafx.orders.scaffold.access.OrderAccess;
import atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class AccessSessionTest {
    @Test void unknownAndSignedOutCapabilitiesDenyByDefault() {
        var session = new AccessSession();
        var unknown = new Capability("custom.not-yet-granted");
        assertFalse(session.allows(unknown));
        assertFalse(session.allows(OrderAccess.OVERVIEW.capability()));
        assertEquals(unknown, assertThrows(AccessDeniedException.class, () -> session.require(unknown)).capability());
        session.install(Profile.DEMO_ADMIN.principal());
        assertTrue(session.allows(OrderAccess.OVERVIEW.capability()));
        assertFalse(session.allows(unknown));
        session.clear();
        assertNull(session.principal());
        assertFalse(session.allows(OrderAccess.OVERVIEW.capability()));
    }

    @Test void grantsAreImmutableAndCombineExplicitRoles() {
        var read = new Capability("new-page.read");
        var write = new Capability("new-page.write");
        var mutable = new HashSet<>(Set.of(read));
        var role = new AccessRole("auditor", "查看者", mutable);
        mutable.add(write);
        assertTrue(role.capabilities().contains(read));
        assertFalse(role.capabilities().contains(write));
        var extra = new AccessRole("writer", "编辑者", Set.of(write));
        var mutableRoles = new HashSet<>(Set.of(role, extra));
        var principal = new AccessPrincipal("demo", "测试角色", mutableRoles);
        mutableRoles.clear();
        var session = new AccessSession(principal);
        assertTrue(session.allows(read));
        assertTrue(session.allows(write));
        assertFalse(session.allows(new Capability("new-page.remove")));
        assertThrows(UnsupportedOperationException.class, () -> role.capabilities().add(write));
        assertThrows(IllegalArgumentException.class, () -> new Capability("new-page.*"));
    }

    @Test void roleSwitchChangesBindingAndPreventsAlreadyPreparedWrite() {
        var session = new AccessSession(Profile.DEMO_ADMIN.principal());
        var capability = OrderAccess.PRODUCTS_WRITE.capability();
        var binding = session.allowedBinding(capability);
        var writes = new AtomicInteger();
        Runnable prepared = () -> { session.require(capability); writes.incrementAndGet(); };
        assertTrue(binding.get());
        prepared.run();
        session.install(Profile.DEMO_VIEWER.principal());
        assertFalse(binding.get());
        assertTrue(session.allows(OrderAccess.PRODUCTS_READ.capability()));
        assertThrows(AccessDeniedException.class, prepared::run);
        assertEquals(1, writes.get());
        session.install(Profile.DEMO_OPERATOR.principal());
        assertTrue(binding.get());
        assertFalse(session.allows(OrderAccess.REPORTS_EXPORT.capability()));
        assertTrue(session.allows(OrderAccess.OPERATIONS_WRITE.capability()));
        session.clear();
        assertFalse(binding.get());
    }

    @Test void workspaceSessionInstancesDoNotLeakRoleChanges() {
        var first = new AccessSession(Profile.DEMO_ADMIN.principal());
        var second = new AccessSession(Profile.DEMO_ADMIN.principal());
        first.install(Profile.DEMO_VIEWER.principal());
        assertFalse(first.allows(OrderAccess.DESIGN_LAB.capability()));
        assertTrue(second.allows(OrderAccess.DESIGN_LAB.capability()));
    }
}
