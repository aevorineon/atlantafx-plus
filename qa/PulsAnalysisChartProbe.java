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
import io.github.aevorineon.atlantafxpuls.controls.PulsChart;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.AxisRange;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Datum;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Kind;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Series;
import io.github.aevorineon.atlantafxpuls.controls.PulsStatisticCard;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.robot.Robot;
import javafx.scene.shape.Shape;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 实窗检验 17 类几何、空状态、13 个主题、数据与键盘选取。 */
public final class PulsAnalysisChartProbe extends Application {
    private boolean passed;
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    @Override public void start(Stage stage) {
        try {
            setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
            var chart = new PulsChart();
            chart.setTitle("库存经营 · 数据分析");
            chart.setSubtitle("本地验证数据");
            chart.setPrefHeight(300);
            var stats = new PulsStatisticCard("本月成交",76);
            stats.setUnit(" 单");
            stats.setPreviousValue(65.0);
            stats.setTargetValue(100.0);
            stats.getTrend().setAll(65.0, 62.0, 74.0, 76.0);
            var root = new VBox(8, chart, stats);
            root.setPadding(new Insets(8));
            VBox.setVgrow(chart, Priority.ALWAYS);
            stage.setScene(new Scene(root, 540, 480));
            stage.show();
            stage.requestFocus();
            for (Kind kind : Kind.values()) {
                if (kind.ordinal() > Kind.BOX_PLOT.ordinal()) continue; // 扩展图种由独立探针覆盖。
                chart.setKind(kind);
                chart.setYAxisRange(null);
                chart.getSeries().setAll(data(kind));
                root.applyCss(); root.layout();
                var marks = chart.lookupAll(".puls-chart-mark");
                check(!marks.isEmpty(), kind+" 没有原生渲染数据点");
                for (var node : marks) {
                    check(node.isFocusTraversable() && node.getAccessibleText() != null && !node.getAccessibleText().isBlank(),
                        kind+" 缺少可访问文本");
                    check(Double.isFinite(node.getBoundsInParent().getMinX())&&Double.isFinite(node.getBoundsInParent().getMinY())
                        && node.getBoundsInParent().getWidth()>0, kind+" 几何无效");
                }
            }
            var themes = new ArrayList<Theme>(List.of(new PrimerLight(),new PrimerDark(),new NordLight(),new NordDark(),
                new CupertinoLight(),new CupertinoDark(),new Dracula()));
            themes.addAll(ScaffoldThemes.all());
            check(themes.size()==13,"主题数量");
            chart.setKind(Kind.LINE);
            chart.setYAxisRange(new AxisRange(-10,90));
            chart.getReferenceLines().setAll(new PulsChart.ReferenceLine(30,"目标"));
            chart.setValueLabelsVisible(true);
            chart.setStepped(true);
            var source = new Series("业务走势", List.of(new Datum("期初", 5), new Datum("当前", 10), new Datum("最近", -5)));
            chart.getSeries().setAll(source,new Series("对照走势",List.of(new Datum("期初",10),new Datum("当前",15))));
            for(var theme:themes) {
                setUserAgentStylesheet(theme.getUserAgentStylesheet());
                root.applyCss(); root.layout();
                var mark=(Shape)chart.lookup(".puls-chart-mark");
                check(mark.getFill()!=null&&chart.lookup(".puls-chart-reference")!=null,
                    "换肤丢失图表查询色/参考线：" + theme.getName());
            }
            check(Math.abs(((ProgressBar)stats.lookup(".puls-statistic-progress")).getProgress()-.76)<.001,"目标进度");
            check(((Label)stats.lookup(".puls-statistic-change")).getText().contains("%"),"环比");
            check(stats.lookup(".puls-statistic-sparkline-trace").isVisible(),"迷你趋势");
            stats.setValue(Double.NaN); root.applyCss(); root.layout();
            check(((Label)stats.lookup(".puls-statistic-value")).getText().equals("—")
                && !stats.lookup(".puls-statistic-progress").isVisible(), "空统计不误示零");
            chart.setSeriesVisible(source,false); root.applyCss(); root.layout();
            check(chart.lookupAll(".puls-chart-mark").size()==2,"图例过滤");
            chart.getSeries().clear(); root.applyCss(); root.layout();
            check(chart.lookup(".puls-chart-empty")!=null,"空图表");
            chart.setKind(Kind.BAR); chart.setYAxisRange(null); chart.getReferenceLines().clear();
            chart.setTitle("数值与键盘选择");
            chart.getSeries().setAll(new Series("=不执行单元公式",List.of(new Datum("值,包含逗号", -7))));
            check(chart.toCsv().contains("\"'=不执行单元公式\",\"值,包含逗号\",-7.0"),"CSV 转义或数值输出");
            stage.setWidth(330);
            root.applyCss(); root.layout();
            check(chart.getWidth()>140,"窄窗口");
            var selected=new AtomicReference<PulsChart.Selection>();
            chart.setOnSelection(selected::set);
            var delay = new PauseTransition(Duration.millis(200));
            delay.setOnFinished(ignored -> {
                try {
                    check(chart.getWidth() <= 330,"缩窗后图表未正确响应");
                    stage.requestFocus();
                    var mark=chart.lookup(".puls-chart-mark");
                    mark.requestFocus();
                    check(stage.getScene().getFocusOwner() == mark,"数据点无法取得焦点");
                    new Robot().keyType(KeyCode.ENTER);
                    var verify=new PauseTransition(Duration.millis(240));
                    verify.setOnFinished(event -> {
                        try {
                            check(selected.get()!=null&&chart.getSelection().datum().value()==-7,"物理 Enter 选择");
                            chart.clearSelection();
                            check(chart.getSelection()==null,"清空选择");
                            passed=true;
                            System.out.println("PULS_ANALYSIS_CHART_PASS: 17 types, 13 live themes, finite and focusable geometry, 330px width, reference/legend/empty/statistics/CSV and physical selection");
                            stage.close();
                        } catch(Throwable e) { fail(e); }
                    });
                    verify.play();
                } catch(Throwable e) { fail(e); }
            });
            delay.play();
        } catch(Throwable e) { fail(e); }
    }

    private static void fail(Throwable e) { e.printStackTrace(); System.exit(1); }
    @Override public void stop() { if(!passed) System.exit(1); }
    public static void main(String[] args) { launch(args); }

    private static List<Series> data(Kind kind) {
        return switch(kind) {
            case SCATTER, BUBBLE -> List.of(new Series("样本", List.of(Datum.bubble("一",2,3,4), Datum.bubble("二",3,1,7))));
            case BOX_PLOT -> List.of(new Series("箱体", List.of(Datum.box("甲",1,2,4,6,9),Datum.box("乙",2,3,5,7,8))));
            case HEATMAP,SANKEY,STACKED_BAR -> List.of(
                new Series("来源九",List.of(new Datum("甲",5),new Datum("乙",9),new Datum("丙",16))),
                new Series("来源十",List.of(new Datum("甲",26),new Datum("乙",7),new Datum("丙",22))));
            case WATERFALL -> List.of(new Series("变化", List.of(new Datum("期初",40),new Datum("损耗",-15),new Datum("新增",17))));
            default -> List.of(new Series("系列", List.of(new Datum("甲",10),new Datum("乙",23),new Datum("丙",17),new Datum("丁",11))));
        };
    }
}
