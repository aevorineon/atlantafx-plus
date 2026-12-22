package io.github.aevorineon.atlantafxpuls.controls;
import javafx.beans.value.ObservableValue;import javafx.beans.property.ReadOnlyObjectWrapper;import javafx.collections.ObservableList;import javafx.scene.Node;import javafx.scene.control.*;import java.util.Objects;import java.util.function.Function;
/** 与 AtlantaFX 原生风格一致的 TableView，增强功能按需启用；在 FX 线程上修改。 */
public final class AtlantaTable<S> extends TableView<S>{
 public AtlantaTable(){getStyleClass().add("atp-table");setColumnResizePolicy(CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);setPlaceholder(new Label("暂无表格数据"));}
 public <V> TableColumn<S,V> addColumn(String title,Function<? super S,? extends V> accessor){Objects.requireNonNull(accessor);return addObservableColumn(title,row->new ReadOnlyObjectWrapper<>(accessor.apply(row)));}
 public <V> TableColumn<S,V> addObservableColumn(String title,Function<? super S,? extends ObservableValue<V>> accessor){Objects.requireNonNull(accessor);var col=new TableColumn<S,V>(title);col.setCellValueFactory(d->accessor.apply(d.getValue()));getColumns().add(col);return col;}
 public <V> TableColumn<S,V> addOverflowColumn(String title,Function<? super S,? extends V> accessor,Function<? super V,String> formatter){Objects.requireNonNull(formatter);TableColumn<S,V> col=addColumn(title,accessor);col.setCellFactory(OverflowTableCell.factory(formatter));return col;}
 /** 为溢出提示提供不同的文本格式，同时保留复制的原始显示值。 */
 public <V> TableColumn<S,V> addOverflowColumn(String title,Function<? super S,? extends V> accessor,
         Function<? super V,String> display,Function<? super V,String> tooltip){
     TableColumn<S,V> column=addColumn(title,accessor);
     column.setCellFactory(OverflowTableCell.factoryWithTooltip(display,tooltip));
     return column;
 }
 public <K> TableDataPipeline<S,K> filteredData(ObservableList<S> rows,Function<? super S,? extends K> key){return new TableDataPipeline<>(this,rows,key);}
 public <K> TableChecks<S,K> addCheckboxColumn(Function<? super S,? extends K> key){var checks=new TableChecks<S,K>(this,key);getColumns().addFirst(checks.column());return checks;}
 public <K> ExpandableTableRows<S,K> addDetails(Function<? super S,? extends K> key,Function<? super S,? extends Node> content,double height){if((getRowFactory()!=null&&getRowFactory()!=toneFactory)||businessFactory!=null||getFixedCellSize()>0)throw new IllegalStateException("Details require default row factory and variable row heights");var rows=new ExpandableTableRows<S,K>(key,content,height);businessFactory=rows.rowFactory();installTone();getColumns().addFirst(rows.expanderColumn());return rows;}
 public TableColumnSummary<S> summaryFooter(){return new TableColumnSummary<>(this);}
 /** 数据驱动的静态行语义色；选中状态仍由 JavaFX 渲染。 */
 public enum RowTone { NONE, SUCCESS, WARNING, DANGER }
 private java.util.function.Function<? super S,RowTone> rowTone=row->RowTone.NONE;
 private javafx.util.Callback<TableView<S>,TableRow<S>> toneFactory,businessFactory;
 private final java.util.Set<TableRow<S>> observedRows=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
 public void setStriped(boolean enabled){setClass("atp-table-striped",enabled);}
 public void setGridLines(boolean enabled){setClass("atp-table-grid",enabled);}
 private void setClass(String name,boolean enabled){if(enabled&&!getStyleClass().contains(name))getStyleClass().add(name);else if(!enabled)getStyleClass().remove(name);}
 public void setRowTone(java.util.function.Function<? super S,RowTone> tone){
  rowTone=Objects.requireNonNull(tone);
  if(toneFactory==null||getRowFactory()!=toneFactory){businessFactory=getRowFactory();installTone();}
  for(var row:java.util.List.copyOf(observedRows))updateTone(row);
 }
 private void installTone(){var delegate=businessFactory;toneFactory=table->{
  var row=delegate==null?new TableRow<S>():delegate.call(table);
  observedRows.add(row);row.itemProperty().addListener((o,a,b)->updateTone(row));
  row.emptyProperty().addListener((o,a,b)->updateTone(row));updateTone(row);return row;
 };setRowFactory(toneFactory);}
 private void updateTone(TableRow<S> row){
  var actual=row.isEmpty()||row.getItem()==null?RowTone.NONE:rowTone.apply(row.getItem());
  for(var tone:java.util.List.of(RowTone.SUCCESS,RowTone.WARNING,RowTone.DANGER))
   row.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("puls-row-"+tone.name().toLowerCase(java.util.Locale.ROOT)),actual==tone);
 }
 /** 增加视图顺序编号；排序和筛选将重新计算行号。 */
 public TableColumn<S,S> addIndexColumn(String heading,java.util.function.IntFunction<String> format){
  Objects.requireNonNull(format);var column=new TableColumn<S,S>(heading);column.setSortable(false);column.setEditable(false);column.setPrefWidth(72);
  column.setCellValueFactory(row->new ReadOnlyObjectWrapper<>(row.getValue()));
  column.setCellFactory(unused->new TableCell<>(){
   @Override protected void updateItem(S row,boolean empty){super.updateItem(row,empty);sync();}
   @Override public void updateIndex(int index){super.updateIndex(index);sync();}
   private void sync(){setText(getIndex()>=0&&!isEmpty()?format.apply(getIndex()+1):null);}
  });getColumns().add(column);return column;
 }
    private final javafx.beans.property.ReadOnlyBooleanWrapper pinsActive =
        new javafx.beans.property.ReadOnlyBooleanWrapper(this,"pinsActive");
    private final javafx.beans.property.SimpleIntegerProperty pinRevision = new javafx.beans.property.SimpleIntegerProperty();
    private java.util.List<TableColumn<S,?>> leftPin=java.util.List.of(),rightPin=java.util.List.of();

    /**
     * 固定表格前部及尾部的完整顶层列（可以是完整分组）。不复制模型；
     * 同一个原生滚动、排序与选择继续工作。必须使用原生可变行高。
     * 当视口太窄、列顺序不再满足或切换 RTL 时暂不绘制固定层。
     */
    public void setPinnedColumns(java.util.List<? extends TableColumn<S,?>> left,
                                 java.util.List<? extends TableColumn<S,?>> right) {
        var leading=java.util.List.<TableColumn<S,?>>copyOf(left);
        var trailing=java.util.List.<TableColumn<S,?>>copyOf(right);
        if(!edgeOrder(leading,trailing))throw new IllegalArgumentException("必须指定前缀和后缀顶层列或完整列分组");
        if((!leading.isEmpty()||!trailing.isEmpty())&&getFixedCellSize()>0)
            throw new IllegalArgumentException("固定列要求原生可变行高");
        leftPin=leading;rightPin=trailing;
        if((!leading.isEmpty()||!trailing.isEmpty())&&getSkin()!=null
            &&getSkin().getClass()==javafx.scene.control.skin.TableViewSkin.class) {
            setSkin(new PinnedAtlantaTableSkin<>(this));
        }
        pinRevision.set(pinRevision.get()+1);
        requestLayout();
    }

    /** 固定区域是否当前真实绘制；窄视口或更换适配皮肤时可退回普通滚动。 */
    public javafx.beans.property.ReadOnlyBooleanProperty pinsActiveProperty(){return pinsActive.getReadOnlyProperty();}
    public boolean isPinsActive(){return pinsActive.get();}
    void setPinActive(boolean active){pinsActive.set(active);}
    javafx.beans.property.ReadOnlyIntegerProperty pinRevisionProperty(){return pinRevision;}
    java.util.List<TableColumn<S,?>> leftPinned(){return leftPin;}
    java.util.List<TableColumn<S,?>> rightPinned(){return rightPin;}
    boolean canPaintPins(){return (!leftPin.isEmpty()||!rightPin.isEmpty())&&getFixedCellSize()<=0&&edgeOrder(leftPin,rightPin);}

    private boolean edgeOrder(java.util.List<TableColumn<S,?>> left,java.util.List<TableColumn<S,?>> right){
        var cols=getColumns();
        if(left.size()+right.size()>cols.size())return false;
        var seen=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<TableColumn<S,?>,Boolean>());
        for(int i=0;i<left.size();i++)if(cols.get(i)!=left.get(i)||!seen.add(left.get(i)))return false;
        int cursor=cols.size()-right.size();
        for(int i=0;i<right.size();i++)if(cols.get(cursor+i)!=right.get(i)||!seen.add(right.get(i)))return false;
        return true;
    }
    @Override protected javafx.scene.control.Skin<?> createDefaultSkin() {
        return leftPin.isEmpty()&&rightPin.isEmpty()?super.createDefaultSkin():new PinnedAtlantaTableSkin<>(this);
    }

}
