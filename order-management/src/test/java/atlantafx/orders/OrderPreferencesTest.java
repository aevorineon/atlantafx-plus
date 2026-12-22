/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.prefs.AbstractPreferences;
import java.util.prefs.BackingStoreException;
import org.junit.jupiter.api.Test;

final class OrderPreferencesTest {
    @Test void existingThemeAndDensityMigrateWithoutCredentialsOrNoticeOptIn() {
        var backend = new Backend();
        backend.put("theme", "dark");
        backend.putBoolean("dense", true);
        var current = store(backend).current();
        assertEquals("本地操作员", current.displayName());
        assertEquals("", current.team());
        assertEquals("dark", current.theme());
        assertTrue(current.compact());
        assertFalse(current.desktopNotifications());
        assertEquals("overview", current.landingPage().route());
        assertNull(backend.get(OrderPreferences.Store.KEY, null));
    }

    @Test void saveRoundTripAndResetAffectOnlySettings() throws Exception {
        var backend = new Backend();
        backend.put("unrelated", "must survive");
        var first = store(backend);
        var expected = new OrderPreferences("  林小明 ", "  运营 · 华东  ", "dark", true, true,
            OrderPreferences.LandingPage.ORDERS);
        first.save(expected);
        assertEquals("林小明", expected.displayName());
        assertEquals("运营 · 华东", expected.team());
        assertEquals("林小", expected.initials());
        var reopened = store(backend);
        assertEquals(expected, reopened.current());
        assertEquals("orders", reopened.current().landingPage().route());
        reopened.save(reopened.defaults());
        assertEquals(reopened.defaults(), store(backend).current());
        assertEquals("must survive", backend.get("unrelated", null));
    }

    @Test void unavailableThemePreservesOtherSettings() throws Exception {
        var backend = new Backend();
        var previous = store(backend);
        previous.save(new OrderPreferences("林", "仓库", "dark", true, true, OrderPreferences.LandingPage.PRODUCTS));
        var reopened = new OrderPreferences.Store(backend, "light", List.of("light", "blue"));
        assertEquals("light", reopened.current().theme());
        assertEquals("林", reopened.current().displayName());
        assertTrue(reopened.current().compact());
        assertEquals("products", reopened.current().landingPage().route());
        assertNotNull(reopened.storageWarning());
    }

    @Test void corruptSettingsDoNotGetOverwrittenOnLoad() {
        var backend = new Backend();
        backend.put(OrderPreferences.Store.KEY, "invalid format!");
        var reopened = store(backend);
        assertEquals(reopened.defaults(), reopened.current());
        assertNotNull(reopened.storageWarning());
        assertEquals("invalid format!", backend.get(OrderPreferences.Store.KEY, null));
    }

    @Test void failedFlushDoesNotPromoteDraftToCurrent() throws Exception {
        var backend = new Backend();
        var store = store(backend);
        var previouslySaved = new OrderPreferences("之前", "", "light", false, false, OrderPreferences.LandingPage.OVERVIEW);
        store.save(previouslySaved);
        var oldBytes = backend.get(OrderPreferences.Store.KEY, null);
        backend.failOnce = true;
        var edited = new OrderPreferences("现在", "", "dark", true, true, OrderPreferences.LandingPage.OPERATIONS);
        assertThrows(BackingStoreException.class, () -> store.save(edited));
        assertEquals(previouslySaved, store.current());
        assertEquals(oldBytes, backend.get(OrderPreferences.Store.KEY, null));
        assertEquals(previouslySaved, store(backend).current());
    }

    @Test void sessionOnlyWhenNoBackendDoesNotPretendToPersist() throws Exception {
        var store = store(null);
        assertFalse(store.isPersistent());
        assertNotNull(store.storageWarning());
        store.save(new OrderPreferences("店员", "", "dark", false, false, OrderPreferences.LandingPage.PRODUCTS));
        assertEquals("店员", store.current().displayName());
        assertEquals(store.defaults(), store(null).current());
    }

