/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import java.text.NumberFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Paint;

/** GitHub 式按周列、按星期行的日历热图。数据由调用方提供，不读取网络或用户账户。 */
public final class PlusContributionHeatmap extends Region {
    public record DayValue(LocalDate date, double value, int level) {}
    private static final String CSS = Objects.requireNonNull(PlusContributionHeatmap.class.getResource("gauge-calendar.css")).toExternalForm();
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final List<Double> DEFAULT_LEVELS = List.of(1d,3d,7d,13d);
    private static final int MAX_DAYS = 732;
    private final Label heading = label("plus-contrib-title"), detail=label("plus-contrib-subtitle");
    private final Label total=label("plus-contrib-total");
    private final VBox layout = new VBox(6);
    private final Pane grid = new Pane();
    private final FlowPane legend = new FlowPane(4,4);
    private final ScrollPane scroll = new ScrollPane(grid);
    private final Map<LocalDate,Button> buttons = new LinkedHashMap<>();
    private final ReadOnlyObjectWrapper<DayValue> selected = new ReadOnlyObjectWrapper<>(this,"selectedDay");
    private LocalDate start, end, anchor;
    private DayOfWeek firstDay = DayOfWeek.SUNDAY;
    private Locale locale = Locale.getDefault();
    private Map<LocalDate,Double> values=Map.of();
    private List<Double> thresholds=DEFAULT_LEVELS;
    private List<Paint> palette=List.of();
    private double cell=12, gap=3, corner=2, dayLabelWidth=42;
    private int weekdayInterval=2;
    private String title="", subtitle="", lessText="少", moreText="多", formatUnit="";
    private boolean months=true, weekdays=true, legendVisible=true, showTotal=true;
    private Consumer<DayValue> onSelected;
    private Function<DayValue,String> tooltipText;
    private double gridHeight;

    public PlusContributionHeatmap() { this(LocalDate.now().minusDays(364),LocalDate.now()); }
    public PlusContributionHeatmap(LocalDate start, LocalDate end) {
        getStyleClass().add("plus-contrib-heatmap"); getStylesheets().add(CSS);
        setAccessibleRole(AccessibleRole.PARENT);
        grid.getStyleClass().add("plus-contrib-grid");
        scroll.getStyleClass().add("plus-contrib-scroll");
        scroll.setFitToHeight(false); scroll.setFitToWidth(false);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setFocusTraversable(false);
        legend.getStyleClass().add("plus-contrib-legend"); legend.setAlignment(Pos.CENTER_RIGHT);
        getChildren().add(layout);
        setRange(start,end);
    }

