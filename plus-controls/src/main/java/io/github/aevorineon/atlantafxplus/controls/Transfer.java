/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.controls;

import java.util.*;
import java.util.function.*;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.BooleanProperty;
import javafx.css.PseudoClass;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.SVGPath;
import javafx.scene.layout.*;

/** 两侧独立勾选的穿梭框。过滤只影响可见行，业务键管理已选数据和已勾选项。 */
public final class Transfer<T> extends HBox {
    public enum TargetOrder { ORIGINAL, PUSH, UNSHIFT }
    public enum Direction { TO_AVAILABLE, TO_CHOSEN }
    public enum Side { AVAILABLE, CHOSEN }

    /** 将业务对象的标识、标题及禁用规则作为一组配置。 */
    public record ItemMapping<T,K>(Function<? super T,? extends K> key,
            Function<? super T,String> label, Predicate<? super T> disabled) {
        public ItemMapping {
            Objects.requireNonNull(key);Objects.requireNonNull(label);Objects.requireNonNull(disabled);
        }
    }
    public record Movement<T>(Direction direction,List<T> chosen,List<T> moved) {
        public Movement { chosen=List.copyOf(chosen); moved=List.copyOf(moved); }
    }
    public record CheckChange(List<Object> checkedKeys,List<Object> changedKeys) {
        public CheckChange { checkedKeys=List.copyOf(checkedKeys);changedKeys=List.copyOf(changedKeys); }
    }
    private final ObservableList<T> items=FXCollections.observableArrayList();
    private final ObservableList<T> chosen=FXCollections.observableArrayList();
    private final ObservableList<T> readonly=FXCollections.unmodifiableObservableList(chosen);
    private final LinkedHashMap<Object,T> data=new LinkedHashMap<>();
    private final Panel available=new Panel(true,"待选");
    private final Panel target=new Panel(false,"已选");
    private final Button add=new Button("›"),remove=new Button("‹");
    private final HBox arrows=new HBox(8,remove,add);
    private final VBox narrowPanels=new VBox(9);
    private static final PseudoClass FILTER_ERROR=PseudoClass.getPseudoClass("filter-error");
    private final BooleanProperty filterable=new SimpleBooleanProperty(this,"filterable",true);
    private Function<T,String> label=String::valueOf;
    private Function<T,Object> identifier=Function.identity()::apply;
    private Function<T,Node> rowFactory;
    private Predicate<T> disabled=item->false;
    private BiPredicate<String,T> matcher=(query,item)->Objects.toString(label.apply(item),"")
        .toLowerCase(Locale.ROOT).contains(query);
    private BiFunction<Integer,Integer,String> summary=(count,total)->count+"/"+total;
    private Consumer<Movement<T>> onMove;
    private Consumer<List<T>> onValidate;
    private final BooleanProperty validateOnMove=new SimpleBooleanProperty(this,"validateOnMove",true);
    private Consumer<CheckChange> onAvailableCheckChange,onChosenCheckChange;
    private TargetOrder targetOrder=TargetOrder.PUSH;
    private boolean rawFilter;
    private boolean stacked;
    private boolean customButtonTexts;
    private boolean updating;
    private boolean reindexing;

