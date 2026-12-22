/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.TabPane;
import org.jspecify.annotations.Nullable;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * 一套常数和实用方法,简化了添加 CSS
 * 课程.
 */
@SuppressWarnings("unused")
public final class Styles {

    @Deprecated
    public static final String DATA_URI_PREFIX = "data:base64,";

    /**
     * The MIME type for CSS stylesheets.
     */
    public static final String MIME_TEXT_CSS = "text/css";

    // 颜色

    public static final String ACCENT = "accent";
    public static final String SUCCESS = "success";
    public static final String WARNING = "warning";
    public static final String DANGER = "danger";

    // 控件

    public static final String TEXT = "text";
    public static final String FONT_ICON = "font-icon";

    public static final String BUTTON_CIRCLE = "button-circle";
    public static final String BUTTON_ICON = "button-icon";
    public static final String BUTTON_OUTLINED = "button-outlined";

    public static final String LEFT_PILL = "left-pill";
    public static final String CENTER_PILL = "center-pill";
    public static final String RIGHT_PILL = "right-pill";

    public static final String SMALL = "small";
    public static final String MEDIUM = "medium";
    public static final String LARGE = "large";

    public static final String TOP = "top";
    public static final String RIGHT = "right";
    public static final String BOTTOM = "bottom";
    public static final String LEFT = "left";
    public static final String CENTER = "center";

    public static final String FLAT = "flat";
    public static final String BORDERED = "bordered";
    public static final String DENSE = "dense";
    public static final String ELEVATED_1 = "elevated-1";
    public static final String ELEVATED_2 = "elevated-2";
    public static final String ELEVATED_3 = "elevated-3";
    public static final String ELEVATED_4 = "elevated-4";
    public static final String INTERACTIVE = "interactive";
    public static final String ROUNDED = "rounded";
    public static final String STRIPED = "striped";

    public static final String TABS_BORDER_TOP = "border-top";
    public static final String TABS_CLASSIC = "classic";
    public static final String TABS_FLOATING = TabPane.STYLE_CLASS_FLOATING;

    // Text

    public static final String TITLE_1 = "title-1";
    public static final String TITLE_2 = "title-2";
    public static final String TITLE_3 = "title-3";
    public static final String TITLE_4 = "title-4";
    public static final String TEXT_CAPTION = "text-caption";
    public static final String TEXT_SMALL = "text-small";

    public static final String TEXT_BOLD = "text-bold";
    public static final String TEXT_BOLDER = "text-bolder";
    public static final String TEXT_NORMAL = "text-normal";
    public static final String TEXT_LIGHTER = "text-lighter";

    public static final String TEXT_ITALIC = "text-italic";
    public static final String TEXT_OBLIQUE = "text-oblique";
    public static final String TEXT_STRIKETHROUGH = "text-strikethrough";
    public static final String TEXT_UNDERLINED = "text-underlined";

    public static final String TEXT_MUTED = "text-muted";
    public static final String TEXT_SUBTLE = "text-subtle";
    public static final String TEXT_ON_EMPHASIS = "text-on-emphasis";

    // Pseudo-classes

    public static final PseudoClass STATE_ACCENT = PseudoClass.getPseudoClass(ACCENT);
    public static final PseudoClass STATE_SUCCESS = PseudoClass.getPseudoClass(SUCCESS);
    public static final PseudoClass STATE_WARNING = PseudoClass.getPseudoClass(WARNING);
    public static final PseudoClass STATE_DANGER = PseudoClass.getPseudoClass(DANGER);
    public static final PseudoClass STATE_INTERACTIVE = PseudoClass.getPseudoClass(INTERACTIVE);

    // Backgrounds

    public static final String BG_DEFAULT = "bg-default";
    public static final String BG_INSET = "bg-inset";
    public static final String BG_SUBTLE = "bg-subtle";

