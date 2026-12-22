package io.github.aevorineon.atlantafxplus.controls;

import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * 为原生 JavaFX 表格提供可选的数据刷新后按稳定键恢复选中行与焦点的功能。
 * 所有方法在 FX 应用线程调用。快照不修改单元格选择、滚动位置或编辑状态；
 * 行恢复不会应用于启用单元格选择的 TableView。
 */
public final class KeyedTableSelection {
    private KeyedTableSelection() {}

    /** 按选中顺序储存行键，同时记录最后活动行和键盘焦点行（可空）。 */
    public record Snapshot<K>(List<K> selected, K lead, K focused) {
        public Snapshot { selected = List.copyOf(selected); }
    }

    /**
     * 刷新前记录逻辑行标识。无法恢复空键对应的行。
     * 键须在两个快照中唯一标识数据项；任一快照中的冲突键均会忽略。
     * @param table 来源表格
     * @param key 稳定标识的提取函数，不是显示名或行索引
     * @param <S> 数据项类型
     * @param <K> 键类型
     * @return 不依赖行索引的可移植选择快照
     */
    public static <S,K> Snapshot<K> snapshot(TableView<S> table, Function<? super S,? extends K> key) {
        var selection = rowMode(table);
        Objects.requireNonNull(key,"key");
        HashMap<K,Integer> index = uniqueIndexes(table,key);
        var selected = new ArrayList<K>();
        for (int i : selection.getSelectedIndices()) {
            K id = keyAt(table,key,i);
            if (id != null && index.getOrDefault(id,-1) == i) selected.add(id);
        }
        K lead = unambiguousAt(table,key,index,selection.getSelectedIndex());
        var focus = table.getFocusModel();
        K focused = focus == null ? null : unambiguousAt(table,key,index,focus.getFocusedIndex());
        return new Snapshot<>(selected,lead,focused);
    }

    /**
     * 宿主更新可变、已筛选或已排序的视图后，按键恢复行状态。
     * 跳过缺失和重复的标识，不以位置替代而误选另一行。
     * @param table 目标表格
     * @param state 之前记录的选中状态
     * @param key 与快照相同的标识提取函数
     * @param <S> 数据项类型
     * @param <K> 键类型
     */
    public static <S,K> void restore(TableView<S> table, Snapshot<K> state, Function<? super S,? extends K> key) {
        var selection = rowMode(table);
        Objects.requireNonNull(state,"state");
        Objects.requireNonNull(key,"key");
        HashMap<K,Integer> byKey = uniqueIndexes(table,key);
        var indexes = new LinkedHashSet<Integer>();
        for (K k : state.selected()) {
            int i = byKey.getOrDefault(k,-1);
            if (i >= 0) indexes.add(i);
        }
        int lead = byKey.getOrDefault(state.lead(),-1);
        if (indexes.remove(lead)) indexes.add(lead); // JavaFX 将最后选中的行作为主选中行。
        selection.clearSelection();
        if (!indexes.isEmpty()) {
            if (selection.getSelectionMode() == SelectionMode.SINGLE) selection.select(indexes.getLast());
            else {
                int first = indexes.removeFirst();
                int[] remaining = indexes.stream().mapToInt(Integer::intValue).toArray();
                selection.selectIndices(first,remaining);
            }
        }
        if (table.getFocusModel() != null) {
            int focus = byKey.getOrDefault(state.focused(),-1);
            table.getFocusModel().focus(focus);
        }
    }

    /**
     * 用于可变列表表格的便捷方法。若使用 FilteredList 或 SortedList，
     * 请分别在数据源更新前后调用快照与恢复方法。
     * @param table 使用可变数据且按行选中的表格
     * @param newItems 替换数据行
     * @param key 稳定标识的提取函数
     * @param <S> 数据项类型
     * @param <K> 键类型
     */
    public static <S,K> void replaceItems(TableView<S> table, Collection<? extends S> newItems,
                                           Function<? super S,? extends K> key) {
        List<S> copy = List.copyOf(newItems);
        Snapshot<K> state = snapshot(table,key);
        Objects.requireNonNull(table.getItems(),"items").setAll(copy);
        restore(table,state,key);
    }

    private static <S> TableView.TableViewSelectionModel<S> rowMode(TableView<S> table) {
        var selection = Objects.requireNonNull(Objects.requireNonNull(table,"table").getSelectionModel(),"selectionModel");
        if (selection.isCellSelectionEnabled()) throw new IllegalArgumentException("KeyedTableSelection supports row selection only");
        return selection;
    }

    private static <S,K> HashMap<K,Integer> uniqueIndexes(TableView<S> table, Function<? super S,? extends K> key) {
        var indexes = new HashMap<K,Integer>();
        var rows = table.getItems();
        if (rows != null) for (int i=0; i<rows.size(); i++) {
            S item = rows.get(i);
            K id = item == null ? null : key.apply(item);
            if (id != null && indexes.putIfAbsent(id,i) != null) indexes.put(id,-1);
        }
        return indexes;
    }

    private static <S,K> K unambiguousAt(TableView<S> table, Function<? super S,? extends K> key, HashMap<K,Integer> index, int position) {
        K id = keyAt(table,key,position);
        return id != null && index.getOrDefault(id,-1) == position ? id : null;
    }

    private static <S,K> K keyAt(TableView<S> table, Function<? super S,? extends K> key, int index) {
        var rows = table.getItems();
        if (rows == null || index < 0 || index >= rows.size()) return null;
        S item = rows.get(index);
        return item == null ? null : key.apply(item);
    }
}
