/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Cell;
import javafx.scene.control.Control;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.TreeView;

/**
 * 在场景或单个控件上配置滚动条的外观及显示时机。保留皮肤的滚动范围、
 * 原生滚轮、触控、键盘以及虚拟化逻辑。调用配置方法须在 JavaFX 线程。
 */
public final class PlusScrollBars {
    private static final String CSS = Objects.requireNonNull(
        PlusScrollBars.class.getResource("scrollbars.css")).toExternalForm();
    private static final Object SCENE_KEY = new Object();
    private static final Object OWNER_KEY = new Object();
    private static final Object LOCAL_KEY = new Object();
    private static final Object CLASSES_KEY = new Object();
    private static final String HOST = "plus-scroll-host";

    public enum Family {
        SCROLL_PANE, TEXT_AREA, LIST_VIEW, TREE_VIEW, TABLE_VIEW, TREE_TABLE_VIEW, SCROLL_BAR
    }

    public enum Visibility {
        /** 不覆盖宿主皮肤的行为。 */
        THEME(""),
        /** 需要滚动时保持完整可见，不强制创建滚动条。 */
        ALWAYS("plus-scroll-always"),
        /** 鼠标位于控件内时可见；保留 Tab 等键盘输入带来的可见焦点提示。 */
        HOVER("plus-scroll-pointer"),
        /** 鼠标位于控件内，或该控件（含子控件）有焦点时可见。 */
        HOVER_OR_FOCUS("plus-scroll-hover"),
        /** 隐藏绘制并排除鼠标拾取；维持原滚动与布局。 */
        HIDDEN("plus-scroll-hidden");

        private final String css;
        Visibility(String css) { this.css = css; }
    }

    public enum Style {
        THEME(""),
        /** 无轨道的紧凑款。 */
        MINIMAL("plus-scroll-minimal"),
        /** 较大的点击区域和清楚可见的轨道。 */
        COMFORTABLE("plus-scroll-comfortable");

        private final String css;
        Style(String css) { this.css = css; }
    }

    public record Options(Visibility visibility, Style style) {
        public static final Options THEME = new Options(Visibility.THEME, Style.THEME);
        public Options {
            Objects.requireNonNull(visibility, "visibility");
            Objects.requireNonNull(style, "style");
        }
    }

    private record Local(Options options, boolean ownsStylesheet) {}
    private record Markers(String role, String visibility, String style) {}

    private PlusScrollBars() {}

    /** 获取或安装当前场景的配置；每个场景独立，关闭后可重新安装。 */
    public static Scope install(Scene scene) {
        checkThread();
        Objects.requireNonNull(scene, "scene");
        if (scene.getProperties().get(SCENE_KEY) instanceof Scope installed) return installed;
        var scope = new Scope(scene);
        scene.getProperties().put(SCENE_KEY, scope);
        return scope;
    }

    /** 设置单个控件的覆盖项；不改变同族其他控件，也不改变场景默认项。 */
    public static void setLocal(Control control, Options options) {
        checkThread();
        Objects.requireNonNull(options, "options");
        requireFamily(control);
        var properties = control.getProperties();
        boolean ownsStylesheet = properties.get(LOCAL_KEY) instanceof Local previous
            ? previous.ownsStylesheet() : !control.getStylesheets().contains(CSS);
        if (ownsStylesheet && !control.getStylesheets().contains(CSS)) control.getStylesheets().add(CSS);
        properties.put(LOCAL_KEY, new Local(options, ownsStylesheet));
        refresh(control);
    }

    /** 撤销局部覆盖，重新跟随当前场景。 */
    public static void clearLocal(Control control) {
        checkThread();
        requireFamily(control);
        if (control.getProperties().remove(LOCAL_KEY) instanceof Local old) {
            if (old.ownsStylesheet()) control.getStylesheets().remove(CSS);
            refresh(control);
        }
    }

    public static final class Scope implements AutoCloseable {
        private final Scene scene;
        private final boolean ownsStylesheet;
        private final Map<Family, Options> families = new EnumMap<>(Family.class);
        private final Map<Node, Runnable> observed = new IdentityHashMap<>();
        private final Map<Control, Family> owners = new IdentityHashMap<>();
        private final ChangeListener<Parent> roots = (_, previous, next) -> {
            unwatch(previous);
            watch(next);
        };
        private Options defaults = Options.THEME;
        private boolean closed;
        private boolean observing;

        private Scope(Scene scene) {
            this.scene = scene;
            ownsStylesheet = !scene.getStylesheets().contains(CSS);
            if (ownsStylesheet) scene.getStylesheets().add(CSS);
        }

        /** 修改未作单独配置的控件族。 */
        public Scope setDefault(Options options) {
            checkOpen();
            defaults = Objects.requireNonNull(options, "options");
            update();
            return this;
        }

        public Options getDefault() {
            return defaults;
        }

        /** 修改给定控件族；同一场景内的新控件也会采用这项配置。 */
        public Scope set(Family family, Options options) {
            checkOpen();
            families.put(Objects.requireNonNull(family, "family"), Objects.requireNonNull(options, "options"));
            update();
            return this;
        }

        /** 返回该控件族的场景配置（不含各控件的局部覆盖）。 */
        public Options get(Family family) {
            return families.getOrDefault(Objects.requireNonNull(family, "family"), defaults);
        }

        /** 让该控件族重新跟随场景默认项。 */
        public Scope clear(Family family) {
            checkOpen();
            families.remove(Objects.requireNonNull(family, "family"));
            update();
            return this;
        }

