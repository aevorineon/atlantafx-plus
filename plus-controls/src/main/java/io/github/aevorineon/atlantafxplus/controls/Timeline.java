package io.github.aevorineon.atlantafxplus.controls;

import java.util.*;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ListChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

/** 以原生节点呈现时间线，可切换侧栏、标记、时间位置和倒序。 */
public final class Timeline extends VBox {
    public enum Mode { START, END, ALTERNATE }
    public enum TimestampPlacement { TOP, BOTTOM, HIDDEN }
    /** 内容和图形节点仅属于一个条目；颜色为空时沿用主题。 */
    public record Entry(String time, Node content, Badge.Tone tone, Node marker, TimestampPlacement timestampPlacement,
                        boolean centered, boolean hollow, Color markerColor, double markerSize) {
        public Entry {
            time=Objects.requireNonNullElse(time,"");
            Objects.requireNonNull(content,"必须提供时间线内容");
            tone=Objects.requireNonNullElse(tone,Badge.Tone.ACCENT);
            timestampPlacement=Objects.requireNonNullElse(timestampPlacement,TimestampPlacement.BOTTOM);
            if (!Double.isFinite(markerSize) || markerSize<0) throw new IllegalArgumentException("标记大小不能为负数或非有限值");
        }
        public Entry(String time,Node content,Badge.Tone tone,Node marker) {
            this(time,content,tone,marker,TimestampPlacement.TOP,false,false,null,0);
        }
        public Entry(String time,Node content,Badge.Tone tone) { this(time,content,tone,null); }
        public Entry(String time,String content,Badge.Tone tone) { this(time,wrapped(content),tone,null); }
        public Entry withTimestampPlacement(TimestampPlacement placement) {
            return new Entry(time,content,tone,marker,placement,centered,hollow,markerColor,markerSize);
        }
        public Entry withCentered(boolean value) {
            return new Entry(time,content,tone,marker,timestampPlacement,value,hollow,markerColor,markerSize);
        }
        public Entry withDot(boolean hollow,Color color,double pixels) {
            return new Entry(time,content,tone,marker,timestampPlacement,centered,hollow,color,pixels);
        }
    }
    private final ObservableList<Entry> entries=FXCollections.observableArrayList();
    private final BooleanProperty reverse=new SimpleBooleanProperty(this,"reverse");
    private final ObjectProperty<Mode> mode=new SimpleObjectProperty<>(this,"mode",Mode.START);
    private final List<Pane> slots=new ArrayList<>();
    public Timeline() {
        getStyleClass().add("plus-timeline");
        entries.addListener((ListChangeListener<Entry>) ignored->rebuild());
        reverse.addListener(ignored->rebuild());
        mode.addListener(ignored->rebuild());
    }
    public ObservableList<Entry> getEntries() { return entries; }
    public boolean isReverse() { return reverse.get(); }
    public void setReverse(boolean value) { reverse.set(value); }
    public BooleanProperty reverseProperty() { return reverse; }
    public Mode getMode() { return mode.get(); }
    public void setMode(Mode value) { mode.set(Objects.requireNonNull(value)); }
    public ObjectProperty<Mode> modeProperty() { return mode; }
    private void rebuild() {
        slots.forEach(s->s.getChildren().clear()); slots.clear();
        var order=new ArrayList<>(entries.stream().filter(Objects::nonNull).toList());
        if (isReverse()) Collections.reverse(order);
        var rows=new ArrayList<HBox>();
        for (int i=0;i<order.size();i++) {
            var entry=order.get(i);
            var marker=new StackPane();
            marker.getStyleClass().add("plus-timeline-marker");
            if (entry.marker()==null) marker.getChildren().add(dot(entry));
            else marker.getChildren().add(entry.marker());
            slots.add(marker);
            var bottom=stem(i+1<order.size());
            var rail=entry.centered()?new VBox(stem(i>0),marker,bottom):new VBox(marker,bottom);
            rail.setAlignment(Pos.TOP_CENTER);
            var time=new Label(entry.time());
            time.getStyleClass().add("plus-timeline-time");
            var detail=new VBox(4);
            var placement=entry.time().isEmpty()?TimestampPlacement.HIDDEN:entry.timestampPlacement();
            if (placement==TimestampPlacement.TOP) detail.getChildren().add(time);
            detail.getChildren().add(entry.content());
            if (placement==TimestampPlacement.BOTTOM) detail.getChildren().add(time);
            slots.add(detail);
            detail.getStyleClass().add("plus-timeline-detail");
            HBox.setHgrow(detail,Priority.ALWAYS);
            var row=new HBox(12);
            if (getMode()==Mode.ALTERNATE) {
                var blank=new Region();
                HBox.setHgrow(blank,Priority.ALWAYS);
                if (i%2==0) row.getChildren().setAll(blank,rail,detail);
                else row.getChildren().setAll(detail,rail,blank);
                // 两侧宽度对称，连续轨道不受内容长度影响。
                var width=row.widthProperty().subtract(rail.widthProperty()).subtract(24).divide(2);
                detail.minWidthProperty().bind(width); detail.prefWidthProperty().bind(width); detail.maxWidthProperty().bind(width);
                blank.minWidthProperty().bind(width); blank.prefWidthProperty().bind(width); blank.maxWidthProperty().bind(width);
            } else if (getMode()==Mode.END) row.getChildren().setAll(detail,rail);
            else row.getChildren().setAll(rail,detail);
            rows.add(row);
        }
        getChildren().setAll(rows);
    }
    private static Region stem(boolean show) {
        var stem=new Region();
        stem.getStyleClass().add("plus-timeline-stem");
        stem.setVisible(show);
        VBox.setVgrow(stem,Priority.ALWAYS);
        return stem;
    }
    private static Region dot(Entry entry) {
        var dot=new Region();
        dot.getStyleClass().setAll("plus-timeline-dot","plus-tone-"+entry.tone().name().toLowerCase(Locale.ROOT));
        if (entry.hollow()) dot.getStyleClass().add("plus-timeline-hollow");
        if (entry.markerSize()>0) {
            double size=entry.markerSize();
            dot.setMinSize(size,size); dot.setPrefSize(size,size); dot.setMaxSize(size,size);
        }
        if (entry.markerColor()!=null) {
            var c=entry.markerColor();
            String paint=String.format(Locale.ROOT,"rgba(%d,%d,%d,%.5f)",Math.round(c.getRed()*255),
                Math.round(c.getGreen()*255),Math.round(c.getBlue()*255),c.getOpacity());
            dot.setStyle((entry.hollow()?"-fx-border-color: ":"-fx-background-color: ")+paint+";");
        }
        return dot;
    }
    private static Label wrapped(String text) { var label=new Label(text); label.setWrapText(true); return label; }
}