    public static final String BG_NEUTRAL_EMPHASIS_PLUS = "bg-neutral-emphasis-plus";
    public static final String BG_NEUTRAL_EMPHASIS = "bg-neutral-emphasis";
    public static final String BG_NEUTRAL_MUTED = "bg-neutral-muted";
    public static final String BG_NEUTRAL_SUBTLE = "bg-neutral-subtle";

    public static final String BG_ACCENT_EMPHASIS = "bg-accent-emphasis";
    public static final String BG_ACCENT_MUTED = "bg-accent-muted";
    public static final String BG_ACCENT_SUBTLE = "bg-accent-subtle";

    public static final String BG_WARNING_EMPHASIS = "bg-warning-emphasis";
    public static final String BG_WARNING_MUTED = "bg-warning-muted";
    public static final String BG_WARNING_SUBTLE = "bg-warning-subtle";

    public static final String BG_SUCCESS_EMPHASIS = "bg-success-emphasis";
    public static final String BG_SUCCESS_MUTED = "bg-success-muted";
    public static final String BG_SUCCESS_SUBTLE = "bg-success-subtle";

    public static final String BG_DANGER_EMPHASIS = "bg-danger-emphasis";
    public static final String BG_DANGER_MUTED = "bg-danger-muted";
    public static final String BG_DANGER_SUBTLE = "bg-danger-subtle";

    // Borders

    public static final String BORDER_DEFAULT = "border-default";
    public static final String BORDER_MUTED = "border-muted";
    public static final String BORDER_SUBTLE = "border-subtle";
    public static final String BORDER_RADIUS = "border-radius";
    public static final String BORDER_RADIUS_TOP = "border-radius-top";
    public static final String BORDER_RADIUS_RIGHT = "border-radius-right";
    public static final String BORDER_RADIUS_BOTTOM = "border-radius-bottom";
    public static final String BORDER_RADIUS_LEFT = "border-radius-left";
    public static final String BORDER_RADIUS_TOP_LEFT = "border-radius-top-left";
    public static final String BORDER_RADIUS_TOP_RIGHT = "border-radius-top-right";
    public static final String BORDER_RADIUS_BOTTOM_RIGHT = "border-radius-bottom-right";
    public static final String BORDER_RADIUS_BOTTOM_LEFT = "border-radius-bottom-left";

    private Styles() {
        // utility
    }

    //region UTILS
    //*************************************************************************

    /**
     * 将给定的样式类添加到节点中,如果它不存在,
     * 否则就把它取出.
     *
     * @param node       目标节点.
     * @param styleClass 要切换的风格类.
     * @throws NullPointerException 如果节点或样式类为 null
     */
    public static void toggleStyleClass(Node node, String styleClass) {
        int idx = node.getStyleClass().indexOf(styleClass);
        if (idx >= 0) {
            node.getStyleClass().remove(idx);
        } else {
            node.getStyleClass().add(styleClass);
        }
    }

    /**
     * 将给定的样式类添加到节点并删除被排除在外的类。
     * 当一组中只有一个时, 这种方法应该被使用
     * 一定要马上到场.
     *
     * @param node       目标节点.
     * @param styleClass 要切换的风格类.
     * @param excludes   要排除的风格类.
     * @throws NullPointerException if node or styleClass is null
     */
    public static void addStyleClass(Node node,
                                     String styleClass,
                                     String @Nullable ... excludes) {
        if (excludes != null && excludes.length > 0) {
            node.getStyleClass().removeAll(excludes);
        }

        if (!node.getStyleClass().contains(styleClass)) {
            node.getStyleClass().add(styleClass);
        }
    }

    /**
     * 激活给节点的伪类,并解除排除的伪类.
     * 当一组伪类中只有一种时,应该使用这种方法
     * 一定要马上到场.
     *
     * @param node        启动伪类的节点。
     * @param pseudoClass 将启动的伪类.
     * @param excludes    被关闭的伪类。
     * @throws NullPointerException if node or pseudo-class is null
     */
    public static void activatePseudoClass(Node node,
                                           PseudoClass pseudoClass,
                                           PseudoClass @Nullable ... excludes) {
        if (excludes != null) {
            for (PseudoClass exclude : excludes) {
                node.pseudoClassStateChanged(exclude, false);
            }
        }
        node.pseudoClassStateChanged(pseudoClass, true);
    }

