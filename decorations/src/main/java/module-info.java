import org.jspecify.annotations.NullMarked;

/**
 * 提供窗口自定义控制按钮和主题
 * JavaFX 标题栏特性中的自定义控制。
 */

@NullMarked
module atlantafx.decorations {
    requires static org.jspecify;
    requires static us.hebi.graalvm.reachability.annotations;

    requires transitive javafx.controls;

    exports atlantafx.decorations;
    opens atlantafx.decorations.theme;
}
