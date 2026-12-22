package io.github.aevorineon.atlantafxpuls.controls;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * 借助复选框为原生 TableView 提供独立的选中状态，原生当前行
 * 的高亮及焦点互不干扰。所有操作在 FX 线程进行。
 */
public final class TableChecks<S,K> implements AutoCloseable {
    private final TableView<S> table;
    private final Function<? super S,? extends K> keys;
    private final CheckBox header = new CheckBox();
    private final TableColumn<S,S> column = new TableColumn<>();
    private final ReadOnlyObjectWrapper<Set<K>> checked = new ReadOnlyObjectWrapper<>(this,"checkedKeys",Set.of());
    private final ReadOnlyIntegerWrapper version = new ReadOnlyIntegerWrapper();
    private final Set<K> ledger = new LinkedHashSet<>();
    private final Set<K> present = new HashSet<>(), eligible = new HashSet<>();
    private final ListChangeListener<S> listChanged = unused->refresh();
    private final ChangeListener<ObservableList<S>> replacement = (o,before,after)->observe(before,after);
    private Predicate<? super S> selectable = row->true;
    private boolean reserve, closed;

    /** 在同一张表的目标位置添加 column()。 */
    public TableChecks(TableView<S> table, Function<? super S,? extends K> key) {
        this.table=Objects.requireNonNull(table,"table");
        this.keys=Objects.requireNonNull(key,"key");
        column.setId("atp-table-check-column");
        column.setGraphic(header);
        column.setSortable(false);
        column.setEditable(false);
        column.setResizable(false);
        column.setMinWidth(52);
        column.setMaxWidth(52);
        column.setPrefWidth(52);
        header.getStyleClass().add("atp-table-check-all");
        header.setAccessibleText("切换当前匹配行的勾选");
        header.setOnAction(e->toggleVisible());
        column.setCellValueFactory(row->new ReadOnlyObjectWrapper<>(row.getValue()));
        column.setCellFactory(unused->new CheckCell());
        table.itemsProperty().addListener(replacement);
        observe(null,table.getItems());
    }

    public TableColumn<S,S> column() { return column; }
    public ReadOnlyObjectProperty<Set<K>> checkedKeysProperty() { return checked.getReadOnlyProperty(); }
    public Set<K> getCheckedKeys() { return checked.get(); }
    public boolean isReserveSelection() { return reserve; }
    public void setReserveSelection(boolean reserve) { ensureOpen();this.reserve=reserve;refresh(); }

    /** 不可传入 null；可使用 row -> true 解除之前的限制。 */
    public void setSelectable(Predicate<? super S> selectable) {
        ensureOpen();
        this.selectable=Objects.requireNonNull(selectable,"selectable");
        refresh();
    }

    /** 外部修改不受列表提取器监听的属性后，重新计算限制。 */
    public void refresh() {
        if(closed) return;
        present.clear();
        eligible.clear();
        var data=table.getItems();
        if(data!=null) {
            var duplicate=new HashSet<K>();
            for (S row:data) {
                if(row==null) continue;
                K key=keys.apply(row);
                if(key==null) continue;
                if(!present.add(key)) duplicate.add(key);
                else if(selectable.test(row)) eligible.add(key);
            }
            eligible.removeAll(duplicate);
        }
        if(reserve) ledger.removeIf(key->present.contains(key) && !eligible.contains(key));
        else ledger.retainAll(eligible);
        publish();
    }

    /** 勾选或取消勾选满足条件的行；键不存在或不允许时返回 false。 */
    public boolean setChecked(K key,boolean value) {
        ensureOpen();
        if(key==null || !eligible.contains(key)) return false;
        if(value?ledger.add(key):ledger.remove(key)) publish();
        return true;
    }

    /** 切换表中所有符合条件的项，不局限于视口里的虚拟行。 */
    public void toggleVisible() {
        ensureOpen();
        if(ledger.containsAll(eligible)) ledger.removeAll(eligible); else ledger.addAll(eligible);
        publish();
    }

    /** 清除已勾选的键，包括在保留勾选状态时被筛选隐藏的键。 */
    public void clear() { ensureOpen(); ledger.clear();publish(); }

    private void ensureOpen() { if(closed) throw new IllegalStateException("Table checks are closed"); }

    private void observe(ObservableList<S> old,ObservableList<S> next) {
        if(old!=null) old.removeListener(listChanged);
        if(next!=null) next.addListener(listChanged);
        refresh();
    }

    private void publish() {
        if(!checked.get().equals(ledger)) checked.set(Collections.unmodifiableSet(new LinkedHashSet<>(ledger)));
        int selected=0;
        for(K key:eligible) if(ledger.contains(key)) selected++;
        header.setDisable(eligible.isEmpty());
        header.setSelected(!eligible.isEmpty() && selected==eligible.size());
        header.setIndeterminate(selected>0 && selected<eligible.size());
        version.set(version.get()+1);
    }

    @Override public void close() {
        if(closed) return;
        table.itemsProperty().removeListener(replacement);
        if(table.getItems()!=null) table.getItems().removeListener(listChanged);
        closed=true;
        ledger.clear();
        eligible.clear();
        present.clear();
        header.setOnAction(null);
        publish();
    }

    private final class CheckCell extends TableCell<S,S> {
        private final CheckBox check=new CheckBox();
        private final ChangeListener<Number> sync=(o,a,b)->updateCheck();
        CheckCell() {
            setAlignment(Pos.CENTER);
            getStyleClass().add("atp-table-check-cell");
            check.getStyleClass().add("atp-table-check-row");
            check.setAccessibleText("勾选当前行");
            version.addListener(new WeakChangeListener<>(sync));
            check.setOnAction(e->{
                var row=getItem();
                if(!isEmpty() && row!=null && !closed) setChecked(keys.apply(row),check.isSelected());
            });
        }
        @Override protected void updateItem(S item,boolean empty) { super.updateItem(item,empty); updateCheck(); }
        private void updateCheck() {
            var row=getItem();
            K key=isEmpty()||row==null?null:keys.apply(row);
            setGraphic(isEmpty()||row==null?null:check);
            check.setDisable(key==null||!eligible.contains(key)||closed);
            check.setSelected(key!=null&&eligible.contains(key)&&ledger.contains(key));
        }
    }
}
