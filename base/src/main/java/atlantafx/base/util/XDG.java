/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import org.jspecify.annotations.Nullable;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Implements the standard directories defined by the XDG Base Directory Specification,
 * with cross-platform resolutions for macOS and Windows.
 *
 * <p>The XDG Base Directory Specification defines standard paths for storing user-specific files,
 * configurations, cache, and other data in Unix-like systems. This enumeration contains constants
 * for all standard and some additional (non-standard) directories defined in the XDG specification.
 * On non-Linux platforms (macOS, Windows), these locations are automatically mapped to native OS
 * directories if explicit {@code $XDG_*} environment variables are not set.
 *
 * <p>For user directories such as {@code Desktop} or {@code Documents}, which may have localized names,
 * parsing of the {@code user-dirs.dirs} file is implemented.
 *
 * <pre>{@code
 * | Environment Variable | OS      | Path                                   |
 * |----------------------|---------|----------------------------------------|
 * | $XDG_DATA_HOME       | Linux   | $HOME/.local/share                     |
 * |                      | Windows | %APPDATA% → $HOME/AppData/Roaming      |
 * |                      | macOS   | $HOME/Library/Application Support      |
 * | $XDG_CONFIG_HOME     | Linux   | $HOME/.config                          |
 * |                      | Windows | %APPDATA% → $HOME/AppData/Roaming      |
 * |                      | macOS   | $HOME/Library/Application Support      |
 * | $XDG_CACHE_HOME      | Linux   | $HOME/.cache                           |
 * |                      | Windows | %LOCALAPPDATA% → $HOME/AppData/Local   |
 * |                      | macOS   | $HOME/Library/Caches                   |
 * | $XDG_STATE_HOME      | Linux   | $HOME/.local/state                     |
 * |                      | Windows | %LOCALAPPDATA% → $HOME/AppData/Local   |
 * |                      | macOS   | $HOME/Library/Application Support      |
 * | $XDG_RUNTIME_DIR     | Linux   | $HOME/.local/run                       |
 * |                      | Windows | %LOCALAPPDATA% → $HOME/AppData/Local   |
 * |                      | macOS   | $HOME/Library/Application Support/run  |
 * | $XDG_DATA_DIRS       | Linux   | /usr/local/share : /usr/share          |
 * |                      | Windows | %PROGRAMDATA% → C:\ProgramData         |
 * |                      | macOS   | /Library/Application Support           |
 * | $XDG_CONFIG_DIRS     | Linux   | /etc/xdg                               |
 * |                      | Windows | %PROGRAMDATA% → C:\ProgramData         |
 * |                      | macOS   | /Library/Application Support           |
 * | $XDG_DESKTOP_DIR     | Any     | $HOME/Desktop                          |
 * | $XDG_DOCUMENTS_DIR   | Any     | $HOME/Documents                        |
 * | $XDG_DOWNLOAD_DIR    | Any     | $HOME/Downloads                        |
 * | $XDG_MUSIC_DIR       | Any     | $HOME/Music                            |
 * | $XDG_PICTURES_DIR    | Any     | $HOME/Pictures                         |
 * | $XDG_PUBLICSHARE_DIR | Any     | $HOME/Public                           |
 * | $XDG_TEMPLATES_DIR   | Any     | $HOME/Templates                        |
 * | $XDG_VIDEOS_DIR      | Linux   | $HOME/Videos                           |
 * |                      | Windows | $HOME/Videos                           |
 * |                      | macOS   | $HOME/Movies                           |
 * }</pre>
 *
 * <p>This enum is inherently thread-safe and acts as a singleton for accessing application directories.
 *
 * <p><b>Usage Examples:</b>
 *
 * <pre>{@code
 * // Obtain path to the data home directory.
 * Path dataDir = XDG.DATA_HOME.path();
 *
 * // Resolve path to the app config directory.
 * Path configDir = XDG.CONFIG_HOME.resolve("myapp", "templates");
 * }</pre>
 *
 * <p>In addition, you can implement your own {@link Resolver} to customize how directories
 * are resolved for a specific use case.
 *
 * @see <a href="https://specifications.freedesktop.org/basedir-spec/basedir-spec-latest.html">
 * XDG Base Directory Specification</a>
 *
 * @see <a href="https://www.freedesktop.org/wiki/Software/xdg-user-dirs/">xdg-user-dirs</a>
 *
 */
