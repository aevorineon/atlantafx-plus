/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import java.util.*;

/** 支持横向、纵向和跨行列的原生描述网格；请在 JavaFX 应用线程使用。 */
public final class AtlantaDescriptions extends GridPane {
    public enum Direction { HORIZONTAL,VERTICAL }
    public enum Size { SMALL,DEFAULT,LARGE }
    public record Item(String label,Node value,int span,int rowSpan,double labelWidth,Pos labelAlign,Pos valueAlign,String labelStyle,String valueStyle) {
        public Item {
            Objects.requireNonNull(label); Objects.requireNonNull(value);
            if(span<1||rowSpan<1||rowSpan>64||!Double.isFinite(labelWidth)||labelWidth<0)
                throw new IllegalArgumentException("无效的描述列表尺寸或跨度");
            labelAlign=labelAlign==null?Pos.CENTER_LEFT:labelAlign;
            valueAlign=valueAlign==null?Pos.CENTER_LEFT:valueAlign;
        }
        public Item(String l,Node n,int s,int r) { this(l,n,s,r,0,null,null,null,null); }
        public Item(String l,Node n,int s) { this(l,n,s,1); }
        public Item(String l,String text) { this(l,wrapped(text),1); }
    }
    private static Label wrapped(String text) {
        var label=new Label(Objects.requireNonNull(text));label.setWrapText(true);label.setMinWidth(0);return label;
    }
    private final Map<Node,Pane> owners=new IdentityHashMap<>();
    private List<Item> items=List.of();
    private Node title,extra;
    private int columns=3;
    private final ReadOnlyIntegerWrapper effectiveColumns=new ReadOnlyIntegerWrapper(this,"effectiveColumns",3);
    private double minimumColumnWidth=165;
    private boolean queued;
    private long revision;
    private double labelWidth;
    private boolean bordered=true;
    private Direction direction=Direction.HORIZONTAL;
    private Size size=Size.DEFAULT;

