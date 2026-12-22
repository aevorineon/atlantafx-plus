/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleFunction;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.StrokeLineCap;

/** 可在独立卡片或 PlusChart 中使用的环形仪表盘。所有修改均在 JavaFX 线程完成。 */
public final class PlusGauge extends Region {
    public record Band(double from, double to, Paint paint, String label) {
        public Band {
            if (!Double.isFinite(from) || !Double.isFinite(to) || from >= to)
                throw new IllegalArgumentException("区间下界必须小于上界且均为有限数值");
            Objects.requireNonNull(paint, "paint");
            label = Objects.requireNonNullElse(label, "");
        }
        public Band(double from, double to, Paint paint) { this(from, to, paint, ""); }
    }

    private static final String CSS = Objects.requireNonNull(PlusGauge.class.getResource("gauge-calendar.css")).toExternalForm();
    private static final PseudoClass EMBEDDED = PseudoClass.getPseudoClass("embedded");
    private static final PseudoClass CUSTOM_STROKE = PseudoClass.getPseudoClass("custom-stroke");
    private final Label heading = new Label(), detail = new Label(), number = new Label(), caption = new Label();
    private final Arc progress = new Arc();
    private final ObservableList<Band> bands = FXCollections.observableArrayList();
    private final DoubleProperty value = new SimpleDoubleProperty(this, "value", Double.NaN);
    private double min = 0, max = 100, sweep = 240, trackThickness = .16, bandThickness = .065;
    private double rotation = 0;
    private int majorTicks = 5, minorTicks = 4;
    private Paint valuePaint, trackPaint, needlePaint, tickPaint;
    private boolean needleVisible = true, labelsVisible = true, bandsVisible = true, bandLabelsVisible;
    private boolean dirty = true;
    private double lastWidth = -1, lastHeight = -1;
    private String title = "", subtitle = "", unit = "";
    private DoubleFunction<String> formatter = n -> {
        var f = NumberFormat.getNumberInstance();
        f.setMaximumFractionDigits(2);
        return f.format(n);
    };

    public PlusGauge() {
        getStyleClass().add("plus-gauge");
        getStylesheets().add(CSS);
        setAccessibleRole(AccessibleRole.PARENT);
        heading.getStyleClass().add("plus-gauge-title");
        detail.getStyleClass().add("plus-gauge-subtitle");
        number.getStyleClass().add("plus-gauge-value-label");
        caption.getStyleClass().add("plus-gauge-unit");
        progress.getStyleClass().add("plus-gauge-progress");
        progress.setType(ArcType.OPEN);
        progress.setFill(null);
        progress.setStrokeLineCap(StrokeLineCap.ROUND);
        progress.setVisible(false);
        value.addListener(_ -> invalidateLayout());
        bands.addListener((ListChangeListener<Band>) _ -> invalidateLayout());
    }
    public PlusGauge(double min, double max, double value) {
        this();
        setRange(min, max);
        setValue(value);
    }

