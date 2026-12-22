/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.AxisRange;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Datum;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Kind;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.Series;

/** Native plot geometries for the extended chart set. Layout and interactivity remain owned by PulsChart. */
final class ExtendedChartRenderer {
    interface Surface {
        void add(Node node);
        void fill(Shape shape, int index, Paint paint);
        void stroke(Shape shape, int index, Paint paint);
        void mark(Shape shape, Series group, Datum datum, String message);
        void label(String text, double x, double cy, double width, Pos align, String css);
        void grid(double x1, double y1, double x2, double y2, boolean axis);
        String value(double value);
        String number(double value);
        void empty();
        int index(Series series);
    }
    private record Plot(double x, double y, double w, double h) {
        double x2() { return x + w; }
        double y2() { return y + h; }
        double step(int n) { return w / Math.max(1, n); }
        double at(int i, int n) { return x + (i + .5) * step(n); }
    }
    private record Row(Series series, Datum datum, int color) {}
    private static final String LABEL = "puls-chart-axis-label";
    private static final String UNIT = "puls-chart-unit";
    private static final double LIMIT = 1e90;
    private final PulsChart chart;
    private final Surface out;
    private final List<Series> groups;
    private final List<Row> rows;
    private final PulsChart.ExtendedOptions config;
    private final double w;
    private final double h;

