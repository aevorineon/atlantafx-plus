package io.github.aevorineon.atlantafxplus.controls;

import java.util.*;
import java.util.concurrent.CompletionStage;
import java.util.function.Function;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.beans.property.*;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;

/** 分层联动选择；更改上级时清除旧的下级路径。 */
public final class Cascader<T> extends HBox {
    public record Option<T>(T value, String label, List<Option<T>> children, boolean disabled) {
        public Option {
            Objects.requireNonNull(value); Objects.requireNonNull(label); children = List.copyOf(children);
        }
        public Option(T value,String label,List<Option<T>> children) { this(value,label,children,false); }
        public Option(T value,String label) { this(value,label,List.of(),false); }
        @Override public String toString() { return label; }
    }
    private final ReadOnlyObjectWrapper<List<Option<T>>> path = new ReadOnlyObjectWrapper<>(this,"path",List.of());
    private final ReadOnlyObjectWrapper<T> value = new ReadOnlyObjectWrapper<>(this,"value");
    private final ObjectProperty<List<Option<T>>> options = new SimpleObjectProperty<>(this,"options",List.of());
    private final BooleanProperty allowBranchSelection = new SimpleBooleanProperty(this,"allowBranchSelection");
    private final ObservableList<List<Option<T>>> accepted = FXCollections.observableArrayList();
    private final ObservableList<List<Option<T>>> acceptedView = FXCollections.unmodifiableObservableList(accepted);
    private boolean updating;
    private boolean panelMode;
    private double rowHeight=32, panelHeight=194;
    private final HBox columns=new HBox(7);
    private final VBox panel=new VBox(7,columns);
    private final Button clearButton=new Button();
    private boolean checkOnClick;
    private Function<Option<T>,Node> optionFactory;
    private final Map<Option<T>,List<Option<T>>> loaded=new IdentityHashMap<>();
    private final Set<Option<T>> pending=Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Option<T>,Throwable> branchFailures=new IdentityHashMap<>();
    private final ReadOnlyBooleanWrapper loadingBranch=new ReadOnlyBooleanWrapper(this,"loadingBranch");
    private final ReadOnlyObjectWrapper<Throwable> branchLoadError=new ReadOnlyObjectWrapper<>(this,"branchLoadError");
    private Function<Option<T>,? extends CompletionStage<List<Option<T>>>> loader;
    private Predicate<Option<T>> deferred=(node)->false;
    private long loadEpoch;

    public Cascader() {
        super(7);
        clearButton.setAccessibleText("清空路径");
        clearButton.setOnAction(e->clear());
        getStyleClass().add("plus-cascader");
        panel.getStyleClass().add("plus-cascader-panel");
        HBox.setHgrow(panel,Priority.ALWAYS);
        options.addListener(o -> resetBranchModel());
        allowBranchSelection.addListener(o -> updateValue());
        clear();
    }
    public final ObjectProperty<List<Option<T>>> optionsProperty() { return options; }
    public void setOptions(List<Option<T>> value) { options.set(List.copyOf(value)); }
    public List<Option<T>> getOptions() { return options.get() == null ? List.of() : options.get(); }
    public final BooleanProperty allowBranchSelectionProperty() { return allowBranchSelection; }
    public final boolean isAllowBranchSelection() { return allowBranchSelection.get(); }
    public void setAllowBranchSelection(boolean allow) { allowBranchSelection.set(allow); }
    public ReadOnlyObjectProperty<List<Option<T>>> pathProperty() { return path.getReadOnlyProperty(); }
    public List<Option<T>> getPath() { return path.get(); }
    public ReadOnlyObjectProperty<T> valueProperty() { return value.getReadOnlyProperty(); }
    public T getValue() { return value.get(); }
    public void clear() { setPath(List.of()); }

    /** 设置原生清除动作的图形；传入 null 隐藏动作。 */
    public void setClearGraphic(Node graphic){clearButton.setGraphic(graphic);showPath();}

    /** 选择可确认的节点时立即加入独立路径列表；默认关闭。 */
    public void setCheckOnClick(boolean value){checkOnClick=value;}

