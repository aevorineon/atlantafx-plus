/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.CupertinoDark;
import atlantafx.base.theme.CupertinoLight;
import atlantafx.base.theme.Dracula;
import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.scaffold.ui.AdminDialogs;
import atlantafx.orders.scaffold.ui.AdminForms;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import atlantafx.orders.scaffold.ui.AdminTables;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import java.util.ArrayList;
import java.util.List;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Border;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/** 在真实 Scene / Window 中检查 13 套主题的边界样式，以及窄布局切换。 */
public final class OrderThemeBoundaryProbe extends Application {
    private static Throwable error;
    private static final double EPSILON = 0.6;

    @Override
    public void start(Stage stage) {
        var themes = new ArrayList<Theme>(ScaffoldThemes.all());
        themes.addAll(List.of(new PrimerLight(), new PrimerDark(), new NordLight(), new NordDark(),
            new CupertinoLight(), new CupertinoDark(), new Dracula()));
        ThemeManager.instance().setTheme(themes.getFirst());
        var table = AdminTables.frame(new TableView<String>());
        table.getColumns().add(new TableColumn<>("示例表格"));
        table.setPrefHeight(115);
        var form = AdminForms.section("联系资料", "用于测试分组边界", new TextField());
        var panel = AdminSurfaces.panel(new VBox(new Label("分组")));
        var page = AdminSurfaces.page(new VBox(13, panel, form, table));
        var host = new StackPane(page);
        var scene = new Scene(host, 880, 560);
        stage.setScene(scene);
        PlusStyles.install(scene);
        stage.show();
        Platform.runLater(() -> verify(stage, themes, page, table, form, panel, host, 0));
    }

    private void verify(Stage stage, List<Theme> themes, VBox page, TableView<?> table,
                        VBox form, VBox panel, StackPane host, int index) {
        if (index == themes.size()) {
            System.out.println("ORDER_THEMES_BOUNDARY_PASS " + index + " themes; table/form/section and one dialog frame");
            stage.hide();
            Platform.exit();
            return;
        }
        Theme theme = themes.get(index);
        try {
            ThemeManager.instance().setTheme(theme);
            host.applyCss();
            host.layout();
            near(page.getPadding().getLeft(), 24, theme.getName() + " normal gutter");
            check(border(table.getBorder()) && border(form.getBorder()) && border(panel.getBorder()),
                theme.getName() + " table/form/section edge");
            var content = new VBox(10, new Label("清晰的正文"));
            var dialog = AdminDialogs.window(stage, "单层边框", content, 465);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.show();
            try {
                var pane = dialog.getDialogPane();
                pane.applyCss();
                pane.layout();
                check(border(pane.getBorder()), theme.getName() + " dialog frame");
                check(pane.getContent() instanceof Region body && body.getPadding().getLeft() >= 15
                    && !border(body.getBorder()) && content.getParent() == body,
                    theme.getName() + " padded single transparent body");
            } finally {
                dialog.close();
            }
            host.resize(690, host.getHeight());
            host.applyCss();
            host.layout();
            // 在独立 Region 上触发同一响应式断点，避免依赖桌面窗口管理器的重排时机。
            page.resize(690, page.getHeight());
            page.applyCss();
            near(page.getPadding().getLeft(), 18, theme.getName() + " narrow gutter");
            page.resize(880, page.getHeight());
            host.resize(880, host.getHeight());
            page.applyCss();
            Platform.runLater(() -> verify(stage, themes, page, table, form, panel, host, index + 1));
        } catch (Throwable failure) {
            error = failure;
            stage.hide();
            Platform.exit();
        }
    }

    private static boolean border(Border border) {
        return border != null && border.getStrokes().stream().anyMatch(stroke ->
            stroke.getWidths().getTop() > 0 && (!(stroke.getTopStroke() instanceof Color c)
                || c.getOpacity() > 0.03));
    }

    private static void near(double value, double expected, String message) {
        check(Math.abs(value - expected) <= EPSILON, message + ": " + value);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        launch(args);
        if (error != null) throw new AssertionError("Theme boundary verification failed", error);
    }
}
