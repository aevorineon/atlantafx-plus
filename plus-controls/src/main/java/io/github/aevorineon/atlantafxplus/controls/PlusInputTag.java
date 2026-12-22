package io.github.aevorineon.atlantafxplus.controls;

import java.util.*;
import java.util.function.Function;
import javafx.scene.Node;
import java.util.regex.Pattern;
import javafx.collections.*;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;

/** 可编辑标签，支持自定义按键和分隔符、失焦提交以及原生标签排序。 */
public final class PlusInputTag extends FlowPane {
    public enum Size { SMALL, REGULAR, LARGE }
    private final ObservableList<String> tags = FXCollections.observableArrayList();
    private final TextField editor = new TextField();
    private final Button clear=new Button("×");
    private int maxTags = Integer.MAX_VALUE;
    private int visibleTagLimit=Integer.MAX_VALUE;
    private boolean collapsedTooltip;
    private Node prefix,suffix;
    private Function<String,Node> tagFactory=Label::new;
    private boolean automaticColors;
    private Function<String,PlusTagPalette> tagPalette;
    private Pattern delimiter=Pattern.compile("[,，]");
    private boolean readOnly,clearable,draggable,saveOnBlur,rebuilding,editing;
    private KeyCode trigger=KeyCode.ENTER;

    public PlusInputTag() {
        super(6, 6);
        getStyleClass().add("plus-input-tag");
        editor.setPromptText("输入标签并回车");
        editor.setPrefColumnCount(10);
        editor.setOnAction(event -> { if (trigger==KeyCode.ENTER) commit(); });
        editor.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode()==KeyCode.SPACE && trigger==KeyCode.SPACE) {
                commit(); event.consume();
            } else if (event.getCode()==KeyCode.BACK_SPACE && editor.getText().isEmpty() && !tags.isEmpty() && !readOnly) {
                tags.removeLast(); editor.requestFocus(); event.consume();
            }
        });
        editor.addEventFilter(KeyEvent.KEY_TYPED,event -> {
            if (trigger==KeyCode.SPACE && " ".equals(event.getCharacter())) event.consume();
        });
        editor.focusedProperty().addListener((o,old,next) -> {
            if (!next && saveOnBlur && !rebuilding && !readOnly) commitDraft(false);
        });
        editor.textProperty().addListener((o,old,next) -> splitDraft(next));
        clear.getStyleClass().add("plus-tag-remove"); clear.setAccessibleText("清除所有标签");
        clear.setOnAction(e -> { if (!readOnly) { tags.clear(); editor.clear(); editor.requestFocus(); } });
        tags.addListener((ListChangeListener<String>) change -> rebuild());
        rebuild();
    }
    public ObservableList<String> getTags() { return tags; }
    public TextField getEditor() { return editor; }
    public void setMaxTags(int max) {
        if (max<0) throw new IllegalArgumentException("maxTags cannot be negative");
        maxTags=max; updateLimit();
    }
    public void setTrigger(KeyCode key) {
        if (key!=KeyCode.ENTER && key!=KeyCode.SPACE) throw new IllegalArgumentException("Trigger must be Enter or Space");
        trigger=key; editor.setPromptText(key==KeyCode.ENTER?"输入标签并回车":"输入标签并按空格");
    }
    public void setDelimiter(Pattern pattern) {
        if (pattern!=null && pattern.matcher("").find()) throw new IllegalArgumentException("Delimiter cannot be empty");
        delimiter=pattern;
    }
    public void setSaveOnBlur(boolean value) { saveOnBlur=value; }
    /** 设置可见标签上限，其他标签仍保留。 */
    public void setVisibleTagLimit(int limit) {
        if (limit<0) throw new IllegalArgumentException("标签上限需为非负数");
        visibleTagLimit=limit; rebuild();
    }
    /** 自定义色板允许返回 null，回退到自动配色或主题默认颜色。 */
    public void setTagPalette(Function<String,PlusTagPalette> palette) { tagPalette=palette; rebuild(); }
    /** 可选：默认关闭，开启后标签颜色仅由文字决定，与排列次序无关。 */
    public void setAutomaticColors(boolean enabled) { automaticColors=enabled; rebuild(); }
    public boolean isAutomaticColors() { return automaticColors; }
    public PlusTagPalette getPaletteForTag(String tag) {
        Objects.requireNonNull(tag);
        var custom=tagPalette==null?null:tagPalette.apply(tag);
        return custom!=null?custom:automaticColors?PlusTagPalette.automatic(tag):null;
    }
    public void setCollapsedTooltip(boolean show) { collapsedTooltip=show; rebuild(); }
    public void setTagFactory(Function<String,Node> factory) { tagFactory=Objects.requireNonNull(factory); rebuild(); }
    public void setAffixes(Node prefix, Node suffix) {
        if (prefix!=null && prefix==suffix) throw new IllegalArgumentException("前后缀需要独立节点");
        this.prefix=prefix; this.suffix=suffix; rebuild();
    }
    public void setClearGraphic(Node icon) { clear.setGraphic(icon); clear.setContentDisplay(icon==null?ContentDisplay.TEXT_ONLY:ContentDisplay.GRAPHIC_ONLY); }
    public void setSize(Size size) {
        Objects.requireNonNull(size);
        getStyleClass().removeAll("plus-tag-small","plus-tag-regular","plus-tag-large");
        getStyleClass().add("plus-tag-"+size.name().toLowerCase(java.util.Locale.ROOT));
    }
    public void setClearable(boolean value) { clearable=value; rebuild(); }
    public void setReadOnly(boolean value) { readOnly=value; rebuild(); }
    public void setDraggable(boolean value) { draggable=value; rebuild(); }
    public boolean addTag(String text) {
        if (text==null || text.isBlank() || tags.size()>=maxTags || tags.contains(text.strip())) return false;
        tags.add(text.strip()); return true;
    }
    public boolean commit() { return commitDraft(true); }
    private boolean commitDraft(boolean focus) {
        if (readOnly || editor.getText().isBlank()) return false;
        boolean accepted=addTag(editor.getText());
        if (accepted) editor.clear();
        if (focus) editor.requestFocus();
        return accepted;
    }
    public boolean moveTag(int from,int to) {
        if (from<0 || from>=tags.size() || to<0 || to>=tags.size() || from==to) return false;
        var order=new ArrayList<>(tags);
        order.add(to,order.remove(from));
        tags.setAll(order);
        return true;
    }
    private void splitDraft(String value) {
        if (editing || readOnly || delimiter==null || value==null || value.isEmpty()) return;
        var matcher=delimiter.matcher(value);
        var combined=new ArrayList<>(tags);
        int cursor=0;
        var overflow=new ArrayList<String>();
        boolean split=false;
        while (matcher.find()) {
            if (matcher.start()==matcher.end()) continue;
            split=true;
            String item=value.substring(cursor,matcher.start()).strip();
            if (!item.isEmpty() && !combined.contains(item)) {
                if (combined.size()<maxTags) combined.add(item); else overflow.add(item);
            }
            cursor=matcher.end();
        }
        if (!split) return;
        editing=true;
        try {
            // 未完整匹配的尾部内容保留为下一段草稿。
            var rest=value.substring(cursor);
            if (!overflow.isEmpty()) rest=String.join(" ",overflow)+(rest.isBlank()?"":" "+rest);
            editor.setText(rest); editor.positionCaret(editor.getLength());
            if (!combined.equals(tags)) tags.setAll(combined);
        } finally { editing=false; }
    }
    private void updateLimit() { editor.setEditable(!readOnly && tags.size()<maxTags); }
    private void rebuild() {
        boolean refocus=editor.isFocused();
        rebuilding=true;
        try {
            getChildren().clear();
            if (prefix!=null) getChildren().add(prefix);
            int shown=Math.min(tags.size(),visibleTagLimit);
            for (int i=0;i<shown;i++) {
                int index=i;
                String tag=tags.get(i);
                var text=Objects.requireNonNull(tagFactory.apply(tag));
                var chip=new HBox(4,text);
                chip.setAlignment(Pos.CENTER_LEFT);
                chip.getStyleClass().add("plus-input-tag-chip");
                var palette=getPaletteForTag(tag);
                if (palette!=null) {
                    chip.getStyleClass().add("plus-input-tag-colored");
                    chip.setStyle("-plus-tag-bg: "+PlusTagPalette.css(palette.background())
                        +"; -plus-tag-fg: "+PlusTagPalette.css(palette.foreground())
                        +"; -plus-tag-border: "+PlusTagPalette.css(palette.border())+";");
                }
                if (!readOnly) {
                    var remove=new Button("×");
                    remove.setAccessibleText("移除标签 "+tag);
                    remove.getStyleClass().add("plus-tag-remove");
                    remove.setOnAction(e -> { tags.remove(index); editor.requestFocus(); });
                    chip.getChildren().add(remove);
                    if (draggable) installDrag(chip,index,tag);
                }
                getChildren().add(chip);
            }
            if (shown<tags.size()) {
                var extra=new Label("+"+(tags.size()-shown)); extra.getStyleClass().add("plus-input-tag-chip");
                if (collapsedTooltip) extra.setTooltip(new Tooltip(String.join("、",tags.subList(shown,tags.size()))));
                extra.setAccessibleText("另有 "+(tags.size()-shown)+" 个标签"); getChildren().add(extra);
            }
            getChildren().add(editor);
            if (suffix!=null) getChildren().add(suffix);
            if (clearable && !readOnly && !tags.isEmpty()) getChildren().add(clear);
            updateLimit();
            if (refocus && editor.isEditable()) editor.requestFocus();
        } finally { rebuilding=false; }
    }
    private void installDrag(HBox chip,int index,String tag) {
        chip.setUserData(index);
        chip.setOnDragDetected(e -> {
            var board=chip.startDragAndDrop(TransferMode.MOVE);
            var data=new ClipboardContent(); data.putString(tag); board.setContent(data); e.consume();
        });
        chip.setOnDragOver(e -> {
            if (e.getGestureSource() instanceof HBox source && source!=chip && source.getParent()==this)
                e.acceptTransferModes(TransferMode.MOVE);
            e.consume();
        });
        chip.setOnDragDropped(e -> {
            boolean changed=e.getGestureSource() instanceof HBox source && source.getParent()==this &&
                source.getUserData() instanceof Integer from && moveTag(from,index);
            e.setDropCompleted(changed); e.consume();
        });
    }
}