    public double getValue() { return value.get(); }
    public void setValue(double v) {
        if (!Double.isNaN(v) && !Double.isFinite(v)) throw new IllegalArgumentException("数值必须有限或 NaN");
        value.set(v);
    }
    public DoubleProperty valueProperty() { return value; }
    public double getMin() { return min; }
    public double getMax() { return max; }
    public void setRange(double low, double high) {
        if (!Double.isFinite(low) || !Double.isFinite(high) || low >= high || !Double.isFinite(high-low))
            throw new IllegalArgumentException("仪表范围无效");
        min = low; max = high; invalidateLayout();
    }
    public ObservableList<Band> getBands() { return bands; }
    public String getTitle() { return title; }
    public void setTitle(String v) { title = Objects.requireNonNullElse(v, ""); invalidateLayout(); }
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String v) { subtitle = Objects.requireNonNullElse(v, ""); invalidateLayout(); }
    public String getUnit() { return unit; }
    public void setUnit(String v) { unit = Objects.requireNonNullElse(v, ""); invalidateLayout(); }
    public int getMajorTickCount() { return majorTicks; }
    public void setMajorTickCount(int v) {
        if (v < 2 || v > 16) throw new IllegalArgumentException("主刻度为 2–16");
        majorTicks = v; invalidateLayout();
    }
    public int getMinorTickCount() { return minorTicks; }
    public void setMinorTickCount(int v) {
        if (v < 0 || v > 10) throw new IllegalArgumentException("次刻度为 0–10");
        minorTicks = v; invalidateLayout();
    }
    public double getSweepAngle() { return sweep; }
    public void setSweepAngle(double v) {
        if (!Double.isFinite(v) || v < 90 || v > 285) throw new IllegalArgumentException("扫角为 90–285 度");
        sweep = v; invalidateLayout();
    }
    public double getRotation() { return rotation; }
    public void setRotation(double v) {
        if (!Double.isFinite(v) || v < -30 || v > 30) throw new IllegalArgumentException("旋转限于 ±30 度");
        rotation = v; invalidateLayout();
    }
    public double getTrackThicknessRatio() { return trackThickness; }
    public void setTrackThicknessRatio(double v) {
        if (!Double.isFinite(v) || v < .025 || v > .34) throw new IllegalArgumentException("轨道粗细比例为 .025–.34");
        trackThickness = v; invalidateLayout();
    }
    public double getBandThicknessRatio() { return bandThickness; }
    public void setBandThicknessRatio(double v) {
        if (!Double.isFinite(v) || v < .015 || v > .15) throw new IllegalArgumentException("区间带粗细比例为 .015–.15");
        bandThickness = v; invalidateLayout();
    }
    public boolean isNeedleVisible() { return needleVisible; }
    public void setNeedleVisible(boolean v) { needleVisible = v; invalidateLayout(); }
    public boolean isLabelsVisible() { return labelsVisible; }
    public void setLabelsVisible(boolean v) { labelsVisible = v; invalidateLayout(); }
    public boolean isBandsVisible() { return bandsVisible; }
    public void setBandsVisible(boolean v) { bandsVisible = v; invalidateLayout(); }
    public boolean isBandLabelsVisible() { return bandLabelsVisible; }
    public void setBandLabelsVisible(boolean v) { bandLabelsVisible = v; invalidateLayout(); }
    public Paint getValuePaint() { return valuePaint; }
    public void setValuePaint(Paint v) { valuePaint = v; invalidateLayout(); }
    public Paint getTrackPaint() { return trackPaint; }
    public void setTrackPaint(Paint v) { trackPaint = v; invalidateLayout(); }
    public Paint getNeedlePaint() { return needlePaint; }
    public void setNeedlePaint(Paint v) { needlePaint = v; invalidateLayout(); }
    public Paint getTickPaint() { return tickPaint; }
    public void setTickPaint(Paint v) { tickPaint = v; invalidateLayout(); }
    public DoubleFunction<String> getValueFormatter() { return formatter; }
    public void setValueFormatter(DoubleFunction<String> v) { formatter=Objects.requireNonNull(v); invalidateLayout(); }
    public boolean isEmbedded() { return getPseudoClassStates().contains(EMBEDDED); }
    public void setEmbedded(boolean v) { pseudoClassStateChanged(EMBEDDED, v); invalidateLayout(); }
    Arc progressShape() { return progress; }

    private void invalidateLayout() { dirty=true; requestLayout(); }
    @Override protected double computePrefWidth(double h) { return 318; }
    @Override protected double computePrefHeight(double w) { return 278; }
    @Override protected double computeMinWidth(double h) { return 142; }
    @Override protected double computeMinHeight(double w) { return 132; }

    @Override protected void layoutChildren() {
        if (!dirty && getWidth() == lastWidth && getHeight() == lastHeight) return;
        dirty=false; lastWidth=getWidth(); lastHeight=getHeight();
        double x=snappedLeftInset(), y=snappedTopInset();
        double w=getWidth()-x-snappedRightInset(), h=getHeight()-y-snappedBottomInset();
        if (w < 10 || h < 10) { getChildren().clear(); return; }

        var nodes = new ArrayList<Node>();
        if (!title.isBlank()) { put(nodes,heading,title,x,y,w,22,Pos.CENTER_LEFT); y+=23; h-=23; }
        if (!subtitle.isBlank()) { put(nodes,detail,subtitle,x,y,w,16,Pos.CENTER_LEFT); y+=20; h-=20; }
        double r=Math.max(4,Math.min((w-10)*.40,(h-24)*.43));
        double cx=x+w/2, cy=y+Math.min(h*.58,r+Math.max(9,h*.07));
        double start=90+sweep/2+rotation, rw=Math.max(3,r*trackThickness);
        double thresholdR=r+rw*.7, end=progressFraction();
        boolean has=Double.isFinite(getValue());
        var track=strokeArc(cx,cy,r,start,-sweep,rw,"plus-gauge-track",trackPaint); nodes.add(track);
        if (bandsVisible) {
            if (bands.isEmpty()) { // 默认均匀分段只帮助读刻度，不暗示业务告警。
                for (int i=0;i<3;i++)
                    nodes.add(strokeArc(cx, cy, thresholdR, start - sweep*i/3 - 2, -sweep/3+4,
                        Math.max(1.3,r*bandThickness), "plus-gauge-neutral-band", null));
            } else for (var band : List.copyOf(bands)) {
                var low=Math.max(min,band.from()); var high=Math.min(max,band.to());
                if (low >= high) continue;
                double a=(low-min)/(max-min), len=(high-low)/(max-min);
                var zone=strokeArc(cx,cy,thresholdR,start-sweep*a,-sweep*len,
                    Math.max(1.3,r*bandThickness),"plus-gauge-band",band.paint());
                if (!band.label().isBlank()) {
                    zone.setAccessibleText(band.label());
                    Tooltip.install(zone,new Tooltip(band.label()+" · "+fmt(low)+" — "+fmt(high)));
                    if (bandLabelsVisible && r >= 58) {
                        double angle=start-sweep*(a+len/2);
                        var l=partLabel("plus-gauge-tick-label");
                        put(nodes,l,band.label(),px(cx,r*.64,angle)-32,py(cy,r*.64,angle)-8,
                            64,16,Pos.CENTER);
                    }
                }
                nodes.add(zone);
            }
        }
        progress.setCenterX(cx); progress.setCenterY(cy);
        progress.setRadiusX(r); progress.setRadiusY(r);
        progress.setStartAngle(start);
        progress.setLength(end == 0 ? -.35 : -sweep*end);
        progress.setStrokeWidth(rw);
        color(progress,"-fx-stroke",valuePaint);
        progress.setVisible(has);
        nodes.add(progress);

        int segments=(majorTicks-1)*(minorTicks+1);
        if (r > 30) for(int i=0;i<=segments;i++) {
            double a=start-sweep*i/segments;
            boolean major=i%(minorTicks+1)==0;
            double outer=thresholdR+r*.095, inner=outer-r*(major?.065:.043);
            var tick=new Line(px(cx,inner,a),py(cy,inner,a),px(cx,outer,a),py(cy,outer,a));
            tick.setStrokeWidth(major ? 1.25 : .8);
            tick.getStyleClass().add(major?"plus-gauge-tick-major":"plus-gauge-tick-minor");
            color(tick,"-fx-stroke",tickPaint);
            tick.setMouseTransparent(true);
            nodes.add(tick);
            if (major && labelsVisible && (r >= 55 || i==0 || i==segments)) {
                double ratio=i/(double)segments;
                double tr=outer+r*.111;
                double lx=px(cx,tr,a)-24, ly=py(cy,tr,a)-7;
                double xx=Math.max(x,Math.min(lx,x+w-48));
                put(nodes,partLabel("plus-gauge-tick-label"),fmt(min+(max-min)*ratio),xx,
                    Math.max(y,ly),48,14,Pos.CENTER);
            }
        }

        if (has && needleVisible) {
            double a=start-sweep*end;
            var needle=new Line(cx,cy,px(cx,r*.78,a),py(cy,r*.78,a));
            needle.getStyleClass().add("plus-gauge-needle");
            needle.setStrokeWidth(Math.max(1.75,r*.033));
            needle.setStrokeLineCap(StrokeLineCap.ROUND);
            color(needle,"-fx-stroke",needlePaint); needle.setMouseTransparent(true); nodes.add(needle);
            var pin=new Circle(cx,cy,Math.max(2.2,r*.057));
            pin.getStyleClass().add("plus-gauge-needle");
            color(pin,"-fx-fill",needlePaint); pin.setMouseTransparent(true); nodes.add(pin);
        }

        double valueY=Math.min(y+h-31,cy+Math.max(8,r*.2));
        String display=has?fmt(getValue()):"—";
        put(nodes,number,display,x,valueY,w,27,Pos.CENTER);
        if (!unit.isBlank()) put(nodes,caption,unit,x,Math.min(y+h-13,valueY+27),w,15,Pos.CENTER);
        setAccessibleText((title.isBlank() ? "" : title + " · ") + display
            + (unit.isBlank() ? "" : " " + unit) + " · " + fmt(min) + " — " + fmt(max));
        getChildren().setAll(nodes);
    }
    private double progressFraction() {
        double v=getValue();
        if (!Double.isFinite(v) || v<=min) return 0;
        if (v>=max) return 1;
        return (v-min)/(max-min);
    }
    private Arc strokeArc(double x,double y,double r,double a,double len,double width,String css,Paint paint) {
        var arc=new Arc(x,y,r,r,a,len);
        arc.setType(ArcType.OPEN); arc.setFill(null);
        arc.setStrokeWidth(width); arc.setStrokeLineCap(StrokeLineCap.ROUND);
        arc.getStyleClass().add(css);
        color(arc,"-fx-stroke",paint);
        return arc;
    }
    private static void color(javafx.scene.shape.Shape s,String key,Paint paint) {
        // 代码覆写不经字符串化；清除后重新交由 CSS 管理（含渐变和图案）。
        if (key.equals("-fx-stroke")) {
            var property=s.strokeProperty();
            if (property.isBound()) property.unbind();
            if (paint!=null) property.bind(javafx.beans.binding.Bindings.createObjectBinding(()->paint));
            s.pseudoClassStateChanged(CUSTOM_STROKE,paint!=null);
        } else if (paint!=null) {
            s.fillProperty().bind(javafx.beans.binding.Bindings.createObjectBinding(()->paint));
        }
    }
    private String fmt(double v) { return Objects.requireNonNullElse(formatter.apply(v), ""); }
    private static Label partLabel(String style) {
        var l=new Label(); l.getStyleClass().add(style); return l;
    }
    private static void put(List<Node> nodes,Label label,String text,double x,double y,double w,double h,Pos align) {
        label.setText(text); label.setAlignment(align); label.setMouseTransparent(true);
        label.resizeRelocate(x,y,Math.max(0,w),h); nodes.add(label);
    }
    private static double px(double c,double r,double a) { return c+r*Math.cos(Math.toRadians(a)); }
    private static double py(double c,double r,double a) { return c-r*Math.sin(Math.toRadians(a)); }
}
