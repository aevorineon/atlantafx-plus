package io.github.aevorineon.atlantafxpuls.controls;

import java.text.NumberFormat;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import javafx.beans.property.*;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.geometry.Pos;

/** 可绑定精度、格式器和图形槽位的数值统计。 */
public final class Statistic extends VBox {
    private final Label caption = new Label();
    private final Label figure = new Label();
    private final HBox reading = new HBox(8,figure);
    private final StackPane captionSlot = new StackPane(caption);
    private final ObjectProperty<Node> titleGraphic = new SimpleObjectProperty<>(this,"titleGraphic");
    private final ObjectProperty<Node> prefixGraphic = new SimpleObjectProperty<>(this,"prefixGraphic");
    private final IntegerProperty precision = new SimpleIntegerProperty(this,"precision",-1);
    private final StringProperty groupSeparator = new SimpleStringProperty(this,"groupSeparator","");
    private final StringProperty decimalSeparator = new SimpleStringProperty(this,"decimalSeparator","");
    private final StringProperty title = new SimpleStringProperty(this,"title","");
    private final StringProperty prefix = new SimpleStringProperty(this,"prefix","");
    private final StringProperty suffix = new SimpleStringProperty(this,"suffix","");
    private final ObjectProperty<Number> value = new SimpleObjectProperty<>(this,"value");
    private final ObjectProperty<Locale> locale = new SimpleObjectProperty<>(this,"locale",Locale.getDefault(Locale.Category.FORMAT));
    private final ObjectProperty<Function<Number,String>> formatter = new SimpleObjectProperty<>(this,"formatter");
    private final ObjectProperty<Node> graphic = new SimpleObjectProperty<>(this,"graphic");
    private final ReadOnlyStringWrapper formatted = new ReadOnlyStringWrapper(this,"formattedValue","");
    public Statistic() { this("", null); }
    public Statistic(String title, Number value) {
        super(4);
        getStyleClass().add("puls-statistic");
        caption.getStyleClass().add("puls-statistic-title");
        figure.getStyleClass().add("puls-statistic-value");
        caption.textProperty().bind(this.title);
        caption.visibleProperty().bind(caption.textProperty().isNotEmpty());
        caption.managedProperty().bind(caption.visibleProperty());
        figure.textProperty().bind(formatted);
        reading.setAlignment(Pos.CENTER_LEFT);
        captionSlot.setAlignment(Pos.CENTER_LEFT);
        getChildren().setAll(captionSlot,reading);
        titleGraphic.addListener((obs,old,next)->captionSlot.getChildren().setAll(next==null?caption:next));
        graphic.addListener(ignored->readings());
        prefixGraphic.addListener(ignored->readings());
        javafx.beans.InvalidationListener update = ignored -> refresh();
        this.title.addListener(update); this.value.addListener(update); prefix.addListener(update); suffix.addListener(update);
        locale.addListener(update); formatter.addListener(update);
        precision.addListener(update); groupSeparator.addListener(update); decimalSeparator.addListener(update);
        setTitle(title); setValue(value);
        refresh();
    }
    private void refresh() {
        var number = getValue();
        var style = getFormatter();
        String rendered = number == null ? "—" : empty(getPrefix()) + (style == null
            ? format(number) : empty(style.apply(number))) + empty(getSuffix());
        formatted.set(rendered);
        setAccessibleText(empty(getTitle()).isBlank() ? rendered : getTitle() + ": " + rendered);
    }
    private void readings() {
        var children=new java.util.ArrayList<Node>();
        if (getPrefixGraphic()!=null) children.add(getPrefixGraphic());
        children.add(figure);
        if (getGraphic()!=null && getGraphic()!=getPrefixGraphic()) children.add(getGraphic());
        reading.getChildren().setAll(children);
    }
    private String format(Number value) {
        var f=NumberFormat.getNumberInstance(Objects.requireNonNullElse(getLocale(),Locale.ROOT));
        if (getPrecision()>=0) {
            int digits=Math.min(20,getPrecision());
            f.setMinimumFractionDigits(digits);
            f.setMaximumFractionDigits(digits);
        }
        if (f instanceof DecimalFormat decimal) {
            var symbols=decimal.getDecimalFormatSymbols();
            if (!empty(getGroupSeparator()).isEmpty()) symbols.setGroupingSeparator(getGroupSeparator().charAt(0));
            if (!empty(getDecimalSeparator()).isEmpty()) symbols.setDecimalSeparator(getDecimalSeparator().charAt(0));
            decimal.setDecimalFormatSymbols(symbols);
        }
        return f.format(value);
    }
    public int getPrecision() { return precision.get(); }
    public void setPrecision(int value) {
        if (value< -1||value>20) throw new IllegalArgumentException("精度须为 -1 至 20");
        precision.set(value);
    }
    public IntegerProperty precisionProperty() { return precision; }
    public String getGroupSeparator() { return groupSeparator.get(); }
    public void setGroupSeparator(String value) { groupSeparator.set(value); }
    public StringProperty groupSeparatorProperty() { return groupSeparator; }
    public String getDecimalSeparator() { return decimalSeparator.get(); }
    public void setDecimalSeparator(String value) { decimalSeparator.set(value); }
    public StringProperty decimalSeparatorProperty() { return decimalSeparator; }
    public Node getTitleGraphic() { return titleGraphic.get(); }
    public void setTitleGraphic(Node value) { titleGraphic.set(value); }
    public ObjectProperty<Node> titleGraphicProperty() { return titleGraphic; }
    public Node getPrefixGraphic() { return prefixGraphic.get(); }
    public void setPrefixGraphic(Node value) { prefixGraphic.set(value); }
    public ObjectProperty<Node> prefixGraphicProperty() { return prefixGraphic; }
    private static String empty(String value) { return Objects.requireNonNullElse(value,""); }
    public String getTitle() { return title.get(); } public void setTitle(String v) { title.set(v); }
    public StringProperty titleProperty() { return title; }
    public String getPrefix() { return prefix.get(); } public void setPrefix(String v) { prefix.set(v); }
    public StringProperty prefixProperty() { return prefix; }
    public String getSuffix() { return suffix.get(); } public void setSuffix(String v) { suffix.set(v); }
    public StringProperty suffixProperty() { return suffix; }
    public Number getValue() { return value.get(); } public void setValue(Number v) { value.set(v); }
    public ObjectProperty<Number> valueProperty() { return value; }
    public Locale getLocale() { return locale.get(); } public void setLocale(Locale v) { locale.set(v); }
    public ObjectProperty<Locale> localeProperty() { return locale; }
    public Function<Number,String> getFormatter() { return formatter.get(); }
    public void setFormatter(Function<Number,String> v) { formatter.set(v); }
    public ObjectProperty<Function<Number,String>> formatterProperty() { return formatter; }
    public void setNumberFormat(NumberFormat format) {
        var copy = format == null ? null : (NumberFormat)format.clone();
        setFormatter(copy == null ? null : n -> copy.format(n));
    }
    public Node getGraphic() { return graphic.get(); } public void setGraphic(Node v) { graphic.set(v); }
    public ObjectProperty<Node> graphicProperty() { return graphic; }
    public String getFormattedValue() { return formatted.get(); }
    public ReadOnlyStringProperty formattedValueProperty() { return formatted.getReadOnlyProperty(); }
}