    /**
     * 将 CSS 样式声明附加到指定的节点.
     * There's no check for duplicates, so the CSS declarations with the same property
     * 名称可以被多次附加。
     *
     * @param node  附加新风格声明的节点。
     * @param prop  The CSS property name.
     * @param value CSS 财产价值。
     * @throws NullPointerException 如果节点为 null
     */
    public static void appendStyle(Node node, String prop, String value) {
        if (prop.isBlank() || value.isBlank()) {
            System.err.printf("Ignoring invalid style: property = '%s', value = '%s'%n", prop, value);
            return;
        }

        var style = Objects.requireNonNullElse(node.getStyle(), "");
        if (!style.isEmpty() && !style.endsWith(";")) {
            style += ";";
        }
        style = style + prop.trim() + ":" + value.trim() + ";";
        node.setStyle(style);
    }

    /**
     * 从指定的节点中删除指定的 CSS 样式声明.
     *
     * @param node 取消样式的节点。
     * @param prop 要删除的样式属性名称。
     * @throws NullPointerException 如果节点为 null
     */
    @SuppressWarnings("StringSplitter")
    public static void removeStyle(Node node, String prop) {
        var currentStyle = node.getStyle();
        if (currentStyle == null || currentStyle.isBlank()) {
            return;
        }

        if (prop.isBlank()) {
            System.err.printf("Ignoring invalid property = '%s'%n", prop);
            return;
        }

        String[] stylePairs = currentStyle.split(";");
        var newStyle = new StringBuilder();

        for (var s : stylePairs) {
            String[] styleParts = s.split(":");
            if (!styleParts[0].trim().equals(prop)) {
                newStyle.append(s);
                newStyle.append(";");
            }
        }

        node.setStyle(newStyle.toString());
    }

    /**
     * Converts a CSS string to the Base64-encoded data URI. The resulting string is
     * an inline data URI that can be applied to any node in the following manner:
     *
     * <pre>{@code
     * var dataUri = Styles.toDataURI();
     * node.getStylesheets().add(dataUri);
     * node.getStylesheets().contains(dataUri);
     * node.getStylesheets().remove(dataUri);
     * }</pre>
     *
     * @param css The CSS string to encode.
     * @return The resulting data URI string.
     * @see #encode(String)
     */
    @Deprecated
    public static String toDataURI(String css) {
        return DATA_URI_PREFIX + new String(Base64.getEncoder().encode(css.getBytes(UTF_8)), UTF_8);
    }

    /**
     * Encodes a CSS string into a data URI using UTF-8 encoding.
     *
     * <p>示例：
     * <pre>{@code
     * String uri = encode(".root { -fx-font-size: 14px; }");
     * // "data:text/css;charset=utf-8,.root { -fx-font-size: 14px; }"
     * }</pre>
     *
     * @param content 要编码的文本内容
     * @return 格式化的数据 URI 字符串
     */
    public static String encode(String content) {
        return encode(content, MIME_TEXT_CSS, StandardCharsets.UTF_8);
    }

    /**
     * Encodes a string into a data URI using UTF-8 encoding.
     *
     * <p>If the MIME type is {@code text/css}, the method stores text as-is.
     * Otherwise, it encodes content to Base64.
     *
     * <p>示例：
     * <pre>{@code
     * String uri = encode(".btn { -fx-padding: 10px; }", "text/css");
     * // "data:text/css;charset=utf-8,.btn { -fx-padding: 10px; }"
     *
     * String uri = encode("Hello World", "text/plain");
     * // "data:text/plain;base64,SGVsbG8gV29ybGQ="
     * }</pre>
     *
     * @param content  要编码的文本内容
     * @param mimeType 数据的 MIME 类型
     * @return 格式化的数据 URI 字符串
     */
    public static String encode(String content, @Nullable String mimeType) {
        return encode(content, mimeType, StandardCharsets.UTF_8);
    }

