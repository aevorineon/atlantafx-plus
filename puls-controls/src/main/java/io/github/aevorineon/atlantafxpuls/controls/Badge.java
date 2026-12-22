package io.github.aevorineon.atlantafxpuls.controls;

import java.util.Objects;
import javafx.beans.property.*;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/** 不拦截底层控件操作的数字、文字或圆点徽章。 */
public final class Badge extends StackPane {
    public enum Tone { NEUTRAL, ACCENT, SUCCESS, WARNING, DANGER }
    private static final PseudoClass DOT = PseudoClass.getPseudoClass("dot");
    private final StackPane host = new StackPane();
    private final Label bubble = new Label();
    private final ObjectProperty<Node> content = new SimpleObjectProperty<>(this, "content");
    private final IntegerProperty count = new SimpleIntegerProperty(this, "count");
    private final IntegerProperty maximum = new SimpleIntegerProperty(this, "maximum", 99);
    private final StringProperty text = new SimpleStringProperty(this, "text", "");
    private final BooleanProperty dot = new SimpleBooleanProperty(this, "dot");
    private final BooleanProperty showZero = new SimpleBooleanProperty(this, "showZero");
    private final ObjectProperty<Tone> tone = new SimpleObjectProperty<>(this, "tone", Tone.DANGER);
    private final BooleanProperty hidden = new SimpleBooleanProperty(this,"hidden");
    private final DoubleProperty offsetX = new SimpleDoubleProperty(this,"offsetX");
    private final DoubleProperty offsetY = new SimpleDoubleProperty(this,"offsetY");
    private final ObjectProperty<Node> badgeGraphic = new SimpleObjectProperty<>(this,"badgeGraphic");
    private final ObjectProperty<Color> badgeColor = new SimpleObjectProperty<>(this,"badgeColor");
    private final StringProperty badgeStyle = new SimpleStringProperty(this,"badgeStyle","");
    private final ObjectProperty<Pos> placement = new SimpleObjectProperty<>(this, "placement", Pos.TOP_RIGHT);
    public Badge() { this(null); }
    public Badge(Node content) {
        getStyleClass().add("puls-badge");
        bubble.getStyleClass().add("puls-badge-value");
        bubble.setMouseTransparent(true);
        bubble.setManaged(false);
        getChildren().setAll(host, bubble);
        this.content.addListener((obs, before, after) -> {
            if (after == null) host.getChildren().clear();
            else host.getChildren().setAll(after);
        });
        javafx.beans.InvalidationListener invalidator = ignored -> refresh();
        count.addListener(invalidator); maximum.addListener(invalidator); text.addListener(invalidator);
        dot.addListener(invalidator); showZero.addListener(invalidator); tone.addListener(invalidator); placement.addListener(invalidator);
        hidden.addListener(invalidator); badgeGraphic.addListener(invalidator);
        badgeColor.addListener(invalidator); badgeStyle.addListener(invalidator);
        offsetX.addListener(ignored -> requestLayout()); offsetY.addListener(ignored -> requestLayout());
        setContent(content);
        refresh();
    }
    private void refresh() {
        int n = Math.max(0,getCount()), max = Math.max(1,getMaximum());
        String override = Objects.requireNonNullElse(getText(),"");
        String displayed = isDot() ? "" : !override.isEmpty() ? override : n > max ? max + "+" : Integer.toString(n);
        bubble.setGraphic(isDot()?null:getBadgeGraphic());
        bubble.setText(getBadgeGraphic()!=null?"":displayed);
        bubble.setVisible(!isHidden() && (isDot() || getBadgeGraphic()!=null || !override.isEmpty() || n != 0 || isShowZero()));
        Color color=getBadgeColor();
        String extra=Objects.requireNonNullElse(getBadgeStyle(),"");
        bubble.setStyle((color==null?"":String.format(java.util.Locale.ROOT,
            "-fx-background-color: -color-bg-default, rgba(%d,%d,%d,%.5f);",
            Math.round(color.getRed()*255),Math.round(color.getGreen()*255),Math.round(color.getBlue()*255),color.getOpacity())) + extra);
        bubble.pseudoClassStateChanged(DOT, isDot());
        bubble.getStyleClass().removeIf(style -> style.startsWith("puls-tone-"));
        bubble.getStyleClass().add("puls-tone-" + Objects.requireNonNullElse(getTone(),Tone.NEUTRAL)
            .name().toLowerCase(java.util.Locale.ROOT));
        setAccessibleText(isHidden() ? null : isDot() ? "有新通知" : !override.isEmpty() ? override : n > 0 || isShowZero() ? n + " 条通知" : null);
        requestLayout();
    }
    @Override protected void layoutChildren() {
        super.layoutChildren();
        if (!bubble.isVisible()) return;
        bubble.autosize();
        Pos pos = Objects.requireNonNullElse(getPlacement(),Pos.TOP_RIGHT);
        double w = bubble.getWidth(), h = bubble.getHeight();
        double x = switch(pos.getHpos()) {
            case LEFT -> -.40 * w;
            case CENTER -> (getWidth()-w)/2;
            case RIGHT -> getWidth()-.60*w;
        };
        double y = switch(pos.getVpos()) {
            case TOP, BASELINE -> -.40 * h;
            case CENTER -> (getHeight()-h)/2;
            case BOTTOM -> getHeight()-.60*h;
        };
        bubble.relocate(snapPositionX(x + finite(getOffsetX())), snapPositionY(y + finite(getOffsetY())));
    }
    public Node getContent() { return content.get(); }
    public void setContent(Node value) { content.set(value); }
    public ObjectProperty<Node> contentProperty() { return content; }
    public int getCount() { return count.get(); }
    public void setCount(int value) { count.set(value); }
    public IntegerProperty countProperty() { return count; }
    public int getMaximum() { return maximum.get(); }
    public void setMaximum(int value) {
        if (value < 1) throw new IllegalArgumentException("maximum must be positive");
        maximum.set(value);
    }
    public IntegerProperty maximumProperty() { return maximum; }
    public String getText() { return text.get(); }
    public void setText(String value) { text.set(value); }
    public StringProperty textProperty() { return text; }
    public boolean isDot() { return dot.get(); }
    public void setDot(boolean value) { dot.set(value); }
    public BooleanProperty dotProperty() { return dot; }
    public boolean isShowZero() { return showZero.get(); }
    public void setShowZero(boolean value) { showZero.set(value); }
    public BooleanProperty showZeroProperty() { return showZero; }
    public Tone getTone() { return tone.get(); }
    public void setTone(Tone value) { tone.set(value); }
    public ObjectProperty<Tone> toneProperty() { return tone; }
    public Pos getPlacement() { return placement.get(); }
    public void setPlacement(Pos value) { placement.set(value); }
    public ObjectProperty<Pos> placementProperty() { return placement; }
    private static double finite(double value) { return Double.isFinite(value) ? value : 0; }
    public boolean isHidden() { return hidden.get(); }
    public void setHidden(boolean value) { hidden.set(value); }
    public BooleanProperty hiddenProperty() { return hidden; }
    public double getOffsetX() { return offsetX.get(); }
    public void setOffsetX(double value) { offsetX.set(value); }
    public DoubleProperty offsetXProperty() { return offsetX; }
    public double getOffsetY() { return offsetY.get(); }
    public void setOffsetY(double value) { offsetY.set(value); }
    public DoubleProperty offsetYProperty() { return offsetY; }
    public void setOffset(double x,double y) { setOffsetX(x); setOffsetY(y); }
    public Node getBadgeGraphic() { return badgeGraphic.get(); }
    public void setBadgeGraphic(Node value) { badgeGraphic.set(value); }
    public ObjectProperty<Node> badgeGraphicProperty() { return badgeGraphic; }
    public Color getBadgeColor() { return badgeColor.get(); }
    public void setBadgeColor(Color value) { badgeColor.set(value); }
    public ObjectProperty<Color> badgeColorProperty() { return badgeColor; }
    public String getBadgeStyle() { return badgeStyle.get(); }
    public void setBadgeStyle(String value) { badgeStyle.set(value); }
    public StringProperty badgeStyleProperty() { return badgeStyle; }
    public javafx.collections.ObservableList<String> getBadgeStyleClass() { return bubble.getStyleClass(); }
}
