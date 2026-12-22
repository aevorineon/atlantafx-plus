package io.github.aevorineon.atlantafxpuls.controls;

import java.util.Objects;
import java.util.function.IntFunction;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.*;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.AccessibleAction;
import javafx.scene.AccessibleAttribute;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

/** 原生评分，支持整数与半级、键盘操作和替换评分符号。 */
public final class Rate extends HBox {
    public enum Shape {
        STAR("M12 1.8l3.05 6.2 6.84 1-4.95 4.84 1.17 6.81L12 17.44l-6.11 3.21 1.17-6.81-4.95-4.84 6.84-1Z"),
        HEART("M12 20.6 4.5 13C-1 7.45 6.1 .5 12 6.4 17.9 .5 25 7.45 19.5 13Z"),
        DIAMOND("M12 1.8 22.2 12 12 22.2 1.8 12Z"),
        CIRCLE("M12 2a10 10 0 1 1 0 20 10 10 0 0 1 0-20Z"),
        LIKE("M3 11h4v10H3Zm5.5 9.8v-9.7L12 3c1.8.4 2.6 1.2 2.5 2.8l-.2 3.6h5.1c1 0 1.6.8 1.4 1.7l-2 8.1c-.3 1.1-1.2 1.6-2.2 1.6Z");
        private final String path;
        Shape(String path) { this.path=path; }
    }
    private final int maximum;
    private final DoubleProperty value=new SimpleDoubleProperty(this,"value") {
        @Override public void set(double next) { super.set(normalized(next)); }
    };
    private final DoubleProperty glyphSize = new SimpleDoubleProperty(this, "glyphSize", 24) {
        @Override public void set(double size) { super.set(Double.isFinite(size) ? Math.clamp(size, 12, 48) : 24); }
    };
    private final BooleanProperty allowHalf=new SimpleBooleanProperty(this,"allowHalf");
    private final BooleanProperty readOnly=new SimpleBooleanProperty(this,"readOnly");
    private final BooleanProperty clearable=new SimpleBooleanProperty(this,"clearable",true);
    private final ObjectProperty<Shape> shape=new SimpleObjectProperty<>(this,"glyphShape",Shape.STAR);
    private final ObjectProperty<IntFunction<Node>> glyphFactory=new SimpleObjectProperty<>(this,"glyphFactory");
    private final Button[] buttons;
    private final DoubleProperty[] fill;
    private double hovering=-1;
    private double pointerValue=-1;

    public Rate() { this(5); }
    public Rate(int maximum) {
        super(3);
        if (maximum<1 || maximum>20) throw new IllegalArgumentException("Rating maximum must be 1–20");
        this.maximum=maximum;
        buttons=new Button[maximum];
        fill=new DoubleProperty[maximum];
        setAccessibleRole(AccessibleRole.SLIDER);
        setAccessibleText("评分");
        getStyleClass().add("puls-rate");
        setAlignment(Pos.CENTER_LEFT);
        for (int i=0;i<maximum;i++) {
            int index=i+1;
            var button=buttons[i]=new Button();
            fill[i]=new SimpleDoubleProperty();
            button.getStyleClass().add("puls-rate-item");
            button.setAccessibleText("评分 "+index+" / "+maximum);
            button.setFocusTraversable(i==0);
            button.setOnMouseMoved(e -> {
                if (!isReadOnly()) { hovering=at(button,index,e.getX()); refresh(); }
            });
            button.addEventFilter(MouseEvent.MOUSE_PRESSED,e -> {
                if (!isReadOnly() && e.isPrimaryButtonDown()) pointerValue=at(button,index,e.getX());
            });
            button.addEventFilter(MouseEvent.MOUSE_RELEASED,e -> Platform.runLater(() -> pointerValue=-1));
            button.setOnAction(e -> {
                if(isReadOnly() || value.isBound())return;
                double next=pointerValue>index-1 && pointerValue<=index?pointerValue:index;
                setValue(isClearable() && next==getValue()?0:next);
                pointerValue=-1;
            });
            button.setOnKeyPressed(e -> {
                if(isReadOnly() || value.isBound())return;
                double step=isAllowHalf()?.5:1;
                int dir=getEffectiveNodeOrientation()==NodeOrientation.RIGHT_TO_LEFT?-1:1;
                double next=switch(e.getCode()) {
                    case LEFT->getValue()-dir*step;
                    case RIGHT->getValue()+dir*step;
                    case DOWN->getValue()-step;
                    case UP->getValue()+step;
                    case HOME->0;
                    case END->maximum;
                    case DELETE,BACK_SPACE->isClearable()?0:getValue();
                    default->Double.NaN;
                };
                if(!Double.isNaN(next)) { hovering=-1;setValue(next);e.consume(); }
            });
            getChildren().add(button);
        }
        setOnMouseExited(e -> { hovering=-1;refresh(); });
        value.addListener(o->{refresh();notifyAccessibleAttributeChanged(AccessibleAttribute.VALUE);});
        shape.addListener(o->rebuildGlyphs());
        glyphFactory.addListener(o->rebuildGlyphs());
        nodeOrientationProperty().addListener(o->refresh());
        allowHalf.addListener(o->{if(!value.isBound())setValue(getValue());refresh();});
        readOnly.addListener(o->{buttons[0].setFocusTraversable(!isReadOnly());hovering=-1;refresh();});
        rebuildGlyphs();
        refresh();
    }

