/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import javafx.application.Application;
import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Window;
import org.jspecify.annotations.Nullable;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.*;
import java.util.function.Function;

/**
 * Provides centralized control over application themes and dynamic style options.
 *
 * <p>This manager applies the user-agent stylesheet (via {@link Application#setUserAgentStylesheet(String)})
 * automatically based on the selected theme. It also allows registration of theme options that, when changed,
 * can execute user-provided actions to set dynamic CSS stylesheets to customize theme visuals. These actions
 * are applied to all existing and future scenes.
 *
 * <h6>Initial Theme Selection</h6>
 * The manager checks the {@code atlantafx.theme} system property on startup. If the property is set, it searches
 * for a matching theme class using {@link ServiceLoader}.
 *
 * <pre>{@code
 * java -Datlantafx.theme=NordDark -jar application.jar
 * }</pre>
 *
 * <p>If the property is empty or the class is not found, it falls back to the JavaFX platform color scheme
 * preference ({@code Platform.getPreferences().getColorScheme()}), defaulting to {@link PrimerLight} for
 * {@code LIGHT} and {@link PrimerDark} for {@code DARK}.
 *
 * <h6>示例</h6>
 *
 * <pre>{@code
 * // init once, if no further configuration is needed
 * ThemeManager.useDefault();
 *
 * // access the manager instance and change the active theme
 * ThemeManager manager = ThemeManager.instance().setTheme(new NordDark());
 *
 * // listen to theme changes
 * manager.themeProperty().addListener((obs, oldTheme, newTheme) -> {
 *     System.out.println("Theme changed to: " + newTheme.getClass().getSimpleName());
 *     for (var scene : manager.getScenes()) {
 *         // apply custom stylesheets for the theme
 *     }
 * });
 *
 * // define keys and register custom theme options
 * static final ThemeOption.Key<String> FONT_FAMILY = new ThemeOption.Key<>("font.family", String.class);
 *
 * manager.register(ThemeOption.of(
 *     FONT_FAMILY,
 *     "Inter",
 *     change -> change.applyStylesheet("font.family", change.scene(), value ->
 *         ".root { -fx-font-family: \"" + value + "\"; }"
 *     )
 * ));
 *
 * // modify option values to trigger a change
 * manager.setOption(FONT_FAMILY, "Roboto");
 *
 * // reset option to its default value
 * manager.resetOption(FONT_FAMILY);
 * }</pre>
 *
 * <p>Theme options are abstract. You don't need to tie them to specific "physical" instances
 * like font or color. This is basically a way to trigger a {@link Change} event and handle
 * it in any way. You can also group theme options into custom carrier classes, for example
 * {@code ThemeOption.Key<>("preset", Preset.class)}, especially when all changes can be made
 * in a single stylesheet.
 *
 * <p>This class is not thread-safe. All methods (except {@link #instance()}) must be called on the
 * JavaFX Application Thread.
 *
 * @see Theme
 * @see ThemeOption
 */
public final class ThemeManager {

    private static final Logger LOGGER = System.getLogger(ThemeManager.class.getName());

    private static final ThemeManager INSTANCE = new ThemeManager();

    /**
     * 返回主题管理器的单通实例.
     *
     * @return 全球主题管理器实例
     */
    public static ThemeManager instance() {
        return INSTANCE;
    }

    //*************************************************************************

    private Set<String> modules = Set.of();
    private final ObjectProperty<Theme> themeProperty = new SimpleObjectProperty<>();
    private final ChangeListener<Theme> themeListener;

    private final Map<ThemeOption.Key<?>, OptionValue<?>> options = new HashMap<>();
    private final Map<Window, ChangeListener<@Nullable Scene>> sceneListeners = new IdentityHashMap<>();
    private final ListChangeListener<Window> windowListener;

