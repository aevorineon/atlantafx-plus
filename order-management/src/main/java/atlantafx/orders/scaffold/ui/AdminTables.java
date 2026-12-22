/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.ui;

import io.github.aevorineon.atlantafxplus.controls.AtlantaTable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;
import javafx.beans.property.Property;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** 以 PLUS AtlantaTable 为底，快速组合只读行快照、局部筛选以及分页。 */
public final class AdminTables {
    private AdminTables() { }

    /** 不加容器、不改变表格 API，只为当前表格安装脚手架的主题边界。 */
    public static <T extends TableView<?>> T frame(T table) {
        FxScope.requireThread();
        Objects.requireNonNull(table, "table");
        AdminForms.style(table, "admin-table-boundary");
        return table;
    }

    public enum ResultState { ROWS, EMPTY, NO_MATCHES, FAILED }

    /** 当筛选属性拥有更长生命周期时，页面关闭时应调用 close 解绑。仅在 FX 线程使用。 */
    @FunctionalInterface
    public interface Filter extends AutoCloseable {
        @Override void close();
    }

    /** matcher 接收去除首尾空白、按 Locale.ROOT 转小写后的搜索词；空词匹配所有行。 */
    public record QueryOptions<S>(String prompt, int pageSize, BiPredicate<? super S, String> matcher) {
        public QueryOptions {
            Objects.requireNonNull(prompt, "prompt");
            Objects.requireNonNull(matcher, "matcher");
            if (pageSize < 1) throw new IllegalArgumentException("每页条数必须大于 0。");
        }
    }

    /** 适合不可变行对象。如果列值会就地变化，请改用 observableColumn。 */
    public static <S, V> TableColumn<S, V> column(String title, Function<? super S, ? extends V> value) {
        FxScope.requireThread();
        Objects.requireNonNull(value, "value");
        return observableColumn(title, row -> new ReadOnlyObjectWrapper<V>(value.apply(row)));
    }

    /** 直接使用 ViewModel 的可观察列值，不通过字符串属性反射。 */
    public static <S, V> TableColumn<S, V> observableColumn(String title,
            Function<? super S, ? extends ObservableValue<V>> value) {
        FxScope.requireThread();
        Objects.requireNonNull(value, "value");
        var column = new TableColumn<S, V>(Objects.requireNonNull(title, "title"));
        column.setCellValueFactory(cell -> value.apply(cell.getValue()));
        return column;
    }

