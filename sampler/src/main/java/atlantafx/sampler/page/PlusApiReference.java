/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page;

import io.github.aevorineon.atlantafxplus.controls.*;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Hyperlink;
import atlantafx.sampler.event.BrowseEvent;
import atlantafx.sampler.event.DefaultEventBus;
import java.net.URI;
import javafx.scene.control.Separator;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.lang.reflect.Executable;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.WildcardType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** 从实际打包类生成 API，避免漏掉重载、回调及嵌套类型。 */
public final class PlusApiReference {
    private static final String CONTROLS = "io.github.aevorineon.atlantafxplus.controls.";
    private static final Pattern PACKAGE = Pattern.compile("(?:[a-z_][\\w$]*\\.)+");
    private static final Map<String, List<Class<?>>> TYPES = Map.ofEntries(
        Map.entry("autocomplete", List.of(Autocomplete.class)),
        Map.entry("cascader", List.of(Cascader.class)),
        Map.entry("mention", List.of(Mention.class, MentionArea.class)),
        Map.entry("rate", List.of(Rate.class)),
        Map.entry("transfer", List.of(Transfer.class)),
        Map.entry("form", List.of(PlusForm.class, PlusFormModel.class)),
        Map.entry("input-number", List.of(PlusInputNumber.class)),
        Map.entry("input-tag", List.of(PlusInputTag.class)),
        Map.entry("input-otp", List.of(PlusInputOtp.class)),
        Map.entry("upload", List.of(Upload.class)),
        Map.entry("avatar", List.of(Avatar.class, AvatarGroup.class)),
        Map.entry("badge", List.of(Badge.class)),
        Map.entry("timeline", List.of(Timeline.class)),
        Map.entry("statistic", List.of(Statistic.class, Countdown.class)),
        Map.entry("charts", List.of(PlusChart.class, PlusChartAppearance.class, PlusStatisticCard.class,
            PlusGauge.class, PlusContributionHeatmap.class)),
        Map.entry("table", List.of(AtlantaTable.class, TableColumnFilter.class, AtlantaSpanReport.class)),
        Map.entry("descriptions", List.of(AtlantaDescriptions.class)),
        Map.entry("image-view", List.of(ImageViewPane.class, ImageCropPane.class)),
        Map.entry("scrollbars", List.of(PlusScrollBars.class)),
        Map.entry("border", List.of(Border.class, Borders.class, PlusConfig.class)),
        Map.entry("tour", List.of(Tour.class, BubblePlacement.class)),
        Map.entry("popconfirm", List.of(Popconfirm.class, BubblePlacement.class)),
        Map.entry("steps", List.of(Steps.class)),
        Map.entry("message-box", List.of(MessageBox.class)),
        Map.entry("notification", List.of(PlusNotification.class)),
        Map.entry("loading", List.of(PlusLoading.class)),
        Map.entry("tray-notification", List.of(PlusTrayNotification.class, SystemTrayNotifications.class))
    );
    private static final Map<String, String> NOTES = Map.ofEntries(
        Map.entry("setAsyncSuggestionProvider", "注入异步建议函数；宿主提供数据源，不在控件内固定请求地址。"),
        Map.entry("setBeforeUploadAsync", "异步检查上传条目；拒绝时不启动上传。"),
        Map.entry("setCancellableUploader", "提供任务与取消动作，由宿主定义传输行为。"),
        Map.entry("setBeforeUpload", "启动上传前检查条目。"),
        Map.entry("setTargetOrder", "设置穿梭框右侧的目标排列策略。"),
        Map.entry("setChosenKeys", "用业务主键设置目标列表。"),
        Map.entry("setItemMapping", "注入类型安全的主键、文字和禁用状态三个映射。"),
        Map.entry("clearQuery", "清理给定侧的搜索文本，保留勾选。"),
        Map.entry("filterErrorProperty", "观察对应侧的筛选错误；用户界面不公开异常详情。"),
        Map.entry("setValidateOnMove", "切换实际移动后是否执行宿主校验。"),
        Map.entry("setItemHeight", "调整原生虚拟列表单元格的行高。"),
        Map.entry("setRowTone", "按行数据计算语义色。"),
        Map.entry("setPinnedColumns", "固定完整的顶层前缀与后缀列（含完整分组）；要求原生可变行高。"),
        Map.entry("pinsActiveProperty", "观察固定列是否实际绘制。视口过窄或不满足皮肤条件时可回退。"),
        Map.entry("setModal", "开启全窗引导遮罩；未开启时仅显示当前锚点提示。"),
        Map.entry("setAutomaticColors", "启用确定性的标签配色；默认关闭，同一文字不受排列变化影响。"),
        Map.entry("setTagPalette", "自定义单个标签的语义配色。返回空值时回退到自动配色或主题默认颜色。"),
        Map.entry("showOverlay", "显示原生遮罩预览；宿主 StackPane 决定覆盖范围。"),
        Map.entry("setPlacement", "指定首选定位；靠近屏幕边缘时允许回退。"),
        Map.entry("start", "启动当前引导流程。"),
        Map.entry("dismiss", "主动关闭，不等同于确认。"),
        Map.entry("validateAsync", "返回异步验证结果；使用 JavaFX 应用线程访问控件。"),
        Map.entry("setFieldAppearance", "对单个表单字段应用外观覆盖。"),
        Map.entry("selectValues", "按层级选项值查找并选择路径。"),
        Map.entry("getVisible", "读取控件当前可见状态。")
    );

