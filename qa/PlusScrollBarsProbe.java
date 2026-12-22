/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxplus.controls.PlusScrollBars;
import io.github.aevorineon.atlantafxplus.controls.PlusScrollBars.Family;
import io.github.aevorineon.atlantafxplus.controls.PlusScrollBars.Options;
import io.github.aevorineon.atlantafxplus.controls.PlusScrollBars.Style;
import io.github.aevorineon.atlantafxplus.controls.PlusScrollBars.Visibility;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;

/** Linux Xorg: 原生滚轮、Tab/键盘、局部覆盖、六类控件和跨场景隔离。 */
public final class PlusScrollBarsProbe {
    private static Stage stage;
    private static Stage otherStage;
    private static Scene scene;
    private static VBox root;
    private static Button focusSink;
    private static ScrollPane pane;
    private static TextArea area;
    private static ListView<String> list;
    private static TreeView<String> tree;
    private static TableView<String> table;
    private static TreeTableView<String> treeTable;
    private static ScrollPane secondPane;
    private static ScrollBar standalone;
    private static PlusScrollBars.Scope config;
    private static Robot robot;

    public static void main(String[] argv) throws Exception {
        var ready = new CountDownLatch(1);
        Platform.startup(ready::countDown);
        check(ready.await(20, TimeUnit.SECONDS), "JavaFX 启动");
        try {
            fx(() -> { setup(argv); return null; });
            testVisibility();
            testPointerOnly();
            testOwnership();
            System.out.println("PLUS_SCROLL_BARS_PASS: scoped families, mouse/keyboard, sizing, overrides, no cross-scene leaks");
        } finally {
            fx(() -> {
                if (otherStage != null) otherStage.close();
                if (stage != null) stage.close();
                return null;
            });
            Platform.exit();
        }
    }

    private static void setup(String[] argv) {
        if (argv.length > 0) Application.setUserAgentStylesheet(Path.of(argv[0]).toUri().toString());
        stage = new Stage();
        pane = longPane();
        pane.setFocusTraversable(true);
        area = new TextArea("可滚动文本和很长的一行\n".repeat(80));
        area.setPrefSize(255, 140);
        list = new ListView<>();
        list.setPrefSize(255, 140);
        for (int i = 0; i < 120; i++) list.getItems().add("记录 " + i);
        var firstTree = new TreeItem<>("根");
        firstTree.setExpanded(true);
        var secondTree = new TreeItem<>("根");
        secondTree.setExpanded(true);
        table = new TableView<>();
        table.setPrefSize(255, 145);
        var value = new TableColumn<String, String>("字段");
        value.setPrefWidth(320);
        value.setCellValueFactory(e -> new SimpleStringProperty(e.getValue()));
        table.getColumns().add(value);
        treeTable = new TreeTableView<>(secondTree);
        treeTable.setPrefSize(255, 145);
        var node = new TreeTableColumn<String, String>("值");
        node.setCellValueFactory(e -> new SimpleStringProperty(e.getValue().getValue()));
        treeTable.getColumns().add(node);
        for (String item : list.getItems()) {
            firstTree.getChildren().add(new TreeItem<>(item));
            secondTree.getChildren().add(new TreeItem<>(item));
            table.getItems().add(item);
        }
        tree = new TreeView<>(firstTree);
        tree.setPrefSize(255, 145);
        standalone = new ScrollBar();
        standalone.setOrientation(Orientation.VERTICAL);
        standalone.setPrefHeight(95);
        focusSink = new Button("移开焦点");
        root = new VBox(8, new HBox(8, pane, area, list), new HBox(8, table, tree, treeTable),
            new HBox(8, focusSink, standalone));
        scene = new Scene(root, 800, 420);
        config = PlusScrollBars.install(scene)
            .set(Family.SCROLL_PANE, new Options(Visibility.HOVER_OR_FOCUS, Style.COMFORTABLE))
            .set(Family.TEXT_AREA, new Options(Visibility.ALWAYS, Style.MINIMAL))
            .set(Family.LIST_VIEW, new Options(Visibility.HIDDEN, Style.MINIMAL))
            .set(Family.TABLE_VIEW, new Options(Visibility.ALWAYS, Style.COMFORTABLE))
            .set(Family.TREE_VIEW, new Options(Visibility.HIDDEN, Style.THEME))
            .set(Family.TREE_TABLE_VIEW, new Options(Visibility.ALWAYS, Style.MINIMAL))
            .set(Family.SCROLL_BAR, new Options(Visibility.ALWAYS, Style.MINIMAL));
        check(config == PlusScrollBars.install(scene), "重复安装应复用同一个配置");
        stage.setScene(scene);
        stage.setX(30);
        stage.setY(30);
        stage.show();
        stage.requestFocus();
        robot = new Robot();
        layout();
        focusSink.requestFocus();
        var b = focusSink.localToScreen(focusSink.getBoundsInLocal());
        robot.mouseMove(b.getCenterX(), b.getCenterY());
    }