    public static <S> AtlantaTable<S> table(List<? extends TableColumn<S, ?>> columns,
                                             ObservableList<S> rows) {
        FxScope.requireThread();
        var table = new AtlantaTable<S>();
        table.getColumns().setAll(List.copyOf(columns));
        table.setItems(Objects.requireNonNull(rows, "rows"));
        table.setPlaceholder(new Label("暂无记录"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        return frame(table);
    }

    public static <S> Query<S> query(List<? extends TableColumn<S, ?>> columns, QueryOptions<S> options) {
        FxScope.requireThread();
        return new Query<>(List.copyOf(columns), Objects.requireNonNull(options, "options"));
    }

    /**
     * 用于数量可控的本地数据。筛选、全量排序、截取页依次执行；只保留当前页的选中对象。
     * 加载远端分页时不要把服务端的一页塞入这个工具作为全量，直接使用 table 和自己的服务回调。
     */
    public static final class Query<S> {
        private final VBox root;
        private final AtlantaTable<S> table;
        private final TextField search = new TextField();
        private final Pagination page = new Pagination(1, 0);
        private final Label count = new Label();
        private final Button clear = new Button("清空条件");
        private final Button emptyAction = new Button("清空条件");
        private final Label emptyTitle = new Label();
        private final Label emptyHint = new Label();
        private final ComboBox<Integer> pageSizes = new ComboBox<>();
        private final Label sizeLabel = new Label("每页");
        private final ReadOnlyObjectWrapper<ResultState> resultState = new ReadOnlyObjectWrapper<>(ResultState.EMPTY);
        private final List<FilterBinding<S, ?>> filters = new ArrayList<>();
        private final ObservableList<S> rows = FXCollections.observableArrayList();
        private final ObservableList<S> visibleRows = FXCollections.observableArrayList();
        private final FilteredList<S> matching = new FilteredList<>(rows);
        private final SortedList<S> ranked = new SortedList<>(matching);
        private final QueryOptions<S> options;
        private Function<? super S, ?> rowKey;
        private String failureMessage;
        private Runnable retry;
        private int size;
        private boolean updating;

        private Query(List<TableColumn<S, ?>> columns, QueryOptions<S> options) {
            this.options = options;
            size = options.pageSize();
            table = AdminTables.table(columns, FXCollections.unmodifiableObservableList(visibleRows));
            // JavaFX 的排序列提供 Comparator；避免默认策略对当前页再次就地排序。
            table.setSortPolicy(_ -> true);
            ranked.comparatorProperty().bind(table.comparatorProperty());
            ranked.addListener((ListChangeListener<S>) _ -> repaint());
            page.currentPageIndexProperty().addListener((_, previous, current) -> repaint());
            page.setPageFactory(_ -> {
                var empty = new Region();
                empty.setMinSize(0, 0);
                empty.setPrefSize(0, 0);
                return empty;
            });
            page.setAccessibleText("查询结果页码");
            page.setMaxPageIndicatorCount(7);
            page.setMaxHeight(Region.USE_PREF_SIZE);
            page.setId("admin-query-pages");

            search.setId("admin-query-text");
            search.setPromptText(options.prompt());
            search.setAccessibleText(options.prompt());
            search.textProperty().addListener((_, prior, value) -> refreshFilters(true));
            clear.setId("admin-query-clear");
            clear.setOnAction(_ -> resetAndFocusSearch());
            var bar = new HBox(8, search, clear);
            bar.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(search, Priority.ALWAYS);
            VBox.setVgrow(table, Priority.ALWAYS);

            emptyTitle.getStyleClass().add("admin-query-empty-title");
            emptyHint.getStyleClass().add("admin-query-muted");
            emptyHint.setWrapText(true);
            emptyHint.setMaxWidth(380);
            emptyAction.setId("admin-query-empty-reset");
            var empty = new VBox(7, emptyTitle, emptyHint, emptyAction);
            empty.setAlignment(Pos.CENTER);
            AdminForms.style(empty, "admin-query-empty");
            table.setPlaceholder(empty);

            var glue = new Region();
            HBox.setHgrow(glue, Priority.ALWAYS);
            pageSizes.setId("admin-query-page-size");
            pageSizes.setAccessibleText("每页条数");
            pageSizes.setTooltip(new javafx.scene.control.Tooltip("每页条数"));
            sizeLabel.setLabelFor(pageSizes);
            pageSizes.valueProperty().addListener((_, prior, value) -> {
                if (!updating && value != null) setPageSize(value);
            });
            spot(pageSizes, false);
            spot(sizeLabel, false);
            count.getStyleClass().add("admin-query-muted");
            var bottom = new HBox(8, count, glue, sizeLabel, pageSizes);
            bottom.setAlignment(Pos.CENTER_LEFT);
            var footer = new VBox(4, bottom, page);
            root = new VBox(10, bar, table, footer);
            root.setMinWidth(0);
            root.getStyleClass().add("orders-admin-query");
            AdminForms.style(root, "admin-query-root");
            repaint();
        }

        public VBox view() { return root; }
        /** 允许调整样式、列等；不要更换 items 或 sortPolicy，这两项用于分页。 */
        public AtlantaTable<S> table() { return table; }
        public TextField searchField() { return search; }
        /** JavaFX 页索引从 0 开始；只有多页时显示且占位。 */
        public Pagination pagination() { return page; }
        public int getMatchingCount() { return failureMessage == null ? matching.size() : 0; }
        public int getPageSize() { return size; }
        public ReadOnlyObjectProperty<ResultState> resultStateProperty() { return resultState.getReadOnlyProperty(); }
        public ReadOnlyObjectProperty<S> selectedItemProperty() { return table.getSelectionModel().selectedItemProperty(); }

        /**
         * 与搜索一起筛选全量快照；默认值不过滤。筛选改变会返回第一页。
         * 条件发生变化时直接调用属性的 setter，不需要重新提交快照。
         */
        public <V> Filter addFilter(Property<V> value, V defaultValue,
                BiPredicate<? super S, ? super V> matcher) {
            FxScope.requireThread();
            var filter = new FilterBinding<S, V>(Objects.requireNonNull(value, "value"),
                defaultValue, Objects.requireNonNull(matcher, "matcher"), () -> refreshFilters(true));
            filters.add(filter);
            refreshFilters(true);
            return () -> {
                FxScope.requireThread();
                if (filters.remove(filter)) {
                    filter.detach();
                    refreshFilters(true);
                }
            };
        }

        /** 一次清除搜索词和所有已注册筛选，不清除排序、每页条数或数据。 */
        public void resetFilters() {
            FxScope.requireThread();
            updating = true;
            try {
                search.clear();
                filters.forEach(FilterBinding::reset);
            } finally { updating = false; }
            refreshFilters(true);
        }

        /** 为不可变记录指定稳定的标识；对象刷新后还在当前页时保持选中。 */
        public void setRowKey(Function<? super S, ?> key) {
            FxScope.requireThread();
            rowKey = Objects.requireNonNull(key, "key");
        }

        /** 按需启用每页条数选择器；无参数时隐藏，当前值保持不变。 */
        public void setPageSizes(int... sizes) {
            FxScope.requireThread();
            if (Arrays.stream(sizes).anyMatch(value -> value < 1))
                throw new IllegalArgumentException("每页条数必须大于 0。");
            updating = true;
            try {
                pageSizes.getItems().setAll(Arrays.stream(sizes)
                    .boxed().distinct().sorted().toList());
                syncPageSize();
                spot(pageSizes, sizes.length != 0);
                spot(sizeLabel, sizes.length != 0);
            } finally { updating = false; }
        }

        public void setPageSize(int size) {
            FxScope.requireThread();
            if (size < 1) throw new IllegalArgumentException("每页条数必须大于 0。");
            if (this.size == size) return;
            this.size = size;
            updating = true;
            try {
                syncPageSize();
                page.setCurrentPageIndex(0);
            } finally { updating = false; }
            repaint();
        }

        private void syncPageSize() {
            if (!pageSizes.getItems().isEmpty() && !pageSizes.getItems().contains(size)) {
                pageSizes.getItems().add(size);
                pageSizes.getItems().sort(Integer::compare);
            }
            pageSizes.setValue(size);
        }

        /** 暂停展示旧快照；允许重试，但不把读取失败误报为“暂无记录”。成功 replaceRows 后恢复。 */
        public void showLoadFailure(String message, Runnable retry) {
            FxScope.requireThread();
            failureMessage = Objects.requireNonNull(message, "message");
            this.retry = Objects.requireNonNull(retry, "retry");
            repaint();
        }

        private void resetAndFocusSearch() {
            resetFilters();
            search.requestFocus();
        }

        private String searchTerm() {
            return Objects.toString(search.getText(), "").strip().toLowerCase(Locale.ROOT);
        }

        private void refreshFilters(boolean firstPage) {
            if (updating) return;
            updating = true;
            try {
                var term = searchTerm();
                matching.setPredicate(row -> (term.isEmpty() || options.matcher().test(row, term))
                    && filters.stream().allMatch(filter -> filter.matches(row)));
                if (firstPage) page.setCurrentPageIndex(0);
            } finally { updating = false; }
            repaint();
        }

        /** 替换本地快照，不修改调用方的集合；刷新时尽量保持仍在当页的选择。 */
        public void replaceRows(Collection<? extends S> next) {
            FxScope.requireThread();
            var copy = List.copyOf(next);
            updating = true;
            try {
                failureMessage = null;
                retry = null;
                rows.setAll(copy);
            }
            finally { updating = false; }
            repaint();
        }

        private static <T> boolean sameRows(List<T> previous, List<T> next) {
            if (previous.size() != next.size()) return false;
            for (int i = 0; i < previous.size(); i++) if (previous.get(i) != next.get(i)) return false;
            return true;
        }

        private void repaint() {
            if (updating) return;
            ResultState state;
            updating = true;
            try {
                boolean hasFilters = !searchTerm().isEmpty() || filters.stream().anyMatch(FilterBinding::active);
                clear.setDisable(!hasFilters && Objects.toString(search.getText(), "").isEmpty());
                int hits = failureMessage == null ? ranked.size() : 0;
                state = failureMessage != null ? ResultState.FAILED : hits > 0 ? ResultState.ROWS
                    : hasFilters && !rows.isEmpty() ? ResultState.NO_MATCHES : ResultState.EMPTY;
                setPlaceholder(state);
                int pages = hits == 0 ? 1 : 1 + (hits - 1) / size;
                int index = Math.clamp(page.getCurrentPageIndex(), 0, pages - 1);
                page.setPageCount(pages);
                page.setCurrentPageIndex(index);
                page.setVisible(pages > 1);
                page.setManaged(pages > 1);
                int start = index * size;
                int end = start + Math.min(size, hits - start);
                var selected = table.getSelectionModel().getSelectedItem();
                List<S> slice = hits == 0 ? List.of() : ranked.subList(start, end);
                if (!sameRows(visibleRows, slice)) {
                    visibleRows.setAll(slice);
                    if (selected != null) {
                        int selectedIndex = selectedIndex(selected);
                        if (selectedIndex >= 0) table.getSelectionModel().clearAndSelect(selectedIndex);
                        else table.getSelectionModel().clearSelection();
                    }
                }
                var total = hasFilters && failureMessage == null && hits != rows.size() ? "（全部 " + rows.size() + " 条）" : "";
                count.setText(state == ResultState.FAILED ? "读取失败"
                    : hits == 0 ? "共 0 条" + total : "共 " + hits + " 条" + total + " · 当前 " + (start + 1) + "–" + end + " 条");
            } finally { updating = false; }
            resultState.set(state);
        }

        private int selectedIndex(S selected) {
            Object key = rowKey == null ? null : rowKey.apply(selected);
            if (key == null) return visibleRows.indexOf(selected);
            for (int i = 0; i < visibleRows.size(); i++) {
                if (Objects.equals(key, rowKey.apply(visibleRows.get(i)))) return i;
            }
            return -1;
        }

        private void setPlaceholder(ResultState state) {
            switch (state) {
                case ROWS, EMPTY -> {
                    emptyTitle.setText("暂无记录");
                    emptyHint.setText("数据添加后会显示在这里。");
                    emptyAction.setOnAction(null);
                    spot(emptyAction, false);
                }
                case NO_MATCHES -> {
                    emptyTitle.setText("没有符合条件的记录");
                    emptyHint.setText("调整关键词或清空筛选条件后重试。");
                    emptyAction.setText("清空条件");
                    emptyAction.setOnAction(_ -> resetAndFocusSearch());
                    spot(emptyAction, true);
                }
                case FAILED -> {
                    emptyTitle.setText("数据未载入");
                    emptyHint.setText(failureMessage);
                    emptyAction.setText("重试");
                    var action = retry;
                    emptyAction.setOnAction(_ -> action.run());
                    spot(emptyAction, true);
                }
            }
        }

        private static void spot(Region node, boolean visible) {
            node.setVisible(visible);
            node.setManaged(visible);
        }
    }

    private static final class FilterBinding<S, V> {
        private final Property<V> property;
        private final V defaultValue;
        private final BiPredicate<? super S, ? super V> matcher;
        private final ChangeListener<V> listener;

        FilterBinding(Property<V> property, V defaultValue, BiPredicate<? super S, ? super V> matcher, Runnable changed) {
            this.property = property;
            this.defaultValue = defaultValue;
            this.matcher = matcher;
            listener = (_, previous, next) -> changed.run();
            property.addListener(listener);
        }

        boolean active() { return !Objects.equals(property.getValue(), defaultValue); }
        boolean matches(S row) { return !active() || matcher.test(row, property.getValue()); }
        void reset() { property.setValue(defaultValue); }
        void detach() { property.removeListener(listener); }
    }
}