    /** 注册非阻塞宿主加载器；仅在选择尚未载入的分支时调用，不发起默认网络请求。 */
    public void setBranchLoader(Predicate<Option<T>> deferred,
            Function<Option<T>,? extends CompletionStage<List<Option<T>>>> loader) {
        this.deferred=Objects.requireNonNull(deferred);
        this.loader=loader;
        resetBranchModel();
    }

    public boolean isLoadingBranch(){return loadingBranch.get();}
    public ReadOnlyBooleanProperty loadingBranchProperty(){return loadingBranch.getReadOnlyProperty();}
    public ReadOnlyObjectProperty<Throwable> branchLoadErrorProperty(){return branchLoadError.getReadOnlyProperty();}

    /** 重新尝试加载当前分支；正在加载或没有选中可加载项时返回 false。 */
    public boolean retryCurrentBranch() {
        boolean started=load(tail());
        updateBranchStatus();showPath();
        return started;
    }

    private void resetBranchModel() {
        loadEpoch++;
        loaded.clear();pending.clear();branchFailures.clear();
        clear();clearAcceptedPaths();
    }
    private Option<T> tail(){var current=getPath();return current.isEmpty()?null:current.getLast();}
    private List<Option<T>> children(Option<T> node){return loaded.getOrDefault(node,node.children());}
    private boolean needs(Option<T> node){return node!=null&&loader!=null&&!node.disabled()&&node.children().isEmpty()&&!loaded.containsKey(node)&&deferred.test(node);}
    private void updateBranchStatus(){
        var selected=tail();
        loadingBranch.set(selected!=null&&pending.contains(selected));
        branchLoadError.set(selected==null?null:branchFailures.get(selected));
    }
    private boolean load(Option<T> node) {
        if(!needs(node)||!pending.add(node))return false;
        branchFailures.remove(node);
        long epoch=loadEpoch;
        try{
            Objects.requireNonNull(loader.apply(node),"加载器未返回异步任务").whenComplete(
                (children,error)->Platform.runLater(()->finishBranch(node,epoch,children,error)));
        }catch(RuntimeException failure){finishBranch(node,epoch,null,failure);}
        return true;
    }
    private void finishBranch(Option<T> node,long epoch,List<Option<T>> children,Throwable failure){
        if(loadEpoch!=epoch||!pending.remove(node))return;
        if(failure==null)try{loaded.put(node,List.copyOf(children));}
        catch(RuntimeException invalid){failure=invalid;}
        if(failure!=null)branchFailures.put(node,failure);
        if(tail()!=node)return;
        updateBranchStatus();updateValue();showPath();
        if(checkOnClick && failure==null)acceptCurrentPath();
    }

    public boolean selectValues(List<T> values) {
        var level = getOptions();
        var resolved = new ArrayList<Option<T>>();
        for (T item : values) {
            var match = level.stream().filter(option -> !option.disabled() && option.value().equals(item)).findFirst();
            if (match.isEmpty()) return false;
            resolved.add(match.get());
            level = children(match.get());
        }
        setPath(resolved);
        return true;
    }
    /** 独立多选的已确认路径。候选浏览、清空当前路径不会改变确认结果。 */
    public ObservableList<List<Option<T>>> getAcceptedPaths() { return acceptedView; }

    /** 确认当前有效路径；禁用项、不允许的父级和重复项均不会加入。 */
    public boolean acceptCurrentPath() {
        var candidate = getPath();
        if (getValue() == null || candidate.isEmpty() || accepted.contains(candidate)) return false;
        return accepted.add(candidate);
    }

    /** 移除指定已确认路径，不移动当前浏览位置。 */
    public boolean removeAcceptedPath(List<Option<T>> item) { return accepted.remove(item); }

    /** 清空确认列表；不改变正浏览的路径。替换选项树也会清空确认列表。 */
    public void clearAcceptedPaths() { accepted.clear(); }

