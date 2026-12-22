/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import java.util.List;

/** Six fx-admin-scaffold palettes compiled with native AtlantaFX theme modules. */
public final class ScaffoldThemes {

    private static final List<Theme> THEMES = List.of(
        new ClearDay(), new FocusOasis(), new AmberReview(),
        new MidnightBlue(), new GraphiteNight(), new MistBlue()
    );

    private ScaffoldThemes() {
        // 实用类.
    }

    /** 返回稳定的本地主题,顺序与fx-admin-scafold相同. */
    public static List<Theme> all() {
        return THEMES;
    }

    private abstract static class NativeTheme implements Theme {

        private final String path;
        private final String name;
        private final boolean dark;

        NativeTheme(String id, String name, boolean dark) {
            this.path = "/atlantafx/base/theme/scaffold-" + id;
            this.name = name;
            this.dark = dark;
        }

        @Override
        public final String getName() {
            return name;
        }

        @Override
        public final String getUserAgentStylesheet() {
            return path + ".css";
        }

        @Override
        public final String getUserAgentStylesheetBSS() {
            return path + ".bss";
        }

        @Override
        public final boolean isDarkMode() {
            return dark;
        }
    }

    /** 清透日常 (Clear Day). */
    public static final class ClearDay extends NativeTheme {

        public ClearDay() {
            super("clear-day", "清透日常", false);
        }
    }

    /** 专注绿洲 (Focus Oasis). */
    public static final class FocusOasis extends NativeTheme {

        public FocusOasis() {
            super("focus-oasis", "专注绿洲", false);
        }
    }

    /** 琥珀复核 (Amber Review). */
    public static final class AmberReview extends NativeTheme {

        public AmberReview() {
            super("amber-review", "琥珀复核", false);
        }
    }

    /** 深海夜航 (Midnight Blue). */
    public static final class MidnightBlue extends NativeTheme {

        public MidnightBlue() {
            super("midnight-blue", "深海夜航", true);
        }
    }

    /** 石墨夜幕 (Graphite Night). */
    public static final class GraphiteNight extends NativeTheme {

        public GraphiteNight() {
            super("graphite-night", "石墨夜幕", true);
        }
    }

    /** 雾蓝晨光 (Mist Blue, periwinkle-dawn in fx-admin-scaffold). */
    public static final class MistBlue extends NativeTheme {

        public MistBlue() {
            super("mist-blue", "雾蓝晨光", false);
        }
    }
}
