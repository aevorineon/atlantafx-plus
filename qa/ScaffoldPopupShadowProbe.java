/* SPDX-License-Identifier: MIT */

import atlantafx.base.controls.Popover;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import io.github.aevorineon.atlantafxpuls.controls.Border;
import io.github.aevorineon.atlantafxpuls.controls.Popconfirm;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Shape;
import javafx.stage.PopupWindow;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.List;

/** 实测六类原生弹层已生效的阴影参数、边缘颜色和原有控件的影响范围。 */
public final class ScaffoldPopupShadowProbe extends Application {
    private record Profile(String line, String divider, String shadowRgb, int nonPopupShadow) { }

    // 核对独立的色值锚点，而不是把运行中的 CSS 重新读取为预期值。
    private static final List<Profile> EXPECTED = List.of(
        new Profile("#d1deec", "#dde7f1", "#1b3455", 0),
        new Profile("#c7ddcf", "#d4e7db", "#143f2f", 10),
        new Profile("#ded2be", "#eae0cf", "#482d14", 7),
        new Profile("#344764", "#2b3b54", "#020814", 13),
        new Profile("#3d3e48", "#353640", "#06050a", 5),
        new Profile("#ccd7f1", "#dce4f8", "#1f3770", 14)
    );

    private final Button anchor = new Button("弹层锚点");
    private final ComboBox<String> combo = new ComboBox<>();
    private final DatePicker date = new DatePicker();
    private final ColorPicker color = new ColorPicker();
    private final Border frame = new Border(new Label("非弹层边框卡片"), Border.Variant.SOLID);
    private Stage stage;
    private VBox root;
    private boolean passed;

    @Override
    public void start(Stage window) {
        stage = window;
        ThemeManager.instance().setTheme(ScaffoldThemes.all().getFirst());
        combo.getItems().setAll("甲", "乙");
        root = new VBox(15, anchor, combo, date, color, frame);
        root.setStyle("-fx-padding: 24px;");
        stage.setScene(new Scene(root, 540, 560));
        stage.setTitle("Puls 六套弹层阴影验证");
        stage.show();
        Platform.runLater(() -> {
            try {
                var themes = ScaffoldThemes.all();
                require(themes.size() == EXPECTED.size(), "六套主题");
                for (int i = 0; i < themes.size(); i++) {
                    verifyTheme(themes.get(i), EXPECTED.get(i));
                }
                verifyStock(new PrimerLight(), .3, 6);
                verifyStock(new PrimerDark(), .6, 8);
                System.out.printf("POPUP SHADOW PASS: outputScale=%s，六主题 × 六类原生弹层，"
                    + "独立边框卡片、Puls 气泡边线、Primer Light/Dark 均无回归%n", stage.getOutputScaleX());
                passed = true;
            } catch (Throwable failure) {
                failure.printStackTrace();
            } finally {
                stage.close();
                Platform.exit();
            }
        });
    }

    private void verifyTheme(Theme theme, Profile profile) {
        ThemeManager.instance().setTheme(theme);
        pulse(root);

        var menu = new ContextMenu(new MenuItem("一项"));
        menu.show(anchor, Side.BOTTOM, 0, 0);
        checkRegion(theme, profile, "菜单", popup(".context-menu", true), profile.divider());
        menu.hide();

        combo.show();
        checkRegion(theme, profile, "下拉框", popup(".list-view", true), profile.line());
        combo.hide();
        date.show();
        checkRegion(theme, profile, "日期", popup(".date-picker-popup", true), profile.line());
        date.hide();
        color.show();
        checkRegion(theme, profile, "颜色", popup(".color-palette", true), profile.line());
        color.hide();

        var tip = new Tooltip("可读提示");
        tip.show(anchor, stage.getX() + 30, stage.getY() + 68);
        checkRegion(theme, profile, "提示", popup(".tooltip", true), profile.line());
        tip.hide();

        var pop = new Popover(new Label("弹层文字"));
        pop.setAnimated(false);
        pop.show(anchor);
        var node = popup(".popover", true);
        checkShadow(theme, profile, "Popover", node);
        assertEdgePath(node.lookup(".border"), profile.line(), theme.getName() + " 原生 Popover 边线");
        pop.hide();

        if (profile.nonPopupShadow() == 0) {
            require(frame.getEffect() == null, theme.getName() + " 非弹层边框卡片保持平面");
        } else {
            near(profile.nonPopupShadow(), effect(frame).getRadius(), .001, "非弹层边框卡片阴影");
        }

        var confirm = new Popconfirm("继续？");
        require(confirm.show(anchor), "Puls 气泡成功显示");
        var pointer = popup(".ap-pointer-card", false);
        require(pointer.getEffect() == null, "Puls 气泡不叠阴影");
        assertEdgePath(pointer.lookup(".ap-pointer-edge"), profile.line(), "Puls 气泡边线");
        confirm.dismiss();
        System.out.printf("PASS %s × 6: alpha %.2f radius %d spread .10, 六类边线准确；Puls 气泡无外影%n",
            theme.getName(), theme.isDarkMode() ? .32 : .19, theme.isDarkMode() ? 8 : 6);
    }

