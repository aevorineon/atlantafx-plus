/* SPDX-License-Identifier: MIT */

package atlantafx.decorations;

import us.hebi.graalvm.reachability.annotations.Reachable;

import java.util.Objects;

/**
 * 这个enum包含了窗口装饰主题的链接.
 * 使用 {@link #getStylesheet()} 来获取特定主题的路径。
 */
@Reachable(resources = "theme/*.css")
public enum Decoration {

    CHROME_OS_DARK("chrome-os-dark", "ChromeOS Dark", true),
    CHROME_OS_LIGHT("chrome-os-light", "ChromeOS Light", false),
    DEXY_DARK("dexy-dark", "Dexy Dark", true),
    DEXY_LIGHT("dexy-light", "Dexy Light", false),
    FLUENT_DARK("fluent-dark", "Fluent Dark", true),
    FLUENT_LIGHT("fluent-light", "Fluent Light", false),
    DRACULA("dracula", "Dracula", true),
    GENOME_DARK("genome-dark", "Genome Dark", true),
    GENOME_LIGHT("genome-light", "Genome Light", false),
    MAC_SEQUOIA_DARK("mac-sequoia-dark", "MacSequoia Dark", true),
    MAC_SEQUOIA_LIGHT("mac-sequoia-light", "MacSequoia Light", false),
    NORD_DARK("nord-dark", "Nord Dark", true),
    WIN10_DARK("win10-dark", "Windows10 Dark", true),
    WIN10_LIGHT("win10-light", "Windows10 Light", false);

    private final String id;
    private final String name;
    private final boolean dark;

    Decoration(String id, String name, boolean dark) {
        this.id = id;
        this.name = name;
        this.dark = dark;
    }

    /**
     * 返回主题标识符。
     */
    public String getId() {
        return id;
    }

    /**
     * 返回主题名称。
     */
    public String getName() {
        return name;
    }

    /**
     * 返回主题是否为浅色或暗色。
     */
    public boolean isDark() {
        return dark;
    }

    /**
     * 返回主题样式表的路径。
     */
    public String getStylesheet() {
        var url = Decoration.class.getResource("/atlantafx/decorations/theme/" + id + ".css");
        return Objects.requireNonNull(url).toString();
    }
}