public enum XDG {

    /**
     * 用户主目录的路径.
     * 通常对应于Windows上的{@code $HOME}环境变量(或{@code %USERPROFILE%}).
     */
    HOME,

    /**
     * 相对于应当存储用户特定数据文件的基础目录.
     *
     * <p>此目录由 {@code $XDG_DATA_HOME} 环境变量定义.
     * 如果变量没有设定,则应当使用等于 {@code $HOME/.local/share} 的默认值。
     *
     * <p><b>平台后备值（环境变量缺失时）：</b>
     * <ul>
     *   <li>macOS: {@code $HOME/Library/Application Support}</li>
     *   <li>Windows: {@code %APPDATA%} or {@code $HOME/AppData/Roaming}</li>
     * </ul>
     */
    DATA_HOME,

    /**
     * 相对于应当写入用户特定配置文件的基础目录。
     *
     * <p>此目录由 {@code $XDG_CONFIG_HOME} 环境变量定义.
     * 如果变量没有设定,则应当使用等于 {@code $HOME/.config} 的默认值。
     *
     * <p><b>平台后备值（环境变量缺失时）：</b>
     * <ul>
     *   <li>macOS: {@code $HOME/Library/Application Support}</li>
     *   <li>Windows: {@code %APPDATA%} or {@code $HOME/AppData/Roaming}</li>
     * </ul>
     */
    CONFIG_HOME,

    /**
     * 相对于用户特定非必要(cached)数据应当写入的基础目录.
     *
     * <p>此目录由 {@code $XDG_CACHE_HOME} 环境变量定义.
     * 如果变量没有设定,则应当使用等于 {@code $HOME/.cache} 的默认值。
     *
     * <p><b>平台后备值（环境变量缺失时）：</b>
     * <ul>
     *   <li>macOS: {@code $HOME/Library/Caches}</li>
     *   <li>Windows: {@code %LOCALAPPDATA%} or {@code $HOME/AppData/Local}</li>
     * </ul>
     */
    CACHE_HOME,

    /**
     * 相对于应当存储用户特定状态文件的基础目录。
     *
     * <p>此目录由 {@code $XDG_STATE_HOME} 环境变量定义.
     * 如果变量没有设定,则应当使用等于 {@code ~/.local/state} 的默认值。
     *
     * <p><b>平台后备值（环境变量缺失时）：</b>
     * <ul>
     *   <li>macOS: {@code $HOME/Library/Application Support}</li>
     *   <li>Windows: {@code %LOCALAPPDATA%} or {@code $HOME/AppData/Local}</li>
     * </ul>
     */
    STATE_HOME,

    /**
     * 相对于用户特定非必要的运行时文件的基础目录
     * 以及其它文件对象(如套接字、命名管等)应当被存储。
     *
     * <p>此目录由 {@code $XDG_RUNTIME_DIR} 环境变量定义.
     * 如果变量未设定, 应用程序应返回到替换目录
     * 拥有类似能力。
     *
     * <p> 应用程序应使用此目录进行通信和同步
     * 不应在其中放置更大的文件,因为它可能居住在
     * 运行时间内存, 且不能被交换到磁盘。
     *
     * <p><b>平台后备值（环境变量缺失时）：</b>
     * <ul>
     *   <li>Linux 默认：{@code $HOME/.local/run}</li>
     *   <li>macOS: {@code $HOME/Library/Application Support/run}</li>
     *   <li>Windows: {@code %LOCALAPPDATA%} or {@code $HOME/AppData/Local}</li>
     * </ul>
     */
    RUNTIME_DIR,