    /**
     * Encodes a string into a data URI using a custom encoding.
     *
     * <p>If the MIME type is {@code text/css}, the method creates a plain text URI
     * with the specified encoding. Otherwise, it converts text to bytes and encodes it to Base64.
     *
     * <p>示例：
     * <pre>{@code
     * String uri = encode(".title { -fx-font-weight: bold; }", "text/css", StandardCharsets.UTF-8);
     * // "data:text/css;charset=utf-8,.title { -fx-font-weight: bold; }"
     * }</pre>
     *
     * @param content  要编码的文本内容
     * @param mimeType 数据的 MIME 类型
     * @param charset  the character set to use
     * @return 格式化的数据 URI 字符串
     */
    public static String encode(String content, @Nullable String mimeType, Charset charset) {
        Objects.requireNonNull(content, "Content cannot be null");
        Objects.requireNonNull(charset, "Charset cannot be null");

        if (MIME_TEXT_CSS.equalsIgnoreCase(mimeType)) {
            return "data:" + mimeType + ";charset=" + charset.name().toLowerCase() + "," + content;
        }

        return encode(content.getBytes(charset), mimeType);
    }

    /**
     * Encodes a byte array into a Base64 data URI.
     *
     * <p>示例：
     * <pre>{@code
     * byte[] data = new byte[] { 72, 101, 108, 108, 111 };
     * String uri = encode(data, "image/png");
     * // "data:image/png;base64,SGVsbG8="
     *
     * String uri = encode(data, null);
     * // "data:;base64,SGVsbG8="
     * }</pre>
     *
     * @param bytes    the binary data to encode
     * @param mimeType 数据的 MIME 类型
     * @return 格式化的数据 URI 字符串
     */
    public static String encode(byte[] bytes, @Nullable String mimeType) {
        Objects.requireNonNull(bytes, "Bytes cannot be null");

        String prefix = (mimeType != null && !mimeType.isBlank())
            ? "data:" + mimeType + ";base64,"
            : "data:base64,";
        return prefix + Base64.getEncoder().encodeToString(bytes);
    }

    /**
     * Decodes a data URI into raw bytes.
     *
     * <p>This method handles both Base64 data and plain text data.
     * If the URI contains a {@code charset} parameter, it converts plain text
     * into bytes using that character set. Default character set is UTF-8.
     *
     * <p>示例：
     * <pre>{@code
     * byte[] text = decode("data:text/css;charset=utf-8,.root { -fx-font-size: 14px; }");
     * String css = new String(text, StandardCharsets.UTF_8);
     *
     * byte[] image = decode("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAE=");
     * }</pre>
     *
     * @param dataUri the data URI string to decode
     * @return an array of decoded bytes
     * @throws IllegalArgumentException if the URI format is invalid
     */
    public static byte[] decode(String dataUri) {
        Objects.requireNonNull(dataUri, "data URI cannot be null");

        if (!dataUri.startsWith("data:")) {
            throw new IllegalArgumentException("Invalid data URI: must start with 'data:'");
        }

        int comma = dataUri.indexOf(',');
        if (comma == -1) {
            throw new IllegalArgumentException("Invalid data URI: missing comma separator");
        }

        String metadata = dataUri.substring(5, comma);
        String raw = dataUri.substring(comma + 1);
        String[] parts = metadata.split(";");

        boolean isBase64 = "base64".equalsIgnoreCase(metadata.trim());
        Charset charset = StandardCharsets.UTF_8;

        for (String part : parts) {
            part = part.trim();
            if ("base64".equalsIgnoreCase(part)) {
                isBase64 = true;
            } else if (part.toLowerCase().startsWith("charset=")) {
                String encoding = part.substring(8).trim();
                if (!encoding.isEmpty()) {
                    charset = Charset.forName(encoding);
                }
            }
        }

        if (isBase64) {
            return Base64.getDecoder().decode(raw.trim());
        } else {
            return raw.getBytes(charset);
        }
    }
    //endregion
}