    private ThemeManager() {
        var initialTheme = findInitialTheme();
        themeProperty.set(initialTheme);
        applyTheme(initialTheme);

        ObservableList<Window> windows = Window.getWindows();

        windowListener = change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    for (Window window : change.getAddedSubList()) {
                        track(window);
                    }
                }
                if (change.wasRemoved()) {
                    for (Window window : change.getRemoved()) {
                        untrack(window);
                    }
                }
            }
        };

        for (Window window : windows) {
            track(window);
        }

        windows.addListener(windowListener);

        themeListener = (_, _, theme) -> {
            applyTheme(theme);
            applyOptions();
        };
        themeProperty.addListener(themeListener);
    }

    // 使用系统属性或系统偏好决定初始主题。
    private static Theme findInitialTheme() {
        String prop = System.getProperty("atlantafx.theme");
        if (prop != null && !prop.isBlank()) {
            String name = prop.trim();

            ClassLoader cl = Objects.requireNonNullElse(
                Thread.currentThread().getContextClassLoader(), // FX-thread
                Theme.class.getClassLoader() // Theme ClassLoader thread
            );

            ServiceLoader<Theme> loader = ServiceLoader.load(Theme.class, cl);
            Theme theme = loader.stream()
                .map(ServiceLoader.Provider::get)
                .filter(t -> name.equalsIgnoreCase(t.getClass().getSimpleName()))
                .findFirst()
                .orElse(null);

            if (theme != null) {
                return theme;
            }

            String msg = "Theme '%s' not found. Ensure 'app.theme' matches a theme class name (e.g., PrimerLight)."
                .formatted(name);
            LOGGER.log(Level.WARNING, msg);
        }

        return Platform.getPreferences().getColorScheme() == ColorScheme.LIGHT
            ? new PrimerLight()
            : new PrimerDark();
    }

    // 开始跟踪窗口场景更改以应用选项。
    private void track(Window window) {
        if (window.getScene() != null) {
            applyOptions(window.getScene());
        }

        ChangeListener<@Nullable Scene> sceneListener = (_, _, scene) -> {
            if (scene != null) {
                applyOptions(scene);
            }
        };

        window.sceneProperty().addListener(sceneListener);
        sceneListeners.put(window, sceneListener);
    }

    // 停止跟踪窗口场景变化。
    private void untrack(Window window) {
        ChangeListener<@Nullable Scene> listener = sceneListeners.remove(window);
        if (listener != null) {
            window.sceneProperty().removeListener(listener);
        }
    }

    //region THEME
    //*************************************************************************

    /**
     * 初始化主题管理器并应用默认主题逻辑.
     * 如果不需要自定义主题选项,在应用程序启动时调用此方法。
     */
    @SuppressWarnings("ResultOfMethodCallIgnored")
    public static void useDefault() {
        instance();
    }

    /**
     * 返回包含当前主题的属性.
     *
     * @return 主题属性
     */
    public ObjectProperty<Theme> themeProperty() {
        return themeProperty;
    }

    /**
     * 返回当前启用的不可修改的一组活动主题模块名称.
     *
     * @return 包含活动模块名称的不可修改的 {@link Set}
     * @see Theme#getUserAgentStylesheet(Set)
     */
    public Set<String> getModules() {
        return Set.copyOf(modules);
    }

    /**
     * 设置应用主题时要包含的主题模块.
     *
     * <p> 输入 {@code null} 或空集将模块配置重置为默认,
     * 使所有可用的主题模块都能够使用。
     *
     * <p> 支持的模块名称可以在主题表文件中找到
     * 在相应的主题包目录下。
     *
     * @param modules 要启用的一组模块名称
     * @see Theme#getUserAgentStylesheet(Set)
     */
    public ThemeManager setModules(@Nullable Set<String> modules) {
        if (modules == null || modules.isEmpty()) {
            this.modules = Set.of();
            return this;
        }

        this.modules = Set.copyOf(modules);
        return this;
    }

    /**
     * 返回活动主题.
     *
     * @return 当前主题实例
     */
    public Theme getTheme() {
        return themeProperty.get();
    }

    /**
     * 设置新的活动主题并应用它.
     *
     * @param theme 设置新主题
     */
    public ThemeManager setTheme(Theme theme) {
        themeProperty.set(theme);
        return this;
    }

    /**
     * 从当前打开的窗口返回所有活动场景的列表.
     *
     * @return 包含在打开窗口上的场景的列表
     */
    public List<Scene> getScenes() {
        var scenes = new ArrayList<Scene>();
        for (var window : Window.getWindows()) {
            var scene = window.getScene();
            if (scene != null) {
                scenes.add(scene);
            }
        }
        return scenes;
    }
    //endregion

    //region OPTIONS
    //*************************************************************************

    /**
     * 注册一个新的主题选项.
     *
     * @param option 登记选项
     * @param <T>    选项的值类型
     * @throws IllegalStateException 如果一个具有相同标识符的选项已经注册
     */
    public <T> ThemeManager register(ThemeOption<T> option) {
        ThemeOption.Key<T> key = option.key();

        boolean exists = options.values().stream().anyMatch(o ->
            Objects.equals(key.id(), o.option().key().id())
        );

        if (exists) {
            throw new IllegalStateException("Theme option with id '" + key.id() + "' is already registered");
        }

        options.put(key, new OptionValue<>(option, option.defaultValue()));
        return this;
    }

    /**
     * 未注册主题选项.
     *
     * @param option 删除的选项
     * @param <T>    选项的值类型
     */
    public <T> ThemeManager unregister(ThemeOption<T> option) {
        ThemeOption.Key<T> key = option.key();
        options.remove(key);
        return this;
    }

    /**
     * 检查是否注册了选项.
     *
     * @param key 要检查的选项键
     * @return {@code true}如果登记,否则{@code false}
     */
    public boolean supports(ThemeOption.Key<?> key) {
        return options.containsKey(key);
    }

    /**
     * 获取一个选项的当前值.
     *
     * @param key 选项键
     * @param <T> 值类型
     * @return the current option value, or {@code null} if no value is set
     * @throws IllegalArgumentException 如果该选项没有注册
     */
    public <T> @Nullable T getOption(ThemeOption.Key<T> key) {
        return requireOption(key).get();
    }

    /**
     * 设置注册选项的新值并应用它.
     *
     * @param key   选项键
     * @param value 要设置的新值
     * @param <T>   值类型
     * @throws IllegalArgumentException 如果该选项没有注册
     * @throws ClassCastException       如果值类型与密钥类型不符
     */
    public <T> ThemeManager setOption(ThemeOption.Key<T> key, @Nullable T value) {
        OptionValue<T> option = requireOption(key);

        if (value != null && !key.type().isInstance(value)) {
            throw new ClassCastException("Value for '" + key.id() + "' must be instance of " + key.type().getName());
        }

        option.set(value);
        applyOption(option);

        return this;
    }

    /**
     * 重置默认值的单个选项并应用它.
     *
     * @param key 选项键
     * @param <T> 值类型
     * @throws IllegalArgumentException 如果该选项没有注册
     */
    public <T> ThemeManager resetOption(ThemeOption.Key<T> key) {
        OptionValue<T> option = requireOption(key);
        option.set(option.option().defaultValue());
        applyOption(option);
        return this;
    }

    /**
     * 将所有已注册的选项重置到默认值并应用它们.
     */
    public ThemeManager resetOptions() {
        for (OptionValue<?> option : options.values()) {
            option.reset();
        }
        applyOptions();
        return this;
    }

    /**
     * 通过解开所有内部的监听器来解除这个管理器.
     */
    public void dispose() {
        Window.getWindows().removeListener(windowListener);
        themeProperty.removeListener(themeListener);

        sceneListeners.forEach((window, listener) ->
            window.sceneProperty().removeListener(listener));
        sceneListeners.clear();
    }

    //*************************************************************************

    private void applyTheme(Theme theme) {
        if (modules.isEmpty()) {
            Application.setUserAgentStylesheet(theme.getUserAgentStylesheet());
        } else {
            Application.setUserAgentStylesheet(theme.getUserAgentStylesheet(modules));
        }
    }

    // 对所有开放场景应用一个单一的选项值。
    private void applyOption(OptionValue<?> value) {
        var theme = themeProperty.get();
        for (Scene scene : getScenes()) {
            value.apply(theme, scene);
        }
    }

    // 将所有已注册的选项应用到特定场景。
    private void applyOptions(Scene scene) {
        Theme theme = themeProperty.get();
        for (var option : options.values()) {
            option.apply(theme, scene);
        }
    }

    // 将所有已注册的选项应用到所有开放场景中。
    private void applyOptions() {
        for (var scene : getScenes()) {
            applyOptions(scene);
        }
    }

    // 找到选项包或丢出例外。
    @SuppressWarnings("unchecked")
    private <T> OptionValue<T> requireOption(ThemeOption.Key<T> key) {
        OptionValue<?> option = options.get(key);
        if (option == null) {
            throw new IllegalArgumentException("Option not registered: " + key);
        }
        return (OptionValue<T>) option;
    }

    // 存储一个选项及其当前值的内部包装器。
    private static final class OptionValue<T> {

        private final ThemeOption<T> option;
        private @Nullable T value;

        OptionValue(ThemeOption<T> option, @Nullable T value) {
            this.option = option;
            this.value = value;
        }

        public ThemeOption<T> option() {
            return option;
        }

        public @Nullable T get() {
            return value;
        }

        public void set(@Nullable T value) {
            this.value = value;
        }

        public void reset() {
            this.value = option.defaultValue();
        }

        public void apply(Theme theme, Scene scene) {
            option.apply(new Change<>(theme, value, scene));
        }
    }

    //*************************************************************************

    /**
     * 携带选项更改特定场景的数据.
     *
     * @param theme 活动主题
     * @param value 当前选项值
     * @param scene 正在更新的目标场景
     * @param <T>   选项值类型
     */
    public record Change<T>(Theme theme, @Nullable T value, Scene scene) {

        /**
         * 在场景根上应用或替换动态 CSS 样式表.
         *
         * <p>If the value is present, the generated CSS is encoded and appended or updated in place.
         * If the value is {@code null}, any previously added CSS with the same identifier is removed.
         *
         * @param id            唯一选项标识符
         * @param scene         目标场景
         * @param styleSupplier 函数从选项值生成 plain CSS
         */
        public void applyStylesheet(String id, Scene scene, Function<T, String> styleSupplier) {
            applyStylesheet(id, scene.getRoot(), styleSupplier);
        }

        /**
         * 在父节点上应用或替换动态 CSS 样式表。
         *
         * <p>If the value is present, the generated CSS is encoded and appended or updated in place.
         * If the value is {@code null}, any previously added CSS with the same identifier is removed.
         *
         * @param id            唯一选项标识符
         * @param node          目标父节点
         * @param styleSupplier 函数从选项值生成 plain CSS
         */
        public void applyStylesheet(String id, Parent node, Function<T, String> styleSupplier) {
            var stylesheets = node.getStylesheets();
            String marker = "/*option:" + id + "*/";

            int index = -1;
            for (int i = 0; i < stylesheets.size(); i++) {
                if (stylesheets.get(i).endsWith(marker)) {
                    index = i;
                    break;
                }
            }

            if (value != null) {
                String css = Styles.encode(styleSupplier.apply(value) + "\n" + marker);

                if (index != -1) {
                    stylesheets.set(index, css);
                } else {
                    stylesheets.add(css);
                }
            } else if (index != -1) {
                stylesheets.remove(index);
            }
        }
    }
    //endregion
}