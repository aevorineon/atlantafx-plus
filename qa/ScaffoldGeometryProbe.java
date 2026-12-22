/* SPDX-License-Identifier: MIT */

import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.ThemeManager;
import io.github.aevorineon.atlantafxplus.controls.Border;
import io.github.aevorineon.atlantafxplus.controls.Steps;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 实测普通按钮、数据行、步骤行和扩展卡片各自的可见尺寸，不只检查 CSS 字符串。 */
public final class ScaffoldGeometryProbe extends Application {
    private record Metrics(int radius, int row, int stepMin, int shadowRadius) { }

    private static final List<Metrics> EXPECTED = List.of(
        new Metrics(8, 31, 48, 0),
        new Metrics(11, 35, 54, 10),
        new Metrics(5, 33, 50, 7),
        new Metrics(7, 36, 56, 13),
        new Metrics(3, 29, 46, 5),
        new Metrics(14, 38, 58, 14)
    );

    private boolean passed;

    @Override
    public void start(Stage stage) {
        ThemeManager.instance().setTheme(ScaffoldThemes.all().getFirst());
        var primary = new Button("继续");
        var circle = new Button("+");
        circle.getStyleClass().add("button-circle");
        var pill = new Button("上一页");
        pill.getStyleClass().add("left-pill");
        var standard = table(false);
        var dense = table(true);
        var standardSteps = steps("待审核", null);
        var simple = steps("已提交", null);
        simple.setSimple(true);
        var multiLine = steps("有说明的步骤", "说明第一行\n说明第二行\n说明第三行\n说明第四行");
        var frame = new Border(new Label("信息卡片"), Border.Variant.SOLID);
        var root = new VBox(10, new HBox(12, primary, circle, pill), new HBox(16, standard, dense),
            standardSteps, simple, multiLine, frame);
        root.setStyle("-fx-padding: 18px;");
        root.setFocusTraversable(true);
        stage.setScene(new Scene(root, 510, 575));
        stage.setTitle("Plus 六套主题几何验证");
        stage.show();

        Platform.runLater(() -> {
            try {
                Set<Integer> visibleStepHeights = new HashSet<>();
                Set<Integer> visibleTableHeights = new HashSet<>();
                var themes = ScaffoldThemes.all();
                require(themes.size() == EXPECTED.size(), "theme count");
                for (int i = 0; i < themes.size(); i++) {
                    var theme = themes.get(i);
                    var metrics = EXPECTED.get(i);
                    ThemeManager.instance().setTheme(theme);
                    root.requestFocus();
                    root.applyCss();
                    root.layout();

                    double radius = primary.getBackground().getFills().getFirst().getRadii().getTopLeftHorizontalRadius();
                    near(metrics.radius(), radius, 0.01, "stock button outer radius");
                    var circleRadius = circle.getBackground().getFills().getFirst().getRadii();
                    require(circleRadius.getTopLeftHorizontalRadius() > 40, "circle styling must not be flattened");
                    var pillRadius = pill.getBackground().getFills().getFirst().getRadii();
                    near(metrics.radius(), pillRadius.getTopLeftHorizontalRadius(), 0.01, "pill exterior cap");
                    near(0, pillRadius.getTopRightHorizontalRadius(), 0.01, "pill join remains square");

                    var row = row(standard);
                    var denseRow = row(dense);
                    near(metrics.row(), row.getHeight(), 0.9, "ordinary table row actual height");
                    near(28, denseRow.getHeight(), 0.9, "original compact density must remain 2em at 14px");

                    Region step = stepRow(standardSteps);
                    near(metrics.stepMin(), step.getMinHeight(), 0.01, "extension standard step minimum");
                    require(step.getHeight() >= metrics.stepMin() - 0.9, "extension step uses the CSS minimum");
                    require(stepRow(simple).getMinHeight() == Region.USE_COMPUTED_SIZE, "simple step keeps natural size");
                    require(stepRow(multiLine).getHeight() > metrics.stepMin() + 8, "long step expands without a max-height clamp");

                    var effect = frame.getEffect();
                    if (metrics.shadowRadius() == 0) {
                        require(effect == null, "flat outline in Clear Day");
                    } else {
                        require(effect instanceof DropShadow, "scaffold frame shadow");
                        near(metrics.shadowRadius(), ((DropShadow) effect).getRadius(), 0.01, "visible shadow radius");
                    }

                    visibleTableHeights.add((int) Math.round(row.getHeight()));
                    visibleStepHeights.add((int) Math.round(step.getHeight()));
                    System.out.printf("PASS %s native radius %.0f table %.1f/dense %.1f step %.1f shadow %d%n",
                        theme.getName(), radius, row.getHeight(), denseRow.getHeight(), step.getHeight(), metrics.shadowRadius());
                }
                require(visibleStepHeights.size() == 6, "each standard step must actually have a distinct height");
                require(visibleTableHeights.size() == 6, "each standard table must actually have a distinct density");

                ThemeManager.instance().setTheme(new PrimerLight());
                root.applyCss();
                root.layout();
                require(frame.getEffect() == null, "stock theme clears previous scaffold shadow");
                require(stepRow(standardSteps).getMinHeight() == Region.USE_COMPUTED_SIZE, "stock theme restores previous step size");
                near(4, primary.getBackground().getFills().getFirst().getRadii().getTopLeftHorizontalRadius(),
                    0.01, "stock Primer button geometry restored");
                System.out.printf("PASS distinct layout at scale %.2f; original Primer geometry restored%n",
                    stage.getOutputScaleX());
                passed = true;
            } catch (Throwable failure) {
                failure.printStackTrace();
            } finally {
                stage.close();
                Platform.exit();
            }
        });
    }

    private static TableView<String> table(boolean dense) {
        var table = new TableView<>(FXCollections.observableArrayList("当前记录"));
        if (dense) {
            table.getStyleClass().add("dense");
        }
        table.setPrefSize(225, 105);
        var text = new TableColumn<String, String>(dense ? "紧凑" : "标准");
        text.setPrefWidth(200);
        text.setCellValueFactory(value -> new SimpleStringProperty(value.getValue()));
        table.getColumns().add(text);
        return table;
    }

    private static TableRow<?> row(TableView<?> table) {
        return (TableRow<?>) table.lookupAll(".table-row-cell").stream()
            .filter(node -> node instanceof TableRow<?> row && !row.isEmpty() && row.getIndex() == 0)
            .findFirst().orElseThrow();
    }

    private static Steps steps(String title, String description) {
        return new Steps(Orientation.VERTICAL, List.of(new Steps.Step(title, description)));
    }

    private static Region stepRow(Steps steps) {
        return (Region) steps.lookup(".ap-step-row");
    }

    private static void near(double expected, double observed, double tolerance, String message) {
        require(Math.abs(expected - observed) <= tolerance, message + ": expected " + expected + ", got " + observed);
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