    private PlusApiReference() {}

    public static Node create(String route) {
        var result = new VBox(12);
        result.setMinWidth(0);
        result.setId("plus-api-reference");
        result.getStyleClass().add("plus-api-reference");
        result.getChildren().add(label("以下为扩展控件自身声明的 Java API。通用属性与行为请查阅各类型的 JavaFX 或 AtlantaFX 父类文档。界面相关调用在 JavaFX 应用线程执行。", true));
        var documented = new LinkedHashSet<Class<?>>();
        var roots = TYPES.get(route);
        if (roots == null) throw new IllegalArgumentException("未知 API 页面：" + route);
        roots.forEach(type -> addTypes(type, documented));
        documented.forEach(type -> result.getChildren().add(typeSection(type)));
        return result;
    }

    private static void addTypes(Class<?> type, LinkedHashSet<Class<?>> collected) {
        if (!collected.add(type)) return;
        Arrays.stream(type.getDeclaredClasses()).filter(c -> Modifier.isPublic(c.getModifiers()))
            .sorted(Comparator.comparing(Class::getSimpleName)).forEach(c -> addTypes(c, collected));
        // 同时纳入签名中的扩展数据类型，例如验证结果、列筛选项、传输状态。
        Arrays.stream(type.getDeclaredMethods())
            .filter(m -> Modifier.isPublic(m.getModifiers()) && !m.isSynthetic() && !m.isBridge())
            .sorted(Comparator.comparing(Method::getName).thenComparing(PlusApiReference::signature))
            .forEach(m -> {
                addRelated(m.getGenericReturnType(), collected);
                Arrays.stream(m.getGenericParameterTypes()).forEach(t -> addRelated(t, collected));
            });
        Arrays.stream(type.getConstructors()).sorted(Comparator.comparing(PlusApiReference::signature))
            .forEach(c -> Arrays.stream(c.getGenericParameterTypes()).forEach(t -> addRelated(t, collected)));
    }

    private static void addRelated(Type type, LinkedHashSet<Class<?>> collected) {
        switch (type) {
            case Class<?> cls -> {
                if (cls.isArray()) addRelated(cls.componentType(), collected);
                else if ((cls.getPackageName() + ".").equals(CONTROLS) && Modifier.isPublic(cls.getModifiers()))
                    addTypes(cls, collected);
            }
            case ParameterizedType p -> {
                addRelated(p.getRawType(), collected);
                Arrays.stream(p.getActualTypeArguments()).forEach(t -> addRelated(t, collected));
            }
            case GenericArrayType a -> addRelated(a.getGenericComponentType(), collected);
            case WildcardType w -> {
                Arrays.stream(w.getUpperBounds()).forEach(t -> addRelated(t, collected));
                Arrays.stream(w.getLowerBounds()).forEach(t -> addRelated(t, collected));
            }
            default -> {}
        }
    }