    /** 常驻的级联面板使用每一级独立的虚拟列表；默认保留组合框布局。 */
    public void setPanelMode(boolean active) {
        if(panelMode==active)return;
        panelMode=active;showPath();
    }
    public boolean isPanelMode() {return panelMode;}
    public void setPanelMetrics(double itemHeight,double viewportHeight) {
        if(!Double.isFinite(itemHeight)||itemHeight<18||itemHeight>180
           ||!Double.isFinite(viewportHeight)||viewportHeight<itemHeight||viewportHeight>720)
            throw new IllegalArgumentException("面板行高或视口高度无效");
        rowHeight=itemHeight;panelHeight=viewportHeight;showPath();
    }
    /** 在实际常驻面板中设置页首和页尾，传入 null 隐藏。 */
    public void setPanelChrome(Node header,Node footer) {
        if(header!=null&&header==footer)throw new IllegalArgumentException("页首与页尾必须是独立节点");
        for(Node node:new Node[]{header,footer}) {
            if(node==this||node==panel||node==columns||node==clearButton
                ||node!=null && node.getParent()!=null && node.getParent()!=panel)
                throw new IllegalArgumentException("页首或页尾不能重用其他容器中的节点");
        }
        panel.getChildren().setAll(columns);
        if(header!=null)panel.getChildren().addFirst(header);
        if(footer!=null)panel.getChildren().addLast(footer);
    }

    /** 转换已载入的业务键到名称路径，不修改选中的路径。 */
    public List<Option<T>> describePath(List<T> keys) {
        var level=getOptions();
        var result=new ArrayList<Option<T>>();
        for(var key:keys) {
            var found=level.stream().filter(option->!option.disabled()&&option.value().equals(key)).findFirst();
            if(found.isEmpty())return List.of();
            var option=found.get();result.add(option);level=children(option);
        }
        return List.copyOf(result);
    }

    /** 上级摘要只改变展示：仅当该分支所有启用叶子均已确认时合并。 */
    public List<List<Option<T>>> displayAcceptedPaths(boolean preferParents) {
        if(!preferParents)return List.copyOf(accepted);
        var keys=new HashSet<List<T>>();
        accepted.forEach(row->keys.add(row.stream().map(Option::value).toList()));
        var summary=new LinkedHashMap<List<T>,List<Option<T>>>();
        for(var row:accepted) {
            var display=row;
            for(int length=1;length<row.size();length++) {
                var prefix=List.copyOf(row.subList(0,length));
                if(allAccepted(prefix,keys)){display=prefix;break;}
            }
            summary.putIfAbsent(display.stream().map(Option::value).toList(),display);
        }
        return List.copyOf(summary.values());
    }

    private boolean allAccepted(List<Option<T>> prefix,Set<List<T>> keys) {
        var pendingPaths=new ArrayDeque<List<Option<T>>>();
        pendingPaths.push(prefix);
        boolean seenLeaf=false;
        int budget=10001;
        while(!pendingPaths.isEmpty()) {
            if(--budget<=0)return false;
            var row=pendingPaths.pop(); var last=row.getLast();
            if(last.disabled())continue;
            if(needs(last))return false;
            var children=children(last);
            if(children.isEmpty()) {
                if(!keys.contains(row.stream().map(Option::value).toList()))return false;
                seenLeaf=true;
            } else for(var option:children) {
                var next=new ArrayList<>(row);next.add(option);pendingPaths.push(next);
            }
        }
        return seenLeaf;
    }

    /** 可选自定义渲染工厂。每次调用请返回新的节点，null 沿用默认文本。 */
    public void setOptionNodeFactory(Function<Option<T>,Node> factory) { optionFactory=factory; showPath(); }