    /**
     * 用于搜索数据文件的首选目录集
     * 除{@link #DATA_HOME}基础目录外.
     *
     * <p>此套目录由 {@code $XDG_DATA_DIRS} 环境定义。
     * 变量。如果变量未设定,则将使用的默认目录为
     * 以{@code /usr/local/share}和{@code /usr/share}为序。
     *
     * <p> {@link #DATA_HOME}目录被认为比任何一种目录更为重要。
     * DATA_DIRS 定义的目录。因此, 用户数据文件应该是
     * 如果可能,则与{@link #DATA_HOME}目录相对写。
     *
     * <p><b>平台后备值（环境变量缺失时）：</b>
     * <ul>
     *   <li>macOS: {@code /Library/Application Support}</li>
     *   <li>Windows: {@code %PROGRAMDATA%} or {@code C:\ProgramData}</li>
     * </ul>
     */
    DATA_DIRS,

    /**
     * 用于搜索配置文件的首选目录集
     * 除{@link #CONFIG_HOME}基础目录外.
     *
     * <p>此套目录由 {@code $XDG_CONFIG_DIRS} 环境定义。
     * 变量。如果变量未设定,则应当使用等于 {@code /etc/xdg} 的默认值。
     *
     * <p> {@link #CONFIG_HOME}目录被认为比任何一种目录更为重要。
     * CONFIG_DIRS 定义的目录。因此, 用户配置文件应该是
     * 如果可能,则与{@link #CONFIG_HOME}目录相对写。
     *
     * <p><b>平台后备值（环境变量缺失时）：</b>
     * <ul>
     *   <li>macOS: {@code /Library/Application Support}</li>
     *   <li>Windows: {@code %PROGRAMDATA%} or {@code C:\ProgramData}</li>
     * </ul>
     */
    CONFIG_DIRS,

    //*************************************************************************
    // 用户目录常数( 顺序事项,见 isUserDirectory ())
    //*************************************************************************

    /**
     * 用户桌面目录.
     *
     * <p>此目录一般由 {@code $XDG_DESKTOP_DIR} 变量定义。
     * in the {@code user-dirs.dirs} configuration file.
     *
     * <p> Fallback: {@code $HOME/Desktop} (在 macOS 上和Windows地图直接通向此路径).
     */
    DESKTOP_DIR,

    /**
     * 用户文档目录.
     *
     * <p>此目录一般由 {@code $XDG_DOCUMENTS_DIR} 变量定义。
     * in the {@code user-dirs.dirs} configuration file.
     *
     * <p> Fallback: {@code $HOME/Documents} (在 macOS 上和Windows地图直接通向此路径).
     */
    DOCUMENTS_DIR,

    /**
     * 用户下载目录.
     *
     * <p>此目录一般由 {@code $XDG_DOWNLOAD_DIR} 变量定义。
     * in the {@code user-dirs.dirs} configuration file.
     *
     * <p> Fallback: {@code $HOME/Downloads} (在 macOS 上和Windows地图直接通向此路径).
     */
    DOWNLOAD_DIR,

    /**
     * 用户音乐目录.
     *
     * <p>此目录一般由 {@code $XDG_MUSIC_DIR} 变量定义。
     * in the {@code user-dirs.dirs} configuration file.
     *
     * <p> Fallback: {@code $HOME/Music} (在 macOS 上和Windows地图直接通向此路径).
     */
    MUSIC_DIR,

    /**
     * 用户图片目录.
     *
     * <p>此目录一般由 {@code $XDG_PICTURES_DIR} 变量定义。
     * in the {@code user-dirs.dirs} configuration file.
     *
     * <p> Fallback: {@code $HOME/Pictures} (在 macOS 上和Windows地图直接通向此路径).
     */
    PICTURES_DIR,

