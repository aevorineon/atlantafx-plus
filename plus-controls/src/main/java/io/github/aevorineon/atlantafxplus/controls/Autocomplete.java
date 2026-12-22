package io.github.aevorineon.atlantafxplus.controls;

import java.util.*;
import java.util.function.Function;
import java.util.concurrent.CompletionStage;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.geometry.Bounds;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.event.EventType;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;

/** 包含独立建议列表的文本输入框，支持键盘选择。 */
public class Autocomplete extends HBox {
    public static final EventType<SuggestionEvent> SUGGESTION_SELECTED =
        new EventType<>(Event.ANY, "PLUS_SUGGESTION_SELECTED");
    public static final class SuggestionEvent extends Event {
        private final String suggestion;
        private SuggestionEvent(String value) { super(SUGGESTION_SELECTED); suggestion = value; }
        public String getSuggestion() { return suggestion; }
    }
    private final ObjectProperty<EventHandler<SuggestionEvent>> onSuggestionSelected =
        new SimpleObjectProperty<>(this, "onSuggestionSelected");
    private final BooleanProperty suggestOnEmpty = new SimpleBooleanProperty(this, "suggestOnEmpty");
    private final TextField editor = new TextField();
    private final ListView<String> results = new ListView<>();
    private final Popup popup = new Popup();
    private final VBox popupBody=new VBox();
    private Node popupHeader,popupFooter;
    private final ReadOnlyStringWrapper selected = new ReadOnlyStringWrapper(this, "selectedSuggestion");
    private Function<String, List<String>> provider = query -> List.of();
    private Function<String,Node> suggestionFactory;
    private boolean queued;
    private boolean queuedRefresh;
    private Function<String, ? extends CompletionStage<List<String>>> asyncProvider;
    private final PauseTransition debounce = new PauseTransition(Duration.millis(260));
    private final ReadOnlyBooleanWrapper loading = new ReadOnlyBooleanWrapper(this,"loading");
    private final ReadOnlyObjectWrapper<Throwable> suggestionError = new ReadOnlyObjectWrapper<>(this,"suggestionError");
    private long generation;
    private String pendingQuery;
    private boolean modifying;
    private int maxSuggestions = 12;

