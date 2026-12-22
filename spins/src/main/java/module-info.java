import org.jspecify.annotations.NullMarked;

/**
 * 提供一套装入指标(aka自旋).
 */
@NullMarked
module atlantafx.spins {
    requires static org.jspecify;

    requires transitive javafx.controls;
    requires transitive atlantafx.base;
    requires javafx.graphics;

    exports atlantafx.spins;
    opens atlantafx.spins;
}