    private void verifyStock(Theme theme, double spread, int radius) {
        ThemeManager.instance().setTheme(theme);
        pulse(root);
        combo.show();
        var shadow = effect(popup(".list-view", true));
        near(1, shadow.getColor().getOpacity(), .001, theme.getName() + " 原版透明度");
        near(spread, shadow.getSpread(), .001, theme.getName() + " 原版扩散");
        near(radius, shadow.getRadius(), .001, theme.getName() + " 原版半径");
        combo.hide();
    }

    private static void checkRegion(Theme theme, Profile profile, String label, Node node, String expectedEdge) {
        checkShadow(theme, profile, label, node);
        String title = theme.getName() + "/" + label;
        require(node instanceof Region, title + " 边框容器");
        var background = ((Region) node).getBackground();
        require(background != null && background.getFills().size() >= 2, title + " 外框及底色");
        var frame = background.getFills().getFirst();
        var fill = background.getFills().get(1);
        require(Color.web(expectedEdge).equals(frame.getFill()), title + " 实际边框色 " + frame.getFill());
        require(fill.getInsets().getTop() > frame.getInsets().getTop(), title + " 外框有实际可见厚度");
    }

    private static void assertEdgePath(Node path, String expected, String title) {
        require(path instanceof Shape shape && shape.getStrokeWidth() > 0
            && Color.web(expected).equals(shape.getStroke()), title + " 可见描边和色值");
    }

    private static void checkShadow(Theme theme, Profile profile, String label, Node node) {
        String title = theme.getName() + "/" + label;
        var shadow = effect(node);
        var tint = Color.web(profile.shadowRgb());
        var actual = shadow.getColor();
        near(theme.isDarkMode() ? .32 : .19, actual.getOpacity(), .004, title + " 透明度");
        near(tint.getRed(), actual.getRed(), .0001, title + " 红");
        near(tint.getGreen(), actual.getGreen(), .0001, title + " 绿");
        near(tint.getBlue(), actual.getBlue(), .0001, title + " 蓝");
        near(theme.isDarkMode() ? 8 : 6, shadow.getRadius(), .001, title + " 半径");
        near(.1, shadow.getSpread(), .001, title + " 扩散");
        near(0, shadow.getOffsetX(), .001, title + " 横向偏移");
        near(2, shadow.getOffsetY(), .001, title + " 纵向偏移");
        require(shadow.getBlurType() == BlurType.THREE_PASS_BOX, title + " 模糊类型");
    }

    private static DropShadow effect(Node node) {
        if (node.getEffect() instanceof DropShadow shadow) {
            return shadow;
        }
        throw new AssertionError("没有识别到实际阴影: " + node + " effect " + node.getEffect());
    }

    private static Node popup(String selector, boolean hasShadow) {
        for (Window window : List.copyOf(Window.getWindows())) {
            if (window instanceof PopupWindow && window.isShowing()) {
                var popupRoot = window.getScene().getRoot();
                pulse(popupRoot);
                // PopupControl 有一个负责 CSS 继承的桥接节点；读实际绘制阴影的皮肤节点。
                for (Node node : popupRoot.lookupAll(selector)) {
                    if ((!hasShadow || node.getEffect() instanceof DropShadow)
                        && node.getBoundsInLocal().getWidth() > 0 && node.getBoundsInLocal().getHeight() > 0) {
                        return node;
                    }
                }
            }
        }
        throw new AssertionError("未显示 " + selector + " " + Window.getWindows());
    }

    private static void pulse(Parent node) {
        node.applyCss();
        node.requestLayout();
        node.layout();
    }

    private static void near(double expected, double actual, double tolerance, String title) {
        require(Math.abs(expected - actual) <= tolerance, title + " 预期 " + expected + " 实际 " + actual);
    }

    private static void require(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }

    @Override
    public void stop() {
        if (!passed) {
            System.exit(1);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
