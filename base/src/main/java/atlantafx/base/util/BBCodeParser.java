/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javafx.geometry.Pos;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextFlow;
import org.jspecify.annotations.Nullable;

/**
 * 一个简单的推取分解器,用于 <a href="https://www.bbcode.org/"> BBCode </a> 标记.
 * As the content is parsed, methods of {@link BBCodeHandler} are called.<br/><br/>
 *
 * <p> 解析器不对标记名称或标记参数施加限制.
 * 区分被支持的操作者是执行责任
 * 从不支持的标记到标签参数的标记。 允许用户使用
 * 任意标记或参数而不改变解析器行为。解析器,
 * 然而,验证每个开口标记都有相匹配的收尾标记.
 *
 * <p>如果分析因输入无效而失败 : {@link IllegalStateException}
 * 将会被扔出。
 */
public class BBCodeParser {

    /**
     * 保存的标签名称. 注意,这不是支持的代码列表。
     * 由{@link BBCodeHandler}负责实施。
     */
    public static final Set<String> RESERVED_TAGS = Set.of(
        // 由默认处理器支持
        "abbr", "align", "b", "caption", "center", "code", "color", "email", "heading",
        "font", "hr", "i", "indent", "label", "left", "li", "ol",
        "right", "s", "size", "small", "span", "style", "sub", "sup", "u", "ul", "url",
        // reserved
        "alert", "em", "fieldset", "h1", "h2", "h3", "h4", "icon", "img", "info", "kbd",
        "list", "media", "plain", "pre", "quote", "spoiler", "stop", "table", "tooltip",
        "td", "th", "tr", "warning"
    );

    private final String input;
    private final BBCodeHandler handler;
    private final Set<String> processedTags;
    private final Deque<String> openTags = new ArrayDeque<>();
    private int offset = 0;
    private int lastClosingPos = 0;

    /**
     * 创建新解析器.
     *
     * @see #BBCodeParser(String, BBCodeHandler, Set)
     */
    public BBCodeParser(String input, BBCodeHandler handler) {
        this(input, handler, RESERVED_TAGS);
    }

    /**
     * 创建新解析器.
     *
     * @param input   An input non-null string.
     * @param handler A {@link BBCodeHandler} implementation.
     * @param tags    已处理标签列表, i.e. 解析器不会忽略的标签。
     */
    public BBCodeParser(String input, BBCodeHandler handler, @Nullable Set<String> tags) {
        this.input = Objects.requireNonNull(input, "Input can't be null.");
        this.handler = Objects.requireNonNull(handler, "Handler can't be null.");
        this.processedTags = Objects.requireNonNullElse(tags, RESERVED_TAGS);
    }

    /**
     * 开始输入解析。
     * 在解析完成之前,无法停止进程.
     */
    public void parse() {
        handler.startDocument(input.toCharArray());

        while (offset < input.length()) {
            if (input.charAt(offset) == '[') {
                int openBracketPos = offset;
                int closeBracketPos = input.indexOf(']', offset);

                // 单平方括号,不是标记的一部分
                if (closeBracketPos == -1) {
                    offset++;
                    continue;
                }

                int tagLength = closeBracketPos - openBracketPos + 1;

                // 空括号,不是标记的一部分
                if (tagLength == 2) {
                    offset++;
                    continue;
                }

                if (input.charAt(openBracketPos + 1) != '/') {
                    // 推出主字符和中间字符
                    if (openTags.isEmpty()) {
                        handleCharacters(
                            lastClosingPos > 0 ? lastClosingPos + 1 : 0,
                            lastClosingPos > 0 ? offset - lastClosingPos - 1 : offset
                        );
                    }

                    boolean selfClose = input.charAt(closeBracketPos - 1) == '/';
                    var isKnownTag = handleStartTag(openBracketPos, tagLength, selfClose);

                    // 未知的“ 打开的标签 ” ,而我们不在打开的已知标签内
                    if (!isKnownTag && openTags.isEmpty()) {
                        handleCharacters(openBracketPos, tagLength);
                        offset += tagLength;
                        lastClosingPos = closeBracketPos + 1;
                        continue;
                    }

                    // 立即移动输入光标,因为自关闭标记不能包含文本
                    if (selfClose) {
                        lastClosingPos = closeBracketPos;
                    }
                } else {
                    var isKnownTag = handleEndTag(openBracketPos, tagLength);

                    // 一个未知的"关闭标记",我们不在打开的已知标记内
                    if (!isKnownTag && openTags.isEmpty()) {
                        handleCharacters(lastClosingPos, closeBracketPos - lastClosingPos + 1);
                    }

                    lastClosingPos = closeBracketPos;
                }

                offset = closeBracketPos + 1;
            } else {
                // 任何其它字符的递增额冲减
                offset++;
            }
        }

        if (!openTags.isEmpty()) {
            throw new IllegalStateException("Invalid BBCode: Opening tags without closing tags: " + openTags);
        }

        // 推动后继字符
        if (lastClosingPos < input.length()) {
            handleCharacters(
                lastClosingPos > 0 ? lastClosingPos + 1 : lastClosingPos,
                lastClosingPos > 0 ? input.length() - lastClosingPos - 1 : input.length()
            );
        }

        handler.endDocument();
    }