        /** 移除本配置安装的标记和监听；单控件覆盖独立保留。 */
        @Override public void close() {
            checkThread();
            if (closed) return;
            closed = true;
            stopObserving();
            scene.getProperties().remove(SCENE_KEY);
            if (ownsStylesheet) scene.getStylesheets().remove(CSS);
        }

        private void update() {
            if (defaults.equals(Options.THEME) && families.values().stream().allMatch(Options.THEME::equals)) {
                stopObserving();
                return;
            }
            if (!observing) {
                observing = true;
                scene.rootProperty().addListener(roots);
                watch(scene.getRoot());
            } else {
                owners.keySet().forEach(PlusScrollBars::refresh);
            }
        }

        private void stopObserving() {
            if (!observing) return;
            observing = false;
            scene.rootProperty().removeListener(roots);
            unwatch(scene.getRoot());
        }

        private void checkOpen() {
            checkThread();
            if (closed) throw new IllegalStateException("滚动条配置已关闭");
        }

        private void watch(Node node) {
            if (node == null || observed.containsKey(node) || node instanceof Cell<?>) return;
            Family family = node instanceof Control candidate ? family(candidate) : null;
            if (node instanceof Control control && family != null) {
                if (control.getProperties().get(OWNER_KEY) instanceof Scope other && other != this) {
                    other.unwatch(control);
                }
                owners.put(control, family);
                control.getProperties().put(OWNER_KEY, this);
                // 不监听虚拟化单元格及 TextArea 皮肤私有 ScrollPane。只观察外部自定义视口内容。
                if (control instanceof ScrollPane pane) {
                    ChangeListener<Node> content = (_, previous, next) -> {
                        unwatch(previous);
                        watch(next);
                    };
                    observed.put(control, () -> {
                        pane.contentProperty().removeListener(content);
                        unwatch(pane.getContent());
                    });
                    pane.contentProperty().addListener(content);
                    watch(pane.getContent());
                } else {
                    observed.put(control, () -> {});
                }
                refresh(control);
            } else if (node instanceof Parent parent) {
                ListChangeListener<Node> children = change -> {
                    while (change.next()) {
                        if (change.wasRemoved()) change.getRemoved().forEach(this::unwatch);
                        if (change.wasAdded()) change.getAddedSubList().forEach(this::watch);
                    }
                };
                parent.getChildrenUnmodifiable().addListener(children);
                observed.put(node, () -> {
                    parent.getChildrenUnmodifiable().removeListener(children);
                    parent.getChildrenUnmodifiable().forEach(this::unwatch);
                });
                parent.getChildrenUnmodifiable().forEach(this::watch);
            }
        }

        private void unwatch(Node node) {
            var detach = observed.remove(node);
            if (detach != null) detach.run();
            if (node instanceof Control control && owners.remove(control) != null) {
                if (control.getProperties().get(OWNER_KEY) == this) {
                    control.getProperties().remove(OWNER_KEY);
                    refresh(control);
                }
            }
        }
    }

    private static void refresh(Control control) {
        var properties = control.getProperties();
        var family = requireFamily(control);
        var options = properties.get(LOCAL_KEY) instanceof Local local ? local.options()
            : properties.get(OWNER_KEY) instanceof Scope scope ? scope.get(family) : Options.THEME;
        Markers before = properties.get(CLASSES_KEY) instanceof Markers old ? old : null;
        Markers next = options.equals(Options.THEME) ? null
            : new Markers(role(family), options.visibility().css, options.style().css);
        if (Objects.equals(before, next)) return;
        var classes = control.getStyleClass();
        if (before != null) {
            classes.removeAll(HOST, before.role());
            if (!before.visibility().isEmpty()) classes.remove(before.visibility());
            if (!before.style().isEmpty()) classes.remove(before.style());
            properties.remove(CLASSES_KEY);
        }
        if (next != null) {
            classes.addAll(HOST, next.role());
            if (!next.visibility().isEmpty()) classes.add(next.visibility());
            if (!next.style().isEmpty()) classes.add(next.style());
            properties.put(CLASSES_KEY, next);
        }
    }

    private static String role(Family family) {
        return switch (family) {
            case SCROLL_PANE -> "plus-scroll-pane";
            case TEXT_AREA -> "plus-scroll-edit";
            case LIST_VIEW, TREE_VIEW, TABLE_VIEW, TREE_TABLE_VIEW -> "plus-scroll-virtual";
            case SCROLL_BAR -> "plus-scroll-single";
        };
    }

    private static Family family(Control control) {
        if (control instanceof ScrollPane) return Family.SCROLL_PANE;
        if (control instanceof TextArea) return Family.TEXT_AREA;
        if (control instanceof ListView<?>) return Family.LIST_VIEW;
        if (control instanceof TreeView<?>) return Family.TREE_VIEW;
        if (control instanceof TableView<?>) return Family.TABLE_VIEW;
        if (control instanceof TreeTableView<?>) return Family.TREE_TABLE_VIEW;
        if (control instanceof ScrollBar) return Family.SCROLL_BAR;
        return null;
    }

    private static Family requireFamily(Control control) {
        var family = family(Objects.requireNonNull(control, "control"));
        if (family == null) throw new IllegalArgumentException("该控件没有受支持的滚动条类型");
        return family;
    }

    private static void checkThread() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("请在 JavaFX 应用线程配置滚动条");
        }
    }
}

