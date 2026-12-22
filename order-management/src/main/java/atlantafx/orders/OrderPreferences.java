/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** 只保存此系统用户的界面偏好，不写入订单文件，也不是登录凭据。 */
record OrderPreferences(String displayName, String team, String theme, boolean compact,
                        boolean desktopNotifications, LandingPage landingPage, AvatarPhoto avatarPhoto) {
    OrderPreferences(String displayName, String team, String theme, boolean compact,
                     boolean desktopNotifications, LandingPage landingPage) {
        this(displayName, team, theme, compact, desktopNotifications, landingPage, null);
    }
    enum LandingPage {
        OVERVIEW("overview", "经营概览"), PRODUCTS("products", "商品与库存"),
        ORDERS("orders", "订单管理"), OPERATIONS("operations", "履约与售后");

        private final String route;
        private final String label;

        LandingPage(String route, String label) {
            this.route = route;
            this.label = label;
        }

        String route() { return route; }

        @Override
        public String toString() { return label; }
    }

    OrderPreferences {
        displayName = clean(displayName, 28, "显示名称", true);
        team = clean(team, 36, "团队或岗位", false);
        Objects.requireNonNull(theme);
        Objects.requireNonNull(landingPage);
    }

    static String clean(String raw, int max, String label, boolean required) {
        String value = Objects.requireNonNullElse(raw, "").strip();
        if (required && value.isEmpty()) {
            throw new IllegalArgumentException(label + "不能为空。");
        }
        if (value.codePointCount(0, value.length()) > max) {
            throw new IllegalArgumentException(label + "不能超过 " + max + " 个字符。");
        }
        if (value.codePoints().anyMatch(cp -> Character.isISOControl(cp)
            || cp >= 0xD800 && cp <= 0xDFFF
            || cp >= 0x202A && cp <= 0x202E
            || cp >= 0x2066 && cp <= 0x2069
            || cp == 0x2028 || cp == 0x2029)) {
            throw new IllegalArgumentException(label + "不能包含换行或不可见的方向控制符。");
        }
        return value;
    }

    String initials() { return initials(displayName); }

    static String initials(String text) {
        String clean = Objects.requireNonNullElse(text, "").strip();
        if (clean.isEmpty()) return "访";
        String[] words = clean.split("(?U)\\s+", 3);
        if (words.length > 1) {
            return firstCodePoints(words[0], 1) + firstCodePoints(words[1], 1);
        }
        return firstCodePoints(words[0], 2);
    }

    private static String firstCodePoints(String text, int max) {
        return text.substring(0, text.offsetByCodePoints(0, Math.min(max, text.codePointCount(0, text.length()))));
    }

    /** 单值版本化保存，避免多个字段来自不同的一次提交。 */
    static final class Store {
        static final String KEY = "personal-settings-v1";
        private static final int VERSION_WITHOUT_AVATAR = 1;
        private static final int VERSION_WITH_AVATAR = 2;
        private static final int MAX_ENCODED = Math.min(7168, Preferences.MAX_VALUE_LENGTH);
        private final Preferences backend;
        private final Set<String> themes;
        private final OrderPreferences defaults;
        private OrderPreferences current;
        private String storageWarning;

        Store(Preferences backend, String defaultTheme, Collection<String> themes) {
            this.backend = backend;
            this.themes = Set.copyOf(themes);
            if (!this.themes.contains(defaultTheme)) {
                throw new IllegalArgumentException("默认主题没有注册。");
            }
            defaults = new OrderPreferences("本地操作员", "", defaultTheme, false, false, LandingPage.OVERVIEW);
            current = load();
        }

        OrderPreferences current() { return current; }
        OrderPreferences defaults() { return defaults; }
        String storageWarning() { return storageWarning; }
        boolean isPersistent() { return backend != null; }

        private OrderPreferences load() {
            if (backend == null) {
                storageWarning = "系统偏好存储不可用，个人设置仅在本次运行有效。";
                return defaults;
            }
            try {
                String saved = backend.get(KEY, "");
                if (saved.isEmpty()) {
                    // 兼容旧版独立保存的两项界面偏好。
                    String theme = backend.get("theme", defaults.theme());
                    return new OrderPreferences(defaults.displayName(), "", themes.contains(theme) ? theme : defaults.theme(),
                        backend.getBoolean("dense", false), false, defaults.landingPage());
                }
                if (saved.length() > MAX_ENCODED) throw new IOException("个人设置长度有误。");
                OrderPreferences read = decode(saved);
                if (!themes.contains(read.theme())) {
                    storageWarning = "已保存的主题不再可用，当前使用默认主题；其他设置已保留。";
                    return new OrderPreferences(read.displayName(), read.team(), defaults.theme(), read.compact(),
                        read.desktopNotifications(), read.landingPage(), read.avatarPhoto());
                }
                return read;
            } catch (IOException | RuntimeException error) {
                storageWarning = "无法读取上次的个人设置，当前使用默认值。保存后才会替换旧设置。";
                return defaults;
            }
        }

        void save(OrderPreferences next) throws BackingStoreException {
            Objects.requireNonNull(next);
            if (!themes.contains(next.theme())) throw new IllegalArgumentException("请选择可用的主题。");
            if (backend != null) {
                final String previous;
                try {
                    previous = backend.get(KEY, null);
                } catch (RuntimeException error) {
                    throw new BackingStoreException(error);
                }
                // 写入或同步失败后恢复进程内视图，不把未确认落盘的值视作已保存。
                try {
                    backend.put(KEY, encode(next));
                    backend.flush();
                } catch (IOException | BackingStoreException | RuntimeException error) {
                    try {
                        if (previous == null) backend.remove(KEY);
                        else backend.put(KEY, previous);
                        backend.flush();
                    } catch (BackingStoreException | RuntimeException rollbackError) {
                        error.addSuppressed(rollbackError);
                    }
                    throw new BackingStoreException(error);
                }
                storageWarning = null;
            }
            current = next;
        }

        private static String encode(OrderPreferences value) throws IOException {
            var bytes = new ByteArrayOutputStream();
            try (var out = new DataOutputStream(bytes)) {
                var photo = value.avatarPhoto();
                out.writeByte(photo == null ? VERSION_WITHOUT_AVATAR : VERSION_WITH_AVATAR);
                out.writeUTF(value.displayName());
                out.writeUTF(value.team());
                out.writeUTF(value.theme());
                out.writeBoolean(value.compact());
                out.writeBoolean(value.desktopNotifications());
                out.writeUTF(value.landingPage().name());
                if (photo != null) {
                    byte[] image = photo.bytes();
                    out.writeShort(image.length);
                    out.write(image);
                }
            }
            String encoded = Base64.getEncoder().encodeToString(bytes.toByteArray());
            if (encoded.length() > MAX_ENCODED) throw new IOException("个人设置超过容量限制。");
            return encoded;
        }

        private OrderPreferences decode(String value) throws IOException {
            try (var in = new DataInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(value)))) {
                int version = in.readUnsignedByte();
                if (version != VERSION_WITHOUT_AVATAR && version != VERSION_WITH_AVATAR) {
                    throw new IOException("未知的个人设置版本。");
                }
                String name = in.readUTF(), team = in.readUTF(), theme = in.readUTF();
                boolean compact = in.readBoolean(), notifications = in.readBoolean();
                var route = LandingPage.valueOf(in.readUTF());
                AvatarPhoto photo = null;
                if (version == VERSION_WITH_AVATAR) {
                    int size = in.readUnsignedShort();
                    byte[] image = in.readNBytes(size);
                    if (image.length != size) throw new IOException("个人设置中的头像数据不完整。");
                    try {
                        photo = AvatarPhoto.fromBytes(image);
                    } catch (IOException | RuntimeException invalidPhoto) {
                        storageWarning = "无法读取已保存的头像，当前显示名称缩写。";
                    }
                }
                if (in.read() != -1) throw new IOException("个人设置存在未识别的结尾。");
                return new OrderPreferences(name, team, theme, compact, notifications, route, photo);
            }
        }
    }
}
