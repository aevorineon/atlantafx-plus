/* SPDX-License-Identifier: MIT */

import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.PopupWindow;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.List;

/** Renders the six native themes on JavaFX 27. Run with a real display or virtual X server. */
public final class ScaffoldPaletteProbe extends Application {
    private static final String[][] ANCHORS = {
        {"#eff5fc", "#ffffff", "#205d9d", "#ffffff", "#deecff"},
        {"#edf6f1", "#ffffff", "#17674c", "#ffffff", "#d0eedc"},
        {"#f6f1ea", "#fffefa", "#8a4b10", "#ffffff", "#f7e5c6"},
        {"#111a29", "#19263a", "#82b4fb", "#112440", "#273f63"},
        {"#191a1e", "#222328", "#c4a7f5", "#211633", "#3c3050"},
        {"#eef2fd", "#ffffff", "#7599e9", "#102049", "#dce8ff"}
    };

    private boolean passed;

    @Override
    public void start(Stage stage) {
        ThemeManager.useDefault();
        var button = new Button("Primary");
        button.getStyleClass().add(Styles.ACCENT);
        var input = new TextField("Editable value");
        var combo = new ComboBox<>(FXCollections.observableArrayList("One", "Two"));
        combo.getSelectionModel().selectFirst();
        var table = new TableView<>(FXCollections.observableArrayList("Selected", "Normal"));
        var col = new TableColumn<String, String>("Row");
        col.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue()));
        col.setCellFactory(_ -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
            }
        });
        table.getColumns().add(col);
        table.getSelectionModel().selectFirst();
        var root = new VBox(10, button, input, combo, table);
        root.setFocusTraversable(true);
        stage.setScene(new Scene(root, 540, 380));
        stage.show();

        Platform.runLater(() -> {
            try {
                List<Theme> themes = ScaffoldThemes.all();
                check(themes.size() == ANCHORS.length, "theme count");
                for (int i = 0; i < themes.size(); i++) {
                    Theme theme = themes.get(i);
                    ThemeManager.instance().setTheme(theme);
                    root.requestFocus();
                    root.applyCss();
                    root.layout();
                    var row = (TableRow<?>) table.lookupAll(".table-row-cell").stream()
                        .filter(node -> node instanceof TableRow<?> data && data.isSelected()).findFirst().orElseThrow();
                    requireColor(bg(root), ANCHORS[i][0], "canvas");
                    requireColor(bg(input), ANCHORS[i][1], "field surface");
                    requireColor(bg(button), ANCHORS[i][2], "primary button");
                    requireColor((Color) button.getTextFill(), ANCHORS[i][3], "primary foreground");
                    requireColor(bg(row), ANCHORS[i][4], "selected row");

                    combo.show();
                    PopupWindow popup = Window.getWindows().stream()
                        .filter(window -> window instanceof PopupWindow && window.isShowing())
                        .map(PopupWindow.class::cast).findFirst().orElseThrow();
                    var popupRoot = popup.getScene().getRoot();
                    popupRoot.applyCss();
                    popupRoot.layout();
                    var popupList = (Region) popupRoot.lookup(".list-view");
                    check(popupList != null, "native ComboBox popup " + theme.getName());
                    requireColor(bg(popupList), ANCHORS[i][0], "ComboBox popup surface");
                    combo.hide();
                    System.out.println("PASS native palette " + theme.getName());
                }
                passed = true;
            } catch (Throwable failure) {
                failure.printStackTrace();
            } finally {
                stage.close();
                Platform.exit();
            }
        });
    }

    private static Color bg(Region region) {
        return (Color) region.getBackground().getFills().getLast().getFill();
    }

    private static void requireColor(Color actual, String expected, String label) {
        check(Color.web(expected).equals(actual), label + " expected " + expected + ", got " + actual);
    }

    private static void check(boolean actual, String message) {
        if (!actual) {
            throw new AssertionError(message);
        }
    }

    @Override
    public void stop() {
        if (!passed) {
            System.exit(1);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
