/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.samples;

import io.github.aevorineon.atlantafxpuls.controls.PulsScrollBars;
import io.github.aevorineon.atlantafxpuls.controls.PulsScrollBars.Family;
import io.github.aevorineon.atlantafxpuls.controls.PulsScrollBars.Options;
import io.github.aevorineon.atlantafxpuls.controls.PulsScrollBars.Style;
import io.github.aevorineon.atlantafxpuls.controls.PulsScrollBars.Visibility;
import java.util.List;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** 通过真实滚动、鼠标和键盘比较不同控件的滚动条策略。 */
public final class ScrollBarExamples {
    private ScrollBarExamples() {}

    public static List<PulsExample> examples() {
        return List.of(
            new PulsExample("scrollbars-scope", "同一场景，分类型配置",
                "弹出独立测试窗口。滚动面板始终可见；虚拟列表仍可滚轮滚动；多行文本在鼠标或焦点进入后显示。",
                ScrollBarExamples::scopeExample, ScrollBarExamples.class, 1),
            new PulsExample("scrollbars-layout", "悬停或键盘焦点显示",
                "将鼠标移入或用 Tab 聚焦，滚动条出现；离开并失焦后隐藏。切换前后视口宽度不跳动。",
                ScrollBarExamples::hoverExample, ScrollBarExamples.class, 2),
            new PulsExample("scrollbars-override", "单控件优先与恢复",
                "局部覆盖优先于场景规则。切换显示策略与宽度预设，或恢复当前场景行为。",
                ScrollBarExamples::localExample, ScrollBarExamples.class, 3)
        );
    }

    //snippet_1:start
    private static Node scopeExample() {
        var button = new Button("打开分类型滚动窗口");
        button.setOnAction(_ -> {
            var sample = new Stage();
            if (button.getScene() != null && button.getScene().getWindow() != null) {
                sample.initOwner(button.getScene().getWindow());
            }
            sample.setTitle("滚动条按类型配置");
            var pane = panel();
            var list = records();
            var text = new TextArea(String.join("\n", list.getItems()));
            text.setPrefRowCount(5);
            var root = new VBox(10, new Label("ScrollPane：始终显示"), pane,
                new Label("ListView：滚动条隐藏"), list,
                new Label("TextArea：鼠标或焦点进入时显示"), text);
            root.setPadding(new Insets(14));
            var scene = new Scene(root, 500, 535);
            var settings = PulsScrollBars.install(scene)
                .set(Family.SCROLL_PANE, new Options(Visibility.ALWAYS, Style.COMFORTABLE))
                .set(Family.LIST_VIEW, new Options(Visibility.HIDDEN, Style.THEME))
                .set(Family.TEXT_AREA, new Options(Visibility.HOVER_OR_FOCUS, Style.MINIMAL));
            sample.setOnHidden(_event -> settings.close());
            sample.setScene(scene);
            sample.show();
        });
        return button;
    }
    //snippet_1:end

    //snippet_2:start
    private static Node hoverExample() {
        var pane = panel();
        pane.setFocusTraversable(true);
        PulsScrollBars.setLocal(pane, new Options(Visibility.HOVER_OR_FOCUS, Style.MINIMAL));
        var leave = new Button("移开焦点");
        return new VBox(9, pane, leave);
    }
    //snippet_2:end

    //snippet_3:start
    private static Node localExample() {
        var list = records();
        var visibility = new ComboBox<Visibility>();
        visibility.getItems().setAll(Visibility.values());
        visibility.setValue(Visibility.ALWAYS);
        var preset = new ComboBox<Style>();
        preset.getItems().setAll(Style.values());
        preset.setValue(Style.COMFORTABLE);
        Runnable apply = () -> PulsScrollBars.setLocal(list, new Options(visibility.getValue(), preset.getValue()));
        visibility.setOnAction(_ -> apply.run());
        preset.setOnAction(_ -> apply.run());
        var inherit = new Button("取消局部覆盖");
        inherit.setOnAction(_ -> PulsScrollBars.clearLocal(list));
        apply.run();
        return new VBox(9, new FlowPane(8, 8, visibility, preset, inherit), list);
    }
    //snippet_3:end

    private static ScrollPane panel() {
        var contents = new VBox(8);
        contents.setPadding(new Insets(8));
        for (int i = 1; i <= 28; i++) {
            var row = new Label("可滚动的内容项 " + i);
            row.setMinHeight(22);
            contents.getChildren().add(row);
        }
        var pane = new ScrollPane(contents);
        pane.setFitToWidth(true);
        pane.setPrefViewportHeight(122);
        pane.setPrefHeight(126);
        pane.setMinHeight(126);
        return pane;
    }

    private static ListView<String> records() {
        var list = new ListView<String>();
        for (int i = 1; i <= 80; i++) list.getItems().add("记录 " + i);
        list.setPrefHeight(126);
        list.setMinHeight(126);
        return list;
    }
}

