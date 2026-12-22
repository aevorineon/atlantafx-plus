/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import atlantafx.base.util.Range;
import org.jspecify.annotations.Nullable;
import us.hebi.graalvm.reachability.annotations.Reachable;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Represents a theme manifest containing module line mappings and custom theme variables.
 *
 * <p>The manifest file uses an INI-like format with sections. Lines starting with {@code #} or {@code ;}
 * are treated as comments and ignored.
 *
 * <p>Supported sections:
 * <ul>
 * <li>{@code [modules]}: Maps module names to line ranges in the format {@code moduleName=start:end},
 *     where {@code start} and {@code end} are 0-based inclusive line numbers.
 * <li>{@code [variables]}: Contains arbitrary key-value pairs in the format {@code key=value}.
 * </ul>
 *
 * <p>Example manifest:
 * <pre>{@code
 * # manifest for styles.css
 * [modules]
 * root=0:128
 * button=130:250
 * tooltip=252:290
 *
 * [variables]
 * primaryColor=#3b82f6
 * fontSize=14px
 * }</pre>
 */
@Reachable(resources = "*.manifest")
public class ThemeManifest {

    protected static final String SECTION_MODULES = "[modules]";
    protected static final String SECTION_VARIABLES = "[variables]";

    protected SortedMap<String, Range> modules = Collections.emptySortedMap();
    protected SortedMap<String, Object> variables = Collections.emptySortedMap();

    /**
     * 构造一个新的,为空的 {@code ThemeManifest}.
     */
    public ThemeManifest() {
        // 默认构造方法
    }

    /**
     * 返回不可修改的模块排序图.
     *
     * @return 一个不可修改的 {@link SortedMap} 包含模块名称作为密钥
     *         及其作为数值的行范围
     */
    public SortedMap<String, Range> getModules() {
        return modules;
    }

    /**
     * 设置此显示的模块映射.
     *
     * @param modules 模块名称图到其行距,或 {@code null} 以清除模块
     */
    public void setModules(@Nullable Map<String, Range> modules) {
        if (modules == null || modules.isEmpty()) {
            this.modules = Collections.emptySortedMap();
            return;
        }

        Comparator<String> rangeComparator = Comparator
            .comparing((String k) -> modules.get(k))
            .thenComparing(k -> k);

        SortedMap<String, Range> sorted = new TreeMap<>(rangeComparator);
        sorted.putAll(modules);
        this.modules = Collections.unmodifiableSortedMap(sorted);
    }

    /**
     * 返回不可修改的主题变量排序图.
     *
     * @return 含有可变密钥及其值的不可修改 {@link SortedMap}
     */
    public SortedMap<String, Object> getVariables() {
        return variables;
    }

    /**
     * 设置此显示的主题变量.
     *
     * @param variables a map of key-value variable pairs, or {@code null} to clear variables
     */
    public void setVariables(@Nullable Map<String, Object> variables) {
        if (variables == null || variables.isEmpty()) {
            this.variables = Collections.emptySortedMap();
            return;
        }

        SortedMap<String, Object> sorted = new TreeMap<>(variables);
        this.variables = Collections.unmodifiableSortedMap(sorted);
    }

    /**
     * 返回指定模块名称的行范围.
     *
     * @param name 要检索的模块名称
     * @return 与给定的模块名称相连接的 {@link Range},或者如果该模块不存在, 则与该模块名称相连接的 {@code null}
     */
    public @Nullable Range getModule(@Nullable String name) {
        if (name == null) {
            return null;
        }
        return modules.get(name);
    }

    /**
     * 返回指定主题变量的值.
     *
     * @param key 要检索的变量名称
     * @return 如果变量不存在,则与给定的密钥相关的值,或 {@code null}
     */
    public @Nullable Object getVariable(@Nullable String key) {
        if (key == null) {
            return null;
        }
        return variables.get(key);
    }

    @Override
    public String toString() {
        return "ThemeManifest{"
            + "modules=" + modules
            + ", variables=" + variables
            + '}';
    }

    /**
     * 读取和剖析来自指定输入流的主题.
     *
     * @param is 要读取的输入流
     * @throws IOException 处理过程中发生 I/O 错误时
     */
    public void load(InputStream is) throws IOException {
        Objects.requireNonNull(is, "InputStream must not be null");

        var modules = new HashMap<String, Range>();
        var variables = new HashMap<String, Object>();

        try (var reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String section = "";
            String line;

            while ((line = reader.readLine()) != null) {
                line = line.trim();

                // 跳过空行和注释
                if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")) {
                    continue;
                }

                // 区域标题
                if (line.startsWith("[") && line.endsWith("]")) {
                    section = line.toLowerCase();
                    continue;
                }

                // 解析密钥值对
                int sepPos = line.indexOf('=');
                if (sepPos <= 0) {
                    continue; // 忽略无密钥的行=值结构
                }

                String key = line.substring(0, sepPos).trim();
                String value = line.substring(sepPos + 1).trim();

                switch (section) {
                    case SECTION_MODULES -> {
                        String[] parts = value.split(":");
                        if (parts.length == 2) {
                            try {
                                int start = Integer.parseInt(parts[0].trim());
                                int end = Integer.parseInt(parts[1].trim());
                                modules.put(key, new Range(start, end));
                            } catch (NumberFormatException ignored) {
                                // 忽略错误的数值范围
                            }
                        }
                    }
                    case SECTION_VARIABLES -> variables.put(key, value);
                    default -> {
                        // 忽略已知区域以外的属性
                    }
                }
            }
        }

        setModules(modules);
        setVariables(variables);
    }

    /**
     * 将运算表写入指定的输出流.
     *
     * @param os 要写入的输出流
     * @throws IOException 如果发生 I/O 错误
     */
    public void save(OutputStream os) throws IOException {
        Objects.requireNonNull(os, "OutputStream must not be null");

        try (var writer = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8))) {
            boolean needsSeparator = false;

            // 空节被省略
            if (!modules.isEmpty()) {
                writer.write(SECTION_MODULES);
                writer.newLine();

                for (var entry : modules.entrySet()) {
                    Range range = entry.getValue();
                    writer.write("%s=%d:%d".formatted(entry.getKey(), range.start(), range.end()));
                    writer.newLine();
                }
                needsSeparator = true;
            }

            if (!variables.isEmpty()) {
                if (needsSeparator) {
                    writer.newLine();
                }

                writer.write(SECTION_VARIABLES);
                writer.newLine();

                for (var entry : variables.entrySet()) {
                    writer.write("%s=%s".formatted(entry.getKey(), entry.getValue()));
                    writer.newLine();
                }
            }

            writer.flush();
        }
    }
}
