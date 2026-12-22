/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.AxisRange;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.CrosshairAxes;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.CrosshairOptions;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.CrosshairSnap;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Datum;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Kind;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.LineStyle;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Series;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.scene.shape.Line;
import javafx.scene.shape.Path;
import javafx.scene.shape.Shape;
import javafx.stage.Stage;

/** JavaFX 实窗：物理鼠标、键盘、分段路径、读数以及焦点互不干扰。 */
public final class PulsChartLineInteractionProbe {
    private static Stage stage;
    private static VBox root;
    private static PulsChart chart;
    private static Button outside;
    private static Robot robot;
    private static final AtomicReference<PulsChart.CrosshairPosition> crosshair = new AtomicReference<>();
    private static Series a, b;

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> { });
        try {
            fx(() -> {
                Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
                a = new Series("实际", List.of(new Datum("一月", 4), new Datum("二月", 8), new Datum("三月", 6)));
                b = new Series("基准", List.of(new Datum("一月", 3), new Datum("二月", 5), new Datum("三月", 7)));
                chart = new PulsChart(Kind.LINE);
                chart.setTitle("订单趋势");
                chart.setLegendVisible(false);
                chart.setYAxisRange(new AxisRange(0, 10));
                chart.setValueFormatter(v -> "%.1f 单".formatted(v));
                chart.getSeries().setAll(a, b);
                outside = new Button("离开图表");
                root = new VBox(8, outside, chart);
                root.setPadding(new Insets(9));
                VBox.setVgrow(chart, Priority.ALWAYS);
                stage = new Stage();
                stage.setScene(new Scene(root, 610, 450));
                stage.show(); stage.requestFocus();
                robot = new Robot();
                chart.setOnCrosshairChanged(crosshair::set);
                layout();
                check(chart.getCrosshairOptions().axes() == CrosshairAxes.NONE, "默认不改变已有图表");
                return null;
            });

            fx(() -> {
                chart.setLineStyle(LineStyle.solid(Color.MEDIUMPURPLE, 2.7));
                chart.setLineStyle(a, LineStyle.solid(Color.CRIMSON, 4).withDashes(List.of(8.0, 4.0)));
                layout();
                var traces = chart.lookupAll(".puls-chart-trace").stream().map(Path.class::cast).toList();
                check(traces.size() == 2 && traces.stream().anyMatch(p -> Color.CRIMSON.equals(p.getStroke()) &&
                        p.getStrokeWidth() == 4 && p.getStrokeDashArray().equals(List.of(8.0, 4.0))),
                    "系列独立描边");
                chart.setSegmentPaintResolver(segment -> segment.series().equals(a)
                    ? segment.to().value() > segment.from().value() ? Color.SEAGREEN : Color.DEEPSKYBLUE : null);
                chart.setKind(Kind.AREA);
                chart.setStepped(true);
                chart.setCrosshairOptions(CrosshairOptions.defaults().withLineStyle(LineStyle.solid(Color.MAGENTA, 1.7)));
                layout();
                var paths = chart.lookupAll(".puls-chart-segment").stream().map(Path.class::cast).toList();
                check(paths.size() == 4, "两个系列的相邻段分别绘制");
                check(paths.stream().allMatch(p -> p.getElements().size() == 3), "每段包含阶梯几何与同色转折");
                check(paths.stream().anyMatch(p -> Color.SEAGREEN.equals(p.getStroke()) && p.getStrokeWidth() == 4), "上涨独立颜色");
                check(paths.stream().anyMatch(p -> Color.DEEPSKYBLUE.equals(p.getStroke()) && p.getStrokeWidth() == 4), "下跌独立颜色");
                check(paths.stream().filter(p -> Color.MEDIUMPURPLE.equals(p.getStroke())).count() == 2, "null 解析结果回退到默认色");
                check(paths.stream().anyMatch(p -> p.getStrokeDashOffset() > 0), "虚线跨段继续相位");
                return null;
            });

            await(() -> fx(() -> stage.isFocused()), "实窗未获得焦点");
            moveTo("实际 · 二月", 4, 3);
            await(() -> crosshair.get() != null && "二月".equals(crosshair.get().xLabel()) &&
                crosshair.get().selection() != null && crosshair.get().selection().series().equals(a), "实际鼠标最近点吸附");
            fx(() -> {
                var flagged = crosshair.get();
                check(flagged.x() == 1 && Math.abs(flagged.y() - 8) < 1e-8 && flagged.yLabel().equals("8.0 单"), "分类、轴值与格式化联动");
                check(chart.getSelection() == null, "悬停不修改选中状态");
                var v = (Line) chart.lookup(".puls-chart-crosshair-vertical");
                var h = (Line) chart.lookup(".puls-chart-crosshair-horizontal");
                check(v.isVisible() && h.isVisible() && v.getStrokeWidth() == 1.7 && Color.MAGENTA.equals(v.getStroke()),
                    "双方向、显式颜色与宽度");
                check(((Label) chart.lookup(".puls-chart-crosshair-x")).getText().equals("二月"), "横轴读数");
                chart.setCrosshairOptions(CrosshairOptions.defaults().withAxes(CrosshairAxes.HORIZONTAL)
                    .withReadouts(false).withSnap(CrosshairSnap.FREE));
                layout();
                return null;
            });
            moveTo("实际 · 二月", 9, 8);
            await(() -> crosshair.get() != null && crosshair.get().selection() == null, "自由跟随没有选中锚点");
            fx(() -> {
                check(!chart.lookup(".puls-chart-crosshair-vertical").isVisible() &&
                    chart.lookup(".puls-chart-crosshair-horizontal").isVisible() &&
                    !chart.lookup(".puls-chart-crosshair-x").isVisible() &&
                    !chart.lookup(".puls-chart-crosshair-y").isVisible(), "方向与轴读数开关");
                move(outside, 0, 0);
                return null;
            });
            await(() -> crosshair.get() == null, "离开绘图区应清空十字线");

            fx(() -> {
                Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
                chart.setKind(Kind.SCATTER);
                chart.setXAxisRange(new AxisRange(0, 10));
                chart.setXAxisFormatter(v -> "%.0f ¥".formatted(v));
                chart.getSeries().setAll(new Series("样本", List.of(Datum.xy("甲", 2, 4), Datum.xy("乙", 8, 7))));
                chart.setCrosshairOptions(CrosshairOptions.defaults().withAxes(CrosshairAxes.VERTICAL).withSnap(CrosshairSnap.NEAREST_X));
                layout();
                return null;
            });
            moveTo("样本 · 乙", -4, 9);
            await(() -> crosshair.get() != null && "8 ¥".equals(crosshair.get().xLabel()) &&
                crosshair.get().selection() != null && "乙".equals(crosshair.get().selection().datum().category()),
                "散点图与数值横轴按 X 吸附");
            fx(() -> {
                check(((Line) chart.lookup(".puls-chart-crosshair-vertical")).getStroke() instanceof Color,
                    "深色主题提供默认描边");
                move(outside, 0, 0);
                robot.mouseClick(MouseButton.PRIMARY);
                robot.keyType(KeyCode.TAB);
                return null;
            });
            await(() -> fx(() -> stage.getScene().getFocusOwner() instanceof Shape), "Tab 应聚焦数据形状");
            await(() -> crosshair.get() != null && crosshair.get().selection() != null, "键盘焦点触发十字线");
            fx(() -> { robot.keyType(KeyCode.ENTER); return null; });
            await(() -> fx(() -> chart.getSelection() != null), "十字线不会拦截原生 Enter 选择");
            fx(() -> { chart.setCrosshairOptions(CrosshairOptions.disabled()); layout(); return null; });
            await(() -> crosshair.get() == null && fx(() -> chart.lookup(".puls-chart-crosshair") == null), "关闭功能应移除覆盖层");
            System.out.println("PULS CHART LINE INTERACTION PASS: actual pointer/Tab/Enter light and dark, nearest data vs free, CSS line/readouts, stepped signed segments, area and scatter");
        } finally {
            fx(() -> { if (stage != null) stage.close(); return null; });
            Platform.exit();
        }
    }

    private static void layout() { root.applyCss(); root.layout(); root.applyCss(); }
    private static void moveTo(String text, double dx, double dy) throws Exception {
        fx(() -> {
            Node mark = chart.lookupAll(".puls-chart-mark").stream()
                .filter(n -> n.getAccessibleText().contains(text)).findFirst().orElseThrow();
            move(mark, dx, dy); return null;
        });
    }
    private static void move(Node node, double dx, double dy) {
        var bounds = node.getBoundsInLocal();
        Point2D screen = node.localToScreen(bounds.getCenterX() + dx, bounds.getCenterY() + dy);
        robot.mouseMove(screen.getX(), screen.getY());
    }
    private static void await(Callable<Boolean> predicate, String message) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
        do {
            if (predicate.call()) return;
            Thread.sleep(35);
        } while (System.nanoTime() < deadline);
        throw new AssertionError(message + ": " + crosshair.get());
    }
    private static <T> T fx(Callable<T> task) throws Exception {
        var future = new FutureTask<>(task);
        Platform.runLater(future);
        return future.get(10, TimeUnit.SECONDS);
    }
    private static void check(boolean pass, String message) { if (!pass) throw new AssertionError(message); }
}