    /**
     * 用户公用共享目录.
     *
     * <p>此目录一般由 {@code $XDG_PUBLICSHARE_DIR} 变量定义。
     * in the {@code user-dirs.dirs} configuration file.
     *
     * <p> Fallback: {@code $HOME/Public} (在 macOS 上和Windows地图直接通向此路径).
     */
    PUBLICSHARE_DIR,

    /**
     * 用户模板目录.
     *
     * <p>此目录一般由 {@code $XDG_TEMPLATES_DIR} 变量定义。
     * in the {@code user-dirs.dirs} configuration file.
     *
     * <p> Fallback: {@code $HOME/Templates} (在 macOS 上和Windows地图直接通向此路径).
     */
    TEMPLATES_DIR,

    /**
     * 用户视频目录.
     *
     * <p>此目录一般由 {@code $XDG_VIDEOS_DIR} 变量定义。
     * in the {@code user-dirs.dirs} configuration file.
     *
     * <p> 背面: {@code $HOME/Videos} (在 macOS 地图上到 {@code $HOME/Movies}).
     */
    VIDEOS_DIR;

    private static final System.Logger LOGGER = System.getLogger(XDG.class.getName());
    private static volatile Resolver RESOLVER = createDefaultResolver();

    /**
     * 返回此目录相关的环境变量名称。
     *
     * <p>对于 {@link #HOME},此返回 {@code "HOME"}。对于所有其他目录常数,
     * 它预先将{@code "XDG_"}加到enum常数名(e.g.,{@code "XDG_DATA_HOME"})上。
     *
     * @return 相应的环境变量名称
     */
    public String env() {
        return this != HOME ? "XDG_" + name() : name();
    }

    /**
     * Gets the current platform {@link Resolver} instance used to resolve paths.
     *
     * @return 活动解析器
     */
    public static Resolver getResolver() {
        return RESOLVER;
    }

    /**
     * 设置自定义平台 {@link Resolver}.
     *
     * <p>这个方法允许压倒默认 OS 分辨率逻辑.
     *
     * @param resolver 要使用的解析器执行
     */
    public static void setResolver(Resolver resolver) {
        RESOLVER = resolver;
    }

    /**
     * 确定并返回此 XDG目录的绝对基础路径
     * 使用活动 {@link Resolver}.
     *
     * @return 此目录常数的解析路径
     * @throws IllegalArgumentException 如果调用多方向常数,如 {@link #DATA_DIRS}
     *                                  或 {@link #CONFIG_DIRS} (改为使用 {@link #query(Path)})
     */
    public Path path() {
        return RESOLVER.get(this);
    }

    /**
     * 解析给定的相对子路径与此 XDG目录的基路径相抗.
     *
     * @param subpath 附加的相对路径
     * @return 如果 {@code subpath}为 {@code null} , 或将底线和子线连接在一起的已解决路径
     */
    public Path resolve(@Nullable Path subpath) {
        Path base = RESOLVER.get(this);
        if (subpath == null) {
            return base;
        }

        return base.resolve(subpath);
    }

    /**
     * 确定路径段的顺序与此 XDG目录的基础路径相对应。
     *
     * <p> 溶解时会忽略 {@code subpath} 中的"平空"或"只白空"元素.
     *
     * @param subpath 与基础路径结合的路径段数组
     * @return 合并解析路径
     */
    public Path resolve(String... subpath) {
        Path base = RESOLVER.get(this);
        return combine(base, subpath);
    }

