/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.DoubleFunction;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Paint;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.StrokeLineCap;

/** 数值、环比、迷你趋势和目标进度，可组合使用；与原有 Statistic 并行。 */
public final class PulsStatisticCard extends VBox {
    /** 统计卡的版式；色值为空时跟随主题查询色。 */
    public record Appearance(double spacing, double headlineGap, double sparkHeight, double sparkStrokeWidth,
                             double sparkFillOpacity, Paint sparkTracePaint, Paint sparkAreaPaint,
                             String emptyText, boolean showComparison, boolean showTrend, boolean showTarget) {
        public Appearance {
            PulsChartAppearance.bounded(spacing, 0, 48, "spacing");
            PulsChartAppearance.bounded(headlineGap, 0, 48, "headlineGap");
            PulsChartAppearance.bounded(sparkHeight, 8, 200, "sparkHeight");
            PulsChartAppearance.bounded(sparkStrokeWidth, .25, 16, "sparkStrokeWidth");
            PulsChartAppearance.bounded(sparkFillOpacity, 0, 1, "sparkFillOpacity");
            emptyText = Objects.requireNonNullElse(emptyText, "—");
        }
        public static Appearance defaults() { return new Appearance(5, 6, 32, 2, .16, null, null, "—", true, true, true); }
        public Appearance withSpacing(double vertical, double headline) {
            return new Appearance(vertical, headline, sparkHeight, sparkStrokeWidth, sparkFillOpacity, sparkTracePaint,
                sparkAreaPaint, emptyText, showComparison, showTrend, showTarget);
        }
        public Appearance withSparkline(double height, double width, double opacity, Paint trace, Paint area) {
            return new Appearance(spacing, headlineGap, height, width, opacity, trace, area, emptyText,
                showComparison, showTrend, showTarget);
        }
        public Appearance withEmptyText(String text) {
            return new Appearance(spacing, headlineGap, sparkHeight, sparkStrokeWidth, sparkFillOpacity, sparkTracePaint,
                sparkAreaPaint, text, showComparison, showTrend, showTarget);
        }
        public Appearance withSections(boolean comparison, boolean trend, boolean target) {
            return new Appearance(spacing, headlineGap, sparkHeight, sparkStrokeWidth, sparkFillOpacity, sparkTracePaint,
                sparkAreaPaint, emptyText, comparison, trend, target);
        }
    }
    private final Label heading = new Label();
    private final Label number = new Label();
    private final Label unitText = new Label();
    private final Label delta = new Label();
    private final Label targetText = new Label();
    private final ProgressBar progress = new ProgressBar(0);
    private final Sparkline sparkline = new Sparkline();
    private final HBox headline = new HBox(6, number, unitText);
    private final ObservableList<Double> trend = FXCollections.observableArrayList();
    private Appearance appearance = Appearance.defaults();
    private double value = Double.NaN;
    private Double previousValue, targetValue;
    private boolean higherIsBetter = true;
    private DoubleFunction<String> formatter = PulsStatisticCard::numbers;

    public PulsStatisticCard() {
        super(5);
        getStyleClass().add("puls-statistic-card");
        getStylesheets().add(Objects.requireNonNull(getClass().getResource("analysis-charts.css")).toExternalForm());
        heading.getStyleClass().add("puls-analysis-subtitle");
        heading.setWrapText(true);
        number.getStyleClass().add("puls-statistic-value");
        unitText.getStyleClass().add("puls-analysis-subtitle");
        delta.getStyleClass().add("puls-statistic-change");
        targetText.getStyleClass().add("puls-analysis-subtitle");
        targetText.setWrapText(true);
        progress.getStyleClass().add("puls-statistic-progress");
        progress.setMaxWidth(Double.MAX_VALUE);
        headline.setAlignment(Pos.BASELINE_LEFT);
        HBox.setHgrow(number, Priority.SOMETIMES);
        getChildren().addAll(heading, headline, delta, sparkline, progress, targetText);
        setAccessibleRole(AccessibleRole.PARENT);
        trend.addListener((ListChangeListener<Double>) change -> refresh());
        refresh();
    }

