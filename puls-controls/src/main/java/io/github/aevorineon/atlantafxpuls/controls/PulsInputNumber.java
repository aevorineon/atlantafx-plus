package io.github.aevorineon.atlantafxpuls.controls;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import javafx.beans.property.*;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.geometry.HPos;
import javafx.scene.Node;
import javafx.util.StringConverter;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;

/** 十进制编辑器，支持明确的上下限、步长、可选的严格对齐以及精度。 */
public final class PulsInputNumber extends HBox {
    public enum ControlsPosition { BOTH, RIGHT, HIDDEN }
    public enum Size { SMALL, REGULAR, LARGE }
    private static final PseudoClass INVALID=PseudoClass.getPseudoClass("invalid");
    private final TextField editor=new TextField();
    private final Button minus=new Button("−");
    private final Button plus=new Button("+");
    private final VBox stepper=new VBox();
    private ControlsPosition position=ControlsPosition.BOTH;
    private boolean readOnly;
    private StringConverter<BigDecimal> formatter;
    private Node prefix,suffix;
    private final ReadOnlyObjectWrapper<BigDecimal> value=new ReadOnlyObjectWrapper<>(this,"value",BigDecimal.ZERO);
    private final ReadOnlyBooleanWrapper invalid=new ReadOnlyBooleanWrapper(this,"invalid",false);
    private BigDecimal min, max, valueOnClear, step=BigDecimal.ONE;
    private int precision=-1;
    private boolean strict;
    private boolean formatting;

