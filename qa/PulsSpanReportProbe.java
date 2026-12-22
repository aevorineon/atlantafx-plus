/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.AtlantaSpanReport;
import io.github.aevorineon.atlantafxpuls.controls.PulsStyles;
import java.util.List;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/** 检查原生只读合并网格的几何尺寸和输入拒绝，不涉及 TableView 皮肤。 */
public class PulsSpanReportProbe extends Application {
    private boolean passed;
    @Override public void start(Stage stage) {
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var grid = new AtlantaSpanReport(4, 4);
        var cells = List.of(new AtlantaSpanReport.Cell(0, 0, 2, 2, "季度预算", true),
            new AtlantaSpanReport.Cell(0, 2, 1, 2, "预算与执行", true),
            new AtlantaSpanReport.Cell(2, 0, 1, 1, "研发", false));
        grid.setCells(cells);
        var root = new StackPane(grid);
        var scene = new Scene(root, 510, 310);
        PulsStyles.install(scene);
        stage.setScene(scene);
        stage.show();
        root.applyCss();
        root.layout();
        var heading = grid.getChildren().getFirst();
        var record = grid.getChildren().getLast();
        need(GridPane.getColumnSpan(heading) == 2 && GridPane.getRowSpan(heading) == 2, "真实 GridPane slot 跨度");
        need(heading.getBoundsInParent().getWidth() > 1.9 * record.getBoundsInParent().getWidth(),
            "真实布局：两列的标题比单列宽");
        need(heading.getBoundsInParent().getHeight() > 1.9 * record.getBoundsInParent().getHeight(),
            "真实布局：两行的标题比单行高");
        try {
            grid.setCells(List.of(cells.getFirst(), new AtlantaSpanReport.Cell(1, 1, 1, 1, "重叠", false)));
            throw new AssertionError("必须拒绝重叠");
        } catch (IllegalArgumentException expected) {
            need(grid.getCells().equals(cells), "拒绝后旧报表不被破坏");
        }
        passed = true;
        System.out.println("PULS_SPAN_REPORT_PASS: actual native rowspan, colspan, and atomic invalid input rejection");
        stage.close();
    }

    private static void need(boolean value, String description) {
        if (!value) throw new AssertionError(description);
    }

    @Override public void stop() {
        if (!passed) System.exit(1);
    }

    public static void main(String[] args) { launch(args); }
}
