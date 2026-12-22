/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.PlusChart;
import io.github.aevorineon.atlantafxplus.controls.PlusChartAppearance;
import io.github.aevorineon.atlantafxplus.controls.PlusStatisticCard;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.FutureTask;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Path;
import javafx.stage.Stage;

/** Runs the visual API on an actual JavaFX Stage and verifies applied geometry, not only data holders. */
public class PlusChartAppearanceProbe {
    public static void main(String[] args) throws Exception {
        var task = new FutureTask<Void>(() -> {
            run();
            return null;
        });
        Platform.startup(task);
        try {
            task.get(30, TimeUnit.SECONDS);
            System.out.println("PLUS_CHART_APPEARANCE_PASS: old/new constructors, typed palette/labels/geometry/legend, local CSS and live theme, statistic styles and reset");
        } finally { Platform.exit(); }
    }

    private static void run() {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var style = PlusChartAppearance.defaults()
            .withLayout(PlusChartAppearance.Layout.defaults().withContentInsets(new Insets(5)).withHeadings(false, true))
            .withLegend(PlusChartAppearance.Legend.defaults().withAlignment(Pos.CENTER_LEFT).withSwatchRadius(6.5))
            .withAxes(PlusChartAppearance.Axes.defaults().withTickIntervals(6).withPaints(Color.SIENNA, Color.SANDYBROWN, Color.MAGENTA))
            .withMarks(PlusChartAppearance.Marks.defaults().withPointRadius(7).withAreaOpacity(.33))
            .withPalette(List.of(Color.DARKCYAN));
        // The pre-existing five-parameter constructor remains available.
        var datum = new PlusChart.Datum("周一", 2.5, Double.NaN, Double.NaN, List.of());
        var series = new PlusChart.Series("示例", List.of(datum, new PlusChart.Datum("周二", 5)));
        var chart = new PlusChart(PlusChart.Kind.AREA, List.of(series), style);
        chart.setTitle("业务趋势");
        chart.setSubtitle("单位：单");
        chart.setPrefHeight(305);
        chart.getReferenceLines().add(new PlusChart.ReferenceLine(2, "目标"));
        chart.setStyle("-plus-analysis-surface: #f1e4d8; -plus-analysis-foreground: #70304b;");
        var statStyle = PlusStatisticCard.Appearance.defaults().withEmptyText("暂无")
            .withSparkline(44, 3.5, .4, Color.CRIMSON, Color.CORAL)
            .withSections(false, true, false);
        var stat = new PlusStatisticCard("自定义统计", Double.NaN, statStyle);
        stat.setPreviousValue(22d);
        stat.setTargetValue(70d);
        stat.getTrend().setAll(15d, 22d, 28d);
        var old = new PlusChart(PlusChart.Kind.LINE);
        old.getSeries().setAll(series);
        old.setPrefHeight(225);
        var root = new VBox(6, chart, stat, old);
        var stage = new Stage();
        stage.setScene(new Scene(root, 830, 730));
        stage.show();
        try {
            pulse(root);
            require(!chart.lookup(".plus-analysis-title").isVisible(), "hide title");
            require(chart.lookup(".plus-analysis-subtitle").isVisible(), "show subtitle");
            require(chart.getBackground().getFills().getFirst().getFill().equals(Color.web("#f1e4d8")), "local surface token");
            var mark = (Circle) chart.lookup(".plus-chart-mark");
            require(mark.getFill().equals(Color.DARKCYAN) && mark.getRadius() == 7, "typed palette + marker");
            require(chart.lookupAll(".plus-chart-grid-custom").size() == 6, "six intervals");
            require(((Line) chart.lookup(".plus-chart-grid-custom")).getStroke().equals(Color.SANDYBROWN), "typed grid");
            require(((Line) chart.lookup(".plus-chart-reference-custom")).getStroke().equals(Color.MAGENTA), "typed reference");
            require(old.lookup(".plus-chart-mark") instanceof Circle, "old constructor still renders");

            var spark = (Path) stat.lookup(".plus-statistic-sparkline-trace");
            var area = (Path) stat.lookup(".plus-statistic-sparkline-area");
            require(spark.getStroke().equals(Color.CRIMSON) && spark.getStrokeWidth() == 3.5, "typed spark line");
            require(area.getFill().equals(Color.CORAL) && area.getOpacity() == .4, "typed spark area");
            require(((Label) stat.lookup(".plus-statistic-value")).getText().equals("暂无"), "configured empty value");
            stat.setValue(39);
            pulse(root);
            require(!stat.lookup(".plus-statistic-change").isVisible(), "hide comparison");
            require(!stat.lookup(".plus-statistic-progress").isVisible(), "hide target");

            chart.setAppearance(style.withAxes(style.axes().withLabelsVisible(false)));
            pulse(root);
            require(chart.lookupAll(".plus-chart-axis-label").isEmpty(), "hide ticks");
            require(chart.getSeries().getFirst() == series, "data retained during reconfiguration");
            chart.setAppearance(PlusChartAppearance.defaults());
            stat.setAppearance(PlusStatisticCard.Appearance.defaults());
            Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
            pulse(root);
            require(chart.lookup(".plus-analysis-title").isVisible(), "restore title");
            require(chart.lookup(".plus-chart-grid") instanceof Line, "restore theme grid");
            require(chart.getBackground().getFills().getFirst().getFill().equals(Color.web("#f1e4d8")), "caller CSS not overwritten");
            require(!spark.getStroke().equals(Color.CRIMSON) && spark.getStrokeWidth() == 2, "restore theme spark");
            require(!area.getFill().equals(Color.CORAL), "restore theme spark fill");
            require(stat.lookup(".plus-statistic-progress").isVisible(), "restore target");
            try {
                style.axes().withTickIntervals(0);
                throw new AssertionError("invalid tick count accepted");
            } catch (IllegalArgumentException expected) { /* validated */ }
        } finally { stage.close(); }
    }

    private static void pulse(VBox root) {
        root.applyCss();
        root.layout();
        root.applyCss();
        root.layout();
    }
    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
