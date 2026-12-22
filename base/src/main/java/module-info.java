import atlantafx.base.theme.*;
import org.jspecify.annotations.NullMarked;

/**
 * 为自定义主题支持提供额外的控制,布局和Java API.
 */
@NullMarked
module atlantafx.base {
    requires static org.jspecify;
    requires static us.hebi.graalvm.reachability.annotations;

    requires transitive javafx.controls;

    exports atlantafx.base.controls;
    exports atlantafx.base.layout;
    exports atlantafx.base.shim.event;
    exports atlantafx.base.shim.collections;
    exports atlantafx.base.theme;
    exports atlantafx.base.util;

    opens atlantafx.base.theme;

    uses Theme;

    provides Theme with
        PrimerLight, PrimerDark,
        NordLight, NordDark,
        CupertinoLight, CupertinoDark,
        Dracula,
        ScaffoldThemes.ClearDay, ScaffoldThemes.FocusOasis, ScaffoldThemes.AmberReview,
        ScaffoldThemes.MidnightBlue, ScaffoldThemes.GraphiteNight, ScaffoldThemes.MistBlue;

    provides java.net.spi.URLStreamHandlerProvider with StylesheetURLHandlerProvider;
}