    private static void testVisibility() throws Exception {
        eventually(() -> vertical(pane).getOpacity() < .01, "ScrollPane 空闲隐藏");
        double width = fx(() -> pane.getViewportBounds().getWidth());
        fx(() -> {
            check(vertical(area).getOpacity() == 1 && vertical(area).getScaleY() == 1, "TextArea 独立");
            check(vertical(list).getOpacity() == 0 && vertical(list).getScaleY() == 0, "ListView 隐藏");
            check(vertical(tree).getOpacity() == 0 && vertical(tree).getScaleY() == 0, "TreeView 隐藏");
            check(vertical(table).getOpacity() == 1 && vertical(treeTable).getOpacity() == 1, "表格族开启");
            check(horizontal(table).getOpacity() == 1, "横向滚动条同样受管理");
            close(vertical(table).getPrefWidth(), 14, "TableView 舒适宽度");
            close(vertical(area).getPrefWidth(), 8, "TextArea 紧凑宽度");
            close(vertical(treeTable).getPrefWidth(), 8, "TreeTableView 独立宽度");
            close(standalone.getPrefWidth(), 8, "独立 ScrollBar");
            moveInside(pane);
            return null;
        });
        eventually(() -> vertical(pane).getOpacity() == 1, "实际悬停后显示");
        fx(() -> {
            close(pane.getViewportBounds().getWidth(), width, "悬停不应改动视口宽度");
            robot.mouseWheel(5);
            return null;
        });
        eventually(() -> pane.getVvalue() > 0, "原生滚轮仍然工作");
        fx(() -> { moveInside(focusSink); return null; });
        eventually(() -> vertical(pane).getOpacity() == 0, "鼠标离开且失焦后隐藏");
        fx(() -> {
            robot.mouseClick(MouseButton.PRIMARY);
            robot.keyType(KeyCode.TAB);
            return null;
        });
        // 最后一行按钮之后还有视觉上存在但不默认参与 Tab 的独立滚动条。
        eventually(() -> pane.isFocused() && vertical(pane).getOpacity() == 1, "实际 Tab 导航触发显示");
        fx(() -> {
            config.set(Family.SCROLL_PANE, new Options(Visibility.HIDDEN, Style.COMFORTABLE));
            layout();
            check(vertical(pane).getOpacity() == 0, "隐藏在聚焦时依然生效");
            pane.setVvalue(0);
            robot.keyType(KeyCode.PAGE_DOWN);
            return null;
        });
        eventually(() -> pane.getVvalue() > 0, "隐藏后仍可用键盘滚动");
        fx(() -> { moveInside(list); robot.mouseWheel(8); return null; });
        eventually(() -> list.lookupAll(".list-cell").stream().anyMatch(
            n -> n instanceof javafx.scene.control.ListCell<?> c && c.getIndex() >= 9 && c.isVisible() && !c.isEmpty()),
            "虚拟列表关闭滚动条后仍可真实滚动");
    }

    private static void testPointerOnly() throws Exception {
        fx(() -> {
            config.set(Family.SCROLL_PANE, new Options(Visibility.HOVER, Style.COMFORTABLE));
            moveInside(focusSink);
            robot.mouseClick(MouseButton.PRIMARY);
            return null;
        });
        eventually(() -> focusSink.isFocused(), "真实鼠标焦点");
        fx(() -> {
            pane.requestFocus();
            return null;
        });
        eventually(() -> pane.isFocused() && !pane.isFocusVisible() && vertical(pane).getOpacity() == 0,
            "仅悬停模式不会因普通鼠标焦点一直保留滚动条");
        fx(() -> { moveInside(pane); return null; });
        eventually(() -> vertical(pane).getOpacity() == 1, "仅悬停显示");
        fx(() -> { moveInside(focusSink); return null; });
        eventually(() -> vertical(pane).getOpacity() == 0, "仅悬停模式移开即隐藏");
        fx(() -> { robot.mouseClick(MouseButton.PRIMARY); robot.keyType(KeyCode.TAB); return null; });
        eventually(() -> pane.isFocused() && pane.isFocusVisible() && vertical(pane).getOpacity() == 1,
            "仅悬停模式的真 Tab 可见性");
        fx(() -> {
            config.set(Family.SCROLL_PANE, new Options(Visibility.HIDDEN, Style.COMFORTABLE));
            return null;
        });
    }