    public int getMaximum() { return maximum; }
    public final DoubleProperty valueProperty() { return value; }
    public final double getValue() { return normalized(value.get()); }
    public final void setValue(double rating) { value.set(rating); }
    public final BooleanProperty allowHalfProperty() { return allowHalf; }
    public final boolean isAllowHalf() { return allowHalf.get(); }
    public final void setAllowHalf(boolean x) { allowHalf.set(x); }
    public final BooleanProperty readOnlyProperty() { return readOnly; }
    public final boolean isReadOnly() { return readOnly.get(); }
    public final void setReadOnly(boolean x) { readOnly.set(x); }
    public final BooleanProperty clearableProperty() { return clearable; }
    public final boolean isClearable() { return clearable.get(); }
    public final void setClearable(boolean x) { clearable.set(x); }
    public final ObjectProperty<Shape> glyphShapeProperty() { return shape; }
    public final Shape getGlyphShape() { return shape.get(); }
    public final void setGlyphShape(Shape value) { shape.set(Objects.requireNonNull(value)); }

    /** 评分图标边长，默认 24 像素；限制在 12 到 48 像素。 */
    public final DoubleProperty glyphSizeProperty() { return glyphSize; }
    public final double getGlyphSize() { return glyphSize.get(); }
    public final void setGlyphSize(double size) { glyphSize.set(size); }

    /** 每次调用须返回新的 Node；工厂会收到两次从 1 开始的位置。 */
    public final ObjectProperty<IntFunction<Node>> glyphFactoryProperty() { return glyphFactory; }
    public final IntFunction<Node> getGlyphFactory() { return glyphFactory.get(); }
    public final void setGlyphFactory(IntFunction<Node> factory) { glyphFactory.set(factory); }

    @Override public Object queryAccessibleAttribute(AccessibleAttribute attribute,Object... args) {
        return switch(attribute) {
            case VALUE->getValue();
            case MAX_VALUE->(double)maximum;
            case MIN_VALUE->0.0;
            default->super.queryAccessibleAttribute(attribute,args);
        };
    }
    @Override public void executeAccessibleAction(AccessibleAction action,Object... args) {
        if(action==AccessibleAction.INCREMENT || action==AccessibleAction.DECREMENT || action==AccessibleAction.SET_VALUE) {
            if(isReadOnly() || isDisabled() || value.isBound())return;
            if(action==AccessibleAction.SET_VALUE && args.length>0 && args[0] instanceof Number n) setValue(n.doubleValue());
            if(action==AccessibleAction.INCREMENT) setValue(getValue()+(isAllowHalf()?.5:1));
            if(action==AccessibleAction.DECREMENT) setValue(getValue()-(isAllowHalf()?.5:1));
            return;
        }
        super.executeAccessibleAction(action,args);
    }

    private double normalized(double input) {
        double bounded=Double.isFinite(input)?Math.clamp(input,0,maximum):0;
        return isAllowHalf()?Math.round(bounded*2)/2.0:Math.round(bounded);
    }
    private double at(Button button,int index,double x) {
        boolean left=x<button.getWidth()/2;
        return isAllowHalf() && left!=(getEffectiveNodeOrientation()==NodeOrientation.RIGHT_TO_LEFT)?index-.5:index;
    }
    private void refresh() {
        double shown=hovering>=0&&!isReadOnly()?hovering:getValue();
        for(int i=0;i<maximum;i++)fill[i].set(Math.clamp(shown-i,0,1));
    }
    private Node glyph(int index,boolean active) {
        if(getGlyphFactory()!=null)return Objects.requireNonNull(getGlyphFactory().apply(index), "glyphFactory returned null");
        var glyph=new SVGPath();
        glyph.setContent((getGlyphShape()==null?Shape.STAR:getGlyphShape()).path);
        glyph.setFill(active?Color.web("#bf7100"):Color.web("#b5bfcb"));
        glyph.getStyleClass().add("puls-rate-glyph");
        glyph.scaleXProperty().bind(glyphSize.divide(24));
        glyph.scaleYProperty().bind(glyph.scaleXProperty());
        return glyph;
    }
    private void rebuildGlyphs() {
        for(int i=0;i<maximum;i++) {
            Node empty=glyph(i+1,false), active=glyph(i+1,true);
            if(empty==active || empty.getParent()!=null || active.getParent()!=null)
                throw new IllegalArgumentException("glyphFactory must create independent unparented nodes");
            var back=new StackPane(empty);back.getStyleClass().add("puls-rate-inactive");
            var front=new StackPane(active);front.getStyleClass().add("puls-rate-active");
            var whole=new StackPane(back,front);
            whole.minWidthProperty().bind(glyphSize); whole.minHeightProperty().bind(glyphSize);
            whole.prefWidthProperty().bind(glyphSize); whole.prefHeightProperty().bind(glyphSize);
            whole.maxWidthProperty().bind(glyphSize); whole.maxHeightProperty().bind(glyphSize);
            whole.setMouseTransparent(true);
            var clip=new Rectangle();
            clip.heightProperty().bind(front.heightProperty());
            clip.widthProperty().bind(front.widthProperty().multiply(fill[i]));
            clip.xProperty().bind(Bindings.createDoubleBinding(
                ()->getEffectiveNodeOrientation()==NodeOrientation.RIGHT_TO_LEFT?front.getWidth()-clip.getWidth():0,
                front.widthProperty(),clip.widthProperty(),effectiveNodeOrientationProperty()));
            front.setClip(clip);
            buttons[i].setGraphic(whole);
        }
    }
}
