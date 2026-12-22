/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.function.Function;
import java.util.regex.Pattern;
import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.skin.TextAreaSkin;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.util.Duration;

/** 原生多行提及。候选跟随编辑光标，选择只替换光标所在的提及。 */
public final class MentionArea extends VBox {
    /** 异步提供者收到触发符、关键字及原文中的替换区间。 */
    public record Query(char prefix, String text, int start, int end) {}

    private static final String PART = "[\\p{L}\\p{M}\\p{N}_-]";
    private final TextArea editor = new TextArea();
    private final Popup popup = new Popup();
    private final ListView<String> list = new ListView<>();
    private final PauseTransition debounce = new PauseTransition(Duration.millis(180));
    private final ReadOnlyBooleanWrapper loading = new ReadOnlyBooleanWrapper(this, "loading");
    private final ReadOnlyObjectWrapper<Throwable> error = new ReadOnlyObjectWrapper<>(this, "suggestionError");
    private final AnimationTimer anchor = new AnimationTimer() {
        @Override public void handle(long now) { reposition(); }
    };
    private List<String> items = List.of();
    private Set<Character> prefixes = Set.of('@');
    private Pattern token = pattern(prefixes);
    private Function<Query, ? extends CompletionStage<List<String>>> provider;
    private Query current;
    private long generation;
    private boolean applying;
    private boolean queued;