    /**
     * 通过附加指定的子路径查询已有文件或目录
     * 以选中此 XDG目录中定义的所有候选基础路径,过滤出不存在的路径.
     *
     * <p>此方法用于像 {@link #DATA_DIRS} 这样的多目录搜索路径
     * 和{@link #CONFIG_DIRS},但也为单行本基地工作。
     *
     * @param subpath 在基准目录中查找的相对路径, 或 {@code null}
     *                直接查询基准目录
     * @return 文件系统中目前存在的绝对 {@link Path} 实例流
     */
    public Stream<Path> query(@Nullable Path subpath) {
        Stream<Path> baseStream = RESOLVER.stream(this);
        if (subpath == null) {
            return baseStream;
        }

        return baseStream.map(base -> base.resolve(subpath)).filter(Files::exists);
    }

    /**
     * 通过附加给定的路径段序列查询已有文件或目录
     * 以选中此 XDG目录中定义的所有候选基础路径,过滤出不存在的路径。
     *
     * <p>在 {@code subpath} 中的平分或只白空的元素在分段组合时被忽略.
     *
     * @param subpath 在基准目录中查找的路径块,或 {@code null}/空
     *                直接查询基准目录
     * @return 文件系统中目前存在的绝对 {@link Path} 实例流
     */
    public Stream<Path> query(String @Nullable ... subpath) {
        if (subpath == null || subpath.length == 0) {
            return query((Path) null);
        }

        return query(combine(Path.of(""), subpath));
    }

    /**
     * Checks whether this directory constant represents a user directory (such as {@link #DESKTOP_DIR},
     * {@link #DOCUMENTS_DIR}等)而不是一个基准规格目录(如 {@link #DATA_HOME}).
     *
     * @return {@code true}如果此常量是一个用户目录; {@code false}否则
     */
    public boolean isUserDirectory() {
        return this.ordinal() >= XDG.DESKTOP_DIR.ordinal();
    }

    //*************************************************************************

    private static Resolver createDefaultResolver() {
        if (OS.isWindows()) {
            return new WindowsResolver();
        }
        if (OS.isMac()) {
            return new MacResolver();
        }
        if (OS.isUnix()) {
            return new LinuxResolver();
        }

        String name = System.getProperty("os.name", "unknown");
        String arch = System.getProperty("os.arch", "unknown");
        String version = System.getProperty("os.version", "unknown");
        String msg = String.format(
            "Failed to initialize XDG resolver: Operating system '%s' (arch: %s, version: %s) is not supported. "
                + "Custom platform resolvers must be registered manually via XDG.setResolver(...).",
            name, arch, version
        );
        LOGGER.log(System.Logger.Level.ERROR, msg);

        return new LinuxResolver();
    }

    private static Path combine(Path base, String @Nullable [] subpath) {
        if (subpath == null || subpath.length == 0) {
            return base;
        }

        Path result = base;
        for (var sub : subpath) {
            if (!sub.trim().isEmpty()) {
                result = result.resolve(sub);
            }
        }

        return result;
    }

    /**
     * Defines the resolution strategy for XDG directory paths across different operating systems.
     *
     * <p> 实施负责将{@link XDG}目录常数映射到特定平台
     * 绝对路径,尊重环境变量、系统属性和平台特定性
     * 退缩策略。
     */
    public interface Resolver {

        /**
         * 决定给定的 XDG目录常数的单一主绝对路径.
         *
         * @param xdg 的 XDG目录常数以解析
         * @return 已解决的绝对{@link Path}
         * @throws IllegalArgumentException 如果调用多方向常数,如
         *                                  {@link XDG#DATA_DIRS} or {@link XDG#CONFIG_DIRS}
         */
        Path get(XDG xdg);

        /**
         * 将给定的 XDG目录常数确定为流.
         *
         * <p>对于像 {@link XDG#DATA_DIRS} 和 {@link XDG#CONFIG_DIRS} 这样的多方向常数,此返回
         * 全部按偏好顺序配置了候选位置。对于单一方向常数,此返回
         * 一个只包含主目录的流。
         *
         * @param xdg 的 XDG目录常数以解析
         * @return 给定目录常数的候选路径流
         */
        Stream<Path> stream(XDG xdg);

