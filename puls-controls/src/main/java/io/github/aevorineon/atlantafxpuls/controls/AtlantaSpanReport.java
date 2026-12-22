/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;

/** 限 4096 槽的只读原生跨行列报表，不是 TableView 皮肤。 */
public final class AtlantaSpanReport extends GridPane {
    public record Cell(int row, int column, int rowSpan, int columnSpan, String text, boolean heading) {
        public Cell {
            if (row < 0 || column < 0 || rowSpan <= 0 || columnSpan <= 0) {
                throw new IllegalArgumentException("无效的单元格范围");
            }
            Objects.requireNonNull(text);
        }
    }

    private final int rows;
    private final int columns;
    private List<Cell> cells = List.of();

    public AtlantaSpanReport(int rows, int columns) {
        if (rows <= 0 || columns <= 0 || (long) rows * columns > 4096) {
            throw new IllegalArgumentException("报表最多支持 4096 个位置");
        }
        this.rows = rows;
        this.columns = columns;
        getStyleClass().add("atp-span-report");
        setMinWidth(0);
        setHgap(1);
        setVgap(1);
        for (int y = 0; y < rows; y++) {
            var row = new RowConstraints();
            row.setMinHeight(30);
            getRowConstraints().add(row);
        }
        for (int x = 0; x < columns; x++) {
            var column = new ColumnConstraints();
            column.setPercentWidth(100.0 / columns);
            column.setHgrow(Priority.ALWAYS);
            getColumnConstraints().add(column);
        }
    }

    public List<Cell> getCells() {
        return cells;
    }

    public void setCells(Collection<Cell> definitions) {
        var next = List.copyOf(definitions);
        var seen = new boolean[rows * columns];
        for (var cell : next) {
            if (cell.row() >= rows || cell.column() >= columns || cell.rowSpan() > rows - cell.row()
                || cell.columnSpan() > columns - cell.column()) {
                throw new IllegalArgumentException("单元格跨出了报表范围");
            }
            for (int y = cell.row(); y < cell.row() + cell.rowSpan(); y++) {
                for (int x = cell.column(); x < cell.column() + cell.columnSpan(); x++) {
                    int slot = y * columns + x;
                    if (seen[slot]) {
                        throw new IllegalArgumentException("单元格范围不能重叠");
                    }
                    seen[slot] = true;
                }
            }
        }
        var entries = new ArrayList<Label>();
        for (var cell : next) {
            var label = new Label(cell.text());
            label.getStyleClass().add(cell.heading() ? "atp-span-heading" : "atp-span-cell");
            label.setWrapText(true);
            label.setPadding(new Insets(4, 8, 4, 8));
            label.setMinSize(0, 0);
            label.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            setConstraints(label, cell.column(), cell.row(), cell.columnSpan(), cell.rowSpan());
            entries.add(label);
        }
        getChildren().setAll(entries);
        cells = next;
    }
}
