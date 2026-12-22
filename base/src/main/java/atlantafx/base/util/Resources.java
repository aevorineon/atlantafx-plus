/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import org.jspecify.annotations.Nullable;

import java.io.InputStream;

/**
 * 用于在类路径或模块路径上加载可用的资源的功能类.
 */
public final class Resources {

    private Resources() {
        // utility
    }

    /**
     * 在指定的类路径位置查找并打开资源输入流。
     * Path normalization is applied automatically (leading slashes are stripped for ClassLoader lookup).
     *
     * <p> 查询顺序:
     * <ul>
     * <li>Thread Context ClassLoader (TCCL)
     * <li>Class-level ClassLoader ({@code Resources.class.getClassLoader()})
     * <li>System ClassLoader ({@code ClassLoader#getSystemResourceAsStream(String)})
     * </ul>
     *
     * <p> 摩多尔-帕斯行为:
     * <ul>
     * <li>当前模块:如果资源在包内,则返回{@code null}
     * 模块目录,除非附带的软件包无条件打开(通过{@code opens})
     * 在{@code module-info.java}中,或位于{@code root/META-INF/}目录。
     * <li> 外部模块:返回{@code null},除非目标模块
     * 明确打开包含资源的软件包。
     * </ul>
     *
     * @param path 相对或绝对类路径资源路径
     * @return 用于读取资源的 {@link InputStream},或 {@code null}如果路径
     *     空白, 无法找到资源, 或模块封装限制了访问
     */
    public static @Nullable InputStream getResourceAsStream(String path) {
        if (path.isBlank()) {
            return null;
        }

        String absPath = path.startsWith("/") ? path : "/" + path;

        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl != null) {
            InputStream is = cl.getResourceAsStream(absPath.substring(1));
            if (is != null) {
                return is;
            }
        }

        cl = Resources.class.getClassLoader();
        if (cl != null) {
            return cl.getResourceAsStream(absPath.substring(1));
        }

        return ClassLoader.getSystemResourceAsStream(absPath.substring(1));
    }
}