    public Transfer() {
        super(8);
        setAlignment(Pos.CENTER);
        getStyleClass().add("plus-transfer");
        arrows.setAlignment(Pos.CENTER);
        arrows.getStyleClass().add("plus-transfer-actions");
        HBox.setHgrow(narrowPanels,Priority.ALWAYS);
        narrowPanels.setMinWidth(0);
        narrowPanels.setFillWidth(true);
        add.setGraphic(icon("M5,2 L11,8 L5,14","plus-transfer-arrow"));
        remove.setGraphic(icon("M11,2 L5,8 L11,14","plus-transfer-arrow"));
        updateButtonPresentation(false);
        add.setId("plus-transfer-to-chosen");
        remove.setId("plus-transfer-to-available");
        add.setAccessibleText("移入已选");
        remove.setAccessibleText("移回可选");
        add.setOnAction(e->moveToChosen(checkedItems(available)));
        remove.setOnAction(e->moveToAvailable(checkedItems(target)));
        for(Panel panel:List.of(available,target)) {
            HBox.setHgrow(panel.box,Priority.ALWAYS);
            panel.search.visibleProperty().bind(filterable);
            panel.search.managedProperty().bind(filterable);
            panel.filter.textProperty().addListener(o->refresh());
            panel.list.getSelectionModel().getSelectedItems().addListener((ListChangeListener<T>) change->pullSelection(panel));
            panel.list.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED,event->{
                if(event.getCode()==KeyCode.ENTER) {
                    (panel.left?add:remove).fire(); event.consume();
                } else if(event.getCode()==KeyCode.SPACE) {
                    int index=panel.list.getFocusModel().getFocusedIndex();
                    if(index>=0&&index<panel.list.getItems().size()) toggle(panel,panel.list.getItems().get(index));
                    event.consume();
                } else if(event.getCode()==KeyCode.UP||event.getCode()==KeyCode.DOWN||event.getCode()==KeyCode.HOME||event.getCode()==KeyCode.END) {
                    int size=panel.list.getItems().size();
                    if(size==0)return;
                    int index=panel.list.getFocusModel().getFocusedIndex();
                    index=switch(event.getCode()) {
                        case UP->Math.max(0,index-1);case DOWN->Math.min(size-1,index+1);
                        case HOME->0;case END->size-1;default->index;
                    };
                    panel.list.getFocusModel().focus(index);
                    panel.list.scrollTo(index);
                    event.consume();
                }
            });
        }
        getChildren().addAll(available.box,arrows,target.box);
        widthProperty().addListener((obs,old,width)->resizePanels(width.doubleValue()));
        filterable.addListener(o->refresh());
        items.addListener((ListChangeListener<T>) c->reindex());
        chosen.addListener((ListChangeListener<T>) c->{ if(!reindexing) refresh(); });
        refresh();
    }

    private static SVGPath icon(String path,String style) {
        var icon=new SVGPath();
        icon.setContent(path);icon.getStyleClass().add(style);icon.setMouseTransparent(true);
        return icon;
    }
    private void resizePanels(double width) {
        boolean shouldStack=width>0&&width<365;
        if(stacked!=shouldStack) {
            var focus=getScene()==null?null:getScene().getFocusOwner();
            boolean restore=false;
            for(var node=focus;node!=null;node=node.getParent())if(node==this){restore=true;break;}
            stacked=shouldStack;
            getChildren().clear();
            narrowPanels.getChildren().clear();
            if(stacked){
                narrowPanels.getChildren().setAll(available.box,arrows,target.box);
                getChildren().add(narrowPanels);
            }else getChildren().setAll(available.box,arrows,target.box);
            if(restore)Platform.runLater(()->{if(focus.getScene()!=null&&!focus.isDisabled())focus.requestFocus();});
        }
        updateButtonPresentation(customButtonTexts&&(stacked||width<=0||width>=520));
    }
    private void updateButtonPresentation(boolean withText) {
        for(var button:List.of(add,remove))
            button.setContentDisplay(withText?ContentDisplay.LEFT:ContentDisplay.GRAPHIC_ONLY);
    }

    public ObservableList<T> getItems() { return items; }
    public ObservableList<T> getChosenItems() { return readonly; }
    public ListView<T> getAvailableList() { return available.list; }
    public ListView<T> getChosenList() { return target.list; }
    public MultipleSelectionModel<T> getAvailableSelectionModel() { return available.list.getSelectionModel(); }
    public MultipleSelectionModel<T> getChosenSelectionModel() { return target.list.getSelectionModel(); }
    public BooleanProperty filterableProperty() { return filterable; }
    public boolean isFilterable() { return filterable.get(); }
    public void setFilterable(boolean enabled) { filterable.set(enabled); }
    public void setTextFactory(Function<T,String> factory) { label=Objects.requireNonNull(factory); redraw(); }
    /** 旧接口保留去空白、小写的搜索词。 */
    public void setFilter(BiPredicate<String,T> filter) { matcher=Objects.requireNonNull(filter);rawFilter=false;refresh(); }
    /** 需要原样匹配时传入此回调（包括空查询）。 */
    public void setRawFilter(BiPredicate<String,T> filter) {matcher=Objects.requireNonNull(filter);rawFilter=true;refresh();}
    public TextField getAvailableFilter() {return available.filter;}
    public TextField getChosenFilter() {return target.filter;}
    public void setDisabledItems(Predicate<T> predicate) { disabled=Objects.requireNonNull(predicate); refresh(); redraw(); }
    public void setTitles(String left,String right) { available.title(left); target.title(right); refresh(); }
    public void setEmptyTexts(String left,String right) {
        available.setEmpty(new Label(Objects.requireNonNull(left)));
        target.setEmpty(new Label(Objects.requireNonNull(right)));
    }

    /** 自定义稳定键；为空时以对象相等性标识。重复键只使用数据中的第一条。 */
    public void setKeyFactory(Function<T,?> factory) {
        identifier=factory==null?Function.identity()::apply:factory::apply;
        available.checked.clear();target.checked.clear();
        reindex();
    }
    /** 一次更新键、标题、禁用映射，避免中间状态发送多个刷新事件。 */
    public <K> void setItemMapping(ItemMapping<T,K> mapping) {
        Objects.requireNonNull(mapping);
        var remaining=List.copyOf(chosen);
        var beforeLeft=checkedItems(available);
        var beforeRight=checkedItems(target);
        var next=new LinkedHashMap<Object,T>();
        for(T row:items)if(row!=null)next.putIfAbsent(
            Objects.requireNonNull(mapping.key().apply(row),"业务键不能为 null"),row);
        var selectedKeys=remaining.stream().map(row->Objects.requireNonNull(mapping.key().apply(row))).toList();
        var leftKeys=beforeLeft.stream().map(row->Objects.requireNonNull(mapping.key().apply(row))).toList();
        var rightKeys=beforeRight.stream().map(row->Objects.requireNonNull(mapping.key().apply(row))).toList();
        identifier=mapping.key()::apply;
        label=mapping.label()::apply;
        disabled=mapping.disabled()::test;
        data.clear();data.putAll(next);
        available.checked.clear();available.checked.addAll(leftKeys);
        target.checked.clear();target.checked.addAll(rightKeys);
        reindexing=true;
        try{setChosenKeys(selectedKeys);}finally{reindexing=false;}
        redraw();
    }

    private Panel side(Side side) {
        return Objects.requireNonNull(side)==Side.AVAILABLE?available:target;
    }
    /** 只清理指定侧的搜索词，不清理已经勾选的业务键。 */
    public void clearQuery(Side side) {side(side).filter.clear();}
    public String getQuery(Side side) {return side(side).filter.getText();}
    public ReadOnlyObjectProperty<RuntimeException> filterErrorProperty(Side side) {
        return side(side).problem.getReadOnlyProperty();
    }
    public double getItemHeight() {return available.list.getFixedCellSize();}

    public List<Object> getChosenKeys() { return chosen.stream().map(this::key).toList(); }
    public void setChosenKeys(Collection<?> keys) {
        var wanted=new LinkedHashSet<>(keys);
        var values=wanted.stream().map(data::get).filter(Objects::nonNull).toList();
        chosen.setAll(targetOrder==TargetOrder.ORIGINAL?sourceOrder(values):values);
    }
    public void setChosenItems(Collection<T> input) { setChosenKeys(input.stream().filter(Objects::nonNull).map(this::key).toList()); }
    public TargetOrder getTargetOrder() { return targetOrder; }
    public void setTargetOrder(TargetOrder order) {
        targetOrder=Objects.requireNonNull(order);
        if(order==TargetOrder.ORIGINAL) chosen.setAll(sourceOrder(chosen));
    }

    /** 方向按钮文本：先返回可选侧，再移入已选侧。 */
    public void setButtonTexts(String toAvailable,String toChosen) {
        String left=Objects.requireNonNull(toAvailable),right=Objects.requireNonNull(toChosen);
        customButtonTexts=!left.isBlank()||!right.isBlank();
        remove.setText(left.isBlank()?"‹":left);
        add.setText(right.isBlank()?"›":right);
        remove.setAccessibleText(left.isBlank()?"移回待选":left);
        add.setAccessibleText(right.isBlank()?"移到已选":right);
        remove.setTooltip(new Tooltip(remove.getAccessibleText()));
        add.setTooltip(new Tooltip(add.getAccessibleText()));
        resizePanels(getWidth());
    }
    public void setFilterPrompts(String left,String right) { available.filter.setPromptText(left); target.filter.setPromptText(right); }
    public void setRowFactory(Function<T,Node> factory) { rowFactory=factory; redraw(); }
    public void setCheckedSummary(BiFunction<Integer,Integer,String> formatter) {
        summary=Objects.requireNonNull(formatter); updateSelectionChrome();
    }
    public void setLeftFooter(Node footer) { available.setFooter(footer); }
    public void setRightFooter(Node footer) { target.setFooter(footer); }
    public void setLeftEmpty(Node node) { available.setEmpty(node); }
    public void setRightEmpty(Node node) { target.setEmpty(node); }
    public void setItemHeight(double size) {
        if(!Double.isFinite(size)||size<18||size>180) throw new IllegalArgumentException("行高范围是 18–180");
        available.list.setFixedCellSize(size);target.list.setFixedCellSize(size);
    }
    public void setOnMove(Consumer<Movement<T>> handler) { onMove=handler; }
    /** 移动成功后供宿主表单发起校验，传入不可变的新值。 */
    public void setOnValidate(Consumer<List<T>> handler) { onValidate=handler; }
    public BooleanProperty validateOnMoveProperty() { return validateOnMove; }
    public boolean isValidateOnMove() { return validateOnMove.get(); }
    public void setValidateOnMove(boolean value) { validateOnMove.set(value); }
    public void setOnAvailableCheckChange(Consumer<CheckChange> handler) { onAvailableCheckChange=handler; }
    public void setOnChosenCheckChange(Consumer<CheckChange> handler) { onChosenCheckChange=handler; }
    public List<Object> getAvailableCheckedKeys() { return List.copyOf(available.checked); }
    public List<Object> getChosenCheckedKeys() { return List.copyOf(target.checked); }
    public void setAvailableCheckedKeys(Collection<?> keys) { setChecks(available,keys); }
    public void setChosenCheckedKeys(Collection<?> keys) { setChecks(target,keys); }

    public void moveToChosen(Collection<T> values) {
        var reserved=new HashSet<>(getChosenKeys());
        var moved=new ArrayList<T>();
        for(T value:values) {
            T canonical=value==null?null:data.get(key(value));
            if(canonical!=null&&!disabled.test(canonical)&&reserved.add(key(canonical))) moved.add(canonical);
        }
        if(moved.isEmpty())return;
        var next=new ArrayList<T>(chosen);
        if(targetOrder==TargetOrder.UNSHIFT)next.addAll(0,moved);else next.addAll(moved);
        chosen.setAll(targetOrder==TargetOrder.ORIGINAL?sourceOrder(next):next);
        fireMove(Direction.TO_CHOSEN,moved);
    }
    public void moveToAvailable(Collection<T> values) {
        var requested=new HashSet<Object>();
        for(T value:values)if(value!=null)requested.add(key(value));
        var moved=chosen.stream().filter(item->requested.contains(key(item))&&!disabled.test(item)).toList();
        if(moved.isEmpty())return;
        var movedKeys=keys(moved);
        chosen.removeIf(item->movedKeys.contains(key(item)));
        fireMove(Direction.TO_AVAILABLE,moved);
    }

    private Object key(T item) { return Objects.requireNonNull(identifier.apply(item),"业务键不能为 null"); }
    private Set<Object> keys(Collection<T> values) {
        var keys=new HashSet<Object>();for(T value:values)keys.add(key(value));return keys;
    }
    private List<T> sourceOrder(Collection<T> selected) {
        var selectedKeys=keys(selected);return data.values().stream().filter(item->selectedKeys.contains(key(item))).toList();
    }
    private void fireMove(Direction direction,List<T> moved) {
        var event = new Movement<>(direction,List.copyOf(chosen),moved);
        if(onMove!=null)onMove.accept(event);
        if(onValidate!=null&&isValidateOnMove())onValidate.accept(event.chosen());
    }
    private void reindex() {
        var old=getChosenKeys();
        data.clear();
        for(T row:items) if(row!=null)data.putIfAbsent(key(row),row);
        reindexing=true;
        try { setChosenKeys(old); } finally { reindexing=false; }
        refresh();
    }
    private void setChecks(Panel panel,Collection<?> wanted) {
        var before=List.copyOf(panel.checked);
        panel.checked.clear();
        for(T item:panel.full) if(!disabled.test(item)&&wanted.contains(key(item)))panel.checked.add(key(item));
        syncSelection(panel); updateSelectionChrome(); fireChecks(panel,before);
    }
    private List<T> checkedItems(Panel panel) {
        return panel.full.stream().filter(item->panel.checked.contains(key(item))&&!disabled.test(item)).toList();
    }
    private void toggle(Panel panel,T item) {
        if(disabled.test(item))return;
        Object key=key(item);
        var before=List.copyOf(panel.checked);
        if(!panel.checked.remove(key))panel.checked.add(key);
        syncSelection(panel);updateSelectionChrome();fireChecks(panel,before);
    }
    private void pullSelection(Panel panel) {
        if(updating)return;
        var before=List.copyOf(panel.checked);
        panel.checked.removeAll(keys(panel.list.getItems()));
        for(T item:panel.list.getSelectionModel().getSelectedItems())if(item!=null&&!disabled.test(item))panel.checked.add(key(item));
        updateSelectionChrome();fireChecks(panel,before);
    }
    private void fireChecks(Panel panel,List<Object> before) {
        var handler=panel.left?onAvailableCheckChange:onChosenCheckChange;
        if(handler==null)return;
        var next=List.copyOf(panel.checked);
        var changed=new LinkedHashSet<>(before);
        for(Object key:next) { if(!changed.remove(key)) changed.add(key); }
        if(!changed.isEmpty())handler.accept(new CheckChange(next,List.copyOf(changed)));
    }
    private void syncSelection(Panel panel) {
        boolean before=updating;updating=true;
        try {
            var list=panel.list;
            var selection=list.getSelectionModel();
            int focus=list.getFocusModel().getFocusedIndex();
            selection.clearSelection();
            for(int i=0;i<list.getItems().size();i++) if(panel.checked.contains(key(list.getItems().get(i))))selection.select(i);
            if(focus>=0&&focus<list.getItems().size())list.getFocusModel().focus(focus);
        } finally { updating=before; }
    }
    private void refresh() {
        Set<Object> selectedKeys=keys(chosen);
        available.full=data.values().stream().filter(row->!selectedKeys.contains(key(row))).toList();
        target.full=List.copyOf(chosen);
        boolean before=updating;updating=true;
        try {
            for(Panel panel:List.of(available,target)) {
                panel.checked.retainAll(keys(panel.full.stream().filter(row->!disabled.test(row)).toList()));
                String text=Objects.toString(panel.filter.getText(),"");
                String query=rawFilter?text:text.strip().toLowerCase(Locale.ROOT);
                List<T> visible=panel.full;
                RuntimeException error=null;
                try{if(isFilterable())visible=visible.stream().filter(row->matcher.test(query,row)).toList();}
                catch(RuntimeException failure){error=failure;visible=List.of();}
                panel.problem.set(error);
                panel.updatePlaceholder();
                panel.list.getItems().setAll(visible);
                syncSelection(panel);
            }
        } finally { updating=before; }
        updateSelectionChrome();
    }
    private void redraw() { refresh(); available.list.refresh();target.list.refresh(); }
    private void updateSelectionChrome() {
        for(Panel panel:List.of(available,target)) {
            var visible=panel.list.getItems().stream().filter(item->!disabled.test(item)).toList();
            long n=visible.stream().filter(item->panel.checked.contains(key(item))).count();
            panel.all.setSelected(!visible.isEmpty()&&n==visible.size());
            panel.all.setIndeterminate(n>0&&n<visible.size());
            panel.all.setDisable(visible.isEmpty());
            panel.count.setText(summary.apply(panel.checked.size(),panel.full.size()));
            panel.count.setAccessibleText("已勾选 "+panel.checked.size()+"，共 "+panel.full.size()+" 项");
        }
        add.setDisable(available.checked.isEmpty()||available.problem.get()!=null);
        remove.setDisable(target.checked.isEmpty()||target.problem.get()!=null);
    }

    private final class Panel {
        final boolean left;
        final TextField filter=new TextField();
        final StackPane search=new StackPane(filter);
        final ListView<T> list=new ListView<>();
        final Label title=new Label(),count=new Label();
        final CheckBox all=new CheckBox();
        final VBox box=new VBox(6);
        final ObservableSet<Object> checked=FXCollections.observableSet(new LinkedHashSet<>());
        List<T> full=List.of();
        Node footer;
        Node empty=new Label("没有数据");
        final Label noMatch=new Label("没有匹配项");
        final Label filterFailure=new Label("筛选失败，请检查查询条件");
        final ReadOnlyObjectWrapper<RuntimeException> problem=new ReadOnlyObjectWrapper<>(this,"filterError");
        Panel(boolean left,String initial) {
            this.left=left;
            list.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
            list.setFixedCellSize(32);list.setPrefSize(220,160);list.setMinWidth(0);list.setMinHeight(104);
            list.getStyleClass().add(left?"plus-transfer-available":"plus-transfer-chosen");
            list.setPlaceholder(empty);
            filter.setMinWidth(0);
            filter.getStyleClass().add("plus-transfer-query");
            var magnifier=icon("M10,6 A4,4 0 1 1 2,6 A4,4 0 1 1 10,6 M9,9 L13,13","plus-transfer-search-icon");
            search.getChildren().add(magnifier);
            StackPane.setAlignment(magnifier,Pos.CENTER_LEFT);
            StackPane.setMargin(magnifier,new javafx.geometry.Insets(0,0,0,9));
            search.getStyleClass().add("plus-transfer-search");
            setIds(left?"available":"chosen");
            title(initial);
            var head=new HBox(7,all,title,count);head.setAlignment(Pos.CENTER_LEFT);
            head.getStyleClass().add("plus-transfer-header");
            title.getStyleClass().add("plus-transfer-title");
            styleStatus(empty);styleStatus(noMatch);styleStatus(filterFailure);
            HBox.setHgrow(title,Priority.ALWAYS);
            title.setMinWidth(0);title.setMaxWidth(Double.MAX_VALUE);
            count.getStyleClass().add("plus-transfer-count");
            all.setOnAction(e->{
                // 页首的全选仅针对当前筛选出来的启用数据。
                var before=List.copyOf(checked);
                checked.clear();
                if(all.isSelected()) for(T item:list.getItems())if(!disabled.test(item))checked.add(key(item));
                syncSelection(this); updateSelectionChrome(); fireChecks(this,before);
            });
            box.setMinWidth(0);box.setMaxWidth(Double.MAX_VALUE);
            box.getStyleClass().add("plus-transfer-panel");
            box.getChildren().setAll(head,search,list);
            VBox.setVgrow(list,Priority.ALWAYS);
            list.setCellFactory(view->new ListCell<>() {
                private final CheckBox tick=new CheckBox();
                private final SetChangeListener<Object> listener=change->updateTick();
                { 
                    tick.setMaxWidth(Double.MAX_VALUE);
                    tick.getStyleClass().add("plus-transfer-row-check");
                    tick.setFocusTraversable(false);
                    tick.setOnAction(e->{if(!isEmpty()&&getItem()!=null)toggle(Panel.this,getItem());});
                    checked.addListener(new WeakSetChangeListener<>(listener));
                    addEventFilter(MouseEvent.MOUSE_CLICKED,e->{
                        if(e.getButton()==MouseButton.PRIMARY&&e.getClickCount()==2&&!isEmpty()&&!isDisabled()
                            && !tick.isHover()) {
                            T item=getItem();
                            if(item!=null){ if(left)moveToChosen(List.of(item));else moveToAvailable(List.of(item)); }
                            e.consume();
                        }
                    });
                }
                private void updateTick() { T item=getItem();tick.setSelected(!isEmpty()&&item!=null&&checked.contains(key(item))); }
                @Override protected void updateItem(T item,boolean empty) {
                    super.updateItem(item,empty);
                    boolean none=empty||item==null;
                    setDisable(!none&&disabled.test(item));
                    if(none){setGraphic(null);setText(null);tick.setGraphic(null);tick.setText(null);return;}
                    Node graphic=rowFactory==null?null:rowFactory.apply(item);
                    tick.setGraphic(graphic);
                    tick.setText(graphic==null?label.apply(item):null);
                    tick.setAccessibleText(label.apply(item));
                    updateTick();
                    setText(null);setGraphic(tick);
                }
            });
        }
        private void styleStatus(Node status) {
            if(status instanceof Label label) {
                label.setWrapText(true);
                if(!label.getStyleClass().contains("plus-transfer-empty"))label.getStyleClass().add("plus-transfer-empty");
            }
        }
        private void setEmpty(Node node) {
            empty=node;styleStatus(node);updatePlaceholder();
        }
        private void updatePlaceholder() {
            boolean failed=problem.get()!=null;
            box.pseudoClassStateChanged(FILTER_ERROR,failed);
            Node placeholder=failed?filterFailure:full.isEmpty()||!isFilterable()||getText().isBlank()?empty:noMatch;
            if(list.getPlaceholder()!=placeholder)list.setPlaceholder(placeholder);
        }
        private String getText(){return Objects.toString(filter.getText(),"");}
        private void setIds(String side) {
            filter.setId("plus-transfer-filter-"+side);
            list.setId("plus-transfer-list-"+side);
            all.setId("plus-transfer-all-"+side);
        }
        private void title(String text) {
            title.setText(Objects.requireNonNull(text));
            filter.setPromptText("筛选"+text);filter.setAccessibleText("筛选"+text);
            list.setAccessibleText(text+"列表");all.setAccessibleText("勾选"+text+"列表");
        }
        private void setFooter(Node next) {
            if(next==footer)return;
            if(footer!=null)box.getChildren().remove(footer);
            footer=next;
            if(next!=null) {
                if(!next.getStyleClass().contains("plus-transfer-footer"))next.getStyleClass().add("plus-transfer-footer");
                box.getChildren().add(next);
            }
        }
    }
}
