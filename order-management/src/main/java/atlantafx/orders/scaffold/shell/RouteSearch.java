/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.shell;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;

/** 只接触当前可访问的注册路由，不搜索业务记录或隐式挂载页面。 */
final class RouteSearch extends VBox {
    private final TextField query = new TextField();
    private final ListView<AdminRoute> results = new ListView<>();

    RouteSearch(List<AdminRoute> allowed, Consumer<AdminRoute> open) {
        super(9);
        Objects.requireNonNull(open);
        setId("admin-route-search");
        getStyleClass().add("admin-route-search");
        query.setId("admin-route-search-query");
        query.setPromptText("搜索名称、分组或页面标识");
        query.setAccessibleText("搜索可访问的工作区页面");
        results.setId("admin-route-search-results");
        results.setAccessibleText("可访问的页面");
        var empty = new Label();
        empty.setId("admin-route-search-empty");
        empty.setWrapText(true);
        results.setPlaceholder(empty);
        results.setPrefHeight(214);
        results.setMinHeight(125);
        results.setItems(FXCollections.observableArrayList());
        results.setCellFactory(_ -> new ListCell<>() {
            @Override protected void updateItem(AdminRoute route, boolean blank) {
                super.updateItem(route, blank);
                setText(blank || route == null ? null : route.title() +
                    (route.group().isEmpty() ? "" : "  ·  " + route.group()));
            }
        });
        var hint = new Label("↑ / ↓ 选择 · Enter 打开 · Esc 关闭");
        hint.getStyleClass().add("orders-muted");
        getChildren().addAll(query, results, hint);

        Runnable update = () -> {
            String value = query.getText();
            results.getItems().setAll(matches(allowed, value));
            empty.setText(allowed.isEmpty() ? "当前身份没有可访问的页面。" :
                "没有匹配页面。可按名称、分组或页面标识重新搜索。");
            if (!results.getItems().isEmpty()) results.getSelectionModel().selectFirst();
        };
        query.textProperty().addListener((_, _, _) -> update.run());
        update.run();
        query.addEventFilter(KeyEvent.KEY_PRESSED, key -> {
            if (key.getCode() == KeyCode.DOWN || key.getCode() == KeyCode.UP) {
                int size = results.getItems().size();
                if (size > 0) {
                    int selected = results.getSelectionModel().getSelectedIndex();
                    int index = Math.clamp(selected + (key.getCode() == KeyCode.DOWN ? 1 : -1), 0, size - 1);
                    results.getSelectionModel().select(index);
                    results.scrollTo(index);
                }
                key.consume();
            }
        });
        query.setOnAction(_ -> openSelection(open));
        results.addEventFilter(KeyEvent.KEY_PRESSED, key -> {
            if (key.getCode() == KeyCode.ENTER) {
                openSelection(open);
                key.consume();
            }
        });
        results.setOnMouseClicked(event -> {
            if (event.getButton() != MouseButton.PRIMARY || event.getClickCount() != 2) return;
            javafx.scene.Node chosen = event.getPickResult().getIntersectedNode();
            while (chosen != null && !(chosen instanceof ListCell<?>)) chosen = chosen.getParent();
            if (chosen instanceof ListCell<?> cell && !cell.isEmpty()) openSelection(open);
        });
    }

    void focusSearch() { query.requestFocus(); }

    private void openSelection(Consumer<AdminRoute> open) {
        var route = results.getSelectionModel().getSelectedItem();
        if (route != null) open.accept(route);
    }

    static List<AdminRoute> matches(List<AdminRoute> allowed, String value) {
        String input = value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
        if (input.isEmpty()) return List.copyOf(allowed);
        var words = input.split("(?U)\\s+");
        return allowed.stream().filter(route -> {
            var caption = (route.title() + " " + route.group() + " " + route.id()).toLowerCase(Locale.ROOT);
            for (String word : words) if (!caption.contains(word)) return false;
            return true;
        }).toList();
    }
}
