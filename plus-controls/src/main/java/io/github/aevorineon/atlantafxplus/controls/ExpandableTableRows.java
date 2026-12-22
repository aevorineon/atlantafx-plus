package io.github.aevorineon.atlantafxplus.controls;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Skin;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.skin.TableRowSkin;
import javafx.scene.layout.StackPane;
import javafx.util.Callback;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * 默认展开一行详情，可显式开启多行；排序或筛选后仍按稳定标识追踪。
 * 用于可变行高的原生 TableView。行工厂与展开列
 * 分别提供，由调用方决定列顺序。
 */
public final class ExpandableTableRows<S,K> {
    private final Function<? super S,? extends K> key;
    private final Function<? super S,? extends Node> details;
    private final double detailHeight;
    private final ObjectProperty<K> expanded = new SimpleObjectProperty<>();
    private final javafx.beans.property.ReadOnlyObjectWrapper<Set<K>> keys =
        new javafx.beans.property.ReadOnlyObjectWrapper<>(Set.of());
    private final ObjectProperty<Predicate<? super S>> expandable = new SimpleObjectProperty<>(item -> true);
    private boolean multiple;
    private boolean syncing;

    public ExpandableTableRows(Function<? super S,? extends K> key,
                               Function<? super S,? extends Node> details, double detailHeight) {
        this.key = Objects.requireNonNull(key,"key");
        this.details = Objects.requireNonNull(details,"details");
        if (!Double.isFinite(detailHeight) || detailHeight<=0) throw new IllegalArgumentException("detailHeight");
        this.detailHeight=detailHeight;
        expanded.addListener((observable, old, value) -> {
            if (!syncing) publish(value==null ? Set.of() : Set.of(value));
        });
    }

    /** 兼容单行 API；写入非空值时仅展开该键，null 关闭所有详情。 */
    public ObjectProperty<K> expandedKeyProperty() { return expanded; }

    /** 开启多行展开。重新切回单行时保留最近展开的键。 */
    public void setMultiple(boolean enabled) {
        multiple=enabled;
        if (!enabled && keys.get().size()>1) publish(Set.of(keys.get().stream().reduce((a,b)->b).orElseThrow()));
    }

    public boolean isMultiple() { return multiple; }

    /** 只读、有序且不可变的键快照；筛选隐藏的键也会保留，直至显式重置。 */
    public javafx.beans.property.ReadOnlyObjectProperty<Set<K>> expandedKeysProperty() {
        return keys.getReadOnlyProperty();
    }

    public Set<K> getExpandedKeys() { return keys.get(); }

    /** 替换展开键；单行模式只接受零或一个键。键必须非空且稳定、唯一。 */
    public void setExpandedKeys(Collection<? extends K> newKeys) {
        if (expanded.isBound()) throw new IllegalStateException("Expanded key is bound");
        var ordered=new LinkedHashSet<K>();
        for (var id:Objects.requireNonNull(newKeys,"newKeys")) ordered.add(Objects.requireNonNull(id,"key"));
        if (!multiple && ordered.size()>1) throw new IllegalArgumentException("Enable multiple expansion first");
        publish(ordered);
    }

    /** 不可展开的行不渲染详情，按钮禁用；判定器可随业务状态替换。 */
    public void setExpandable(Predicate<? super S> rule) {
        expandable.set(Objects.requireNonNull(rule,"rule"));
    }

    private void publish(Set<K> selection) {
        if (expanded.isBound() && !syncing) {
            // 只读绑定控制单行状态；外部绑定更改时同步，UI 不反向写入。
            K supplied=expanded.get();
            selection=supplied==null ? Set.of() : Set.of(supplied);
        }
        var snapshot=Collections.unmodifiableSet(new LinkedHashSet<>(selection));
        if (!List.copyOf(keys.get()).equals(List.copyOf(snapshot))) keys.set(snapshot);
        if (!expanded.isBound()) {
            syncing=true;
            try { expanded.set(snapshot.stream().reduce((a,b)->b).orElse(null)); }
            finally { syncing=false; }
        }
    }

    private K eligibleKey(S item) {
        return item==null || !expandable.get().test(item) ? null : key.apply(item);
    }

    private void toggle(K id) {
        if (expanded.isBound() || id==null) return;
        var selection=new LinkedHashSet<K>(keys.get());
        if (!selection.remove(id)) {
            if (!multiple) selection.clear();
            selection.add(id);
        }
        publish(selection);
    }