    public AtlantaDescriptions() {
        getStyleClass().addAll("atp-descriptions", "atp-descriptions-bordered");
        setMinWidth(0);
        // 在正文 ScrollPane 与惰性预览中，纵向不足时滚动，不能压掉值文本。
        setMinHeight(USE_PREF_SIZE);
        setHgap(1);
        setVgap(1);
        widthProperty().addListener(o -> schedule());
        rebuild();
    }
    public List<Item> getItems(){return items;}
    public int getColumns(){return columns;}
    public int getEffectiveColumns(){return effectiveColumns.get();}
    public ReadOnlyIntegerProperty effectiveColumnsProperty(){return effectiveColumns.getReadOnlyProperty();}
    public double getMinimumColumnWidth(){return minimumColumnWidth;}
    /** 最小列宽，零表示不自动重排。 */
    public void setMinimumColumnWidth(double pixels) {
        if(!Double.isFinite(pixels)||pixels<0)throw new IllegalArgumentException("最小列宽需为有限非负数");
        if(minimumColumnWidth!=pixels){minimumColumnWidth=pixels;rebuild();}
    }
    public boolean isBordered(){return bordered;}
    public Direction getDirection(){return direction;}
    public Size getSize(){return size;}
    public double getLabelWidth(){return labelWidth;}
    public Node getTitleNode(){return title;}
    public Node getExtraNode(){return extra;}
    public void setItems(Collection<? extends Item> next){var checked=List.<Item>copyOf(next);assertOwners(checked,title,extra);items=checked;rebuild();}
    public void setHeader(Node title,Node extra){assertOwners(items,title,extra);this.title=title;this.extra=extra;rebuild();}
    public void setColumns(int n){if(n<1||n>12)throw new IllegalArgumentException("仅支持 1–12 列");if(columns!=n){columns=n;rebuild();}}
    public void setLabelWidth(double w){if(!Double.isFinite(w)||w<0)throw new IllegalArgumentException("标签宽度无效");if(labelWidth!=w){labelWidth=w;rebuild();}}
    public void setBordered(boolean value){if(bordered==value)return;bordered=value;if(value)getStyleClass().add("atp-descriptions-bordered");else getStyleClass().remove("atp-descriptions-bordered");setHgap(value?1:8);setVgap(value?1:8);schedule();}
    public void setDirection(Direction value){Objects.requireNonNull(value);if(direction!=value){direction=value;rebuild();}}
    public void setSize(Size value){Objects.requireNonNull(value);if(size!=value){size=value;rebuild();}}
    private void assertOwners(List<Item> input,Node title,Node extra){
        var seen=Collections.newSetFromMap(new IdentityHashMap<Node,Boolean>());
        for(var item:input)assertOwner(item.value(),seen);
        if(title!=null)assertOwner(title,seen);
        if(extra!=null)assertOwner(extra,seen);
    }
    private void assertOwner(Node child,Set<Node> seen){
        if(!seen.add(child))throw new IllegalArgumentException("值节点重复");
        for(Node a=this;a!=null;a=a.getParent())if(a==child)throw new IllegalArgumentException("描述节点不能包含自身");
        if(child.getParent()!=null&&owners.get(child)!=child.getParent())throw new IllegalArgumentException("该值已在另一容器中");
    }
    private int targetColumns() {
        if(getWidth()<=0||minimumColumnWidth==0)return columns;
        double inside=Math.max(0,getWidth()-getInsets().getLeft()-getInsets().getRight());
        return Math.clamp((int)Math.floor((inside+getHgap())/(minimumColumnWidth+getHgap())),1,columns);
    }
    private void schedule() {
        if(queued||targetColumns()==getEffectiveColumns())return;
        queued=true;Platform.runLater(()->{queued=false;if(targetColumns()!=getEffectiveColumns())rebuild();});
    }
    private static boolean under(Node child,Node parent) {
        for(Node n=child;n!=null;n=n.getParent())if(n==parent)return true;
        return false;
    }
    private void rebuild(){
        var scene=getScene();Node focus=scene==null?null:scene.getFocusOwner();
        boolean stored=under(focus,this);
        var editor=stored&&focus instanceof TextInputControl text?text:null;
        int anchor=editor==null?0:editor.getAnchor(),caret=editor==null?0:editor.getCaretPosition();
        long current=++revision;
        int gridColumns=targetColumns();
        owners.values().forEach(p->p.getChildren().clear()); owners.clear();
        getChildren().clear();getColumnConstraints().clear();
        for(int i=0;i<gridColumns;i++){var c=new ColumnConstraints();c.setPercentWidth(100.0/gridColumns);c.setFillWidth(true);getColumnConstraints().add(c);}
        int header=header(gridColumns);var occupied=new ArrayList<BitSet>();int row=0,col=0;
        for(var item:items){
            int width=Math.min(gridColumns,item.span()),height=item.rowSpan();
            while(true){
                if(col+width>gridColumns){row++;col=0;}
                while(occupied.size()<row+height)occupied.add(new BitSet(gridColumns));
                boolean free=true;
                for(int y=row;y<row+height&&free;y++){int next=occupied.get(y).nextSetBit(col);free=next<0||next>=col+width;}
                if(free)break;col++;
            }
            for(int y=row;y<row+height;y++)occupied.get(y).set(col,col+width);
            add(wrap(item),col,row+header,width,height);col+=width;
        }
        effectiveColumns.set(gridColumns);
        if(stored&&under(focus,this)){
            Node adjusted=scene.getFocusOwner();
            Platform.runLater(()->{
                if(revision!=current||getScene()!=scene||!under(focus,this)||
                    scene.getFocusOwner()!=adjusted&&scene.getFocusOwner()!=focus)return;
                focus.requestFocus();
                if(editor!=null&&editor.isFocused())editor.selectRange(anchor,caret);
            });
        }
    }
    private int header(int gridColumns){
        if(title==null&&extra==null)return 0;
        var h=new HBox(8);h.setAlignment(Pos.CENTER_LEFT);h.setMinWidth(0);clip(h);h.getStyleClass().add("atp-description-header");
        if(title!=null){h.getChildren().add(title);owners.put(title,h);HBox.setHgrow(title,Priority.ALWAYS);if(title instanceof Label l){l.setWrapText(true);l.setMinWidth(0);}}
        var filler=new Region();HBox.setHgrow(filler,Priority.ALWAYS);h.getChildren().add(filler);
        if(extra!=null){h.getChildren().add(extra);owners.put(extra,h);}
        add(h,0,0,gridColumns,1);return 1;
    }
    private Pane wrap(Item item){
        var l=new Label(item.label());l.getStyleClass().add("atp-description-label");
        if(item.labelStyle()!=null&&!item.labelStyle().isBlank())l.getStyleClass().add(item.labelStyle());
        l.setWrapText(true);l.setMinWidth(0);l.setAlignment(item.labelAlign());
        double w=item.labelWidth()>0?item.labelWidth():labelWidth;
        if(w>0&&direction==Direction.HORIZONTAL){l.setPrefWidth(w);l.setMaxWidth(w);}
        boolean custom=item.valueAlign()!=Pos.CENTER_LEFT||item.valueStyle()!=null&&!item.valueStyle().isBlank();
        var wrapper=custom?new StackPane(item.value()):null;
        if(wrapper!=null){
            wrapper.setAlignment(item.valueAlign());wrapper.setMinSize(0,0);
            if(item.valueStyle()!=null&&!item.valueStyle().isBlank())wrapper.getStyleClass().add(item.valueStyle());
        }
        Node value=custom?wrapper:item.value();
        var target=new DescriptionCell(l,value,w);
        target.getStyleClass().add(direction==Direction.VERTICAL?"atp-description-vertical":"atp-description-horizontal");
        target.setAccessibleText(item.label());
        owners.put(item.value(),custom?wrapper:target);
        return target;
    }

