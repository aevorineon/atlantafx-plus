package io.github.aevorineon.atlantafxpuls.controls;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.ObjectBinding;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.TableView;

import java.util.Collection;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * 连接原生列排序、业务筛选、稳定的行标识，以及
 * 针对匹配行的汇总。每张表仅创建一次，并在 FX 线程使用。
 * 对于大型派生数据或服务端数据，考虑使用有索引的数据源。
 */
public final class TableDataPipeline<S,K> implements AutoCloseable {
    private final TableView<S> table;
    private final ObservableList<S> source;
    private final Function<? super S,? extends K> key;
    private final FilteredList<S> matching;
    private final SortedList<S> sorted;
    private final ObservableList<S> previous;
    private Predicate<? super S> globalFilter;
    private final Map<Object,Predicate<? super S>> columnFilters=new LinkedHashMap<>();
    private boolean closed;

    public TableDataPipeline(TableView<S> table, ObservableList<S> source, Function<? super S,? extends K> stableKey) {
        this.table = Objects.requireNonNull(table, "table");
        this.source = Objects.requireNonNull(source, "source");
        this.key = Objects.requireNonNull(stableKey, "stableKey");
        this.previous = table.getItems();
        matching = new FilteredList<>(source);
        sorted = new SortedList<>(matching);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
    }

    /** 按数据源顺序排列；调用方不能修改转换后的列表。 */
    public ObservableList<S> matchingItems() { return matching; }

    /** 传入 null 清除谓词。曾隐藏的行不会按位置重新选中。 */
    public void setFilter(Predicate<? super S> filter) {
        preserve(() -> {
            globalFilter=filter;
            applyFilters();
        });
    }

    /**
     * 设置或清除指定筛选；将其与全局和其他列筛选
     * 按 AND 逻辑组合。每一列使用独立标识。
     */
    public void setColumnFilter(Object token, Predicate<? super S> filter) {
        Objects.requireNonNull(token,"filter token");
        preserve(() -> {
            if(filter==null) columnFilters.remove(token); else columnFilters.put(token,filter);
            applyFilters();
        });
    }

    private void applyFilters() {
        List<Predicate<? super S>> active = List.copyOf(columnFilters.values());
        var global=globalFilter;
        matching.setPredicate(global==null && active.isEmpty()?null:item->{
            if(global!=null && !global.test(item)) return false;
            for(var filter:active) if(!filter.test(item)) return false;
            return true;
        });
    }

    /** 通过原列表替换数据，按行键保留仍可见的选中项和焦点。 */
    public void replaceRows(Collection<? extends S> rows) {
        List<S> replacements = List.copyOf(rows);
        preserve(() -> source.setAll(replacements));
    }

    /**
     * 监听数据项增减、替换和列表更新事件。若属性可修改，
     * 请为可观察列表提供相应属性提取器。调用方可释放绑定。
     */
    public <A> ObjectBinding<A> summary(Function<? super List<S>,? extends A> reducer) {
        Objects.requireNonNull(reducer, "reducer");
        return Bindings.createObjectBinding(() -> reducer.apply(matching), matching);
    }

    private void preserve(Runnable update) {
        if (closed || table.getItems()!=sorted) throw new IllegalStateException("This pipeline is not attached");
        var model = table.getSelectionModel();
        if (model == null || model.isCellSelectionEnabled()) {
            update.run();
            return;
        }
        KeyedTableSelection.Snapshot<K> state = KeyedTableSelection.snapshot(table,key);
        update.run();
        KeyedTableSelection.restore(table,state,key);
    }

    /** 解除比较器绑定。仅当表仍由本管线管理时恢复之前的数据项。 */
    @Override public void close() {
        if (closed) return;
        closed=true;
        sorted.comparatorProperty().unbind();
        if (table.getItems()==sorted) table.setItems(previous);
    }
}
