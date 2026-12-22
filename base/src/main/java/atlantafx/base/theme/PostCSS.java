/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import atlantafx.base.util.Range;
import javafx.css.Stylesheet;
import org.jspecify.annotations.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Utility tool for compiling JavaFX CSS files into binary format ({@code .bss}) and generating
 * 样式表表 ({@code .manifest}).
 */
public class PostCSS {

    /**
     * Main entry point accepting a single command-line argument: the path to the source directory
     * containing CSS files.
     *
     * <p>Usage example:
     * <pre>{@code
     * java atlantafx.base.theme.PostCSS <path-to-css-directory>
     * }</pre>
     *
     * @param args expects a single element containing the target directory path
     * @throws IllegalArgumentException if no arguments or more than one argument are provided
     * @throws RuntimeException         处理过程中发生 I/O 错误时
     * @see #scan(Path)
     */
    public static void main(String[] args) {
        try {
            if (args.length < 1) {
                throw new IllegalArgumentException("You must provide the source directory path");
            }

            if (args.length > 1) {
                throw new IllegalArgumentException(
                    "Unexpected arguments were found: "
                        + Arrays.toString(Arrays.copyOfRange(args, 1, args.length))
                );
            }

            var dir = Paths.get(args[0]);
            new PostCSS().scan(dir);
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    /**
     * 扫描所有{@code .css}文件的指定目录,将每个目录编译为二进制格式({@code .bss}),
     * 并生成一个相应的模块({@code .manifest}).
     *
     * @param dir the source directory path to scan for CSS files
     * @throws IllegalArgumentException 如果{@code dir}是{@code null},不存在,或不是一个目录
     * @throws IOException              处理过程中发生 I/O 错误时
     */
    public void scan(@Nullable Path dir) throws IOException {
        if (dir == null || !Files.exists(dir) || !Files.isDirectory(dir)) {
            throw new IllegalArgumentException("Invalid directory: " + dir);
        }

        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(f -> f.toString().endsWith(".css"))
                .forEach(f -> {
                    try {
                        generateBSS(f, f.resolveSibling(getFilename(f) + ".bss"));
                        generateManifest(f, f.resolveSibling(f.getFileName() + ".manifest"));
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
        }
    }

    /**
     * 将指定的 CSS文件编译为二进制 BSS 格式.
     *
     * @param in  the path to the input CSS file
     * @param out 输出 BSS文件的路径
     * @throws IllegalArgumentException 如果路径为 {@code null} ,或路径为 {@code in} 等于 {@code out}
     * @throws IOException              处理过程中发生 I/O 错误时
     */
    public void generateBSS(@Nullable Path in, @Nullable Path out) throws IOException {
        if (in == null || out == null) {
            throw new IllegalArgumentException("Both input and output files must be specified.");
        }

        if (in.equals(out)) {
            throw new IllegalArgumentException("Input file and output file cannot be the same.");
        }

        Stylesheet.convertToBinary(in.toFile(), out.toFile());
    }

    private String getFilename(Path f) {
        String name = f.getFileName().toString();
        return name.substring(0, name.lastIndexOf('.'));
    }

    //region MANIFEST
    //*************************************************************************

    // Regex pattern to match markers like /*! @module:name:start */ and /*! @module:name:end */
    private static final Pattern MODULE_MARKER_PATTERN =
        Pattern.compile("/\\*!\\s*@module:([a-zA-Z0-9_-]+):(start|end)\\s*\\*/");

    // Regex pattern to match variable markers like /*! @var:key=value */
    private static final Pattern VAR_MARKER_PATTERN =
        Pattern.compile("/\\*!\\s*@var:([^=\\s]+)\\s*=\\s*(.*?)\\s*\\*/");

    /**
     * 在给定的 CSS 文件中解析模块边界标记并写出一个表单文件.
     *
     * @param in  输入 CSS文件的路径( 包含模块标记)
     * @param out 输出显示文件的路径
     * @throws IllegalStateException 如果模块标记被嵌入、不匹配、重叠或未关闭
     * @throws IOException           处理过程中发生 I/O 错误时
     *
     * @see ThemeManifest
     * @see StylesheetURLHandler
     */
    public void generateManifest(Path in, Path out) throws IOException {
        ThemeManifest manifest = extractManifestFromCSS(in);
        try (OutputStream os = Files.newOutputStream(out)) {
            manifest.save(os);
        }
    }

    private ThemeManifest extractManifestFromCSS(Path in) throws IOException {
        var modules = new HashMap<String, Range>();
        var variables = new HashMap<String, Object>();

        String currentModule = null;
        int currentStart = -1;
        int previousEnd = -1;

        try (BufferedReader reader = Files.newBufferedReader(in, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = -1;

            while ((line = reader.readLine()) != null) {
                lineNumber++; // 行号为 0

                // 检查模块标记
                var moduleMatcher = MODULE_MARKER_PATTERN.matcher(line);
                if (moduleMatcher.find()) {
                    String module = moduleMatcher.group(1);
                    String action = moduleMatcher.group(2);

                    if ("start".equals(action)) {
                        // 非法筑巢
                        if (currentModule != null) {
                            throw new IllegalStateException(
                                "Error at line %d: found start marker for '%s', but module '%s' is not closed."
                                    .formatted(lineNumber, module, currentModule)
                            );
                        }

                        currentModule = module;
                        currentStart = lineNumber + 1;
                    } else if ("end".equals(action)) {
                        // 孤儿端标记
                        if (currentModule == null) {
                            throw new IllegalStateException(
                                "Error at line %d: found end marker for '%s', but no module was opened."
                                    .formatted(lineNumber, module)
                            );
                        }

                        // 模块名称不匹配
                        if (!currentModule.equals(module)) {
                            throw new IllegalStateException(
                                "Error at line %d: expected end marker for '%s', but found '%s'."
                                    .formatted(lineNumber, currentModule, module)
                            );
                        }

                        int currentEnd = lineNumber - 1;

                        // 检查重叠
                        if (currentStart <= previousEnd) {
                            throw new IllegalStateException(
                                "Module '%s' overlaps with the previous module (start: %d, previous end: %d)."
                                    .formatted(module, currentStart, previousEnd)
                            );
                        }

                        modules.put(module, new Range(currentStart, currentEnd));

                        // 重设下一个模块的状态
                        previousEnd = currentEnd;
                        currentModule = null;
                        currentStart = -1;
                    }
                    continue;
                }

                // 检查可变标记
                var varMatcher = VAR_MARKER_PATTERN.matcher(line);
                if (varMatcher.find()) {
                    String key = varMatcher.group(1);
                    String value = varMatcher.group(2);
                    variables.put(key, value);
                }
            }

            // 确保所有打开的模块都妥善关闭
            if (currentModule != null) {
                throw new IllegalStateException(
                    "Error: module '%s' was opened but never closed before EOF.".formatted(currentModule)
                );
            }
        }

        var manifest = new ThemeManifest();
        manifest.setModules(modules);
        manifest.setVariables(variables);

        return manifest;
    }
    //endregion
}
