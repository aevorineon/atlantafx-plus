package io.github.aevorineon.atlantafxplus.controls;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;

import java.util.*;
import java.util.function.Function;

/**
 * 供原生 TableColumn 列头使用的键盘可访问类别筛选器。
 * 列内选项按 OR 组合，数据管线在列之间采用 AND。
 */
public final class TableColumnFilter<S,V> extends MenuButton {
    public record Option<V>(String label,V value) {
        public Option { Objects.requireNonNull(label,"label");Objects.requireNonNull(value,"value"); }
    }
    private final TableDataPipeline<S,?> pipeline;
    private final Function<? super S,? extends V> accessor;
    private final String columnName;
    private final Map<V,CheckMenuItem> choices=new LinkedHashMap<>();
    private final ReadOnlyObjectWrapper<Set<V>> selected=new ReadOnlyObjectWrapper<>(this,"selectedValues",Set.of());

    public TableColumnFilter(String columnName, TableDataPipeline<S,?> pipeline,
                             Function<? super S,? extends V> accessor,List<Option<V>> options) {
        this.columnName=Objects.requireNonNull(columnName,"columnName");
        this.pipeline=Objects.requireNonNull(pipeline,"pipeline");
        this.accessor=Objects.requireNonNull(accessor,"accessor");
        getStyleClass().add("atp-table-column-filter");
        for(var option:List.copyOf(options)) {
            var item=new CheckMenuItem(option.label());
            if(choices.putIfAbsent(option.value(),item)!=null) throw new IllegalArgumentException("Duplicate filter option");
            item.setOnAction(event->applyChecks());
            getItems().add(item);
        }
        var reset=new MenuItem("清除此列筛选");
        reset.setOnAction(event->setSelectedValues(Set.of()));
        getItems().addAll(new SeparatorMenuItem(),reset);
        setDisable(choices.isEmpty());
        updateCaption();
    }

    public ReadOnlyObjectProperty<Set<V>> selectedValuesProperty() { return selected.getReadOnlyProperty(); }

    public void setSelectedValues(Collection<? extends V> values) {
        var copy = Set.copyOf(values);
        if(!choices.keySet().containsAll(copy)) throw new IllegalArgumentException("Unknown filter value");
        choices.forEach((value,check)->check.setSelected(copy.contains(value)));
        applyChecks();
    }

    private void applyChecks() {
        Set<V> active=new LinkedHashSet<>();
        choices.forEach((value,item)->{ if(item.isSelected()) active.add(value); });
        if(selected.get().equals(active)) return;
        var stable=Collections.unmodifiableSet(active);
        pipeline.setColumnFilter(this,stable.isEmpty()?null:item->stable.contains(accessor.apply(item)));
        selected.set(stable);
        updateCaption();
    }

    private void updateCaption() {
        int count=selected.get().size();
        setText(count==0?"筛选":"筛选 "+count);
        setAccessibleText(columnName+"筛选"+(count==0?"":"，已选 "+count+" 项"));
        pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("filtered"),count>0);
    }
}