    public Callback<TableView<S>,TableRow<S>> rowFactory() {
        return table -> {
            if (table.getFixedCellSize()>0) throw new IllegalArgumentException("Expandable rows require variable row heights");
            return new DetailRow();
        };
    }

    public TableColumn<S,S> expanderColumn() {
        var column = new TableColumn<S,S>("");
        column.setSortable(false);
        column.setEditable(false);
        column.setResizable(false);
        column.setMinWidth(52);
        column.setMaxWidth(52);
        column.setPrefWidth(52);
        column.setCellValueFactory(data -> new javafx.beans.property.ReadOnlyObjectWrapper<>(data.getValue()));
        column.setCellFactory(unused -> new TableCell<>() {
            private final Button button = new Button();
            private final javafx.beans.InvalidationListener sync = obs -> updateButton();
            {
                keys.addListener(new javafx.beans.WeakInvalidationListener(sync));
                expandable.addListener(new javafx.beans.WeakInvalidationListener(sync));
                button.setOnAction(e -> {
                    var item=getItem();
                    if(item==null || isEmpty()) return;
                    toggle(eligibleKey(item));
                });
            }
            @Override protected void updateItem(S item,boolean empty) {
                super.updateItem(item,empty);
                setGraphic(empty || item==null ? null : button);
                updateButton();
            }
            private void updateButton() {
                boolean open=isExpanded(getItem());
                button.setText(open ? "▾" : "▸");
                button.setAccessibleText(open ? "收起详情" : "展开详情");
                button.setDisable(eligibleKey(getItem())==null || expanded.isBound());
            }
        });
        return column;
    }

    private boolean isExpanded(S item) {
        K id=eligibleKey(item);
        return id!=null && keys.get().contains(id);
    }

    private final class DetailRow extends TableRow<S> {
        @Override protected Skin<?> createDefaultSkin() { return new DetailSkin(this); }
    }

    private final class DetailSkin extends TableRowSkin<S> {
        private final StackPane detail = new StackPane();
        private final javafx.beans.InvalidationListener onExpand=obs->sync();
        private final javafx.beans.WeakInvalidationListener weakExpand=new javafx.beans.WeakInvalidationListener(onExpand);
        private final ChangeListener<S> onItem=(obs,old,value)->sync();
        private final ChangeListener<Boolean> onEmpty=(obs,old,value)->sync();
        private S rendered;
        private boolean showing;

        DetailSkin(TableRow<S> row) {
            super(row);
            detail.getStyleClass().add("atp-table-row-details");
            keys.addListener(weakExpand);
            expandable.addListener(weakExpand);
            row.itemProperty().addListener(onItem);
            row.emptyProperty().addListener(onEmpty);
            sync();
        }

        @Override public void dispose() {
            keys.removeListener(weakExpand);
            expandable.removeListener(weakExpand);
            var row=getSkinnable();
            if(row!=null) {
                row.itemProperty().removeListener(onItem);
                row.emptyProperty().removeListener(onEmpty);
            }
            getChildren().remove(detail);
            super.dispose();
        }

        private void sync() {
            var row=getSkinnable();
            S item=row.getItem();
            boolean open=!row.isEmpty() && isExpanded(item);
            if (open && (!showing || rendered!=item)) {
                Node content = details.apply(item);
                if (content==null) detail.getChildren().clear(); else detail.getChildren().setAll(content);
                rendered=item;
            } else if(!open) {
                getChildren().remove(detail);
                detail.getChildren().clear();
                rendered=null;
            }
            showing=open;
            row.requestLayout();
        }

        @Override protected double computeMinHeight(double width,double top,double right,double bottom,double left) {
            return super.computeMinHeight(width,top,right,bottom,left)+(showing?detailHeight:0);
        }
        @Override protected double computePrefHeight(double width,double top,double right,double bottom,double left) {
            return super.computePrefHeight(width,top,right,bottom,left)+(showing?detailHeight:0);
        }
        @Override protected void layoutChildren(double x,double y,double width,double height) {
            double cellsHeight=Math.max(0,height-(showing?detailHeight:0));
            super.layoutChildren(x,y,width,cellsHeight);
            if(showing) {
                if(!getChildren().contains(detail)) getChildren().add(detail);
                detail.resizeRelocate(x,y+cellsHeight,Math.max(0,width),detailHeight);
            }
        }
    }
}