    /** 按完整名称路径匹配启用项；最多返回 limit 项。遍历上限为一万条。 */
    public List<List<T>> findPaths(String query,int limit) {
        if(limit<1 || limit>1000) throw new IllegalArgumentException("搜索上限应在 1–1000");
        record Frame<U>(Iterator<Option<U>> items,List<U> path,String labels) {}
        var results=new ArrayList<List<T>>();
        var stack=new ArrayDeque<Frame<T>>();
        stack.push(new Frame<>(getOptions().iterator(),List.of(),""));
        String needle=Objects.requireNonNull(query).strip().toLowerCase(Locale.ROOT);
        for(int visited=0;!stack.isEmpty()&&results.size()<limit&&visited<10000;){
            var frame=stack.peek();
            if(!frame.items().hasNext()){stack.pop();continue;}
            var node=frame.items().next();visited++;
            if(node.disabled())continue;
            var next=new ArrayList<T>(frame.path());next.add(node.value());var immutable=List.copyOf(next);
            String labels=frame.labels().isEmpty()?node.label():frame.labels()+" / "+node.label();
            var nextLevel=children(node);
            if((isAllowBranchSelection()||nextLevel.isEmpty()&&!needs(node))&&labels.toLowerCase(Locale.ROOT).contains(needle))
                results.add(immutable);
            if(!nextLevel.isEmpty()&&next.size()<128)stack.push(new Frame<>(nextLevel.iterator(),immutable,labels));
        }
        return List.copyOf(results);
    }
    private void setPath(List<Option<T>> items) {
        path.set(List.copyOf(items));
        var selected=tail();
        if(!branchFailures.containsKey(selected))load(selected);
        updateBranchStatus();updateValue();
        showPath();
    }
    private void updateValue() {
        var items = getPath();
        var last = items.isEmpty() ? null : items.getLast();
        value.set(last == null || !isAllowBranchSelection() && (needs(last)||!children(last).isEmpty()) ? null : last.value());
    }
    private void showPath() {
        updating=true;
        try {
            columns.getChildren().clear();
            getChildren().clear();
            var target=panelMode?columns:this;
            if(panelMode)getChildren().add(panel);
            var level=getOptions();
            var selected=getPath();
            for(int i=0;!level.isEmpty();i++) {
                final int index=i;
                if(panelMode) {
                    var list=new ListView<Option<T>>();
                    list.setAccessibleText("第 "+(i+1)+" 级选项");
                    list.setFixedCellSize(rowHeight);
                    list.setPrefSize(150,panelHeight);
                    list.setMinSize(52,Math.min(panelHeight,105));
                    HBox.setHgrow(list,Priority.ALWAYS);
                    list.setItems(FXCollections.observableArrayList(level));
                    list.setCellFactory(view->optionCell());
                    if(i<selected.size()) {
                        var item=selected.get(i);
                        list.getSelectionModel().select(item);list.scrollTo(item);
                    }
                    list.getSelectionModel().selectedItemProperty().addListener((obs,prior,next)->
                        choose(index,next,()->list.getSelectionModel().select(prior)));
                    target.getChildren().add(list);
                } else {
                    var box=new ComboBox<Option<T>>();
                    box.setPromptText(i==0?"请选择":"选择下一级");
                    box.setAccessibleText("第 "+(i+1)+" 级选项");
                    box.setMinWidth(0);box.setMaxWidth(Double.MAX_VALUE);
                    HBox.setHgrow(box,Priority.ALWAYS);
                    box.getItems().setAll(level);
                    box.setCellFactory(list->optionCell());box.setButtonCell(optionCell());
                    if(i<selected.size())box.setValue(selected.get(i));
                    box.valueProperty().addListener((obs,prior,next)->choose(index,next,()->box.setValue(prior)));
                    target.getChildren().add(box);
                }
                if(i>=selected.size())break;
                level=children(selected.get(i));
            }
            if(isLoadingBranch())target.getChildren().add(new Label("加载中…"));
            if(clearButton.getGraphic()!=null&&!selected.isEmpty())target.getChildren().add(clearButton);
        } finally {updating=false;}
    }
    private void choose(int index,Option<T> next,Runnable restore) {
        if(updating)return;
        if(next!=null&&next.disabled()) { updating=true;try{restore.run();}finally{updating=false;}return; }
        var path=new ArrayList<>(getPath().subList(0,Math.min(index,getPath().size())));
        if(next!=null)path.add(next);
        setPath(path);
        if(checkOnClick&&next!=null)acceptCurrentPath();
        var visible=(panelMode?columns:this).getChildren();
        if(index+1<visible.size()&&(visible.get(index+1) instanceof ComboBox<?>||visible.get(index+1) instanceof ListView<?>))
            visible.get(index+1).requestFocus();
        else if(index<visible.size())visible.get(index).requestFocus();
    }
    private ListCell<Option<T>> optionCell() {
        return new ListCell<>() {
            @Override protected void updateItem(Option<T> option,boolean empty) {
                super.updateItem(option,empty);
                Node graphic=empty||option==null||optionFactory==null?null:optionFactory.apply(option);
                setGraphic(graphic);
                setText(empty||option==null||graphic!=null?null:option.label());
                setAccessibleText(empty||option==null?null:option.label());
                setDisable(!empty && option!=null && option.disabled());
            }
        };
    }
}