    public Autocomplete() {
        getStyleClass().add("plus-autocomplete");
        setAccessibleRole(AccessibleRole.PARENT);
        onSuggestionSelected.addListener((o,a,b)->setEventHandler(SUGGESTION_SELECTED,b));
        suggestOnEmpty.addListener(o -> schedule());
        editor.setAccessibleText("搜索建议");
        getChildren().add(editor);
        HBox.setHgrow(editor, Priority.ALWAYS);
        results.getStyleClass().add("plus-suggestion-list");
        var stylesheet=Autocomplete.class.getResource("choices.css");
        if(stylesheet!=null)results.getStylesheets().add(stylesheet.toExternalForm());
        results.setFixedCellSize(32);
        results.setCellFactory(view->new ListCell<>() {
            @Override protected void updateItem(String value, boolean empty) {
                super.updateItem(value,empty);
                Node graphic=empty||value==null||suggestionFactory==null?null:suggestionFactory.apply(value);
                setGraphic(graphic);
                setText(empty||graphic!=null?null:value);
                setAccessibleText(empty?null:value);
            }
        });
        results.setFocusTraversable(false);
        results.setAccessibleText("可用建议");
        popup.setAutoFix(true);
        popup.setAutoHide(true);
        popup.setHideOnEscape(true);
        popup.setOnAutoHide(e -> invalidate());
        debounce.setOnFinished(e -> startAsync());
        popupBody.getChildren().add(results);
        popup.getContent().add(popupBody);
        results.setOnMouseClicked(event -> {
            var node = event.getPickResult().getIntersectedNode();
            while (node != null && !(node instanceof ListCell<?>)) node = node.getParent();
            if (node instanceof ListCell<?> cell && !cell.isEmpty()) choose();
        });
        editor.textProperty().addListener((obs, before, after) -> {
            if (!modifying) selected.set(null);
            schedule();
        });
        editor.caretPositionProperty().addListener(obs -> schedule());
        editor.editableProperty().addListener(obs -> updateEditorAvailability());
        editor.disabledProperty().addListener(obs -> updateEditorAvailability());
        editor.focusedProperty().addListener((o, before, after) -> {
            if (after) schedule();
            else Platform.runLater(() -> {
                if (!editor.isFocused() && !results.isFocused()) closeSuggestions();
            });
        });
        sceneProperty().addListener((obs, before, after) -> { if (after == null) closeSuggestions(); });
        editor.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && (popup.isShowing() || isLoading())) {
                closeSuggestions();
                event.consume();
            } else if (event.getCode() == KeyCode.DOWN || event.getCode() == KeyCode.UP && popup.isShowing()) {
                if (!popup.isShowing() && (asyncProvider==null || !isLoading())) refresh();
                if (popup.isShowing()) {
                    if (event.getCode() == KeyCode.DOWN) {
                        if (results.getSelectionModel().getSelectedIndex() < 0) results.getSelectionModel().selectFirst();
                        else results.getSelectionModel().selectNext();
                    } else results.getSelectionModel().selectPrevious();
                    results.scrollTo(results.getSelectionModel().getSelectedIndex());
                    event.consume();
                }
            } else if (event.getCode() == KeyCode.ENTER && popup.isShowing() && results.getSelectionModel().getSelectedItem() != null) {
                choose();
                event.consume();
            }
        });
    }
    public final ObjectProperty<EventHandler<SuggestionEvent>> onSuggestionSelectedProperty() { return onSuggestionSelected; }
    public final EventHandler<SuggestionEvent> getOnSuggestionSelected() { return onSuggestionSelected.get(); }
    public final void setOnSuggestionSelected(EventHandler<SuggestionEvent> value) { onSuggestionSelected.set(value); }
    public final BooleanProperty suggestOnEmptyProperty() { return suggestOnEmpty; }
    public final boolean isSuggestOnEmpty() { return suggestOnEmpty.get(); }
    public final void setSuggestOnEmpty(boolean value) { suggestOnEmpty.set(value); }
    public final int getMaxSuggestions() { return maxSuggestions; }
    public boolean isSuggestionsShowing() { return popup.isShowing(); }
    public TextField getEditor() { return editor; }
    public StringProperty textProperty() { return editor.textProperty(); }
    public String getText() { return editor.getText(); }
    public void setText(String text) { editor.setText(text); }
    public ReadOnlyStringProperty selectedSuggestionProperty() { return selected.getReadOnlyProperty(); }
    public String getSelectedSuggestion() { return selected.get(); }
    /** 为每个可见建议返回一个新节点；传入 null 恢复默认文本。 */
    public void setSuggestionNodeFactory(Function<String,Node> factory) {
        suggestionFactory=factory;
        results.refresh();
    }
    /** 设置实际建议气泡的可选页首、页尾。 */
    public void setPopupHeader(Node header) { setPopupContent(header,popupFooter); }
    public void setPopupFooter(Node footer) { setPopupContent(popupHeader,footer); }
    private void setPopupContent(Node header,Node footer) {
        if (header!=null && header==footer) throw new IllegalArgumentException("页首和页尾需要独立节点");
        for (Node child:new Node[]{header,footer}) if (child!=null
                && (child==popupBody || child==results || child==this
                    || child.getParent()!=null && child.getParent()!=popupBody))
            throw new IllegalArgumentException("建议区节点不可重用或已在其他容器中");
        popupHeader=header; popupFooter=footer;
        popupBody.getChildren().setAll(results);
        if (header!=null) popupBody.getChildren().addFirst(header);
        if (footer!=null) popupBody.getChildren().addLast(footer);
    }
    public void setSuggestionProvider(Function<String, List<String>> provider) {
        this.provider = Objects.requireNonNull(provider);
        asyncProvider=null;
        closeSuggestions();
        schedule();
    }
    /**
     * 防抖后从 JavaFX 线程调用非阻塞加载器。已被替代的
     * 请求会被忽略，即使结果在另一个线程完成。
     */
    public void setAsyncSuggestionProvider(Function<String, ? extends CompletionStage<List<String>>> provider) {
        closeSuggestions();
        asyncProvider=Objects.requireNonNull(provider);
        schedule();
    }
    public Duration getDebounce() { return debounce.getDuration(); }
    public void setDebounce(Duration duration) {
        Objects.requireNonNull(duration);
        if (duration.isUnknown() || duration.isIndefinite() || duration.lessThan(Duration.ZERO))
            throw new IllegalArgumentException("Use a finite non-negative debounce");
        debounce.setDuration(duration);
    }
    public boolean isLoading() { return loading.get(); }
    public ReadOnlyBooleanProperty loadingProperty() { return loading.getReadOnlyProperty(); }
    public ReadOnlyObjectProperty<Throwable> suggestionErrorProperty() { return suggestionError.getReadOnlyProperty(); }
    public void closeSuggestions() { invalidate(); popup.hide(); }
    public void setMaxSuggestions(int max) {
        if (max < 1) throw new IllegalArgumentException("maxSuggestions must be positive");
        maxSuggestions = max;
        schedule();
    }
    public void setSuggestions(Collection<String> options) {
        var copy = List.copyOf(options);
        setSuggestionProvider(query -> copy.stream().filter(option ->
            option.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).limit(maxSuggestions).toList());
    }
    protected String query(String text, int caret) {
        return text.isBlank() && !isSuggestOnEmpty() ? null : text.strip();
    }
    protected void applyChoice(String option) {
        editor.setText(option);
        editor.positionCaret(editor.getLength());
    }
    private void invalidate() {
        generation++;
        queuedRefresh=false;
        pendingQuery=null;
        debounce.stop();
        loading.set(false);
        suggestionError.set(null);
    }
    private boolean canEdit() { return editor.isEditable() && !editor.isDisabled(); }

    private void updateEditorAvailability() {
        if (canEdit()) schedule();
        else closeSuggestions();
    }

    private void schedule() {
        if (modifying || !canEdit() || !editor.isFocused()) return;
        if (asyncProvider!=null) {
            // 立即作废旧请求；后台任务可能在下一次脉冲前完成。
            String next=query(getText(),editor.getCaretPosition());
            if (isLoading() && Objects.equals(next,pendingQuery)) return;
            invalidate();
            popup.hide();
            queuedRefresh=true;
            // 等待光标完成文本编辑后的更新，再生成查询。
            if (!queued) {
                queued=true;
                Platform.runLater(() -> { queued=false; if (queuedRefresh && editor.isFocused()) refresh(); });
            }
            return;
        }
        queuedRefresh=true;
        if (queued) return;
        queued=true;
        Platform.runLater(() -> { queued=false; if (queuedRefresh && !modifying && editor.isFocused()) refresh(); });
    }
    private void refresh() {
        var query=query(getText(),editor.getCaretPosition());
        if (!canEdit() || query==null || editor.getScene()==null || editor.getScene().getWindow()==null ||
                !editor.getScene().getWindow().isShowing()) { closeSuggestions(); return; }
        if (asyncProvider!=null) {
            if (isLoading() && Objects.equals(query,pendingQuery)) return;
            invalidate();
            pendingQuery=query;
            loading.set(true);
            debounce.playFromStart();
            return;
        }
        try {
            suggestionError.set(null);
            render(Objects.requireNonNull(provider.apply(query), "Suggestion provider returned null"));
        } catch(RuntimeException failure) {
            popup.hide();
            suggestionError.set(failure);
        }
    }
    private void startAsync() {
        var loader=asyncProvider;
        var query=pendingQuery;
        long token=generation;
        if (loader==null || query==null) return;
        try {
            Objects.requireNonNull(loader.apply(query),"Suggestion loader returned null")
                .whenComplete((items,error) -> Platform.runLater(() -> finishAsync(token,query,items,error)));
        } catch(RuntimeException error) { finishAsync(token,query,null,error); }
    }
    private void finishAsync(long token,String query,List<String> items,Throwable error) {
        if (generation!=token) return;
        loading.set(false);
        pendingQuery=null;
        if (!canEdit() || !editor.isFocused() || !Objects.equals(query,query(getText(),editor.getCaretPosition()))) return;
        if (error!=null || items==null) {
            suggestionError.set(error!=null?error:new IllegalStateException("Suggestion loader returned null items"));
            popup.hide();
        } else render(items);
    }
    private void render(List<String> suggestions) {
        results.getItems().setAll(suggestions.stream().filter(Objects::nonNull).distinct().limit(maxSuggestions).toList());
        results.getSelectionModel().clearSelection();
        if (results.getItems().isEmpty()) { popup.hide(); return; }
        Bounds bounds = editor.localToScreen(editor.getBoundsInLocal());
        if (bounds == null) return;
        results.setPrefWidth(Math.max(180, bounds.getWidth()));
        results.setPrefHeight(Math.min(7, results.getItems().size()) * 32 + 2);
        if (!popup.isShowing()) {
            PlusPopupTheme.follow(popup, editor.getScene());
            popup.show(editor, bounds.getMinX(), bounds.getMaxY() + 4);
        }
    }
    private void choose() {
        if (!canEdit()) { closeSuggestions(); return; }
        var choice = results.getSelectionModel().getSelectedItem();
        if (choice == null) return;
        modifying = true;
        try {
            applyChoice(choice);
            selected.set(choice);
            closeSuggestions();
        } finally { modifying = false; }
        fireEvent(new SuggestionEvent(choice));
    }
}