        /**
         * 获取指定环境变量的值.
         *
         * <p> 这种方法提供了{@link System#getenv(String)} 之上的抽象,以便利
         * 在模拟环境配置下进行模拟和测试。
         *
         * @param name 环境变量的名称
         * @return 变量的字符串值,或 {@code null}如果未定义
         */
        default @Nullable String getEnv(String name) {
            return System.getenv(name);
        }

        /**
         * 获取指定的系统属性的值.
         *
         * <p> 这种方法提供了{@link System#getProperty(String)} 之上的抽象,以便利
         * 在模拟系统属性配置下进行模拟和测试。
         *
         * @param name 系统属性名称
         * @return the string value of the property, or {@code null} if not defined
         */
        default @Nullable String getProperty(String name) {
            return System.getProperty(name);
        }

        /**
         * 决定用户主目录.
         *
         * <p>主目录首先从 {@code user.home} 系统属性中检索,
         * 如果未配置或为空,则会倒入 {@code HOME} 环境变量。
         * 如果两者均不产生有效值,则会回落到当前目录 ({@code "."}).
         * 由此产生的道路是绝对的。
         *
         * @return 代表用户主目录的绝对 {@link Path}
         */
        default Path getHome() {
            String home = getProperty("user.home");
            if (home == null || home.trim().isEmpty()) {
                home = getEnv("HOME");
            }
            if (home == null || home.trim().isEmpty()) {
                home = ".";
            }

            Path path = Paths.get(home);
            return path.isAbsolute() ? path : path.toAbsolutePath();
        }

        /**
         * 为 XDG目录确定一个来自相应环境变量的单一路径.
         *
         * <p>根据 XDG 基础目录规格,如果环境变量包含一个
         * 相对路径或为未定/空,必须被忽略,此方法返回 {@code null}。
         *
         * @param xdg XDG目录常数,其环境变量应读取
         * @return 如果环境变量被设定为有效的绝对路径,则绝对{@link Path},
         *         或{@code null}否则。
         */
        default @Nullable Path resolve(XDG xdg) {
            if (xdg == HOME) { // special case for $HOME
                return getHome();
            }

            String env = getEnv(xdg.env());
            if (env == null || env.trim().isEmpty()) {
                return null;
            }

            Path path = Paths.get(env); // according to the XDG, relative paths are ignored
            return path.isAbsolute() ? path : null;
        }

        /**
         * 确定一个搜索-路径环境变量的路径列表( 以 {@link File#pathSeparator}为限制)。
         *
         * <p>根据 XDG 规格,变量内空出路径条目和相对路径被忽略.
         *
         * @param xdg XDG目录常数,其环境变量应被解析为列表
         * @return 环境变量中定义的绝对 {@link Path} 对象列表,
         *         or {@code null} if no valid absolute paths were found
         */
        default @Nullable List<Path> resolveList(XDG xdg) {
            if (xdg == HOME) { // special case for $HOME
                return List.of(getHome());
            }

            String env = getEnv(xdg.env());
            if (env == null || env.trim().isEmpty()) {
                return null;
            }

            String[] split = env.split(File.pathSeparator);
            var result = new ArrayList<Path>(split.length);
            for (var p : split) {
                if (!p.trim().isEmpty()) {
                    Path path = Paths.get(p);
                    if (path.isAbsolute()) {
                        result.add(path); // according to the XDG, relative paths are ignored
                    }
                }
            }

            return result.isEmpty() ? null : result;
        }
    }

    //region IMPLEMENTATIONS
    //*************************************************************************
    record WindowsResolver() implements Resolver {