    public LocalDate getStartDate() { return start; }
    public LocalDate getEndDate() { return end; }
    public void setRange(LocalDate from,LocalDate to) {
        Objects.requireNonNull(from,"from"); Objects.requireNonNull(to,"to");
        long distance=ChronoUnit.DAYS.between(from,to);
        if (distance<0 || distance>=MAX_DAYS) throw new IllegalArgumentException("日期范围必须为 1–"+MAX_DAYS+" 天");
        start=from; end=to;
        if (anchor==null || !inRange(anchor)) anchor=start;
        rebuild();
    }
    public Map<LocalDate,Double> getValues() { return values; }
    public void setValues(Map<LocalDate,? extends Number> input) {
        var all=new LinkedHashMap<LocalDate,Double>();
        Objects.requireNonNull(input,"input").forEach((day,number)->{
            double v=Objects.requireNonNull(number,"value").doubleValue();
            if (!Double.isFinite(v)||v<0||v>1e90) throw new IllegalArgumentException("每日计数必须为非负有限值");
            all.put(Objects.requireNonNull(day,"day"),v);
        });
        values=Map.copyOf(all); rebuild();
    }
    public List<Double> getLevelThresholds() { return thresholds; }
    public List<Paint> getLevelPaints() { return palette; }
    /**
     * 阈值为各正数色阶下界，第一阶也接收低于首个阈值的正数。零值始终是第 0 阶。
     * 颜色列表非空时，包含 0 色阶在内的所有颜色，数量为阈值数量 + 1。
     */
    public void setLevels(List<Double> lowerBounds,List<Paint> paints) {
        var distinct=List.copyOf(lowerBounds); var next=List.copyOf(paints);
        if (distinct.isEmpty() || distinct.size()>8 || !next.isEmpty() && next.size()!=distinct.size()+1)
            throw new IllegalArgumentException("需要 1–8 个存在且递增的阈值；颜色需覆盖所有色阶");
        double previous=0;
        for (double cut:distinct) {
            if (!Double.isFinite(cut)||cut<=previous) throw new IllegalArgumentException("阈值必须为严格递增的正数");
            previous=cut;
        }
        thresholds=distinct; palette=next; rebuild();
    }
    public DayOfWeek getFirstDayOfWeek() { return firstDay; }
    public void setFirstDayOfWeek(DayOfWeek v) { firstDay=Objects.requireNonNull(v); rebuild(); }
    public Locale getLocale() { return locale; }
    public void setLocale(Locale v) { locale=Objects.requireNonNull(v); rebuild(); }
    public String getTitle() { return title; }
    public void setTitle(String v) { title=Objects.requireNonNullElse(v,""); rebuild(); }
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String v) { subtitle=Objects.requireNonNullElse(v,""); rebuild(); }
    public double getCellSize() { return cell; }
    public void setCellSize(double v) { cell=inBounds(v,6,35); rebuild(); }
    public double getCellGap() { return gap; }
    public void setCellGap(double v) { gap=inBounds(v,0,10); rebuild(); }
    public double getCornerRadius() { return corner; }
    public void setCornerRadius(double v) { corner=inBounds(v,0,18); rebuild(); }
    public double getDayLabelWidth() { return dayLabelWidth; }
    public void setDayLabelWidth(double v) { dayLabelWidth=inBounds(v,20,120); rebuild(); }
    public int getWeekdayLabelInterval() { return weekdayInterval; }
    public void setWeekdayLabelInterval(int v) {
        if (v<1||v>7) throw new IllegalArgumentException("星期标签间隔为 1–7");
        weekdayInterval=v; rebuild();
    }
    public boolean isMonthLabelsVisible() { return months; }
    public void setMonthLabelsVisible(boolean v) { months=v; rebuild(); }
    public boolean isDayLabelsVisible() { return weekdays; }
    public void setDayLabelsVisible(boolean v) { weekdays=v; rebuild(); }
    public boolean isLegendVisible() { return legendVisible; }
    public void setLegendVisible(boolean v) { legendVisible=v; rebuild(); }
    public boolean isTotalVisible() { return showTotal; }
    public void setTotalVisible(boolean v) { showTotal=v; rebuild(); }
    public void setLegendCaptions(String less,String more) {
        lessText=Objects.requireNonNullElse(less,""); moreText=Objects.requireNonNullElse(more,""); rebuild();
    }
    public String getUnit() { return formatUnit; }
    public void setUnit(String v) { formatUnit=Objects.requireNonNullElse(v,""); rebuild(); }
    public void setTooltipFormatter(Function<DayValue,String> v) { tooltipText=v; rebuild(); }
    public void setOnDaySelected(Consumer<DayValue> v) { onSelected=v; }
    public DayValue getSelectedDay() { return selected.get(); }
    public ReadOnlyObjectProperty<DayValue> selectedDayProperty() { return selected.getReadOnlyProperty(); }
    public void clearSelection() { if (selected.get()!=null && buttons.containsKey(selected.get().date())) buttons.get(selected.get().date()).pseudoClassStateChanged(SELECTED,false); selected.set(null); }
    public void selectDay(LocalDate date) {
        Objects.requireNonNull(date);
        if(!inRange(date)) throw new IllegalArgumentException("该日期不在图表范围内");
        select(date);
    }

    private boolean inRange(LocalDate d) { return !d.isBefore(start) && !d.isAfter(end); }
    private DayValue day(LocalDate date) {
        double v=values.getOrDefault(date,0d);
        int level=v==0?0:1;
        for(int i=1;i<thresholds.size()&&v>=thresholds.get(i);i++) level=i+1;
        return new DayValue(date,v,level);
    }

    private void rebuild() {
        LocalDate oldFocus=anchor;
        boolean focusWasInGrid=oldFocus!=null&&buttons.containsKey(oldFocus)&&buttons.get(oldFocus).isFocused();
        double oldH=scroll.getHvalue();
        grid.getChildren().clear(); buttons.clear();
        var children=new ArrayList<Node>();
        if (!title.isBlank()) { heading.setText(title); children.add(heading); }
        if (!subtitle.isBlank()) { detail.setText(subtitle); children.add(detail); }
        long epoch=start.toEpochDay();
        int startOffset=Math.floorMod(start.getDayOfWeek().getValue()-firstDay.getValue(),7);
        int days=(int)ChronoUnit.DAYS.between(start,end)+1;
        int cols=(startOffset+days+6)/7;
        double labels=weekdays?dayLabelWidth:2;
        double monthOffset=months?21:3, step=cell+gap;
        gridHeight=monthOffset+7*step-gap+4;
        double gw=labels+cols*step-gap+5;
        grid.setMinSize(gw,gridHeight);
        grid.setPrefSize(gw,gridHeight);
        scroll.setMinHeight(gridHeight+17);
        scroll.setPrefHeight(gridHeight+17);
        scroll.setMaxHeight(gridHeight+17);
        if (weekdays) for(int row=0;row<7;row++) {
            int labelStart=weekdayInterval>1&&firstDay==DayOfWeek.SUNDAY?1:0;
            if (row%weekdayInterval!=labelStart) continue;
            var tag=label("plus-contrib-label");
            tag.setText(firstDay.plus(row).getDisplayName(TextStyle.SHORT,locale));
            tag.setManaged(false);
            tag.resizeRelocate(0, monthOffset+row*step-2, labels-5,cell+4);
            grid.getChildren().add(tag);
        }
        long lastMonthColumn=-100;
        Month lastMonth=null;
        double sum=0;
        for(int i=0;i<days;i++) {
            LocalDate date=LocalDate.ofEpochDay(epoch+i);
            int cellIndex=i+startOffset, col=cellIndex/7, row=cellIndex%7;
            var d=day(date); sum+=d.value();
            if (months && date.getMonth()!=lastMonth) {
                double labelWidth=Math.min(step*3,gw-labels-col*step-2);
                if (col-lastMonthColumn>=3 && labelWidth>=20) {
                    var tag=label("plus-contrib-label");
                    tag.setText(date.getMonth().getDisplayName(TextStyle.SHORT,locale));
                    tag.setManaged(false);
                    tag.resizeRelocate(labels+col*step,0,labelWidth,18);
                    grid.getChildren().add(tag); lastMonthColumn=col;
                }
                lastMonth=date.getMonth();
            }
            var b=new Button(); b.setId("plus-contrib-"+date);
            b.setManaged(false); b.setCursor(javafx.scene.Cursor.HAND); b.setAccessibleRole(AccessibleRole.BUTTON);
            b.getStyleClass().setAll("plus-contrib-cell",levelClass(d.level()));
            b.setFocusTraversable(date.equals(anchor));
            b.setMinSize(cell,cell); b.setPrefSize(cell,cell); b.setMaxSize(cell,cell);
            b.resizeRelocate(labels+col*step,monthOffset+row*step,cell,cell);
            styleCell(b,d.level());
            String tip=tooltipText!=null ? tooltipText.apply(d) : tooltip(d);
            if (tip!=null && !tip.isBlank()) b.setTooltip(new Tooltip(tip));
            b.setAccessibleText(tooltip(d));
            b.setOnAction(_->select(date));
            b.setOnKeyPressed(e->{
                int delta=switch(e.getCode()) { case UP->-1; case DOWN->1; case LEFT->-7; case RIGHT->7; default->0; };
                if (delta!=0) {
                    focusAt(LocalDate.ofEpochDay(Math.max(start.toEpochDay(),Math.min(end.toEpochDay(),date.toEpochDay()+delta))));
                    e.consume();
                } else if (e.getCode()==KeyCode.HOME || e.getCode()==KeyCode.END) {
                    focusAt(e.getCode()==KeyCode.HOME?start:end); e.consume();
                }
            });
            buttons.put(date,b); grid.getChildren().add(b);
        }
        if (showTotal) { total.setText(number(sum)+(formatUnit.isBlank()?"": " "+formatUnit)+" · "+days+" "+(Locale.CHINESE.getLanguage().equals(locale.getLanguage())?"天":"days")); children.add(total); }
        children.add(scroll);
        if (legendVisible) {
            legend.getChildren().clear();
            var less=label("plus-contrib-label"); less.setText(lessText); legend.getChildren().add(less);
            for(int i=0;i<=thresholds.size();i++) {
                var sample=new Region();
                sample.getStyleClass().setAll("plus-contrib-swatch",levelClass(i));
                sample.setMinSize(cell,cell); sample.setPrefSize(cell,cell); sample.setMaxSize(cell,cell);
                sample.setAccessibleText(i==0?"0":number(thresholds.get(i-1))+"+");
                styleCell(sample,i);
                legend.getChildren().add(sample);
            }
            var more=label("plus-contrib-label"); more.setText(moreText); legend.getChildren().add(more);
            children.add(legend);
        }
        layout.getChildren().setAll(children);
        var last=selected.get();
        if (last!=null&&inRange(last.date())) {
            selected.set(day(last.date()));
            buttons.get(last.date()).pseudoClassStateChanged(SELECTED,true);
        } else selected.set(null);
        scroll.setHvalue(oldH);
        if (focusWasInGrid && inRange(oldFocus)) focusAt(oldFocus);
        setAccessibleText(title.isBlank() ? tooltip(day(start))+" — "+tooltip(day(end)) : title);
        requestLayout();
    }

    private void styleCell(Region n,int level) {
        var radius=Math.min(corner,cell/2);
        n.setStyle("-fx-background-radius: "+radius+"px; -fx-border-radius: "+radius+"px;");
        if (!palette.isEmpty()) {
            // 绑定显式 Paint，优先于 CSS 默认值，可接受 LinearGradient 等 Paint。
            var b=new Background(new BackgroundFill(palette.get(level),new CornerRadii(radius),Insets.EMPTY));
            n.backgroundProperty().bind(javafx.beans.binding.Bindings.createObjectBinding(()->b));
        }
    }
    private String levelClass(int level) {
        return "plus-contrib-level-"+(level==0?0:1+(int)Math.round((level-1)*7d/Math.max(1,thresholds.size()-1)));
    }
    private void focusAt(LocalDate date) {
        if (anchor!=null&&buttons.containsKey(anchor)) buttons.get(anchor).setFocusTraversable(false);
        anchor=date;
        var b=buttons.get(date); if(b==null)return;
        b.setFocusTraversable(true);
        var visible=scroll.getViewportBounds();
        double overflow=grid.getWidth()-visible.getWidth();
        if (overflow>0) {
            double x=b.getLayoutX(), pos=scroll.getHvalue()*overflow;
            if (x<pos) scroll.setHvalue(Math.max(0,x/overflow));
            else if (x+cell>pos+visible.getWidth())
                scroll.setHvalue(Math.min(1,(x+cell-visible.getWidth())/overflow));
        }
        b.requestFocus();
    }
    private void select(LocalDate date) {
        var old=selected.get();
        if (old!=null && buttons.containsKey(old.date())) buttons.get(old.date()).pseudoClassStateChanged(SELECTED,false);
        focusAt(date);
        var next=day(date); selected.set(next);
        buttons.get(date).pseudoClassStateChanged(SELECTED,true);
        if (onSelected!=null) onSelected.accept(next);
    }
    private String tooltip(DayValue d) {
        String prefix=d.date().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale));
        return prefix+" · "+number(d.value())+(formatUnit.isBlank()?"":" "+formatUnit);
    }
    private String number(double value) {
        var f=NumberFormat.getNumberInstance(locale); f.setMaximumFractionDigits(2); return f.format(value);
    }
    private static double inBounds(double value,double low,double high) {
        if (!Double.isFinite(value)||value<low||value>high) throw new IllegalArgumentException("值超出范围 "+low+"–"+high);
        return value;
    }
    private static Label label(String css) { var l=new Label(); l.getStyleClass().add(css); return l; }
    @Override protected double computePrefWidth(double h) { return Math.min(920,grid.prefWidth(h)+snappedLeftInset()+snappedRightInset()+3); }
    @Override protected double computePrefHeight(double w) { return layout.prefHeight(w)+snappedTopInset()+snappedBottomInset(); }
    @Override protected double computeMinWidth(double h) { return 180; }
    @Override protected double computeMinHeight(double w) { return computePrefHeight(w); }
    @Override protected void layoutChildren() {
        double x=snappedLeftInset(),y=snappedTopInset();
        layout.resizeRelocate(x,y,Math.max(0,getWidth()-x-snappedRightInset()),Math.max(0,getHeight()-y-snappedBottomInset()));
    }
}
