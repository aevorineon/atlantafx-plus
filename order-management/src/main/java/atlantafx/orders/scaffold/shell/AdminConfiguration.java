/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.shell;

import java.io.IOException;
import java.io.Reader;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

/** 可复用的工作区品牌、入口与窗口设置；不持有会话或业务数据。 */
public record AdminConfiguration(String name, String windowTitle, String badge, String workspace,
                                 String homeRoute, String profileRoute,
                                 double width, double height, double minWidth, double minHeight,
                                 boolean confirmClose, Set<String> disabledRoutes) {
    public AdminConfiguration {
        name = text(name, "app.name");
        windowTitle = text(windowTitle, "app.window-title");
        badge = text(badge, "app.badge");
        workspace = text(workspace, "app.workspace");
        homeRoute = text(homeRoute, "app.home");
        profileRoute = Objects.requireNonNull(profileRoute, "app.profile").strip();
        disabledRoutes = Set.copyOf(disabledRoutes);
        if (disabledRoutes.contains(homeRoute)) throw new IllegalArgumentException("不能停用工作区首页");
        if (disabledRoutes.stream().anyMatch(id -> !id.matches("[a-z][a-z0-9-]*")))
            throw new IllegalArgumentException("app.disabled-routes 包含无效路由名称");
        if (!Double.isFinite(width) || !Double.isFinite(height) || !Double.isFinite(minWidth)
                || !Double.isFinite(minHeight) || minWidth <= 0 || minHeight <= 0
                || width < minWidth || height < minHeight) {
            throw new IllegalArgumentException("首选窗口尺寸不得小于最小尺寸，并且两者均须为正数");
        }
    }

    public AdminConfiguration(String name, String windowTitle, String badge, String workspace,
                              String homeRoute, String profileRoute, double width, double height,
                              double minWidth, double minHeight, boolean confirmClose) {
        this(name, windowTitle, badge, workspace, homeRoute, profileRoute, width, height, minWidth,
            minHeight, confirmClose, Set.of());
    }

    /** Reader 的编码及关闭由调用方控制；中文资源请使用 UTF-8。 */
    public static AdminConfiguration load(Reader reader) throws IOException {
        return load(reader, null);
    }

    /** 在资源默认值之上应用外部覆盖；可只设置需要替换的键。 */
    public static AdminConfiguration load(Reader defaults, Reader overrides) throws IOException {
        var p = new Properties();
        p.load(Objects.requireNonNull(defaults, "defaults"));
        if (overrides != null) p.load(overrides);
        String name = p.getProperty("app.name", "AtlantaFX PLUS");
        return new AdminConfiguration(name, p.getProperty("app.window-title", name),
            p.getProperty("app.badge", "PLUS"), p.getProperty("app.workspace", "本地工作区"),
            p.getProperty("app.home", "overview"), p.getProperty("app.profile", ""),
            dimension(p, "window.width", 1260), dimension(p, "window.height", 810),
            dimension(p, "window.min-width", 820), dimension(p, "window.min-height", 575),
            bool(p.getProperty("window.confirm-close", "false"), "window.confirm-close"),
            java.util.Arrays.stream(p.getProperty("app.disabled-routes", "").split(","))
                .map(String::strip).filter(id -> !id.isEmpty()).collect(Collectors.toUnmodifiableSet()));
    }

    private static String text(String value, String key) {
        String clean = Objects.requireNonNull(value, key).strip();
        if (clean.isEmpty()) throw new IllegalArgumentException(key + " 不得留空");
        return clean;
    }

    private static double dimension(Properties values, String key, double fallback) {
        String specified = values.getProperty(key);
        if (specified == null) return fallback;
        try { return Double.parseDouble(specified.strip()); }
        catch (NumberFormatException error) { throw new IllegalArgumentException(key + " 不是有效尺寸", error); }
    }

    private static boolean bool(String raw, String key) {
        return switch (raw.strip().toLowerCase(java.util.Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException(key + " 必须为 true 或 false");
        };
    }
}