    private static void testOwnership() throws Exception {
        fx(() -> {
            PlusScrollBars.setLocal(list, new Options(Visibility.ALWAYS, Style.COMFORTABLE));
            layout();
            check(vertical(list).getOpacity() == 1, "局部覆盖可见");
            close(vertical(list).getPrefWidth(), 14, "局部覆盖宽度");
            check(vertical(tree).getOpacity() == 0, "局部覆盖不影响其他控件");
            PlusScrollBars.clearLocal(list);
            layout();
            check(vertical(list).getOpacity() == 0, "清除局部覆盖恢复场景规则");
            secondPane = longPane();
            otherStage = new Stage();
            otherStage.setX(860);
            otherStage.setY(30);
            otherStage.setScene(new Scene(new VBox(secondPane), 250, 180));
            otherStage.show();
            otherStage.getScene().getRoot().applyCss();
            otherStage.getScene().getRoot().layout();
            check(vertical(secondPane).getOpacity() > .01 && vertical(secondPane).getScaleX() == 1,
                "没有配置的另一场景不隐藏");
            otherStage.close();
            var replacement = longPane();
            var next = new VBox(replacement);
            scene.setRoot(next);
            next.applyCss();
            next.layout();
            check(vertical(replacement).getOpacity() == 0, "换根节点后仍配置新控件");
            check(!pane.getStyleClass().contains("plus-scroll-host"), "旧场景根的标记已恢复");
            scene.setRoot(root);
            root.applyCss();
            root.layout();
            config.close();
            layout();
            check(vertical(pane).getScaleY() == 1 && vertical(list).getOpacity() > .01,
                "关闭场景策略恢复宿主外观");
            check(scene.getStylesheets().stream().noneMatch(url -> url.endsWith("/scrollbars.css")),
                "关闭已移除本次安装的样式表");
            check(PlusScrollBars.install(scene) != config, "关闭后可以重新安装");
            return null;
        });
    }

    private static ScrollPane longPane() {
        var content = new VBox();
        for (int i = 0; i < 100; i++) content.getChildren().add(new Button("内容 " + i));
        var result = new ScrollPane(content);
        result.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        result.setPrefSize(255, 140);
        return result;
    }

    private static ScrollBar vertical(Node owner) {
        return bar(owner, Orientation.VERTICAL);
    }

    private static ScrollBar horizontal(Node owner) {
        return bar(owner, Orientation.HORIZONTAL);
    }

    private static ScrollBar bar(Node owner, Orientation orientation) {
        return owner.lookupAll(".scroll-bar").stream().filter(ScrollBar.class::isInstance)
            .map(ScrollBar.class::cast).filter(s -> s.getOrientation() == orientation && s.isVisible())
            .findFirst().orElseThrow(() -> new AssertionError("缺少 " + owner.getClass().getSimpleName() + " " + orientation));
    }

    private static void moveInside(Node node) {
        Bounds bounds = node.localToScreen(node.getBoundsInLocal());
        robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
    }

    private static void layout() {
        root.applyCss();
        root.layout();
    }

    private static void eventually(Callable<Boolean> test, String text) throws Exception {
        for (int i = 0; i < 100; i++) {
            if (fx(test)) return;
            Thread.sleep(30);
        }
        throw new AssertionError(text);
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        var result = new FutureTask<T>(action);
        Platform.runLater(result);
        return result.get(12, TimeUnit.SECONDS);
    }

    private static void check(boolean result, String text) {
        if (!result) throw new AssertionError(text);
    }

    private static void close(double seen, double expected, String text) {
        check(Math.abs(seen - expected) < .5, text + ": " + seen + " != " + expected);
    }
}

