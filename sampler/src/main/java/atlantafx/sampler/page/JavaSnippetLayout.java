/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page;

/** 仅为展示整理密集 Java 片段；原文与复制结果保持不变。 */
final class JavaSnippetLayout {
    private static final int TARGET = 108;
    private static final int SOFT = 93;

    private JavaSnippetLayout() {}

    static String format(String source) {
        // Java 会在分析注释或字面量之前处理 Unicode 转义；此类源码保持原样。
        if (source.contains("\\u")) return source;
        var out = new StringBuilder(source.length() + 128);
        int column = 0, localBraces = 0, initialIndent = 0;
        int parens = 0, brackets = 0, quote = 0;
        boolean lineComment = false, block = false, dense = false, initial = true;
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            char next = i + 1 < source.length() ? source.charAt(i + 1) : 0;
            if (initial) {
                int end = source.indexOf('\n', i);
                dense = (end < 0 ? source.length() : end) - i > TARGET;
                initialIndent = 0;
                for (int j = i; j < source.length(); j++) {
                    if (source.charAt(j) == ' ') initialIndent++;
                    else if (source.charAt(j) == '\t') initialIndent += 4;
                    else break;
                }
                localBraces = 0;
                initial = false;
            }
            boolean lexical = !lineComment && !block && quote == 0;
            if (lineComment) {
                if (c == '\n') lineComment = false;
            } else if (block) {
                if (c == '*' && next == '/') {
                    out.append("*/");
                    column += 2;
                    i++;
                    block = false;
                    continue;
                }
            } else if (quote != 0) {
                if (c == '\\' && next != 0 && next != '\n') {
                    out.append(c).append(next);
                    column += 2;
                    i++;
                    continue;
                }
                if (quote == 3 && c == '"' && source.startsWith("\"\"\"", i)) {
                    out.append("\"\"\"");
                    column += 3;
                    i += 2;
                    quote = 0;
                    continue;
                }
                if (quote == c) quote = 0;
            } else if (c == '/' && next == '/') {
                lineComment = true;
            } else if (c == '/' && next == '*') {
                block = true;
            } else if (c == 34 || c == 39) {
                if (c == 34 && source.startsWith("\"\"\"", i)) {
                    out.append("\"\"\"");
                    column += 3;
                    i += 2;
                    quote = 3;
                    continue;
                }
                quote = c;
            }
            if (lexical && c == '}') localBraces--;
            out.append(c);
            if (c == '\n') {
                column = 0;
                initial = true;
                continue;
            }
            column += c == '\t' ? 4 : 1;
            if (!lexical || block || lineComment || quote != 0) continue;
            switch (c) {
                case '(' -> parens++;
                case ')' -> parens = Math.max(0, parens - 1);
                case '[' -> brackets++;
                case ']' -> brackets = Math.max(0, brackets - 1);
                case '{' -> localBraces++;
                default -> {}
            }
            int j = i + 1;
            while (j < source.length() && (source.charAt(j) == ' ' || source.charAt(j) == '\t')) j++;
            if (j == source.length() || source.charAt(j) == '\n' || source.charAt(j) == '\r') continue;
            char after = source.charAt(j);
            // 短行也拆开挤在一起的语句；保留行尾注释与其所说明的语句。
            boolean trailingComment = after == '/' && j + 1 < source.length()
                && (source.charAt(j + 1) == '/' || source.charAt(j + 1) == '*');
            boolean statement = c == ';' && parens == 0 && brackets == 0 && !trailingComment;
            boolean blockStart = c == '{' && after != '}';
            boolean blockEnd = c == '}' && Character.isJavaIdentifierStart(after);
            boolean soft = (c == ',' || c == ' ') && column >= SOFT;
            if (statement || (dense && (blockStart || blockEnd || soft))) {
                int level = Math.max(0, localBraces - (after == '}' ? 1 : 0));
                int indent = Math.min(44, initialIndent + level * 4 + (soft ? 4 : 0));
                out.append('\n').append(" ".repeat(indent));
                column = indent;
                i = j - 1;
            }
        }
        return out.toString();
    }
}