    @Test void profileValidationUnicodeAndThemeBoundaries() {
        var store = store(new Backend());
        assertEquals("周明", OrderPreferences.initials("周明华"));
        assertEquals("ET", OrderPreferences.initials("Eon Tan"));
        assertEquals("𠮷明", OrderPreferences.initials("𠮷明治"));
        assertEquals("𠮷".repeat(28), OrderPreferences.clean("𠮷".repeat(28), 28, "显示名称", true));
        assertThrows(IllegalArgumentException.class, () -> OrderPreferences.clean("𠮷".repeat(29), 28, "显示名称", true));
        assertThrows(IllegalArgumentException.class, () -> OrderPreferences.clean(" ", 28, "显示名称", true));
        assertThrows(IllegalArgumentException.class, () -> OrderPreferences.clean("王\n小明", 28, "显示名称", true));
        assertThrows(IllegalArgumentException.class, () -> OrderPreferences.clean("王\u202E小明", 28, "显示名称", true));
        assertThrows(IllegalArgumentException.class, () -> store.save(new OrderPreferences(
            "有效", "", "unknown", false, false, OrderPreferences.LandingPage.OVERVIEW)));
    }

    @Test void avatarVersionAndFailedCommitAreAtomicAndLegacyProfilesRemainReadable() throws Exception {
        var backend = new Backend();
        var first = store(backend);
        var legacy = new OrderPreferences("旧资料", "团队", "dark", true, false, OrderPreferences.LandingPage.PRODUCTS);
        first.save(legacy);
        var encoded = java.util.Base64.getDecoder().decode(backend.get(OrderPreferences.Store.KEY, ""));
        assertEquals(1, encoded[0]);
        assertEquals(legacy, store(backend).current());

        var source = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        source.setRGB(30, 30, 0xff2255cc);
        var photo = AvatarPhoto.fromBytes(AvatarPhotoTest.png(source));
        var edited = new OrderPreferences("新资料", "团队", "dark", true, true, OrderPreferences.LandingPage.OPERATIONS, photo);
        backend.failOnce = true;
        assertThrows(BackingStoreException.class, () -> first.save(edited));
        assertEquals(legacy, first.current());
        assertEquals(legacy, store(backend).current());
        first.save(edited);
        String avatarSettings = backend.get(OrderPreferences.Store.KEY, "");
        byte[] photoFrame = java.util.Base64.getDecoder().decode(avatarSettings);
        assertEquals(2, photoFrame[0]);
        assertTrue(avatarSettings.length() < java.util.prefs.Preferences.MAX_VALUE_LENGTH);
        assertEquals(edited, store(backend).current());
        var withOtherTheme = new OrderPreferences.Store(backend, "light", List.of("light"));
        assertEquals(photo, withOtherTheme.current().avatarPhoto());

        photoFrame[photoFrame.length - photo.bytes().length] = 0;
        backend.put(OrderPreferences.Store.KEY, java.util.Base64.getEncoder().encodeToString(photoFrame));
        var fallback = store(backend);
        assertEquals("新资料", fallback.current().displayName());
        assertNull(fallback.current().avatarPhoto());
        assertTrue(fallback.storageWarning().contains("头像"));
        fallback.save(fallback.defaults());
        assertEquals(fallback.defaults(), store(backend).current());
    }

    private static OrderPreferences.Store store(Backend backend) {
        return new OrderPreferences.Store(backend, "light", List.of("light", "dark"));
    }

    private static final class Backend extends AbstractPreferences {
        private final Map<String, String> values = new HashMap<>();
        boolean failOnce;
        Backend() { super(null, ""); }
        @Override protected void putSpi(String key, String value) { values.put(key, value); }
        @Override protected String getSpi(String key) { return values.get(key); }
        @Override protected void removeSpi(String key) { values.remove(key); }
        @Override protected void removeNodeSpi() { values.clear(); }
        @Override protected String[] keysSpi() { return values.keySet().toArray(String[]::new); }
        @Override protected String[] childrenNamesSpi() { return new String[0]; }
        @Override protected AbstractPreferences childSpi(String name) { throw new UnsupportedOperationException(); }
        @Override protected void syncSpi() {}
        @Override protected void flushSpi() throws BackingStoreException {
            if (failOnce) {
                failOnce = false;
                throw new BackingStoreException("模拟持久化失败");
            }
        }
    }
}
