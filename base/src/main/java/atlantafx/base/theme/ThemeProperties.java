/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import java.util.HashMap;
import java.util.Map;

/**
 * A registry for managing properties associated with {@link Theme} classes.
 *
 * <p>This class associates a property map with each theme class. Properties are tied to
 * the theme's {@link Class} rather than individual instances, allowing shared configuration
 * across all instances of a specific theme implementation.
 *
 * <p>While properties can be accessed and modified directly using {@link #getPropertiesFor(Class)},
 * it is often more convenient to manage theme properties through the default methods provided by the
 * {@link Theme} interface.
 *
 * <h3>示例</h3>
 *
 * <p>Accessing properties via the {@link Theme} interface:
 *
 * <pre>{@code
 * var theme = new PrimerLight();
 * theme.setProperty("accentColor", "#0066CC");
 *
 * // any other instance of the same theme class shares this property
 * var anotherTheme = new PrimerLight();
 * var color = anotherTheme.getProperty("accentColor"); // returns "#0066CC"
 * }</pre>
 *
 * <p>Direct registry management via {@code ThemeProperties}:
 *
 * <pre>{@code
 * // configure theme properties directly by class before instantiating objects
 * Map<String, Object> properties = ThemeProperties.getPropertiesFor(PrimerLight.class);
 * properties.put("fontSize", 14);
 * properties.put("darkMode", false);
 * }</pre>
 *
 * @see Theme
 * @see Theme#getProperties()
 */
public final class ThemeProperties {

    private ThemeProperties() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Lazily计算并持有每个已注册主题类的地产映射.
     */
    private static final ClassValue<Map<String, Object>> PROPERTIES = new ClassValue<>() {

        @Override
        protected Map<String, Object> computeValue(Class<?> type) {
            return new HashMap<>();
        }
    };

    /**
     * 获取指定主题类的可变属性映射。
     *
     * <p>如果当前不存在给定类的地图, 则新空的地图会自动生效。
     * instantiated and associated with the class.
     *
     * @param themeClass 将检索其属性映射的主题类
     * @return 包含与指定主题类相关的属性的可变映射
     */
    public static Map<String, Object> getPropertiesFor(Class<? extends Theme> themeClass) {
        return PROPERTIES.get(themeClass);
    }
}