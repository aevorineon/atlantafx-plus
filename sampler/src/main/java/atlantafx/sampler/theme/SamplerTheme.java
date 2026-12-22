/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.theme;

import atlantafx.base.theme.Theme;
import atlantafx.sampler.FileResource;
import atlantafx.sampler.Launcher;
import fr.brouillard.oss.cssfx.CSSFX;
import javafx.application.Application;
import javafx.scene.Scene;
import org.jspecify.annotations.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static atlantafx.sampler.Launcher.IS_DEV_MODE;
import static atlantafx.sampler.Resources.resolve;
import static atlantafx.sampler.theme.ThemeManager.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

/**
 * {@link Theme} 装饰器可以围绕一些JavaFX CSS 限制工作.
 * <br/><br/>
 * JavaFX doesn't provide the theme API. Moreover, there is no such notion, it's called
 * “用户代理样式表” 更改平台样式表有两种方法:
 * <ul>
 * <li>{@link Scene#setUserAgentStylesheet(String)}</li>
 * <li>{@link Application#setUserAgentStylesheet(String)}</li>
 * </ul>
 * 第一种是可观察到的,而后者则不是。两者都未能提供热重装
 * {@link CSSFX}. This means that if we'd set up some CSS file as the platform stylesheet
 * 然后更改( 重新编译) 该文件,不会发生任何事。
 * <br/><br/>
 * 要围绕这个问题开展工作,我们使用dev模式的把戏。在这个模式中,我们设置了假面样式表。
 * ,而将实际主题 CSS 添加到 {@link Scene#getStylesheets()} 中
 * along with app own stylesheet. When CSSFX detects any of those CSS files changes, it forces
 * 可观测列表更新,从而用修改重新加载 CSS。
 * <br/><br/>
 * 另外,请注意,使用{@link Application#setUserAgentStylesheet(String)}时,一些样式没有被应用.
 * E.g. JavaFX 忽略了 Ikonli -fx-icon-color 和 -fx-icon-size 属性,但对于一个未知的属性
 * 说明为什么当相同的样式表通过{@link Scene#getStylesheets()}设置时,它们不会被忽略。
 * </p>
 */
public final class SamplerTheme implements Theme {

    private static final int PARSE_LIMIT = 250;
    private static final Pattern COLOR_PATTERN =
        Pattern.compile("\s*?(-color-(fg|bg|accent|success|danger|warning)-.+?):\s*?(.+?);");

    private final Theme theme;

    private @Nullable FileTime lastModified;
    private @Nullable Map<String, String> colors;

    public SamplerTheme(Theme theme) {
        Objects.requireNonNull(theme);

        if (theme instanceof SamplerTheme) {
            throw new IllegalArgumentException("Sampler theme must not be wrapped into itself.");
        }

        this.theme = theme;
    }

    @Override
    public String getName() {
        return theme.getName();
    }

    // Application.setUserAgentStylesheet() only accepts URL (or URL string representation),
    // 任何外部文件路径都必须有“ file://”前缀
    @Override
    public String getUserAgentStylesheet() {
        return IS_DEV_MODE ? DUMMY_STYLESHEET : getResource().toURI().toString();
    }

    @Override
    public @Nullable String getUserAgentStylesheetBSS() {
        return theme.getUserAgentStylesheetBSS();
    }

    @Override
    public boolean isDarkMode() {
        return theme.isDarkMode();
    }

    public Set<String> getAllStylesheets() {
        return IS_DEV_MODE ? merge(getResource().toURI().toString(), APP_STYLESHEETS) : Set.of(APP_STYLESHEETS);
    }

    // 检查被包裹的主题是工程主题还是用户外部主题。
    public boolean isProjectTheme() {
        return PROJECT_THEMES.contains(theme.getClass());
    }

    // Tries to parse theme CSS and extract conventional looked-up colors. There are few limitations:
    // -不支持已修改的 CSS文件
    // -只有第一个PARSE_LIMIT行会被读取
    public Map<String, String> parseColors() throws IOException {
        FileResource file = getResource();
        return file.internal() ? parseColorsForClasspath(file) : parseColorsForFilesystem(file);
    }

    private Map<String, String> parseColors(BufferedReader br) throws IOException {
        Map<String, String> colors = new HashMap<>();

        String line;
        int lineCount = 0;

        while ((line = br.readLine()) != null) {
            Matcher matcher = COLOR_PATTERN.matcher(line);
            if (matcher.matches()) {
                colors.put(matcher.group(1), matcher.group(3));
            }

            lineCount++;
            if (lineCount > PARSE_LIMIT) {
                break;
            }
        }

        return colors;
    }

    private Map<String, String> parseColorsForClasspath(FileResource file) throws IOException {
        // 类路径资源是静态的, 无需多次解析项目主题
        if (colors != null) {
            return colors;
        }

        try (var br = new BufferedReader(new InputStreamReader(file.getInputStream(), UTF_8))) {
            colors = parseColors(br);
        }

        return colors;
    }

    private Map<String, String> parseColorsForFilesystem(FileResource file) throws IOException {
        // 如果文件自上次读取后没有更改, 返回缓存颜色
        FileTime fileTime = Files.getLastModifiedTime(file.toPath(), NOFOLLOW_LINKS);
        if (Objects.equals(fileTime, lastModified)) {
            return colors != null ? colors : Map.of();
        }

        try (var br = new BufferedReader(new InputStreamReader(file.getInputStream(), UTF_8))) {
            colors = parseColors(br);
        }

        // 在解析完成前不要节省时间
        // 记得可能最终出错的操作
        lastModified = fileTime;

        return colors;
    }

    public String getPath() {
        return getResource().toPath().toString();
    }

    public FileResource getResource() {
        if (!isProjectTheme()) {
            return FileResource.createExternal(theme.getUserAgentStylesheet());
        }

        FileResource classpathTheme = FileResource.createInternal(theme.getUserAgentStylesheet(), Theme.class);
        if (!IS_DEV_MODE) {
            return classpathTheme;
        }

        String filename = classpathTheme.getFilename();

        try {
            FileResource testTheme = FileResource.createInternal(
                resolve("theme-test/" + filename), Launcher.class
            );
            if (!testTheme.exists()) {
                throw new IOException();
            }
            return testTheme;
        } catch (Exception e) {
            var failedPath = resolve("theme-test/" + filename);
            System.err.println(
                "[WARNING] Unable to find theme file \"" + failedPath + "\". Fall back to the classpath.");
            return classpathTheme;
        }
    }

    public Theme unwrap() {
        return theme;
    }

    @SafeVarargs
    private <T> Set<T> merge(T first, T... arr) {
        var set = new LinkedHashSet<T>();
        set.add(first);
        Collections.addAll(set, arr);
        return set;
    }
}
