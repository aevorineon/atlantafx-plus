/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import atlantafx.base.util.Resources;
import javafx.application.Application;
import org.jspecify.annotations.Nullable;
import us.hebi.graalvm.reachability.annotations.Reachable;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.*;

import static javafx.application.Application.STYLESHEET_CASPIAN;
import static javafx.application.Application.STYLESHEET_MODENA;

/**
 * 基本主题界面.
 */
@Reachable(resources = {"*.css", "*.bss"})
public interface Theme {

    /**
     * 任何主题都不可排除的必选 CSS 模块列表。
     *
     * @see #getUserAgentStylesheet(Set)
     */
    List<String> CORE_MODULES = List.of("root", "text");

    /**
     * 返回主题名称.
     */
    String getName();

    /**
     * 返回主题用户代理样式表的路径.
     * 更多信息见{@link Application#setUserAgentStylesheet(String)}。
     */
    String getUserAgentStylesheet();

    /**
     * 返回二进制中的主题用户代理样式表的路径
     * (BSS)格式。更多信息见{@link Application#setUserAgentStylesheet(String)}。
     * 所有内置主题均提供 BSS 格式，但自定义主题不一定提供，
     * 因此该方法可能返回 null。
     */
    @Nullable String getUserAgentStylesheetBSS();

    /**
     * 指示主题是否在黑暗背景中使用了光字体
     * 反之亦然.
     */
    boolean isDarkMode();

    /**
     * 一种简单的工厂方法,用于即时化新主题.
     */
    static Theme of(final String name, final String userAgentStylesheet, final boolean darkMode) {
        Objects.requireNonNull(name, "Name cannot be null!");
        Objects.requireNonNull(userAgentStylesheet, "User agent stylesheet cannot be null!");

        return new Theme() {

            @Override
            public String getName() {
                return name;
            }

            @Override
            public String getUserAgentStylesheet() {
                return userAgentStylesheet;
            }

            @Override
            public @Nullable String getUserAgentStylesheetBSS() {
                return null;
            }

            @Override
            public boolean isDarkMode() {
                return darkMode;
            }
        };
    }

    /**
     * 返回主题的用户代理样式表 URI，可按指定模块过滤。
     *
     * <p>如果提供的模块列表为 {@code null} 或为空,此方法返回基数。
     * {@link #getUserAgentStylesheet()} 值为 --是。否则,它会附加或更新 {@code modules}
     * 使用自定义 {@value StylesheetURLHandler#SCHEME} 方案查询参数。
     *
     * @param modules 要包含的模块名称列表
     * @return 仅包含指定模块的样式表 URI
     * @see Application#setUserAgentStylesheet(String)
     * @see StylesheetURLHandler
     */
    default String getUserAgentStylesheet(@Nullable Set<String> modules) {
        String baseStylesheet = getUserAgentStylesheet();
        if (baseStylesheet.isBlank()) {
            throw new IllegalArgumentException("Theme stylesheet cannot be null or blank.");
        }

        if (modules == null || modules.isEmpty()) {
            return baseStylesheet;
        }

        if (baseStylesheet.matches(".*\\?[^#]*\\bmodules=.*")) {
            throw new IllegalArgumentException(
                "Base stylesheet already contains a 'modules' query parameter: " + baseStylesheet
            );
        }

        // 添加强制性模块
        Set<String> finalModules = modules;
        if (!modules.containsAll(CORE_MODULES)) {
            finalModules = new HashSet<>(modules);
            finalModules.addAll(CORE_MODULES);
        }

        String queryValue = String.join(",", finalModules);
        String prefix = StylesheetURLHandler.SCHEME + ":";
        String path = baseStylesheet;

        // 如果存在用于路径处理正常化的条形图
        if (path.startsWith(prefix)) {
            path = path.substring(prefix.length());
        }

        // 确保路径以主斜线开头, 以进行适当的剖析
        if (!path.startsWith("/")) {
            path = "/" + path;
        }

        char querySeparator = path.contains("?") ? '&' : '?';
        return prefix + path + querySeparator + "modules=" + queryValue;
    }

    /**
     * 返回主题是由OpenJFX提供的标准主题还是自定义主题.
     */
    default boolean isDefault() {
        return STYLESHEET_MODENA.equals(getUserAgentStylesheet())
            || STYLESHEET_CASPIAN.equals(getUserAgentStylesheet());
    }

    /**
     * 装入并返回与主题相关的 {@link ThemeManifest}。
     *
     * <p> 显示文件 MUST 与目标样式表在同一目录中, 共享
     * 文件名相同，扩展名为 {@code .manifest}。
     *
     * @return 装入的 {@link ThemeManifest} 实例
     * @throws UncheckedIOException 如果无法找到显示的资源,或在处理过程中发生 I/O 错误
     * @see ThemeManifest
     */
    default ThemeManifest getManifest() {
        String manifestPath = getUserAgentStylesheet() + ".manifest";
        var manifest = new ThemeManifest();

        try (InputStream is = Resources.getResourceAsStream(manifestPath)) {
            if (is == null) {
                throw new UncheckedIOException(
                    new FileNotFoundException("Manifest file not found: " + manifestPath)
                );
            }

            manifest.load(is);
            return manifest;
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load theme manifest from: " + manifestPath, e);
        }
    }

    /**
     * 返回与此主题类相关的可变属性映射.
     *
     * <p> 产品在同一主题类的所有实例中共享。
     *
     * @return 包含此主题类属性的可变映射
     * @see ThemeProperties#getPropertiesFor(Class)
     */
    default Map<String, @Nullable Object> getProperties() {
        return ThemeProperties.getPropertiesFor(this.getClass());
    }

    /**
     * 以密钥获取属性值,将其铸入推断的返回类型.
     *
     * @param <T> 财产价值的预期类型
     * @param key 要获取的属性的密钥
     * @return 如果不存在映射,则与指定的密钥相关的值,或 {@code null}
     * @throws ClassCastException 如果无法将属性值投放到 {@code T} 类型
     */
    @SuppressWarnings("unchecked")
    default <T> @Nullable T getProperty(String key) {
        return (T) getProperties().get(key);
    }

    /**
     * 设置或更新此主题的类属性值.
     *
     * @param key   要设置的属性的密钥
     * @param value 要关联到该键的值；传入 {@code null} 表示显式关联到 null。
     */
    default void setProperty(String key, @Nullable Object value) {
        getProperties().put(key, value);
    }

    /**
     * 从此主题的类中删除与指定密钥相关的属性.
     *
     * @param key 要删除的属性的密钥
     */
    default void removeProperty(String key) {
        getProperties().remove(key);
    }
}