    public MentionArea() {
        editor.setPrefRowCount(4);
        editor.setWrapText(true);
        editor.setAccessibleText("多行提及");
        getChildren().add(editor);
        PulsStyles.install(list, PulsStyles.Area.CHOICES);
        list.setFixedCellSize(32);
        list.setPrefWidth(230);
        list.setFocusTraversable(false);
        list.setAccessibleText("提及建议");
        list.getStyleClass().add("puls-suggestion-list");
        popup.setAutoHide(true);
        popup.setConsumeAutoHidingEvents(false);
        popup.setAutoFix(true);
        popup.getContent().add(list);
        popup.setOnHidden(event -> anchor.stop());
        popup.setOnAutoHide(event -> closeSuggestions());
        debounce.setOnFinished(event -> loadAsync());
        editor.textProperty().addListener(_ -> schedule());
        editor.caretPositionProperty().addListener(_ -> schedule());
        editor.editableProperty().addListener(_ -> revision());
        editor.disabledProperty().addListener(_ -> revision());
        editor.focusedProperty().addListener((_, previous, focused) -> {
            if (focused) schedule();
            else Platform.runLater(() -> {
                if (!editor.isFocused() && !list.isFocused() && !popup.isFocused()) closeSuggestions();
            });
        });
        sceneProperty().addListener((_, previous, scene) -> {
            if (scene == null) closeSuggestions();
        });
        editor.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.ESCAPE && (popup.isShowing() || isLoading())) {
                closeSuggestions();
                event.consume();
                return;
            }
            if (!popup.isShowing()) return;
            switch (event.getCode()) {
                case DOWN -> {
                    list.getSelectionModel().selectNext();
                    list.scrollTo(list.getSelectionModel().getSelectedIndex());
                    event.consume();
                }
                case UP -> {
                    list.getSelectionModel().selectPrevious();
                    list.scrollTo(list.getSelectionModel().getSelectedIndex());
                    event.consume();
                }
                case ENTER -> {
                    if (choose()) event.consume();
                }
                default -> { }
            }
        });
        list.setOnMouseClicked(event -> {
            var node = event.getPickResult().getIntersectedNode();
            while (node != null && !(node instanceof ListCell<?>)) node = node.getParent();
            if (node instanceof ListCell<?> cell && !cell.isEmpty()) {
                list.getSelectionModel().select(cell.getIndex());
                choose();
            }
        });
    }

    public TextArea getEditor() { return editor; }

    /** 切换到本地前缀匹配。尚未返回的异步请求不能覆盖此设置。 */
    public void setSuggestions(Collection<String> values) {
        items = List.copyOf(values);
        provider = null;
        revision();
    }

    /** 异步提供者在 FX 线程启动；宿主负责 I/O 调度，旧查询结果会被丢弃。 */
    public void setAsyncSuggestionProvider(Function<Query, ? extends CompletionStage<List<String>>> value) {
        provider = Objects.requireNonNull(value);
        revision();
    }

    public Set<Character> getTriggers() { return prefixes; }

    public void setTriggers(char... values) {
        var valid = new LinkedHashSet<Character>();
        for (char prefix : values) {
            if (Character.isWhitespace(prefix) || Character.isLetterOrDigit(prefix) || Character.isSurrogate(prefix)
                || part(prefix)) throw new IllegalArgumentException("触发字符必须是非词标点");
            valid.add(prefix);
        }
        prefixes = Set.copyOf(valid);
        token = pattern(prefixes);
        revision();
    }

    public Duration getDebounce() { return debounce.getDuration(); }

    public void setDebounce(Duration value) {
        Objects.requireNonNull(value);
        if (value.isIndefinite() || value.isUnknown() || value.lessThan(Duration.ZERO))
            throw new IllegalArgumentException("防抖时长须为有限非负值");
        debounce.setDuration(value);
    }

    public boolean isLoading() { return loading.get(); }
    public ReadOnlyBooleanProperty loadingProperty() { return loading.getReadOnlyProperty(); }
    public ReadOnlyObjectProperty<Throwable> suggestionErrorProperty() { return error.getReadOnlyProperty(); }
    public boolean isSuggestionsShowing() { return popup.isShowing(); }

    public void closeSuggestions() {
        generation++;
        debounce.stop();
        loading.set(false);
        error.set(null);
        current = null;
        popup.hide();
    }

    private void revision() {
        closeSuggestions();
        if (available()) schedule();
    }

    private void schedule() {
        if (applying || queued) return;
        // 立即淘汰旧查询，而不是在防抖后才淘汰，防止后台覆盖新光标。
        Query query = query();
        if (current != null && !current.equals(query)) closeSuggestions();
        queued = true;
        Platform.runLater(() -> {
            queued = false;
            refresh();
        });
    }

    private boolean available() {
        return editor.isFocused() && editor.isEditable() && !editor.isDisabled()
            && editor.getLength() > 0 && editor.getScene() != null
            && editor.getScene().getWindow() != null && editor.getScene().getWindow().isShowing();
    }

    private Query query() {
        String value = Objects.requireNonNullElse(editor.getText(), "");
        int caret = Math.min(value.length(), editor.getCaretPosition());
        var match = token.matcher(value.substring(0, caret));
        if (!match.find()) return null;
        int start = match.start();
        if (start > 0 && prefixes.contains(value.charAt(start - 1))) return null;
        int end = caret;
        while (end < value.length() && part(value.codePointAt(end)))
            end += Character.charCount(value.codePointAt(end));
        return new Query(match.group(1).charAt(0), match.group(2), start, end);
    }

    private static boolean part(int cp) {
        int kind = Character.getType(cp);
        return cp == '_' || cp == '-' || Character.isLetterOrDigit(cp)
            || kind == Character.NON_SPACING_MARK || kind == Character.COMBINING_SPACING_MARK
            || kind == Character.ENCLOSING_MARK;
    }

    private static Pattern pattern(Set<Character> prefixes) {
        if (prefixes.isEmpty()) return Pattern.compile("(?!)");
        String alternatives = prefixes.stream().map(c -> Pattern.quote(c.toString()))
            .collect(java.util.stream.Collectors.joining("|"));
        return Pattern.compile("(?<!" + PART + ")(" + alternatives + ")(" + PART + "*)$");
    }

    private void refresh() {
        Query active = available() ? query() : null;
        if (active == null) {
            closeSuggestions();
            return;
        }
        if (active.equals(current)) return;
        closeSuggestions();
        current = active;
        if (provider != null) {
            loading.set(true);
            debounce.playFromStart();
        } else {
            String filter = active.text().toLowerCase(Locale.ROOT);
            render(items.stream().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(filter)).toList());
        }
    }

    private void loadAsync() {
        long revision = generation;
        Query active = current;
        if (provider == null || active == null) return;
        try {
            Objects.requireNonNull(provider.apply(active), "异步提供者未返回任务")
                .whenComplete((values, problem) -> Platform.runLater(() -> complete(revision, active, values, problem)));
        } catch (RuntimeException failure) {
            complete(revision, active, null, failure);
        }
    }

    private void complete(long revision, Query active, List<String> values, Throwable failure) {
        if (revision != generation || !available() || !active.equals(query())) return;
        loading.set(false);
        if (failure != null || values == null) {
            error.set(failure == null ? new IllegalStateException("异步提供者未返回列表") : failure);
            return;
        }
        render(values);
    }

    private void render(List<String> values) {
        list.getItems().setAll(values.stream().filter(Objects::nonNull).distinct().limit(12).toList());
        if (list.getItems().isEmpty()) return;
        list.setPrefHeight(Math.min(list.getItems().size(), 6) * 32 + 2);
        list.getSelectionModel().selectFirst();
        Point2D point = caretAnchor();
        if (point == null) return;
        if (!popup.isShowing()) {
            PulsPopupTheme.follow(popup, editor.getScene());
            popup.show(editor, point.getX(), point.getY());
            anchor.start();
        }
    }

    private Point2D caretAnchor() {
        if (editor.getSkin() instanceof TextAreaSkin skin) {
            Bounds cursor = skin.getCaretBounds();
            if (cursor == null || cursor.isEmpty()) return null;
            if (!editor.getBoundsInLocal().intersects(cursor)) return null;
            return editor.localToScreen(cursor.getMinX(), cursor.getMaxY() + 3);
        }
        // 第三方替换的皮肤未提供光标几何时，安全回退到编辑器下方。
        Bounds box = editor.localToScreen(editor.getBoundsInLocal());
        return box == null ? null : new Point2D(box.getMinX(), box.getMaxY());
    }

    private void reposition() {
        if (!popup.isShowing()) return;
        var point = caretAnchor();
        if (point == null) closeSuggestions();
        else {
            if (Math.abs(popup.getAnchorX() - point.getX()) > .5) popup.setAnchorX(point.getX());
            if (Math.abs(popup.getAnchorY() - point.getY()) > .5) popup.setAnchorY(point.getY());
        }
    }

    private boolean choose() {
        Query active = query();
        String selected = list.getSelectionModel().getSelectedItem();
        if (selected == null || !editor.isEditable() || editor.isDisabled()
            || active == null || !active.equals(current)) return false;
        String value = active.prefix() + selected + (active.end() == editor.getLength() ? " " : "");
        applying = true;
        try {
            editor.replaceText(active.start(), active.end(), value);
            editor.positionCaret(active.start() + value.length());
        } finally {
            applying = false;
        }
        closeSuggestions();
        editor.requestFocus();
        return true;
    }
}