    private static void clip(Pane pane) {
        var rectangle=new Rectangle();
        rectangle.widthProperty().bind(pane.widthProperty());
        rectangle.heightProperty().bind(pane.heightProperty());
        pane.setClip(rectangle);
    }

    /** 根据可用宽度排版，长标签和定制值不会穿出单元。 */
    private final class DescriptionCell extends Pane {
        private final Label caption;
        private final Node value;
        private final double requested,gap;

        DescriptionCell(Label caption,Node value,double width) {
            this.caption=caption;this.value=value;this.requested=width;
            gap=size==Size.SMALL?5:8;
            getStyleClass().add("atp-description-cell");
            setPadding(switch(size){
                case SMALL -> new Insets(4,7,4,7);
                case DEFAULT -> new Insets(9,10,9,10);
                case LARGE -> new Insets(13,14,13,14);
            });
            setMinWidth(0);
            // Pane 的默认最小高度仅包含边距；GridPane 压缩时会让正文降至 0px。
            // 最小高度应沿用当前宽度下标题、内容和自然换行的计算值。
            setMinHeight(USE_PREF_SIZE);
            getChildren().setAll(caption, value);
            clip(this);
        }
        @Override public Orientation getContentBias(){return Orientation.HORIZONTAL;}
        @Override protected double computePrefWidth(double h){
            double lw=requested>0?requested:Math.min(caption.prefWidth(-1),140);
            double vw=Math.min(value.prefWidth(-1),245);
            return getInsets().getLeft()+getInsets().getRight()+
                (direction==Direction.VERTICAL?Math.max(lw,vw):lw+gap+vw);
        }
        private double titleWidth(double inner){
            return Math.max(0,Math.min(requested>0?requested:caption.prefWidth(-1),(inner-gap)*.47));
        }
        @Override protected double computePrefHeight(double width){
            var in=getInsets();double w=Math.max(0,(width<0?computePrefWidth(-1):width)-in.getLeft()-in.getRight());
            double title=direction==Direction.VERTICAL?w:titleWidth(w);
            double rest=direction==Direction.VERTICAL?w:Math.max(0,w-title-gap);
            double lh=caption.prefHeight(title),vh=value.prefHeight(rest);
            return in.getTop()+in.getBottom()+(direction==Direction.VERTICAL?lh+gap+vh:Math.max(lh,vh));
        }
        @Override protected void layoutChildren(){
            var in=getInsets();double x=in.getLeft(),y=in.getTop();
            double w=Math.max(0,getWidth()-x-in.getRight()),h=Math.max(0,getHeight()-y-in.getBottom());
            if(direction==Direction.VERTICAL){
                double label=Math.min(h,caption.prefHeight(w));caption.resizeRelocate(x,y,w,label);
                sizeValue(x,y+label+gap,w,Math.max(0,h-label-gap));
            }else{
                double label=titleWidth(w);caption.resizeRelocate(x,y,label,h);
                sizeValue(x+label+gap,y,Math.max(0,w-label-gap),h);
            }
        }
        private void sizeValue(double x,double y,double w,double h){
            if(value.isResizable()){
                double assigned=Math.min(h,value.prefHeight(w));
                value.resizeRelocate(x,y+(h-assigned)/2,w,assigned);
            } else value.relocate(x,y+Math.max(0,(h-value.getLayoutBounds().getHeight())/2));
        }
    }
}
