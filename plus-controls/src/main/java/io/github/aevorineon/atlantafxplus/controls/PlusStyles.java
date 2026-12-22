package io.github.aevorineon.atlantafxplus.controls;

import java.net.URL;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.scene.Parent;
import javafx.scene.Scene;

/** 挂接 Plus CSS，不替换原有样式或 AtlantaFX 用户代理主题。 */
public final class PlusStyles {

    /** 可独立挂接的控件样式表。 */
    public enum Area {
        CHOICES("choices.css"),
        TRANSFER("transfer.css"),
        FORMS("forms.css"),
        DATA("data.css"),
        TABLE("table.css"),
        MEDIA("media.css"),
        LOADING("loading.css");

        private final String resource;

        Area(String resource) {
            this.resource = resource;
        }
    }

    private PlusStyles() { }

    /** 返回可添加至 JavaFX 样式表列表的 CSS 资源地址。 */
    public static String stylesheet(Area area) {
        String path = Objects.requireNonNull(area, "area").resource;
        URL url = PlusStyles.class.getResource(path);
        if (url == null) {
            throw new IllegalStateException("Missing Plus stylesheet: " + path);
        }
        return url.toExternalForm();
    }

    /** 返回默认 CSS 顺序，不修改场景或节点子树。 */
    public static List<String> stylesheets() {
        return Arrays.stream(Area.values()).map(PlusStyles::stylesheet).toList();
    }

    /** 为现有 Scene 追加 Plus 样式并去除重复地址；区域列表为空时追加全部。 */
    public static void install(Scene scene, Area... areas) {
        install(Objects.requireNonNull(scene, "scene").getStylesheets(), areas);
    }

    /** 仅为一个节点子树追加样式，例如对话框或独立面板；区域列表为空时追加全部。 */
    public static void install(Parent parent, Area... areas) {
        install(Objects.requireNonNull(parent, "parent").getStylesheets(), areas);
    }

    private static void install(ObservableList<String> target, Area[] areas) {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("Install Plus styles on the JavaFX application thread");
        }
        Objects.requireNonNull(areas, "areas");
        List<String> ordered = areas.length == 0 ? stylesheets()
            : Arrays.stream(areas).map(PlusStyles::stylesheet).distinct().toList();
        var owned = new HashSet<>(ordered);
        var present = new HashSet<String>();
        // 只清理本次请求的 Plus 资源；不重排列宿主的样式或移除其重复项。
        target.removeIf(url -> owned.contains(url) && !present.add(url));
        target.addAll(ordered.stream().filter(url -> !present.contains(url)).toList());
    }
}
