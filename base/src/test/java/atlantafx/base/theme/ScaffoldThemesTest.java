/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import javafx.scene.paint.Color;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class ScaffoldThemesTest {

    // fx-admin-scaffold 0.11.0 固定颜色，几何间距采用 Puls 原生主题规格。
    private static final List<Palette> ORIGINALS = List.of(
        new Palette("清透日常", false, "#eff5fc", "#ffffff", "#17283e", "#205d9d", "#d1deec", 31, 8, 48),
        new Palette("专注绿洲", false, "#edf6f1", "#ffffff", "#173329", "#17674c", "#c7ddcf", 35, 11, 54),
        new Palette("琥珀复核", false, "#f6f1ea", "#fffefa", "#392e22", "#8a4b10", "#ded2be", 33, 5, 50),
        new Palette("深海夜航", true, "#111a29", "#19263a", "#ecf3fe", "#82b4fb", "#344764", 36, 7, 56),
        new Palette("石墨夜幕", true, "#191a1e", "#222328", "#f1eff5", "#c4a7f5", "#3d3e48", 29, 3, 46),
        new Palette("雾蓝晨光", false, "#eef2fd", "#ffffff", "#142342", "#7599e9", "#ccd7f1", 38, 14, 58)
    );

    @Test
    void originalPaletteAnchorsAndNativeModulesArePackaged() throws IOException {
        var themes = ScaffoldThemes.all();
        assertEquals(ORIGINALS.size(), themes.size());
        assertEquals(themes.size(), themes.stream().map(Theme::getUserAgentStylesheet).distinct().count());

        for (int i = 0; i < themes.size(); i++) {
            var theme = themes.get(i);
            var palette = ORIGINALS.get(i);
            assertEquals(palette.name(), theme.getName());
            assertEquals(palette.dark(), theme.isDarkMode());

            var cssPath = theme.getUserAgentStylesheet();
            assertNotNull(Theme.class.getResource(Objects.requireNonNull(theme.getUserAgentStylesheetBSS())));
            String css;
            try (var input = Objects.requireNonNull(Theme.class.getResourceAsStream(cssPath), cssPath)) {
                css = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }

            assertColor(css, "-color-bg-default", palette.canvas());
            assertColor(css, "-color-bg-overlay", palette.paper());
            assertColor(css, "-color-fg-default", palette.ink());
            assertColor(css, "-color-accent-emphasis", palette.accent());
            assertColor(css, "-color-border-default", palette.border());
            assertColor(css, "-scaffold-accent-fill", palette.accent());
            assertTrue(css.contains("-fx-cell-size: " + palette.tableRow() + "px;"), theme.getName());
            assertTrue(css.contains("-fx-background-radius: " + palette.radius() + "px, "
                + (palette.radius() - 1) + "px;"), theme.getName());
            assertTrue(css.contains("-fx-min-height: " + palette.stepMinHeight() + "px;"), theme.getName());

            var manifest = new ThemeManifest();
            try (var input = Objects.requireNonNull(Theme.class.getResourceAsStream(cssPath + ".manifest"), cssPath)) {
                manifest.load(input);
            }
            assertTrue(manifest.getModules().keySet().containsAll(Set.of(
                "root", "text", "button", "data", "dialog", "menu", "sidebar", "text-input", "scaffold-puls"
            )), theme.getName());
        }
    }

    private static void assertColor(String css, String token, String expected) {
        var matcher = Pattern.compile("(?m)^\\s*" + Pattern.quote(token) + ":\\s*([^;]+);").matcher(css);
        assertTrue(matcher.find(), "missing " + token);
        assertEquals(Color.web(expected), Color.web(matcher.group(1)), token);
    }

    private record Palette(String name, boolean dark, String canvas, String paper, String ink,
                           String accent, String border, int tableRow, int radius, int stepMinHeight) { }
}