    /**
     * See {@link #createLayout(String, Pane)}.
     */
    public static TextFlow createFormattedText(String input) {
        return createLayout(input, new TextFlow());
    }

    /**
     * See {@link #createLayout(String, Pane)}.
     */
    public static VBox createLayout(String input) {
        var b = new VBox(10);
        b.setAlignment(Pos.TOP_LEFT);
        return createLayout(input, b);
    }

    /**
     * 使用 BBCode 标记来解析给定的字符串并返回相应的布局。
     * 这是使用该特性的快手方法.
     *
     * @param input     BBCode标记字符串.
     * @param container 取根容器来.
     * @see BBCodeHandler
     */
    public static <T extends Pane> T createLayout(String input, T container) {
        var handler = new BBCodeHandler.Default<>(container);

        var parser = new BBCodeParser(input, handler);
        parser.parse();

        return container;
    }

    //*************************************************************************

    protected boolean handleStartTag(int start, int length, boolean selfClose) {
        List<String> tokens = splitBySpace(input, start + 1, !selfClose ? length - 1 : length - 2);

        // 只有名称和参数名称对大小写不敏感,参数值不是
        String name = tokens.getFirst().toLowerCase();

        Map<String, String> params = null;
        for (int i = 0; i < tokens.size(); i++) {
            var token = tokens.get(i);
            int separatorPos = token.indexOf("=");

            if (separatorPos >= 0) {
                String key = token.substring(0, separatorPos).toLowerCase();
                String value = token.substring(separatorPos + 1);

                if (params == null) {
                    params = new HashMap<>();
                }

                // 一些 bb 代码使用"[名=值]text [/名]"的格式,
                // 在这种情况下,params地图应该只有一个钥匙
                // 它与标签名称完全相同
                if (i == 0) {
                    name = key;
                }

                params.put(key, value);
            }
        }

        if (!processedTags.contains(name)) {
            return false;
        }

        handler.startTag(name, params, start, length);

        if (!selfClose) {
            openTags.push(name);
        }

        return true;
    }

    protected boolean handleEndTag(int start, int length) {
        // 忽略大小写
        String name = input.substring(start + 2, start + length - 1).toLowerCase();

        if (!processedTags.contains(name)) {
            return false;
        }

        if (openTags.isEmpty()) {
            throw new IllegalStateException(
                "Invalid BBCode: Closing tag without corresponding opening tag: '" + name + "'"
            );
        }

        String lastTag = openTags.pop();
        if (!lastTag.equals(name)) {
            throw new IllegalStateException(
                "Invalid BBCode: Closing tag '" + name + "' does not match opening tag '" + lastTag + "'"
            );
        }

        handler.endTag(name, start, length);

        return true;
    }

    protected void handleCharacters(int start, int length) {
        handler.characters(start, length);
    }

    /**
     * Splits input string by whitespace ignoring quoted text. E.g.
     * <pre>
     * "foo bar" = ["foo", "bar"]
     * "foo 'bar baz'" = ["foo", "bar baz"]
     * </pre>
     */
    protected List<String> splitBySpace(String str, int start, int length) {
        var tokens = new ArrayList<String>();
        var sb = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = start; i < start + length - 1; i++) {
            char ch = str.charAt(i);

            if (ch == ' ' && !insideQuotes) {
                tokens.add(sb.toString());
                sb = new StringBuilder();
            } else {
                if (ch == '"' || ch == '\'') {
                    insideQuotes = !insideQuotes;
                } else {
                    // 从参数值中删除引号,
                    // 用于 [名称="值"] 格式的工程
                    sb.append(ch);
                }
            }
        }

        tokens.add(sb.toString());

        return tokens;
    }
}
