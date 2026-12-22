/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page.plus;

import atlantafx.base.controls.ModalPane;
import atlantafx.base.controls.Spin;
import atlantafx.base.theme.Styles;
import atlantafx.sampler.layout.ApplicationWindow;
import atlantafx.spins.BarsScaleSpin;
import io.github.aevorineon.atlantafxplus.controls.PlusLoading;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/** 真实模态层与同页模拟加载；无网络或文件依赖。 */
final class FeedbackPanels {
    private final ModalPane modal = new ModalPane();
    private Node opener;

    FeedbackPanels() {
        modal.setId("plus-feedback-modal");
        modal.displayProperty().addListener((_, wasShown, shown) -> {
            if (wasShown && !shown) {
                Node source = opener;
                opener = null;
                if (source != null) Platform.runLater(() -> {
                    if (!modal.isDisplay() && source.getScene() != null) source.requestFocus();
                });
            }
        });
        modal.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (modal.isDisplay() && event.getCode() == KeyCode.ESCAPE && modal.getContent() != null) {
                modal.hide(true);
                event.consume();
            }
        });
    }

    ModalPane pane() { return modal; }

    void closeOnDetach() {
        if (modal.isDisplay()) modal.hide(true);
    }

    void show(Node content, Node trigger, Node focus, Side edge, boolean persistent) {
        if (modal.isDisplay()) return;
        opener = trigger;
        modal.setPersistent(persistent);
        modal.setAlignment(edge == null ? Pos.CENTER : switch (edge) {
            case TOP -> Pos.TOP_CENTER;
            case RIGHT -> Pos.CENTER_RIGHT;
            case BOTTOM -> Pos.BOTTOM_CENTER;
            case LEFT -> Pos.CENTER_LEFT;
        });
        modal.usePredefinedTransitionFactories(edge);
        modal.show(content);
        Platform.runLater(() -> {
            if (modal.isDisplay() && modal.getContent() == content) focus.requestFocus();
        });
    }

    //snippet_1:start
    Node directions() {
        var shortcuts = new FlowPane(8, 8);
        var selected = new Label("尚未保存参数");
        selected.setWrapText(true);
        selected.setId("plus-feedback-edge-value");
        for (Side side : List.of(Side.TOP, Side.RIGHT, Side.BOTTOM, Side.LEFT)) {
            var name = switch (side) {
                case TOP -> "顶部";
                case RIGHT -> "右侧";
                case BOTTOM -> "底部";
                case LEFT -> "左侧";
            };
            var id = side.name().toLowerCase(java.util.Locale.ROOT);
            var open = button(name + "弹出", "edge-" + id);
            open.setOnAction(_ -> {
                var command = new Menu("操作");
                var suggestions = new MenuItem("填入示例");
                var clear = new MenuItem("清空输入");
                var input = new TextField();
                input.setId("plus-feedback-edge-input");
                input.setPromptText("输入待保存的内容");
                suggestions.setOnAction(_e -> input.setText(name + "参数"));
                clear.setOnAction(_e -> input.clear());
                command.getItems().setAll(suggestions, clear);
                var menu = new MenuBar(command);
                menu.setId("plus-feedback-edge-menu");
                menu.setUseSystemMenuBar(false);
                var caption = new Label(name + "工作面板");
                caption.getStyleClass().add(Styles.TITLE_3);
                var description = new Label("菜单可填入示例或清空；输入和保存仅在这张演示页生效。");
                description.setWrapText(true);
                var fieldLabel = new Label("参数");
                fieldLabel.setLabelFor(input);
                var save = button("保存", "edge-save");
                save.getStyleClass().addAll(Styles.ACCENT, "plus-feedback-action");
                save.disableProperty().bind(input.textProperty().map(String::isBlank));
                save.setOnAction(_e -> {
                    selected.setText(name + "已保存：" + input.getText().strip());
                    modal.hide(true);
                });
                input.setOnAction(_e -> { if (!save.isDisabled()) save.fire(); });
                var dismiss = button("取消", "edge-cancel");
                dismiss.getStyleClass().add("plus-feedback-action");
                dismiss.setOnAction(_e -> modal.hide(true));
                var surface = new VBox(11, caption, menu, description, fieldLabel, input, new FlowPane(8, 8, save, dismiss));
                surface.setId("plus-feedback-edge-panel");
                surface.getStyleClass().addAll("plus-feedback-edge-panel", "plus-feedback-" + id);
                surface.setMinWidth(0);
                surface.setMinHeight(Region.USE_PREF_SIZE);
                if (side == Side.LEFT || side == Side.RIGHT) {
                    surface.setPrefWidth(Math.max(220, Math.min(336, modal.getWidth() - 24)));
                    surface.setMaxWidth(Region.USE_PREF_SIZE);
                    surface.setMaxHeight(Double.MAX_VALUE);
                } else {
                    surface.setMaxWidth(Double.MAX_VALUE);
                    surface.setMaxHeight(Region.USE_PREF_SIZE);
                }
                // 首末控件间循环，为键盘用户限制焦点到当前工作面板。
                surface.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                    if (event.getCode() == KeyCode.TAB && surface.getScene() != null) {
                        Node owner = surface.getScene().getFocusOwner();
                        if (!event.isShiftDown() && owner == dismiss) {
                            menu.requestFocus();
                            event.consume();
                        } else if (event.isShiftDown() && owner == menu) {
                            dismiss.requestFocus();
                            event.consume();
                        }
                    }
                });
                show(surface, open, input, side, false);
            });
            shortcuts.getChildren().add(open);
        }
        return new VBox(8, shortcuts, selected);
    }
    //snippet_1:end

    //snippet_2:start
    static Node progressStyles() {
        var caption = new Label("样式与状态 · 同一百分比同时以文字和图形呈现");
        caption.setWrapText(true);
        var neutral = meter(0.34, "已准备 34%", "compact");
        var success = meter(1.0, "已完成 100%", "success");
        var warning = meter(0.68, "等待确认 68%", "warning");
        var danger = meter(0.52, "已中断 52%", "danger");
        var ring = new ProgressIndicator(0.72);
        ring.setId("plus-feedback-progress-ring");
        ring.setAccessibleText("圆环进度 72%");
        ring.setPrefSize(72, 72);
        ring.setMaxSize(72, 72);
        var indeterminate = meter(ProgressIndicator.INDETERMINATE_PROGRESS, "正在统计 · 进度未知", "unknown");
        var rows = new VBox(9, caption, neutral, success, warning, danger, new HBox(14, ring, new Label("圆环 · 72%")), indeterminate);
        rows.getStyleClass().add("plus-feedback-variants");
        return rows;
    }

    private static Node meter(double amount, String text, String variant) {
        var status = new Label(text);
        var bar = new ProgressBar(amount);
        bar.getStyleClass().addAll("plus-feedback-variant-bar", "plus-feedback-meter-" + variant);
        bar.setId("plus-feedback-meter-" + variant);
        bar.setAccessibleText(text);
        bar.setMaxWidth(Double.MAX_VALUE);
        return new VBox(3, status, bar);
    }
    //snippet_2:end

    //snippet_3:start
    Node fullLoader() {
        var open = button("模拟全窗口加载", "fullscreen-loading-open");
        var result = new Label("等待开始");
        result.setId("plus-feedback-fullscreen-loading-result");
        result.setWrapText(true);
        final PlusLoading[] active = {null};
        open.setOnAction(_ -> {
            if (active[0] != null || open.getScene() == null) return;
            // 使用原窗口的内容容器，同时覆盖导航、顶部操作和正文，不创建新的窗口。
            var existing = open.getScene().getRoot().lookup("#" + ApplicationWindow.MAIN_MODAL_ID);
            if (!(existing instanceof ModalPane global) || global.isDisplay()
                || !(global.getParent() instanceof StackPane body)) return;
            var work = new PauseTransition(Duration.seconds(3));
            var done = new boolean[1];
            var overlay = PlusLoading.show(body, new PlusLoading.Options("正在准备工作区", true,
                null, null, "取消加载", () -> {
                    work.stop();
                    active[0] = null;
                    result.setText(done[0] ? "加载完成 · 已处理全部本地示例" : "已取消 · 未写入演示数据");
                }));
            overlay.mask().setId("plus-feedback-fullscreen-loading-mask");
            overlay.mask().lookup(".ap-loading-cancel").setId("plus-feedback-fullscreen-loading-stop");
            active[0] = overlay;
            result.setText("正在加载");
            work.setOnFinished(_e -> { done[0] = true; overlay.close(); });
            work.playFromStart();
        });
        open.sceneProperty().addListener((_, before, scene) -> {
            if (scene == null && active[0] != null) active[0].close();
        });
        return new VBox(9, open, result);
    }
    //snippet_3:end

    //snippet_4:start
    static Node dataLoader() {
        var table = new TableView<String>();
        table.setId("plus-feedback-loading-table");
        table.setMinHeight(180);
        table.setPrefHeight(194);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        var column = new TableColumn<String, String>("数据 · 本地演示");
        column.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue()));
        table.getColumns().setAll(List.of(column));
        table.getItems().setAll("初始记录 A", "初始记录 B");
        var host = new StackPane(table);
        var open = button("重新加载列表", "data-loading-open");
        var custom = new CheckBox("自定义文字、图形与颜色");
        custom.setId("plus-feedback-data-loading-custom");
        custom.setSelected(true);
        var result = new Label("当前显示已有数据");
        result.setId("plus-feedback-data-loading-result");
        result.setWrapText(true);
        open.setOnAction(_ -> {
            var work = new PauseTransition(Duration.seconds(2.65));
            var done = new boolean[1];
            boolean styled = custom.isSelected();
            var overlay = PlusLoading.show(host, new PlusLoading.Options(styled ? "正在读取示例表格" : "正在加载", true,
                styled ? () -> { var spin = new Spin(); spin.setSkin(new BarsScaleSpin(spin, 24)); return spin; } : null,
                styled ? Color.rgb(81, 113, 150, .45) : null, "停止", () -> {
                    work.stop();
                    open.setDisable(false);
                    result.setText(done[0] ? "更新完成 · 3 条记录" : "已停止 · 保留原有数据");
                    if (open.getScene() != null && open.getScene().getFocusOwner() == null) open.requestFocus();
                }));
            overlay.mask().setId("plus-feedback-data-loading-mask");
            overlay.mask().lookup(".ap-loading-cancel").setId("plus-feedback-data-loading-stop");
            result.setText("正在加载 · 仅覆盖下方列表");
            open.setDisable(true);
            overlay.mask().lookup(".ap-loading-cancel").requestFocus();
            work.setOnFinished(_e -> {
                table.getItems().setAll("更新记录 01", "更新记录 02", "更新记录 03");
                done[0] = true;
                overlay.close();
            });
            work.playFromStart();
        });
        return new VBox(9, new FlowPane(8, 8, open, custom, result), host);
    }
    //snippet_4:end

    private static Button button(String text, String id) {
        var button = new Button(text);
        button.setId("plus-feedback-" + id);
        return button;
    }

}