    public PulsStatisticCard(String title, double value) { this(); setTitle(title); setValue(value); }
    public PulsStatisticCard(String title, double value, Appearance appearance) {
        this(title, value);
        setAppearance(appearance);
    }

    public Appearance getAppearance() { return appearance; }
    public void setAppearance(Appearance value) {
        appearance = Objects.requireNonNull(value, "appearance");
        setSpacing(value.spacing());
        headline.setSpacing(value.headlineGap());
        sparkline.use(value);
        refresh();
    }

    public String getTitle() { return heading.getText(); }
    public void setTitle(String title) { heading.setText(Objects.requireNonNullElse(title, "")); refresh(); }
    public String getUnit() { return unitText.getText(); }
    public void setUnit(String unit) { unitText.setText(Objects.requireNonNullElse(unit, "")); refresh(); }
    public double getValue() { return value; }
    /** NaN 表示尚无数据，不会误显示为 0。 */
    public void setValue(double value) {
        if (Double.isInfinite(value)) throw new IllegalArgumentException("value must not be infinite");
        this.value = value; refresh();
    }
    public Double getPreviousValue() { return previousValue; }
    public void setPreviousValue(Double value) {
        if (value != null && !Double.isFinite(value)) throw new IllegalArgumentException("previousValue must be finite");
        previousValue = value; refresh();
    }
    public Double getTargetValue() { return targetValue; }
    public void setTargetValue(Double target) {
        if (target != null && (!Double.isFinite(target) || target <= 0)) throw new IllegalArgumentException("target must be positive");
        targetValue = target; refresh();
    }
    public boolean isHigherIsBetter() { return higherIsBetter; }
    public void setHigherIsBetter(boolean value) { higherIsBetter = value; refresh(); }
    public ObservableList<Double> getTrend() { return trend; }
    public DoubleFunction<String> getValueFormatter() { return formatter; }
    public void setValueFormatter(DoubleFunction<String> value) { formatter = value == null ? PulsStatisticCard::numbers : value; refresh(); }

    private static String numbers(double value) {
        if (Math.abs(value) >= 1e12 || (Math.abs(value) > 0 && Math.abs(value) < .001))
            return String.format(Locale.ROOT, "%.2e", value);
        var formatted=NumberFormat.getNumberInstance();
        formatted.setMaximumFractionDigits(2);
        return formatted.format(value);
    }
    private static void show(Region region, boolean visible) { region.setVisible(visible); region.setManaged(visible); }
    private String fmt(double number) { return Objects.requireNonNullElse(formatter.apply(number), ""); }
    private void refresh() {
        boolean valid = Double.isFinite(value);
        number.setText(valid ? fmt(value) : appearance.emptyText());
        show(heading, !heading.getText().isBlank());
        show(unitText, !unitText.getText().isBlank());
        boolean compare = valid && previousValue != null && appearance.showComparison();
        show(delta,compare);
        delta.getStyleClass().removeAll("puls-statistic-favorable", "puls-statistic-adverse");
        if (compare) {
            double change = value - previousValue;
            double percent = previousValue == 0 ? Double.NaN : (value / Math.abs(previousValue) - Math.signum(previousValue)) * 100;
            boolean rises = value > previousValue, falls = value < previousValue;
            String magnitude = Double.isFinite(percent) ? numbers(Math.abs(percent)) + "%"
                : Double.isFinite(change) ? fmt(Math.abs(change)) + getUnit() : "—";
            delta.setText(rises ? "↑ 较上期 +" + magnitude : falls ? "↓ 较上期 −" + magnitude : "较上期持平");
            if (rises || falls)
                delta.getStyleClass().add(rises == higherIsBetter ? "puls-statistic-favorable" : "puls-statistic-adverse");
        }
        boolean hasTarget = valid && targetValue != null && appearance.showTarget();
        show(progress,hasTarget); show(targetText,hasTarget);
        if (hasTarget) {
            double rate = Math.max(0, value / targetValue);
            progress.setProgress(Math.min(1, rate));
            targetText.setText("目标 " + fmt(targetValue) + getUnit() + " · 已完成 " +
                (Double.isFinite(rate * 100) ? numbers(rate * 100) + "%" : "≥ 100%"));
        }
        sparkline.values = trend.stream().filter(v -> v != null && Double.isFinite(v)).toList();
        show(sparkline, appearance.showTrend() && sparkline.values.size() > 1);
        sparkline.setAccessibleText("迷你趋势，共 " + sparkline.values.size() + " 个点"
            + (sparkline.values.isEmpty()?"":"；末值 "+fmt(sparkline.values.getLast())));
        sparkline.requestLayout();
        setAccessibleText(getTitle() + "：" + number.getText() + getUnit()
            + (compare?"；"+delta.getText():"") + (hasTarget?"；"+targetText.getText():""));
    }

