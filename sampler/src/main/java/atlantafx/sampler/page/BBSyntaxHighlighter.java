/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.page;

import atlantafx.base.util.BBCodeParser;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import jfx.incubator.scene.control.richtext.model.RichParagraph;

// 关键词规则改编自 RichTextFX 的 JavaKeywordsDemo：
// https://github.com/FXMisc/RichTextFX/blob/master/richtextfx-demos
public final class BBSyntaxHighlighter {

    private static final String[] KEYWORDS = new String[] {
        "abstract", "assert", "boolean", "break", "byte",
        "case", "catch", "char", "class", "const",
        "continue", "default", "do", "double", "else",
        "enum", "extends", "final", "finally", "float",
        "for", "if", "implements", "import",
        "instanceof", "int", "interface", "long", "native",
        "new", "package", "private", "protected", "public",
        "return", "short", "static", "super",
        "switch", "synchronized", "this", "throw", "throws",
        "transient", "try", "void", "volatile", "while",
        "var", "record", "with", "yield", "sealed", "non-sealed"
    };

    private static final String KEYWORD_PATTERN = "\\b(" + String.join("|", KEYWORDS) + ")\\b";
    private static final String PAREN_PATTERN = "\\(|\\)";
    private static final String STRING_PATTERN = "\"([^\"\\\\]|\\\\.)*\"";
    private static final String COMMENT_PATTERN = "//[^\n]*" + "|" + "/\\*(.|\\R)*?\\*/"
        + "|" + "/\\*[^\\v]*" + "|" + "^\\h*\\*([^\\v]*|/)";

    private static final Pattern PATTERN = Pattern.compile(
        "(?<KEYWORD>" + KEYWORD_PATTERN + ")"
            + "|(?<STRING>" + STRING_PATTERN + ")"
            + "|(?<PAREN>" + PAREN_PATTERN + ")"
            + "|(?<COMMENT>" + COMMENT_PATTERN + ")"
    );

    // 为关键词添加 BBCode 标记。
    public static String format(String text) {
        Matcher m = PATTERN.matcher(text);
        StringBuilder sb = new StringBuilder();
        int lastKwEnd = 0;

        while (m.find()) {
            String styleClass = styleClass(m);

            sb.append(text, lastKwEnd, m.start())
                .append("[span='")
                .append(Objects.requireNonNullElse(styleClass, "absent"))
                .append("']")
                .append(text, m.start(), m.end())
                .append("[/span]");
            lastKwEnd = m.end();
        }
        sb.append(text, lastKwEnd, text.length());

        return sb.toString();
    }

    public static TextFlow highlight(String text) {
        return BBCodeParser.createFormattedText(format(text));
    }
    /** 构建编辑器的原生高亮段落，不经过 BBCode 转义，也不改动源码文字。 */
    public static RichParagraph highlightLine(String line) {
        var paragraph = RichParagraph.builder();
        var matcher = PATTERN.matcher(line);
        int cursor = 0;
        while (matcher.find()) {
            if (cursor < matcher.start()) {
                paragraph.addSegment(line.substring(cursor, matcher.start()));
            }
            paragraph.addWithStyleNames(matcher.group(), Objects.requireNonNullElse(styleClass(matcher), "absent"));
            cursor = matcher.end();
        }
        if (cursor < line.length()) {
            paragraph.addSegment(line.substring(cursor));
        }
        return paragraph.build();
    }

    /** 保留源码所有文字；不能把源码中的方括号当作 BBCode 指令来解释。 */
    public static TextFlow highlightSource(String source) {
        var flow = new TextFlow();
        var matcher = PATTERN.matcher(source);
        int cursor = 0;
        while (matcher.find()) {
            if (cursor < matcher.start()) {
                flow.getChildren().add(new Text(source.substring(cursor, matcher.start())));
            }
            var token = new Text(matcher.group());
            token.getStyleClass().add(styleClass(matcher));
            flow.getChildren().add(token);
            cursor = matcher.end();
        }
        if (cursor < source.length()) {
            flow.getChildren().add(new Text(source.substring(cursor)));
        }
        return flow;
    }

    private static String styleClass(Matcher matcher) {
        return matcher.group("KEYWORD") != null ? "keyword"
            : matcher.group("PAREN") != null ? "paren"
            : matcher.group("STRING") != null ? "string"
            : matcher.group("COMMENT") != null ? "comment" : "absent";
    }
}
