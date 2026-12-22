package io.github.aevorineon.atlantafxplus.controls;

import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 页脚按原生可见叶列顺序排列，与列宽同步。
 * 放在约束宽度的表格正下方，不启用水平平移。
 */
public final class TableColumnSummary<S> extends HBox implements AutoCloseable {
    private final TableView<S> table;
    private final Map<TableColumn<S,?>,ObservableValue<String>> values=new IdentityHashMap<>();
    private final ListChangeListener<TableColumn<S,?>> colChange=ignored->rebuild();
    private boolean closed;

    public TableColumnSummary(TableView<S> table) {
        this.table=Objects.requireNonNull(table,"table");
        getStyleClass().add("atp-table-column-summary");
        setMinHeight(32);
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);
        setFillHeight(true);
        setAlignment(Pos.CENTER_LEFT);
        var clip=new javafx.scene.shape.Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
        table.getVisibleLeafColumns().addListener(colChange);
        rebuild();
    }

    /** null 移除指定叶列的汇总提供器。 */
    public void setValue(TableColumn<S,?> column,ObservableValue<String> value) {
        if(closed) throw new IllegalStateException("Summary is closed");
        Objects.requireNonNull(column,"column");
        if(value==null) values.remove(column); else values.put(column,value);
        rebuild();
    }

    private void releaseLabels() {
        for(var node:getChildren()) if(node instanceof Label l) {
            l.textProperty().unbind();
            l.minWidthProperty().unbind();
            l.prefWidthProperty().unbind();
            l.maxWidthProperty().unbind();
        }
        getChildren().clear();
    }

    private void rebuild() {
        releaseLabels();
        for(var col:table.getVisibleLeafColumns()) {
            var label=new Label();
            label.getStyleClass().add("atp-table-summary-cell");
            label.setUserData(col);
            label.setPadding(new Insets(0,8,0,8));
            label.setMaxHeight(Double.MAX_VALUE);
            label.minWidthProperty().bind(col.widthProperty());
            label.prefWidthProperty().bind(col.widthProperty());
            label.maxWidthProperty().bind(col.widthProperty());
            var value=values.get(col);
            if(value!=null) label.textProperty().bind(value);
            getChildren().add(label);
        }
    }

    @Override public void close() {
        if(closed) return;
        closed=true;
        table.getVisibleLeafColumns().removeListener(colChange);
        releaseLabels();
        values.clear();
    }
}
