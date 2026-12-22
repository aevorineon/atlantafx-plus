package io.github.aevorineon.atlantafxplus.controls;
import java.util.*;
import java.util.function.*;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.HBox;
/** 组合原生编辑器，以保留前导零的可观察字符串发布一次性密码。 */
public final class PlusInputOtp extends HBox {
    public enum Variant { OUTLINED, FILLED, UNDERLINED }
    public enum Size { SMALL, REGULAR, LARGE }
    private final ReadOnlyStringWrapper code=new ReadOnlyStringWrapper(this,"code","");
    private final ReadOnlyBooleanWrapper complete=new ReadOnlyBooleanWrapper(this,"complete");
    private TextField[] cells;
    private String[] values;
    private BiPredicate<String,Integer> validator=(value,index) -> Character.isDigit(value.codePointAt(0));
    private IntFunction<Node> separator;
    private Consumer<String> onComplete, onChange;
    private Runnable onFocus, onBlur;
    private final ReadOnlyBooleanWrapper focusWithin=new ReadOnlyBooleanWrapper(this,"focusWithin");
    private final ChangeListener<Node> focusObserver=(observable,previous,next) -> scheduleFocusCheck();
    private boolean focusCheckPending;
    private String codeAtFocus="";
    private Variant variant=Variant.OUTLINED;
    private Size size=Size.REGULAR;
    private boolean masked,readOnly,updating;
    public PlusInputOtp() { this(6); }
    public PlusInputOtp(int length) {
        super(7); setAlignment(Pos.CENTER_LEFT); getStyleClass().add("plus-input-otp");
        accessibleTextProperty().addListener(observable -> updateCellLabels());
        sceneProperty().addListener((observable,previous,next) -> {
            if (previous!=null) previous.focusOwnerProperty().removeListener(focusObserver);
            if (next!=null) next.focusOwnerProperty().addListener(focusObserver);
            scheduleFocusCheck();
        });
        setLength(length);
    }
    public int getLength() { return values.length; }
    public void setLength(int length) {
        if (length<1 || length>32) throw new IllegalArgumentException("length must be 1–32");
        if (values!=null && values.length==length) return;
        var next=values==null ? new String[length] : Arrays.copyOf(values,length);
        for (int i=0;i<length;i++) if (next[i]==null) next[i]="";
        values=next; rebuild(); publish();
    }
    public String getCode() { return code.get(); }
    public ReadOnlyStringProperty codeProperty() { return code.getReadOnlyProperty(); }
    public boolean isComplete() { return complete.get(); }
    public ReadOnlyBooleanProperty completeProperty() { return complete.getReadOnlyProperty(); }
    public void setOnComplete(Consumer<String> completion) { onComplete=completion; }
    /** 进入整组输入框时通知一次；组内自动跳位不会重复触发。 */
    public void setOnGroupFocus(Runnable callback) { onFocus=callback; }
    /** 焦点离开整组输入框时通知一次。 */
    public void setOnGroupBlur(Runnable callback) { onBlur=callback; }
    /** 在失去整组焦点且值与聚焦前不同之后通知。 */
    public void setOnChange(Consumer<String> change) { onChange=change; }
    public boolean isGroupFocused() { return focusWithin.get(); }
    public ReadOnlyBooleanProperty groupFocusedProperty() { return focusWithin.getReadOnlyProperty(); }
    /** 聚焦第一个空位；已有完整验证码时聚焦首位。 */
    public void focus() {
        for (int i=0;i<values.length;i++) if (values[i].isEmpty()) { focus(i); return; }
        focus(0);
    }
    /** 将焦点交还至当前场景的根节点。 */
    public void blur() {
        var scene=getScene();
        if (scene!=null && scene.getRoot()!=this
            && Arrays.stream(cells).anyMatch(cell -> cell==scene.getFocusOwner())) scene.getRoot().requestFocus();
    }
    public TextField getCell(int index) { return cells[index]; }
    /** 返回当前单元格的只读列表；改变长度或遮蔽模式后应重新获取。 */
    public List<TextField> getCells() { return List.of(cells.clone()); }
    public void setValidator(BiPredicate<String,Integer> validator) {
        this.validator=Objects.requireNonNull(validator);
        var next=values.clone();
        for (int i=0;i<next.length;i++) if (!next[i].isEmpty() && !validator.test(next[i],i)) next[i]="";
        replace(next);
    }
    public void setMasked(boolean masked) { if (this.masked!=masked) { this.masked=masked; rebuild(); } }
    public void setReadOnly(boolean readOnly) { this.readOnly=readOnly; for (var cell:cells) cell.setEditable(!readOnly); }
    public void setSeparator(Supplier<Node> factory) { setIndexedSeparator(factory==null?null:index -> factory.get()); }
    /** 按分隔符前一单元的从零开始的索引返回新节点；返回 null 不插入分隔符。 */
    public void setIndexedSeparator(IntFunction<Node> factory) { separator=factory; rebuild(); }
    public void setVariant(Variant variant) { this.variant=Objects.requireNonNull(variant); applySizing(); }
    public void setSize(Size size) { this.size=Objects.requireNonNull(size); applySizing(); }
    public void setCode(String raw) {
        var empty=new String[getLength()]; Arrays.fill(empty,""); distribute(empty,0,raw); replace(empty);
    }
    public void clear() { setCode(""); }
    private void replace(String[] next) {
        updating=true;
        try { values=next; for (int i=0;i<cells.length;i++) cells[i].setText(next[i]); }
        finally { updating=false; }
        publish();
    }
    private int distribute(String[] next,int start,String raw) {
        int cursor=start;
        if (raw==null) return cursor;
        var points=raw.codePoints().iterator();
        while (points.hasNext() && cursor<next.length) {
            String value=Character.toString(points.nextInt());
            if (validator.test(value,cursor)) next[cursor++]=value;
        }
        return cursor;
    }
    private void paste(int start,String raw) {
        if (readOnly || isDisabled()) return;
        var next=values.clone(); int end=distribute(next,start,raw);
        if (end==start) return;
        replace(next); focus(Math.min(end,cells.length-1));
    }
    private void focus(int index) { if (index>=0 && index<cells.length) cells[index].requestFocus(); }
    private void rebuild() {
        int refocus=-1;
        if (cells!=null) for (int i=0;i<cells.length;i++) if (cells[i].isFocused()) { refocus=i; break; }
        cells=new TextField[getLength()]; getChildren().clear(); updating=true;
        try {
            for (int i=0;i<cells.length;i++) {
                final int index=i;
                var cell=cells[i]=masked?new PasswordField():new TextField();
                cell.getStyleClass().add("plus-otp-cell"); cell.setAlignment(Pos.CENTER); cell.setEditable(!readOnly);
                cell.setText(values[i]);
                cell.setTextFormatter(new TextFormatter<>(change -> {
                    String text=change.getText();
                    if (updating || text.isEmpty()) return change;
                    if (text.codePointCount(0,text.length())>1) {
                        Platform.runLater(() -> { if (index<cells.length && cells[index]==cell) paste(index,text); });
                        return null;
                    }
                    if (!validator.test(text,index)) return null;
                    change.setRange(0,change.getControlText().length()); change.selectRange(text.length(),text.length()); return change;
                }));
                cell.textProperty().addListener((o,old,next) -> {
                    if (updating || index>=cells.length || cells[index]!=cell) return;
                    values[index]=next; publish(); if (!next.isEmpty()) focus(index+1);
                });
                cell.focusedProperty().addListener((o,old,focused) -> { if (focused) cell.selectAll(); });
                cell.addEventFilter(KeyEvent.KEY_PRESSED,e -> {
                    if (e.isShortcutDown() && e.getCode()==KeyCode.V) {
                        if (Clipboard.getSystemClipboard().hasString()) paste(index,Clipboard.getSystemClipboard().getString());
                        e.consume();
                    } else if (e.getCode()==KeyCode.BACK_SPACE && cell.getText().isEmpty() && index>0 && !readOnly) {
                        cells[index-1].clear(); focus(index-1); e.consume();
                    } else if (e.getCode()==KeyCode.LEFT && index>0) { focus(index-1); e.consume(); }
                    else if (e.getCode()==KeyCode.RIGHT && index+1<cells.length) { focus(index+1); e.consume(); }
                });
                if (i>0 && separator!=null) {
                    Node divider=separator.apply(i-1);
                    if (divider!=null) getChildren().add(divider);
                }
                getChildren().add(cell);
            }
        } finally { updating=false; }
        updateCellLabels(); applySizing(); if (refocus>=0) focus(Math.min(refocus,cells.length-1));
    }
    private void updateCellLabels() {
        if (cells==null) return;
        String label=getAccessibleText();
        if (label==null || label.isBlank()) label="验证码";
        for (int i=0;i<cells.length;i++) if (cells[i]!=null) cells[i].setAccessibleText(label+"第 "+(i+1)+" 位");
    }
    private void scheduleFocusCheck() {
        if (focusCheckPending) return;
        focusCheckPending=true;
        Platform.runLater(() -> {
            focusCheckPending=false;
            var scene=getScene();
            Node owner=scene==null?null:scene.getFocusOwner();
            boolean inside=owner!=null && Arrays.stream(cells).anyMatch(cell -> cell==owner);
            if (inside==focusWithin.get()) return;
            focusWithin.set(inside);
            if (inside) {
                codeAtFocus=getCode();
                if (onFocus!=null) onFocus.run();
            } else {
                String committed=getCode();
                try { if (onChange!=null && !Objects.equals(committed,codeAtFocus)) onChange.accept(committed); }
                finally { if (onBlur!=null) onBlur.run(); }
            }
        });
    }
    private void applySizing() {
        getStyleClass().removeAll("plus-otp-outlined","plus-otp-filled","plus-otp-underlined");
        getStyleClass().add("plus-otp-"+variant.name().toLowerCase(Locale.ROOT));
        double width=switch(size) { case SMALL -> 32; case REGULAR -> 43; case LARGE -> 55; };
        for (var cell:cells) { cell.setMinWidth(width); cell.setPrefWidth(width); cell.setMaxWidth(width); }
    }
    private void publish() {
        boolean filled=Arrays.stream(values).noneMatch(String::isEmpty);
        String next=String.join("",values); boolean changed=!Objects.equals(next,code.get()) || filled!=complete.get();
        code.set(next); complete.set(filled);
        if (changed && filled && onComplete!=null) onComplete.accept(next);
    }
}