        @Override
        public Path get(XDG xdg) {
            Path path = resolve(xdg);
            if (path != null) {
                return path;
            }

            return switch (xdg) {
                case HOME -> getHome();
                case DATA_HOME, CONFIG_HOME -> {
                    String appData = getEnv("APPDATA");
                    yield (appData != null && !appData.isEmpty())
                        ? Paths.get(appData)
                        : getHome().resolve("AppData/Roaming");
                }
                case CACHE_HOME, STATE_HOME, RUNTIME_DIR -> {
                    String localAppData = getEnv("LOCALAPPDATA");
                    yield (localAppData != null && !localAppData.isEmpty())
                        ? Paths.get(localAppData)
                        : getHome().resolve("AppData/Local");
                }
                case DESKTOP_DIR -> getHome().resolve("Desktop");
                case DOCUMENTS_DIR -> getHome().resolve("Documents");
                case DOWNLOAD_DIR -> getHome().resolve("Downloads");
                case MUSIC_DIR -> getHome().resolve("Music");
                case PICTURES_DIR -> getHome().resolve("Pictures");
                case PUBLICSHARE_DIR -> getHome().resolve("Public");
                case TEMPLATES_DIR -> getHome().resolve("Templates");
                case VIDEOS_DIR -> getHome().resolve("Videos");
                case DATA_DIRS, CONFIG_DIRS -> throw new IllegalArgumentException(String.format(
                    "%s contains multiple directories separated by '%s'. Use XDG.%s.query(...) to search within them.",
                    xdg, File.pathSeparator, xdg
                ));
            };
        }

        @Override
        public Stream<Path> stream(XDG xdg) {
            List<Path> paths = resolveList(xdg);
            if (paths == null) {
                String progData = getEnv("PROGRAMDATA");
                paths = switch (xdg) {
                    case DATA_DIRS, CONFIG_DIRS -> List.of(
                        progData != null && !progData.isEmpty()
                            ? Paths.get(progData)
                            : Paths.get("C:\\ProgramData")
                    );
                    default -> List.of(get(xdg));
                };
            }
            return paths.stream().filter(Files::isDirectory);
        }
    }

    record MacResolver() implements Resolver {

        @Override
        public Path get(XDG xdg) {
            Path path = resolve(xdg);
            if (path != null) {
                return path;
            }

            return switch (xdg) {
                case HOME -> getHome();
                case DATA_HOME, CONFIG_HOME, STATE_HOME -> getHome().resolve("Library/Application Support");
                case CACHE_HOME -> getHome().resolve("Library/Caches");
                case RUNTIME_DIR -> getHome().resolve("Library/Application Support/run");
                case DESKTOP_DIR -> getHome().resolve("Desktop");
                case DOCUMENTS_DIR -> getHome().resolve("Documents");
                case DOWNLOAD_DIR -> getHome().resolve("Downloads");
                case MUSIC_DIR -> getHome().resolve("Music");
                case PICTURES_DIR -> getHome().resolve("Pictures");
                case PUBLICSHARE_DIR -> getHome().resolve("Public");
                case TEMPLATES_DIR -> getHome().resolve("Templates");
                case VIDEOS_DIR -> getHome().resolve("Movies");
                case DATA_DIRS, CONFIG_DIRS -> throw new IllegalArgumentException(String.format(
                    "%s contains multiple directories separated by '%s'. Use XDG.%s.query(...) to search within them.",
                    xdg, File.pathSeparator, xdg
                ));
            };
        }

        @Override
        public Stream<Path> stream(XDG xdg) {
            List<Path> paths = resolveList(xdg);
            if (paths == null) {
                paths = switch (xdg) {
                    case DATA_DIRS, CONFIG_DIRS -> List.of(Paths.get("/Library/Application Support"));
                    default -> List.of(get(xdg));
                };
            }
            return paths.stream().filter(Files::isDirectory);
        }
    }

    record LinuxResolver() implements Resolver {

        private static volatile @Nullable Map<String, Path> USER_DIRS;