    public PulsInputNumber() {
        super(0);
        getStyleClass().add("puls-input-number");
        setAlignment(Pos.CENTER_LEFT);
        setMaxWidth(225);
        editor.setAlignment(Pos.CENTER);
        editor.setAccessibleText("数字");
        accessibleTextProperty().addListener((observable,previous,next) ->
            editor.setAccessibleText(next==null || next.isBlank()?"数字":next));
        plus.setMaxHeight(Double.MAX_VALUE); minus.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(plus,Priority.ALWAYS); VBox.setVgrow(minus,Priority.ALWAYS);
        minus.setAccessibleText("减少"); plus.setAccessibleText("增加");
        minus.getStyleClass().add("puls-number-minus");
        plus.getStyleClass().add("puls-number-plus");
        editor.setPrefColumnCount(7);
        HBox.setHgrow(editor,Priority.ALWAYS);
        stepper.getStyleClass().add("puls-number-stepper");
        arrange();
        editor.setTextFormatter(new TextFormatter<>(change ->
            formatter!=null ? (change.getControlNewText().length()<=120 ? change : null) : change.getControlNewText().matches("[+-]?(?:[0-9]{0,32}(?:\\.[0-9]{0,15})?)") ? change : null));
        editor.textProperty().addListener(o -> { if (!formatting) setInvalid(false); });
        editor.setOnAction(e -> commit());
        editor.focusedProperty().addListener((o,before,after) -> { if (!after && !formatting) commit(); });
        editor.addEventFilter(KeyEvent.KEY_PRESSED,event -> {
            if (event.getCode()==KeyCode.UP || event.getCode()==KeyCode.DOWN) {
                adjust(event.getCode()==KeyCode.UP ? 1 : -1);
                event.consume();
            } else if (event.getCode()==KeyCode.ESCAPE && isInvalid()) {
                reformat(); event.consume();
            }
        });
        minus.setOnAction(e -> adjust(-1));
        plus.setOnAction(e -> adjust(1));
        reformat();
    }
    public void setControlsPosition(ControlsPosition position) { this.position=Objects.requireNonNull(position); arrange(); }
    public ControlsPosition getControlsPosition() { return position; }
    public void setReadOnly(boolean readOnly) { this.readOnly=readOnly; editor.setEditable(!readOnly); reformat(); }
    /** 切换输入框尺寸。 */
    public void setSize(Size size) {
        Objects.requireNonNull(size);
        getStyleClass().removeAll("puls-number-small","puls-number-regular","puls-number-large");
        getStyleClass().add("puls-number-"+size.name().toLowerCase(java.util.Locale.ROOT));
    }
    public void setControlsGraphics(Node increment, Node decrement) {
        if (increment!=null && increment==decrement) throw new IllegalArgumentException("增减需要独立的图形");
        plus.setGraphic(increment); plus.setContentDisplay(increment==null?ContentDisplay.TEXT_ONLY:ContentDisplay.GRAPHIC_ONLY);
        minus.setGraphic(decrement); minus.setContentDisplay(decrement==null?ContentDisplay.TEXT_ONLY:ContentDisplay.GRAPHIC_ONLY);
    }
    public void setAffixes(Node prefix, Node suffix) {
        if (prefix!=null && prefix==suffix) throw new IllegalArgumentException("前后缀需要独立节点");
        this.prefix=prefix; this.suffix=suffix; arrange();
    }
    public void setFormatter(StringConverter<BigDecimal> formatter) { this.formatter=formatter; reformat(); }
    private void arrange() {
        getChildren().clear(); stepper.getChildren().clear();
        getStyleClass().removeAll("puls-number-both","puls-number-right","puls-number-hidden");
        getStyleClass().add("puls-number-"+position.name().toLowerCase(java.util.Locale.ROOT));
        switch(position) {
            case BOTH -> getChildren().setAll(minus,editor,plus);
            case RIGHT -> { stepper.getChildren().setAll(plus,minus); getChildren().setAll(editor,stepper); }
            case HIDDEN -> getChildren().setAll(editor);
        }
        if (prefix!=null) getChildren().add(getChildren().indexOf(editor),prefix);
        if (suffix!=null) getChildren().add(getChildren().indexOf(editor)+1,suffix);
    }
    public TextField getEditor() { return editor; }
    /** 改变文本在统一输入框中的水平对齐，不改变增减键位置。 */
    public void setTextAlignment(HPos alignment) {
        Objects.requireNonNull(alignment);
        getStyleClass().removeAll("puls-number-text-left","puls-number-text-right");
        if (alignment!=HPos.CENTER) getStyleClass().add("puls-number-text-"+alignment.name().toLowerCase(java.util.Locale.ROOT));
        editor.setAlignment(Pos.valueOf("CENTER"+(alignment==HPos.CENTER?"":"_"+alignment.name())));
    }
    public void setPromptText(String text) { editor.setPromptText(text); }
    public String getPromptText() { return editor.getPromptText(); }
    public boolean isReadOnly() { return readOnly; }
    public BigDecimal getMinimum() { return min; }
    public BigDecimal getMaximum() { return max; }
    public BigDecimal getStep() { return step; }
    public int getPrecision() { return precision; }
    public boolean isStepStrictly() { return strict; }
    /** 清空并提交时恢复指定值，默认 null 保持空值；恢复值仍受范围和精度约束。 */
    public void setValueOnClear(BigDecimal value) { valueOnClear=value; }
    public BigDecimal getValueOnClear() { return valueOnClear; }
    public void focus() { editor.requestFocus(); }
    public void blur() {
        var scene=getScene();
        if (scene!=null && isFocusWithin() && scene.getRoot()!=this) scene.getRoot().requestFocus();
    }
    public BigDecimal getValue() { return value.get(); }
    public ReadOnlyObjectProperty<BigDecimal> valueProperty() { return value.getReadOnlyProperty(); }
    public void setValue(BigDecimal next) {
        value.set(next==null ? null : normalize(next));
        reformat();
    }
    public void setBounds(BigDecimal minimum,BigDecimal maximum) {
        if (minimum!=null && maximum!=null && minimum.compareTo(maximum)>0)
            throw new IllegalArgumentException("Minimum exceeds maximum");
        min=minimum; max=maximum;
        setValue(getValue());
    }
    public void setStep(BigDecimal next) {
        if (Objects.requireNonNull(next).signum()<=0) throw new IllegalArgumentException("Step must be positive");
        step=next;
        setValue(getValue());
    }
    public void setStepStrictly(boolean strict) { this.strict=strict; setValue(getValue()); }
    public void setPrecision(int precision) {
        if (precision < -1 || precision > 15) throw new IllegalArgumentException("Precision must be -1 or 0–15");
        this.precision=precision;
        setValue(getValue());
    }
    public ReadOnlyBooleanProperty invalidProperty() { return invalid.getReadOnlyProperty(); }
    public boolean isInvalid() { return invalid.get(); }
    public boolean commit() {
        if (readOnly) return false;
        String input=editor.getText().strip();
        if (input.isEmpty()) { setValue(valueOnClear); return true; }
        try {
            setValue(formatter==null?new BigDecimal(input):Objects.requireNonNull(formatter.fromString(input)));
            return true;
        } catch (IllegalArgumentException | NullPointerException failure) {
            setInvalid(true);
            return false;
        }
    }
    public void increment() { adjust(1); }
    public void decrement() { adjust(-1); }
    private void adjust(int direction) {
        if (readOnly || isDisabled()) return;
        if (!commit()) reformat();
        var base=getValue();
        if (base==null) setValue(min==null ? BigDecimal.ZERO : min);
        else setValue(base.add(step.multiply(BigDecimal.valueOf(direction))));
    }
    private BigDecimal normalize(BigDecimal next) {
        if (strict) {
            var origin=min==null ? BigDecimal.ZERO : min;
            next=origin.add(next.subtract(origin).divide(step,0,RoundingMode.HALF_UP).multiply(step));
        }
        if (precision>=0) next=next.setScale(precision,RoundingMode.HALF_UP);
        if (min!=null && next.compareTo(min)<0) next=min;
        if (max!=null && next.compareTo(max)>0) next=max;
        return next;
    }
    private void setInvalid(boolean next) {
        invalid.set(next);
        editor.pseudoClassStateChanged(INVALID,next);
        pseudoClassStateChanged(INVALID,next);
    }
    private void reformat() {
        formatting=true;
        try {
            var next=getValue();
            editor.setText(next==null ? "" : formatter!=null ? formatter.toString(next) : (precision<0 ? next.stripTrailingZeros() : next).toPlainString());
            minus.setDisable(readOnly || next!=null && min!=null && next.compareTo(min)<=0);
            plus.setDisable(readOnly || next!=null && max!=null && next.compareTo(max)>=0);
            setInvalid(false);
        } finally { formatting=false; }
    }
}