    private static VBox typeSection(Class<?> type) {
        var heading = label(type.getName().replace(CONTROLS, "").replace('$', '.'), false);
        heading.setStyle("-fx-font-weight: bold; -fx-font-size: 1.1em;");
        var info = label(type.isEnum() ? "枚举" : type.isRecord() ? "记录类型" : type.isInterface() ? "接口" : "类", true);
        var parent = type.getGenericSuperclass();
        if (parent != null && parent != Object.class && !type.isRecord() && !type.isEnum()) {
            info.setText(info.getText() + " · 父类 " + typeName(parent));
        }
        var rows = new GridPane();
        rows.setMinWidth(0);
        rows.setHgap(10);
        rows.setVgap(6);
        rows.setPadding(new Insets(5, 0, 8, 0));
        var primary = new ColumnConstraints(); primary.setMinWidth(0); primary.setPercentWidth(62);
        var secondary = new ColumnConstraints(); secondary.setMinWidth(0); secondary.setPercentWidth(38);
        rows.getColumnConstraints().setAll(primary, secondary);
        addRow(rows, 0, "Java 签名", "用途 / 类别", true);
        int row = 1;
        if (type.isEnum()) {
            for (var value : type.getEnumConstants()) addRow(rows, row++, ((Enum<?>) value).name(), "枚举值", false);
        }
        for (var field : Arrays.stream(type.getDeclaredFields())
                .filter(f -> Modifier.isPublic(f.getModifiers()) && !f.isSynthetic() && !f.isEnumConstant())
                .sorted(Comparator.comparing(java.lang.reflect.Field::getName)).toList()) {
            addRow(rows, row++, typeName(field.getGenericType()) + " " + field.getName(), "公开字段", false);
        }
        for (var constructor : Arrays.stream(type.getConstructors())
                .sorted(Comparator.comparing(PlusApiReference::signature)).toList()) {
            addRow(rows, row++, signature(constructor), "构造实例", false);
        }
        for (var method : Arrays.stream(type.getDeclaredMethods())
                .filter(m -> Modifier.isPublic(m.getModifiers()) && !m.isSynthetic() && !m.isBridge())
                .sorted(Comparator.comparing(Method::getName).thenComparing(PlusApiReference::signature)).toList()) {
            addRow(rows, row++, signature(method), describe(method), false);
        }
        var section = new VBox(5, heading, info);
        if (parent instanceof Class<?> || parent instanceof ParameterizedType) {
            Type raw = parent instanceof ParameterizedType p ? p.getRawType() : parent;
            if (raw instanceof Class<?> cls && cls.getPackageName().startsWith("javafx.")) {
                var link = new Hyperlink("查看 JavaFX 父类 API：" + cls.getSimpleName());
                var uri = URI.create("https://openjfx.io/javadoc/27/" + cls.getModule().getName()
                    + "/" + cls.getName().replace('.', '/') + ".html");
                link.setOnAction(_ -> DefaultEventBus.getInstance().publish(new BrowseEvent(uri)));
                section.getChildren().add(link);
            }
        }
        section.getChildren().addAll(rows, new Separator());
        return section;
    }

    private static Label label(String text, boolean muted) {
        var label = new Label(text);
        label.setWrapText(true);
        label.setMinWidth(0);
        label.setMaxWidth(Double.MAX_VALUE);
        if (muted) label.setStyle("-fx-text-fill: -color-fg-muted;");
        return label;
    }

    private static void addRow(GridPane grid, int row, String signature, String detail, boolean header) {
        var a = label(signature, false);
        var b = label(detail, !header);
        a.getStyleClass().add(header ? "plus-api-heading" : "plus-api-signature");
        if (header) {
            a.setStyle("-fx-font-weight: bold;");
            b.setStyle("-fx-font-weight: bold;");
        } else {
            a.setStyle("-fx-font-family: monospace;");
        }
        GridPane.setHgrow(a, Priority.ALWAYS);
        GridPane.setHgrow(b, Priority.ALWAYS);
        grid.addRow(row, a, b);
    }

    private static String signature(Executable e) {
        var name = e instanceof Method m ? m.getName() : e.getDeclaringClass().getSimpleName();
        var parameters = Arrays.stream(e.getGenericParameterTypes()).map(PlusApiReference::typeName)
            .collect(Collectors.joining(", "));
        if (e.isVarArgs() && parameters.endsWith("[]")) parameters = parameters.substring(0, parameters.length()-2) + "...";
        var returns = e instanceof Method m ? " → " + typeName(m.getGenericReturnType()) : "";
        return (Modifier.isStatic(e.getModifiers()) ? "static " : "") + name + "(" + parameters + ")" + returns;
    }

    private static String describe(Method m) {
        var name = m.getName();
        if (NOTES.containsKey(name)) return NOTES.get(name);
        if (name.endsWith("Property")) return "可观察属性";
        if (name.startsWith("setOn")) return "设置事件 / 回调";
        if (name.startsWith("getOn")) return "读取事件 / 回调";
        if (name.startsWith("set")) return "设置 " + name.substring(3);
        if (name.startsWith("get")) return "读取 " + name.substring(3);
        if (name.startsWith("is")) return "查询 " + name.substring(2) + " 状态";
        if (name.startsWith("clear")) return "清除当前值或状态";
        if (name.startsWith("remove")) return "移除给定项";
        if (name.startsWith("add")) return "添加给定项";
        return "公开方法";
    }

    private static String typeName(Type type) {
        return PACKAGE.matcher(type.getTypeName()).replaceAll("").replace('$', '.');
    }
}