    private static final class Sparkline extends Region {
        private final Path line=new Path();
        private final Path area=new Path();
        private List<Double> values=List.of();
        Sparkline() {
            setMinHeight(29);
            setPrefHeight(32);
            setMaxWidth(Double.MAX_VALUE);
            getStyleClass().add("puls-statistic-sparkline");
            line.getStyleClass().add("puls-statistic-sparkline-trace");
            area.getStyleClass().add("puls-statistic-sparkline-area");
            use(Appearance.defaults());
            line.setStrokeLineCap(StrokeLineCap.ROUND);
            line.setManaged(false); area.setManaged(false);
            getChildren().addAll(area,line);
            setAccessibleRole(AccessibleRole.NODE);
        }
        void use(Appearance value) {
            setMinHeight(Math.max(8, value.sparkHeight() - 3));
            setPrefHeight(value.sparkHeight());
            line.setStrokeWidth(value.sparkStrokeWidth());
            area.setOpacity(value.sparkFillOpacity());
            traceColor(line, "puls-statistic-sparkline-trace-theme", value.sparkTracePaint());
            traceColor(area, "puls-statistic-sparkline-area-theme", value.sparkAreaPaint());
        }
        private static void traceColor(Path node, String themeClass, Paint paint) {
            node.getStyleClass().remove(themeClass);
            if (paint == null) node.getStyleClass().add(themeClass);
            else if (themeClass.contains("-trace-")) node.setStroke(paint);
            else node.setFill(paint);
        }
        @Override protected void layoutChildren() {
            line.getElements().clear(); area.getElements().clear();
            if(values.size()<2 || getWidth()<8 || getHeight()<8) return;
            double scale=Math.max(1,values.stream().mapToDouble(Math::abs).max().orElse(1));
            double min=values.stream().mapToDouble(x->x/scale).min().orElse(0);
            double max=values.stream().mapToDouble(x->x/scale).max().orElse(0);
            double w=getWidth()-6,h=getHeight()-6;
            var traces=new ArrayList<javafx.scene.shape.PathElement>();
            var fills=new ArrayList<javafx.scene.shape.PathElement>();
            for(int i=0;i<values.size();i++) {
                double x=3+i*w/(values.size()-1.0), y=3+h*(min==max?.5:1-(values.get(i)/scale-min)/(max-min));
                traces.add(i==0?new MoveTo(x,y):new LineTo(x,y));
                fills.add(i==0?new MoveTo(x,y):new LineTo(x,y));
            }
            fills.addAll(List.of(new LineTo(w+3,h+3),new LineTo(3,h+3),new javafx.scene.shape.ClosePath()));
            line.getElements().setAll(traces); area.getElements().setAll(fills);
        }
    }
}
