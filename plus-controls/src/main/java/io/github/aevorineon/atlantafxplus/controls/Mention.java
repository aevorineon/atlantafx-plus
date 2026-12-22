package io.github.aevorineon.atlantafxplus.controls;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

/** 建议仅替换正在编辑的提及标记，保留相邻标点和其他文字。 */
public final class Mention extends Autocomplete {
    private final ObjectProperty<Set<Character>> triggers = new SimpleObjectProperty<>(this, "triggers", Set.of('@'));
    private final BooleanProperty whole = new SimpleBooleanProperty(this, "whole");
    private final Set<String> accepted = new LinkedHashSet<>();
    private Predicate<String> wholeToken = accepted::contains;
    private record Token(int start, int end, char prefix) {}

    public Mention() {
        getStyleClass().add("plus-mention");
        getEditor().setAccessibleText("提及用户");
        getEditor().setPromptText("输入 @ 提及");
        triggers.addListener(o -> { accepted.clear(); closeSuggestions(); });
        getEditor().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.BACK_SPACE && !event.isControlDown() && !event.isAltDown()
                && !event.isMetaDown() && removeWhole()) event.consume();
        });
    }
    public final ObjectProperty<Set<Character>> triggersProperty() { return triggers; }
    public final Set<Character> getTriggers() { return triggers.get()==null?Set.of():Set.copyOf(triggers.get()); }
    public final void setTriggers(char... values) {
        var set=new LinkedHashSet<Character>();
        for(char c:values) {
            if(Character.isWhitespace(c) || Character.isLetterOrDigit(c) || Character.isSurrogate(c)
                || c=='_' || c=='-') throw new IllegalArgumentException("Use non-token punctuation as mentions");
            set.add(c);
        }
        triggers.set(Set.copyOf(set));
    }
    /** 默认退格按字符删除。开启后，退格可删除完整且已确认的提及。 */
    public final BooleanProperty wholeProperty() { return whole; }
    public final boolean isWhole() { return whole.get(); }
    public final void setWhole(boolean value) { whole.set(value); }

    /** 检查含触发符号的完整词；传入 null 恢复已选建议判定。 */
    public void setWholeTokenValidator(Predicate<String> validator) {
        wholeToken = validator == null ? accepted::contains : validator;
    }

    private boolean removeWhole() {
        var editor = getEditor();
        int caret = editor.getCaretPosition();
        if (!isWhole() || caret == 0 || editor.isDisabled() || !editor.isEditable() || !editor.getSelectedText().isEmpty()) return false;
        String text = editor.getText();
        int end = text.charAt(caret - 1) == ' ' ? caret - 1 : caret;
        var token = token(text, end);
        if (token == null || token.end != end || token.start + 1 == end) return false;
        if (!wholeToken.test(text.substring(token.start, end))) return false;
        editor.deleteText(token.start, caret);
        closeSuggestions();
        return true;
    }

    private static boolean part(int codePoint) {
        return Character.isLetterOrDigit(codePoint) || codePoint=='_' || codePoint=='-'
            || Character.getType(codePoint)==Character.NON_SPACING_MARK;
    }
    private Token token(String text,int caret) {
        int from=caret;
        while(from>0) {
            int cp=text.codePointBefore(from);
            if(!part(cp))break;
            from-=Character.charCount(cp);
        }
        if(from==0 || !getTriggers().contains(text.charAt(from-1))) return null;
        int trigger=from-1;
        if(trigger>0 && (part(text.codePointBefore(trigger)) || getTriggers().contains(text.charAt(trigger-1)))) return null;
        int end=caret;
        while(end<text.length()) {
            int cp=text.codePointAt(end);
            if(!part(cp))break;
            end+=Character.charCount(cp);
        }
        return new Token(trigger,end,text.charAt(trigger));
    }
    @Override protected String query(String text,int caret) {
        var token=token(text,caret);
        return token==null?null:text.substring(token.start+1,caret);
    }
    @Override protected void applyChoice(String option) {
        Objects.requireNonNull(option);
        var editor=getEditor();
        String text=editor.getText();
        var token=token(text,editor.getCaretPosition());
        if(token==null)return;
        if (accepted.size() >= 1024) accepted.remove(accepted.iterator().next());
        accepted.add(token.prefix + option);
        String output=token.prefix+option+(token.end==text.length()?" ":"");
        editor.replaceText(token.start,token.end,output);
        editor.positionCaret(token.start+output.length());
    }
}