        @Override
        public Path get(XDG xdg) {
            if (xdg.isUserDirectory()) {
                Path userDir = getUserDirs().get(xdg.env());
                if (userDir != null) {
                    return userDir;
                }
            }

            Path path = resolve(xdg);
            if (path != null) {
                return path;
            }

            return switch (xdg) {
                case HOME -> getHome();
                case DATA_HOME -> getHome().resolve(".local/share");
                case CONFIG_HOME -> getHome().resolve(".config");
                case CACHE_HOME -> getHome().resolve(".cache");
                case STATE_HOME -> getHome().resolve(".local/state");
                case RUNTIME_DIR -> getHome().resolve(".local/run");
                case DESKTOP_DIR -> getHome().resolve("Desktop");
                case DOCUMENTS_DIR -> getHome().resolve("Documents");
                case DOWNLOAD_DIR -> getHome().resolve("Downloads");
                case MUSIC_DIR -> getHome().resolve("Music");
                case PICTURES_DIR -> getHome().resolve("Pictures");
                case PUBLICSHARE_DIR -> getHome().resolve("Public");
                case TEMPLATES_DIR -> getHome().resolve("Templates");
                case VIDEOS_DIR -> getHome().resolve("Videos");
                case DATA_DIRS, CONFIG_DIRS -> throw new IllegalArgumentException(String.format(
                    "%s contains multiple directories separated by '%s'. Use XDG.%s.query(...) to search within them.",
                    xdg, File.pathSeparator, xdg
                ));
            };
        }

        @Override
        public Stream<Path> stream(XDG xdg) {
            List<Path> paths = resolveList(xdg);
            if (paths == null) {
                paths = switch (xdg) {
                    case DATA_DIRS -> List.of(
                        Paths.get("/usr/local/share/"),
                        Paths.get("/usr/share/")
                    );
                    case CONFIG_DIRS -> List.of(Paths.get("/etc/xdg"));
                    default -> List.of(get(xdg));
                };
            }
            return paths.stream().filter(Files::isDirectory);
        }

        private Map<String, Path> getUserDirs() {
            Map<String, Path> userDirs = USER_DIRS;
            if (userDirs == null) {
                synchronized (LinuxResolver.class) {
                    userDirs = USER_DIRS;
                    if (userDirs == null) {
                        USER_DIRS = userDirs = parseUserDirs();
                    }
                }
            }
            return userDirs;
        }

        private Map<String, Path> parseUserDirs() {
            Path configHome = resolve(CONFIG_HOME);
            if (configHome == null) {
                configHome = getHome().resolve(".config");
            }

            Path userDirsFile = configHome.resolve("user-dirs.dirs");
            if (!Files.exists(userDirsFile)) {
                return Map.of();
            }

            var map = new HashMap<String, Path>();
            try (var reader = Files.newBufferedReader(userDirsFile)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }

                    int separatorPos = line.indexOf('=');
                    if (separatorPos <= 0) {
                        continue;
                    }

                    String key = line.substring(0, separatorPos).trim();
                    String val = line.substring(separatorPos + 1).trim();

                    if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                        val = val.substring(1, val.length() - 1);
                    }

                    String home = getHome().toString();
                    if (val.startsWith("$HOME")) {
                        val = home + val.substring(5);
                    } else if (val.startsWith("${HOME}")) {
                        val = home + val.substring(7);
                    }

                    Path path = Paths.get(val);

                    if (path.isAbsolute()) { // according to the XDG, relative paths are ignored
                        for (XDG xdg : values()) {
                            if (xdg.isUserDirectory() && xdg.env().equals(key)) {
                                map.put(xdg.env(), path);
                                break;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                var msg = String.format(
                    "Failed to parse user-dirs.dirs at %s. User directory shortcuts will not be available.",
                    userDirsFile
                );
                LOGGER.log(System.Logger.Level.WARNING, msg, e);
                return Map.of();
            }

            return map;
        }

        static void resetUserDirs() {
            synchronized (LinuxResolver.class) {
                USER_DIRS = null;
            }
        }
    }
    //endregion
}