    ExtendedChartRenderer(PulsChart chart, Surface out, List<Series> groups, double w, double h) {
        this.chart = chart;
        this.out = out;
        this.groups = groups;
        this.config = chart.getExtendedOptions();
        this.w = w;
        this.h = h;
        this.rows = groups.stream().flatMap(s -> s.data().stream().map(d -> new Row(s, d, out.index(s)))).toList();
    }
    void render() {
        switch (chart.getKind()) {
            case HISTOGRAM -> histogram();
            case LOLLIPOP -> lollipop();
            case RANGE_BAND -> ranges();
            case BULLET -> horizontal(false);
            case CANDLESTICK -> candle();
            case DUMBBELL -> horizontal(true);
            case PARETO -> pareto();
            case STACKED_AREA -> stacked();
            case RADIAL_BAR -> radial();
            case WAFFLE -> waffle();
            default -> throw new IllegalArgumentException("Not an extended chart kind");
        }
    }
    private Plot plot(boolean horizontal, double extraRight) {
        double left = horizontal ? Math.min(105, w * .32) : Math.min(73, w * .24);
        double top = chart.getYAxisLabel().isBlank() ? 11 : 25;
        double bottom = chart.getXAxisLabel().isBlank() ? 24 : 43;
        if (w - left - extraRight < 20 || h - top - bottom < 15) return null;
        var p = new Plot(left, top, w - left - extraRight, h - top - bottom);
        out.label(chart.getXAxisLabel(), p.x() + p.w() / 2, h - 10, p.w(), Pos.CENTER, UNIT);
        out.label(chart.getYAxisLabel(), p.x() + 55, 10, Math.min(p.w(), 110), Pos.CENTER_LEFT, UNIT);
        return p;
    }
    private static double ratio(double n, AxisRange range) {
        return Math.max(0, Math.min(1, (n - range.minimum()) / (range.maximum() - range.minimum())));
    }
    private static double x(Plot p, AxisRange r, double n) { return p.x() + ratio(n, r) * p.w(); }
    private static double y(Plot p, AxisRange r, double n) { return p.y2() - ratio(n, r) * p.h(); }
    private static double value(AxisRange r, double f) { return r.minimum() + f * (r.maximum() - r.minimum()); }
    private static double limit(double d) { return Math.max(-LIMIT, Math.min(LIMIT, d)); }
    private static AxisRange range(double min, double max) {
        if (min < max) return new AxisRange(min, max);
        if (min == 0) return new AxisRange(0, 1);
        var delta = Math.max(Math.ulp(min), Math.abs(min) * .1);
        return new AxisRange(limit(min - delta), limit(max + delta));
    }
    private AxisRange vertical(double min, double max) {
        if (chart.getYAxisRange() != null) return chart.getYAxisRange();
        for (var r : chart.getReferenceLines()) { min = Math.min(min,r.value()); max = Math.max(max,r.value()); }
        return range(min, max);
    }
    private void verticalAxis(Plot p, AxisRange yr, List<String> labels) {
        int ticks=chart.getAppearance().axes().tickIntervals();
        for (int i = 0; i <= ticks; i++) {
            double f = (double)i / ticks, py = y(p, yr, value(yr, f));
            if (chart.isGridVisible()) out.grid(p.x(), py, p.x2(), py, i == 0);
            out.label(out.value(value(yr,f)), p.x() / 2 - 2, py, p.x() - 6, Pos.CENTER_RIGHT, LABEL);
        }
        if (labels.size() > 0) {
            int stride = Math.max(1, (int) Math.ceil(chart.getAppearance().axes().categoryLabelMinSpacing() / p.step(labels.size())));
            for (int i = 0; i < labels.size(); i += stride)
                out.label(labels.get(i), p.at(i, labels.size()), p.y2()+11,
                    Math.min(p.w(), p.step(labels.size())*stride-2), Pos.CENTER, LABEL);
        }
        for (var ref : chart.getReferenceLines()) if (ref.value() >= yr.minimum() && ref.value() <= yr.maximum()) {
            double ry = y(p,yr,ref.value());
            var line = new Line(p.x(),ry,p.x2(),ry);
            var guide=chart.getAppearance().axes().referencePaint();
            line.getStyleClass().add(guide==null?"puls-chart-reference":"puls-chart-reference-custom");
            if(guide!=null){line.setStroke(guide);line.getStrokeDashArray().setAll(4.0,4.0);}
            line.setMouseTransparent(true); out.add(line);
            out.label(ref.label(), p.x2() - 42, ry - 8, Math.min(84,p.w()), Pos.CENTER_RIGHT, UNIT);
        }
    }
    private void horizontalAxis(Plot p, AxisRange xr, boolean formattedX) {
        int ticks=chart.getAppearance().axes().tickIntervals();
        for (int i=0;i<=ticks;i++) {
            double f=(double)i/ticks, px=x(p,xr,value(xr,f));
            if (chart.isGridVisible()) out.grid(px,p.y(),px,p.y2(),i==0);
            String tick=formattedX?out.number(value(xr,f)):out.value(value(xr,f));
            out.label(tick,px,p.y2()+11,Math.min(72,p.w()/ticks),Pos.CENTER,LABEL);
        }
    }
    private List<String> categories(List<Row> values) {
        var labels = new LinkedHashSet<String>();
        values.forEach(r -> labels.add(r.datum().category()));
        return List.copyOf(labels);
    }
    private void mark(Shape shape, Row row, String css, Paint custom, String details) {
        shape.getStyleClass().add(css);
        out.fill(shape,row.color(),custom != null ? custom : row.series().paint());
        var d=row.datum();
        out.mark(shape,row.series(),d,row.series().name()+" · "+d.category()+"： "+details);
    }
    private void stroke(Line l, Row r, String css, double width, Paint custom) {
        l.getStyleClass().add(css);
        l.setStrokeWidth(width); l.setStrokeLineCap(StrokeLineCap.ROUND);
        out.stroke(l,r.color(), custom != null ? custom : r.series().paint());
        l.setMouseTransparent(true);
        out.add(l);
    }
    private void label(Row r,double x,double y,double width) {
        if (chart.isValueLabelsVisible()) out.label(out.value(r.datum().value()),x,y,width,Pos.CENTER,UNIT);
    }
    private static Rectangle rect(double x,double y,double w,double h,double rounding) {
        var r = new Rectangle(x,y,Math.max(.65,w),Math.max(.65,h));
        r.setArcHeight(rounding); r.setArcWidth(rounding); return r;
    }
    private void histogram() {
        var values=rows.stream().filter(r -> r.datum().details() instanceof PulsChart.Interval i
            && i.high()>i.low() && r.datum().value()>=0).toList();
        var p=plot(false,12);
        if(p==null||values.isEmpty()){out.empty();return;}
        double min=values.stream().mapToDouble(r->((PulsChart.Interval)r.datum().details()).low()).min().orElse(0);
        double max=values.stream().mapToDouble(r->((PulsChart.Interval)r.datum().details()).high()).max().orElse(1);
        var xr=chart.getXAxisRange()==null?range(min,max):chart.getXAxisRange();
        var yr=vertical(0,values.stream().mapToDouble(r->r.datum().value()).max().orElse(1));
        verticalAxis(p,yr,List.of());
        horizontalAxis(p,xr,true);
        for(var r:values){
            var b=(PulsChart.Interval)r.datum().details();
            if (b.high()<=xr.minimum() || b.low()>=xr.maximum()) continue;
            double ax=x(p,xr,b.low()), bx=x(p,xr,b.high()), py=y(p,yr,r.datum().value()), base=y(p,yr,0);
            double margin=Math.min(config.gap(),(bx-ax)*.25);
            mark(rect(ax+margin,Math.min(py,base),bx-ax-2*margin,Math.abs(py-base),0),r,"puls-histogram-bin",null,
                out.number(b.low())+"–"+out.number(b.high())+"，"+out.value(r.datum().value()));
            label(r,(ax+bx)/2,Math.max(p.y()+8,py-9),Math.max(10,bx-ax));
        }
    }
    private void lollipop() {
        var p=plot(false,12);
        if(p==null){out.empty();return;}
        var labels=categories(rows);
        var yr=vertical(Math.min(0,rows.stream().mapToDouble(r->r.datum().value()).min().orElse(0)),
            Math.max(0,rows.stream().mapToDouble(r->r.datum().value()).max().orElse(0)));
        verticalAxis(p,yr,labels);
        double step=p.step(labels.size()), sub=step*.74/groups.size();
        for(var r:rows) {
            double px=p.at(labels.indexOf(r.datum().category()),labels.size())+(groups.indexOf(r.series())-(groups.size()-1)/2.0)*sub;
            double py=y(p,yr,r.datum().value());
            stroke(new Line(px,y(p,yr,0),px,py),r,"puls-lollipop-stem",config.strokeWidth(),null);
            mark(new Circle(px,py,Math.max(2,Math.min(config.markerRadius(),sub*.35))),r,"puls-lollipop-head",null,out.value(r.datum().value()));
            label(r,px,Math.max(p.y()+8,py-11),step);
        }
    }
    private void ranges() {
        var values=rows.stream().filter(r->r.datum().details() instanceof PulsChart.Interval).toList();
        var p=plot(false,12);
        if(p==null||values.isEmpty()){out.empty();return;}
        var labels=categories(values);
        var yr=vertical(values.stream().mapToDouble(r->((PulsChart.Interval)r.datum().details()).low()).min().orElse(0),
            values.stream().mapToDouble(r->((PulsChart.Interval)r.datum().details()).high()).max().orElse(1));
        verticalAxis(p,yr,labels);
        for(var s:groups){
            var own=values.stream().filter(r->r.series().equals(s))
                .sorted(Comparator.comparingInt(r->labels.indexOf(r.datum().category()))).toList();
            var run=new ArrayList<Row>();
            int last=-2;
            for (var r : own) {
                int i=labels.indexOf(r.datum().category());
                if (i != last+1) { rangePath(run,labels,p,yr,s); run.clear(); }
                run.add(r); last=i;
            }
            rangePath(run,labels,p,yr,s);
            for(var r:own) {
                var v=(PulsChart.Interval)r.datum().details();
                double px=p.at(labels.indexOf(r.datum().category()),labels.size()),lo=y(p,yr,v.low()),hi=y(p,yr,v.high());
                if(own.size()==1) stroke(new Line(px,lo,px,hi),r,"puls-range-single",config.strokeWidth(),null);
                mark(new Circle(px,y(p,yr,r.datum().value()),config.markerRadius()),r,"puls-range-mark",null,
                    out.value(v.low())+"–"+out.value(v.high()));
            }
        }
    }
    private void rangePath(List<Row> run,List<String> labels,Plot p,AxisRange yr,Series s){
        if(run.size()<2) return;
        Path body=new Path();
        for(int i=0;i<run.size();i++) {
            var d=run.get(i).datum(); double px=p.at(labels.indexOf(d.category()),labels.size());
            var v=(PulsChart.Interval)d.details(); double py=y(p,yr,v.high());
            body.getElements().add(i==0?new MoveTo(px,py):new LineTo(px,py));
        }
        for(int i=run.size()-1;i>=0;i--){
            var d=run.get(i).datum();var v=(PulsChart.Interval)d.details();
            body.getElements().add(new LineTo(p.at(labels.indexOf(d.category()),labels.size()), y(p,yr,v.low())));
        }
        body.getElements().add(new ClosePath()); area(body,s,"puls-range-band");
    }
    private void area(Path body,Series s,String css) {
        body.getStyleClass().add(css);
        body.setOpacity(config.areaOpacity()); body.setMouseTransparent(true);
        out.fill(body,out.index(s),s.paint());
        out.stroke(body,out.index(s),s.paint());
        body.setStrokeWidth(config.strokeWidth());
        out.add(body);
    }
    private void horizontal(boolean pair) {
        var values=rows.stream().filter(r->pair
            ?r.datum().details() instanceof PulsChart.Pair || r.datum().details() instanceof PulsChart.Interval
            :r.datum().details() instanceof PulsChart.Target && r.datum().value()>=0).toList();
        var p=plot(true,12);
        if(p==null||values.isEmpty()){out.empty();return;}
        double min=pair?Double.POSITIVE_INFINITY:0,max=pair?Double.NEGATIVE_INFINITY:0;
        for(var r:values){
            var d=r.datum();
            double a=left(d),b=right(d);
            min=Math.min(min,Math.min(a,b));max=Math.max(max,Math.max(a,b));
        }
        var xr=chart.getYAxisRange()==null?range(min,max):chart.getYAxisRange();
        horizontalAxis(p,xr,false);
        double rowH=p.h()/values.size(), band=Math.max(2,Math.min(24,rowH*config.bandFraction()));
        int stride=Math.max(1,(int)Math.ceil(15/rowH));
        for(int i=0;i<values.size();i++){
            var r=values.get(i); var d=r.datum();
            double py=p.y()+(i+.5)*rowH, a=x(p,xr,left(d)),b=x(p,xr,right(d));
            if(i%stride==0) out.label(d.category(),p.x()/2-2,py,p.x()-6,Pos.CENTER_RIGHT,LABEL);
            if(pair) {
                stroke(new Line(a,py,b,py),r,"puls-dumbbell-link", config.strokeWidth(),null);
                double radius=Math.max(2,Math.min(config.markerRadius(),rowH*.26));
                var start=new Circle(a,py,radius);
                start.getStyleClass().add("puls-dumbbell-start");
                start.setFill(Color.TRANSPARENT); out.stroke(start,r.color(),r.series().paint());
                start.setStrokeWidth(config.strokeWidth()); start.setMouseTransparent(true); out.add(start);
                mark(new Circle(b,py,radius),r,"puls-dumbbell-end",null,out.value(left(d))+" → "+out.value(right(d)));
            } else {
                double zero=x(p,xr,0), total=p.x2()-zero;
                for(int j=0;j<3;j++){
                    var track=rect(zero+total*j/3,py-band/2,total/3,band,0);
                    track.getStyleClass().add("puls-bullet-track-"+j);
                    track.setFill(Color.LIGHTGRAY);
                    track.setMouseTransparent(true); out.add(track);
                }
                double thickness=band*.42;
                mark(rect(zero,py-thickness/2,Math.max(0,a-zero),thickness,2),r,"puls-bullet-measure",null,
                    out.value(d.value())+" / "+out.value(right(d)));
                var target=new Line(b,py-band*.63,b,py+band*.63);
                target.getStyleClass().add("puls-chart-common-mark");
                target.setStroke(Color.SLATEGRAY); target.setStrokeWidth(config.strokeWidth());
                target.setMouseTransparent(true); out.add(target);
            }
        }
    }
    private static double left(Datum d){
        if(d.details() instanceof PulsChart.Pair p)return p.before();
        if(d.details() instanceof PulsChart.Interval i)return i.low();
        return d.value();
    }
    private static double right(Datum d){
        if(d.details() instanceof PulsChart.Pair p)return p.after();
        if(d.details() instanceof PulsChart.Interval i)return i.high();
        return ((PulsChart.Target)d.details()).value();
    }
    private void candle() {
        var values=rows.stream().filter(r->r.datum().details() instanceof PulsChart.Candle).toList();
        var p=plot(false,12);
        if(p==null||values.isEmpty()){out.empty();return;}
        var labels=categories(values);
        var yr=vertical(values.stream().mapToDouble(r->((PulsChart.Candle)r.datum().details()).low()).min().orElse(0),
            values.stream().mapToDouble(r->((PulsChart.Candle)r.datum().details()).high()).max().orElse(1));
        verticalAxis(p,yr,labels);
        double slot=p.step(labels.size()),sub=slot/groups.size();
        for(var r:values){
            var d=r.datum();var c=(PulsChart.Candle)d.details();
            double center=p.at(labels.indexOf(d.category()),labels.size())+(groups.indexOf(r.series())-(groups.size()-1)/2.0)*sub;
            Paint paint=c.close()==c.open()?config.flatPaint():c.close()>c.open()?config.upPaint():config.downPaint();
            String tone=c.close()==c.open()?"flat":c.close()>c.open()?"up":"down";
            if(paint==null)paint=r.series().paint();
            String css="puls-candle-"+tone;
            var wick=new Line(center,y(p,yr,c.high()),center,y(p,yr,c.low()));
            stroke(wick,r,css+"-stroke",config.strokeWidth(),paint);
            if(paint==null){
                wick.getStyleClass().remove("puls-chart-color-stroke");
                wick.getStyleClass().add(css+"-stroke-theme");
            }
            double a=y(p,yr,c.open()),b=y(p,yr,c.close()),size=Math.max(1,sub*config.bandFraction());
            var body=rect(center-size/2,Math.min(a,b),size,Math.max(1.5,Math.abs(a-b)),0);
            mark(body,r,css+"-fill",paint,"开 "+out.value(c.open())+"，高 "+out.value(c.high())+"，低 "+out.value(c.low())+"，收 "+out.value(c.close()));
            if(paint==null){
                body.getStyleClass().remove("puls-chart-color-fill");
                body.getStyleClass().add(css+"-fill-theme");
            }
        }
    }
    private void pareto(){
        var values=rows.stream().filter(r->r.datum().value()>0).sorted(Comparator.comparingDouble((Row r)->r.datum().value()).reversed()).toList();
        var p=plot(false,Math.min(47,w*.14));
        if(p==null||values.isEmpty()){out.empty();return;}
        var yr=vertical(0,values.getFirst().datum().value());
        var labels=values.stream().map(r->r.datum().category()).toList();
        verticalAxis(p,yr,labels);
        for(int i=0;i<=4;i++)out.label(i*25+"%",p.x2()+20,p.y2()-p.h()*i/4,38,Pos.CENTER_LEFT,LABEL);
        double max=values.getFirst().datum().value(), base=y(p,yr,0);
        double total=values.stream().mapToDouble(r->r.datum().value()/max).sum();
        double sum=0, lastX=0,lastY=0;
        for(int i=0;i<values.size();i++){
            var r=values.get(i);double px=p.at(i,values.size()),py=y(p,yr,r.datum().value()),bw=p.step(values.size())*config.bandFraction();
            sum+=r.datum().value()/max;double cumulative=Math.min(1,sum/total),cy=p.y2()-p.h()*cumulative;
            String detail=out.value(r.datum().value())+"，累计 "+Math.round(cumulative*1000)/10.0+"%";
            mark(rect(px-bw/2,Math.min(py,base),bw,Math.abs(py-base),3),r,"puls-pareto-bar",null,detail);
            if(i>0) {
                var curve=new Line(lastX,lastY,px,cy);
                curve.getStyleClass().add("puls-pareto-curve");
                curve.setStrokeWidth(config.strokeWidth()); curve.setStrokeLineCap(StrokeLineCap.ROUND);
                out.stroke(curve,1,config.accentPaint()); curve.setMouseTransparent(true); out.add(curve);
            }
            var marker=new Circle(px,cy,config.markerRadius());marker.getStyleClass().add("puls-pareto-point");
            out.fill(marker,1,config.accentPaint());marker.setMouseTransparent(true);out.add(marker);
            lastX=px;lastY=cy;
            label(r,px,Math.max(p.y()+8,py-9),p.step(values.size()));
        }
    }
    private void stacked(){
        var p=plot(false,12);
        if(p==null){out.empty();return;}
        var labels=categories(rows);
        int n=labels.size();
        double[] positive=new double[n],negative=new double[n];
        for(var r:rows) {
            int i=labels.indexOf(r.datum().category());double v=r.datum().value();
            if(v>=0)positive[i]=limit(positive[i]+v);else negative[i]=limit(negative[i]+v);
        }
        var yr=vertical(java.util.Arrays.stream(negative).min().orElse(0),java.util.Arrays.stream(positive).max().orElse(0));
        verticalAxis(p,yr,labels);
        java.util.Arrays.fill(positive,0);java.util.Arrays.fill(negative,0);
        for(var s:groups){
            var sorted=new java.util.LinkedHashMap<String,Datum>();
            s.data().forEach(d->sorted.putIfAbsent(d.category(),d));
            double[] lower=new double[n],upper=new double[n];
            for(int i=0;i<n;i++){
                var d=sorted.get(labels.get(i));
                double v=d==null?0:d.value();
                if(v>=0){ lower[i]=positive[i];upper[i]=positive[i]=limit(positive[i]+v);}
                else{ lower[i]=negative[i];upper[i]=negative[i]=limit(negative[i]+v);}
            }
            if(n>1) for(int i=1;i<n;i++){
                var d1=sorted.get(labels.get(i-1)); var d2=sorted.get(labels.get(i));
                if(d1==null||d2==null)continue;
                double px=p.at(i-1,n),qx=p.at(i,n),up=y(p,yr,upper[i-1]),uq=y(p,yr,upper[i]),lp=y(p,yr,lower[i-1]),lq=y(p,yr,lower[i]);
                // Values with opposite signs use independent triangles meeting the zero baseline; no filled self-intersection.
                if(d1.value()*d2.value()<0){
                    double t=Math.abs(d1.value())/(Math.abs(d1.value())+Math.abs(d2.value()));
                    double mx=px+(qx-px)*t;
                    double zero=y(p,yr,0);
                    area(new Path(new MoveTo(px,up),new LineTo(mx,zero),new LineTo(px,lp),new ClosePath()),s,"puls-stacked-area-band");
                    area(new Path(new MoveTo(mx,zero),new LineTo(qx,uq),new LineTo(qx,lq),new ClosePath()),s,"puls-stacked-area-band");
                }else{
                    area(new Path(new MoveTo(px,up),new LineTo(qx,uq),new LineTo(qx,lq),new LineTo(px,lp),new ClosePath()),s,"puls-stacked-area-band");
                }
            }
            for(int i=0;i<n;i++){
                var d=sorted.get(labels.get(i));if(d==null)continue;
                var r=new Row(s,d,out.index(s));double px=p.at(i,n),py=y(p,yr,upper[i]);
                mark(new Circle(px,py,config.markerRadius()),r,"puls-stacked-area-mark",null,
                    out.value(d.value())+"，累计 "+out.value(upper[i]));
                label(r,px,Math.max(p.y()+8,py-10),p.step(n));
            }
        }
    }
    private void radial(){
        var values=rows.stream().filter(r->r.datum().value()>=0).toList();
        int n=values.size();
        if(n==0){out.empty();return;}
        double cx=w*.47,cy=h*.48, outer=Math.min(w,h)*.41, inner=outer*(1-config.radialBandFraction());
        double step=(outer-inner)/n, sw=Math.min(step*.76,20);
        if(sw<.3){out.empty();return;}
        double max=values.stream().mapToDouble(r->r.datum().value()).max().orElse(0);
        double limit=Math.max(max, chart.getTarget());
        for(int i=0;i<n;i++){
            var r=values.get(i);double radius=outer-(i+.5)*step;
            double start=config.startAngle(), sweep=config.sweepAngle();
            var track=new Arc(cx,cy,radius,radius,start,sweep);
            track.setType(ArcType.OPEN);track.setFill(null);track.setStroke(Color.LIGHTGRAY);track.setStrokeWidth(sw);
            track.setStrokeLineCap(StrokeLineCap.ROUND);track.setMouseTransparent(true);
            track.getStyleClass().add("puls-chart-muted-track");out.add(track);
            double pct=Math.min(1,r.datum().value()/limit);
            var arc=new Arc(cx,cy,radius,radius,start,Math.max(.05,sweep*pct));
            arc.setType(ArcType.OPEN);arc.setFill(null);arc.setStrokeWidth(sw);arc.setStrokeLineCap(StrokeLineCap.ROUND);
            arc.getStyleClass().add("puls-radial-value");
            out.stroke(arc,n==1?r.color():i,r.series().paint());
            out.mark(arc,r.series(),r.datum(),r.datum().category()+": "+out.value(r.datum().value())+" / "+out.value(limit));
        }
        out.label(out.value(limit),cx,cy,Math.max(30,inner*1.5),Pos.CENTER,UNIT);
        if(chart.isValueLabelsVisible())out.label("上限",cx,cy+15,Math.max(30,inner*1.5),Pos.CENTER,LABEL);
    }
    private void waffle(){
        var values=rows.stream().filter(r->r.datum().value()>0).toList();
        if(values.isEmpty()){out.empty();return;}
        int columns=config.waffleColumns(), rr=config.waffleRows(), count=columns*rr;
        double max=values.stream().mapToDouble(r->r.datum().value()).max().orElse(1);
        double total=values.stream().mapToDouble(r->r.datum().value()/max).sum();
        double side=Math.min((w*.82)/columns,(h*.86)/rr),gap=Math.min(config.gap(),side*.42);
        if(side<1){out.empty();return;}
        double left=(w-side*columns)/2,top=(h-side*rr)/2;
        int[] alloc=new int[values.size()];
        double[] rests=new double[values.size()];
        int assigned=0;
        for(int i=0;i<values.size();i++){
            var r=values.get(i); double exact=(r.datum().value()/max)/total*count;
            alloc[i]=(int)Math.floor(exact);rests[i]=exact-alloc[i];assigned+=alloc[i];
        }
        var rank=new ArrayList<Integer>();
        for(int i=0;i<values.size();i++)rank.add(i);
        rank.sort(Comparator.comparingDouble((Integer i)->rests[i]).reversed());
        for(int i=0;i<count-assigned;i++)alloc[rank.get(i%rank.size())]++;
        int pos=0;
        for(int i=0;i<values.size();i++){
            var r=values.get(i);
            String details=out.value(r.datum().value())+"，"+alloc[i]+"/"+count+" 格";
            var cells=new Path();
            for(int j=0;j<alloc[i];j++,pos++){
                double px=left+(pos%columns)*side+gap/2, py=top+(pos/columns)*side+gap/2;
                double edge=side-gap;
                cells.getElements().addAll(new MoveTo(px,py),new LineTo(px+edge,py),new LineTo(px+edge,py+edge),
                    new LineTo(px,py+edge),new ClosePath());
            }
            if(alloc[i]>0){
                var colorRow=new Row(r.series(),r.datum(),i);
                mark(cells,colorRow,"puls-waffle-shares",null,details);
            }
        }
    }
}
