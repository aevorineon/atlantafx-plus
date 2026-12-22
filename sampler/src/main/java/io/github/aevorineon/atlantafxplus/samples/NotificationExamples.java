/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.samples;

import io.github.aevorineon.atlantafxplus.controls.PlusTrayNotification;
import io.github.aevorineon.atlantafxplus.controls.PlusNotification;
import io.github.aevorineon.atlantafxplus.controls.PlusNotification.Position;
import io.github.aevorineon.atlantafxplus.controls.PlusNotification.Tone;
import io.github.aevorineon.atlantafxplus.controls.SystemTrayNotifications;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.WindowEvent;
import javafx.util.Duration;
import java.util.List;
import java.util.function.Supplier;

/** 原生通知示例；不会导入未经信任的 HTML 或启动网络请求。 */
public final class NotificationExamples {
    private NotificationExamples() {}

    public static List<PlusExample> examples(String id) {
        return switch (id) {
            case "notification" -> List.of(
                e("basic", "基础用法", "比较默认 4500 毫秒与持续通知。", 1, NotificationExamples::basic),
                e("different-types", "不同类型", "五种语义状态；同方向的新通知自动堆叠。", 2, NotificationExamples::types),
                e("positioning", "四角位置", "通知在本示例宿主的四角显示，不遮住整个桌面。", 3, NotificationExamples::positions),
                e("offsetting", "自定义偏移", "修改全方向的边缘偏移，再尝试叠加两条。", 4, NotificationExamples::offsets),
                e("raw-html", "富文本正文（原生替代）", "JavaFX TextFlow 显示可信的样式化文本，不执行 HTML。", 5, NotificationExamples::rich),
                e("use-vnode", "自定义正文节点", "使用 JavaFX 节点工厂创建每条通知自己的内容。", 6, NotificationExamples::node),
                e("progress-bar", "剩余时间", "实时进度与通知定时器同步，鼠标悬浮暂停。", 7, NotificationExamples::progress),
                e("no-close", "隐藏关闭按钮", "通知可自动关闭，也可通过句柄关闭。", 8, NotificationExamples::noClose)
            );
            case "tray-notification" -> List.of(
                e("desktop-types", "五种桌面通知", "Primary 与 Info 共用信息图标，分别用蓝色与灰色。", 15, NotificationExamples::desktopTypes),
                e("desktop-life", "桌面通知生命周期", "应用以外的屏幕角落支持定时或持续显示。", 11, NotificationExamples::desktop),
                e("desktop-animation", "桌面通知动画", "可选滑入、淡入、弹出或禁用动画。", 12, NotificationExamples::animation),
                e("desktop-custom", "自定义状态徽标", "可替换徽标内的图标及局部强调色。", 13, NotificationExamples::custom),
                e("system-tray", "系统托盘与回退", "授予系统消息显示权；不支持时回退到原生桌面角落。", 14, NotificationExamples::system)
            );
            default -> List.of();
        };
    }

    private static PlusExample e(String id, String title, String summary, int mark, Supplier<Node> create) {
        return new PlusExample(id, title, summary, create, NotificationExamples.class, mark);
    }

    private static class Demo {
        final StackPane host = new StackPane();
        final PlusNotification center;
        final FlowPane commands = new FlowPane(8, 8);
        final Label status = new Label();
        final VBox view = new VBox(10, commands, host, status);
        Demo() {
            host.setPrefHeight(270);
            host.setMinHeight(245);
            host.setStyle("-fx-border-color: -color-border-default; -fx-border-radius: 7;");
            var hint = new Label("通知区域");
            hint.setStyle("-fx-text-fill: -color-fg-muted;");
            host.getChildren().add(hint);
            center = PlusNotification.install(host);
            status.textProperty().bind(center.activeCountProperty().asString("当前提醒：%d"));
        }
        void button(String name, Runnable action) { commands.getChildren().add(NotificationExamples.button(name, action)); }
        Node result() { button("关闭全部", center::closeAll); return view; }
    }

    //snippet_1:start
    private static Node basic() {
        var d = new Demo();
        d.button("自动关闭", () -> d.center.show("保存成功", "通知默认在 4500 毫秒后关闭。"));
        d.button("持续显示", () -> d.center.show(new PlusNotification.Options("待办提醒",
            "这条通知等待手动关闭。", Tone.INFO, Position.TOP_RIGHT, Duration.ZERO)));
        return d.result();
    }
    //snippet_1:end

    //snippet_2:start
    private static Node types() {
        var d = new Demo();
        for (var tone : Tone.values()) d.button(tone.name(), () -> d.center.show(new PlusNotification.Options(
            tone.name(), "同一个宿主共享本方向的布局。", tone, Position.TOP_RIGHT, Duration.seconds(5))));
        return d.result();
    }
    //snippet_2:end

    //snippet_3:start
    private static Node positions() {
        var d = new Demo();
        for (var position : Position.values()) d.button(position.name(), () -> d.center.show(new PlusNotification.Options(
            position.name(), "保留四秒钟。", Tone.PRIMARY, position, Duration.seconds(4))));
        return d.result();
    }
    //snippet_3:end

    //snippet_4:start
    private static Node offsets() {
        var d = new Demo();
        var offset = new Slider(0, 65, 42);
        offset.setAccessibleText("通知距顶部的距离");
        d.commands.getChildren().add(offset);
        offset.valueProperty().addListener((_, old, value) -> d.center.updateOffsets(Position.TOP_RIGHT, value.doubleValue()));
        d.center.updateOffsets(Position.TOP_RIGHT, offset.getValue());
        d.button("按当前偏移显示", () -> d.center.show("偏移通知", "拖动滑块可观察活动通知的位置更新。"));
        return d.result();
    }
    //snippet_4:end

    //snippet_5:start
    private static Node rich() {
        var d = new Demo();
        d.button("打开富文本通知", () -> {
            var styled = new Text("重要：");
            styled.setStyle("-fx-font-weight: bold; -fx-fill: -color-accent-fg;");
            var details = new Text("原生 TextFlow 支持字体和颜色，无需解释 HTML。");
            details.setStyle("-fx-fill: -color-fg-default;");
            d.center.show(options("可信富文本", new TextFlow(styled, details), null, Duration.seconds(6), true, false, null));
        });
        return d.result();
    }
    //snippet_5:end

    //snippet_6:start
    private static Node node() {
        var d = new Demo();
        d.button("生成带操作的通知", () -> {
            Supplier<Node> createBody = () -> {
                var action = new Button("查看详情");
                var state = new Label("还未操作");
                action.setOnAction(_ -> state.setText("已查看"));
                return new VBox(6, state, action);
            };
            d.center.show(options("渲染原生节点", createBody.get(), new Label("★"),
                Duration.seconds(8), true, false, null));
        });
        return d.result();
    }
    //snippet_6:end

    //snippet_7:start
    private static Node progress() {
        var d = new Demo();
        d.button("显示进度", () -> d.center.show(options("定时通知", null, null, Duration.seconds(5),
            true, true, null)));
        return d.result();
    }
    //snippet_7:end

    //snippet_8:start
    private static Node noClose() {
        var d = new Demo();
        var current = new java.util.concurrent.atomic.AtomicReference<PlusNotification.Handle>();
        d.button("显示无关闭按钮", () -> current.set(d.center.show(options("没有关闭按钮", null, null,
            Duration.seconds(4), false, false, null))));
        d.button("关闭上一条", () -> { var handle = current.getAndSet(null); if (handle != null) handle.close(); });
        return d.result();
    }
    //snippet_8:end

    //snippet_11:start
    private static Node desktop() {
        var d = new Desktop();
        d.add("显示三秒", () -> d.open(PlusTrayNotification.Animation.SLIDE, Duration.seconds(3), false));
        d.add("持续显示", () -> d.open(PlusTrayNotification.Animation.SLIDE, Duration.ZERO, false));
        d.add("关闭当前", () -> { if (d.current != null) d.current.dismiss(); });
        return d.panel;
    }
    //snippet_11:end

    //snippet_12:start
    private static Node animation() {
        var d = new Desktop();
        for (var animation : PlusTrayNotification.Animation.values())
            d.add(animation.name(), () -> d.open(animation, Duration.seconds(3), false));
        return d.panel;
    }
    //snippet_12:end

    //snippet_13:start
    private static Node custom() {
        var d = new Desktop();
        d.add("显示紫色自定义通知", () -> d.open(PlusTrayNotification.Animation.POPUP, Duration.seconds(4), true));
        return d.panel;
    }
    //snippet_13:end

    //snippet_14:start
    private static Node system() {
        var d = new Desktop();
        var current = new java.util.concurrent.atomic.AtomicReference<SystemTrayNotifications>();
        Runnable release = () -> { var service = current.getAndSet(null); if (service != null) service.close(); };
        d.panel.sceneProperty().addListener((_, old, scene) -> { if (old != null && scene == null) release.run(); });
        d.add("请求系统通知（失败则回退）", () -> {
            var owner = d.panel.getScene().getWindow();
            var existing = current.get();
            if (existing == null) {
                existing = new SystemTrayNotifications("AtlantaFX PLUS");
                current.set(existing);
                var created = existing;
                owner.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> created.close());
            }
            existing.show("AtlantaFX PLUS", "这是一条系统托盘测试消息。", Tone.INFO).thenAccept(outcome ->
                Platform.runLater(() -> {
                    if (!owner.isShowing() || d.panel.getScene() == null) return;
                    if (outcome != SystemTrayNotifications.State.SHOWN) {
                        d.open(PlusTrayNotification.Animation.FADE, Duration.seconds(4), false);
                        d.status.setText("系统托盘不可用，改用桌面角落通知：" + outcome);
                    } else d.status.setText("已交给操作系统。是否显示由系统决定。");
                }));
        });
        d.add("释放系统托盘图标", () -> { release.run(); d.status.setText("已请求释放示例的托盘图标。"); });
        return d.panel;
    }
    //snippet_14:end

    //snippet_15:start
    private static Node desktopTypes() {
        var d = new Desktop();
        for (var tone : Tone.values()) {
            String name = tone.name().toLowerCase(java.util.Locale.ROOT);
            String detail = switch (tone) {
                case PRIMARY -> "蓝色信息图标，表示主要通知。";
                case INFO -> "灰色信息图标，表示普通信息。";
                case SUCCESS -> "已完成操作。";
                case WARNING -> "有一项内容需要复核。";
                case ERROR -> "未能完成操作。";
            };
            var action = button(name, () -> d.open(PlusTrayNotification.Animation.FADE,
                Duration.seconds(4), false, tone, name, detail));
            action.setId("plus-tray-type-" + name);
            d.commands.getChildren().add(action);
        }
        d.add("关闭当前", () -> { if (d.current != null) d.current.dismiss(); });
        return d.panel;
    }
    //snippet_15:end

    private static class Desktop {
        final FlowPane commands = new FlowPane(8, 8);
        final Label status = new Label("桌面通知显示在当前显示器的右下角。");
        final VBox panel = new VBox(10, commands, status);
        PlusTrayNotification current;
        Desktop() {
            status.setWrapText(true);
            panel.sceneProperty().addListener((_, old, scene) -> {
                if (old != null && scene == null && current != null) current.close();
            });
        }
        void add(String name, Runnable action) { commands.getChildren().add(button(name, action)); }
        void open(PlusTrayNotification.Animation animation, Duration duration, boolean custom) {
            open(animation, duration, custom, Tone.INFO, "桌面提醒", "当前样式：" + animation);
        }
        void open(PlusTrayNotification.Animation animation, Duration duration, boolean custom,
                  Tone tone, String title, String detail) {
            if (current != null) current.close();
            var owner = panel.getScene().getWindow();
            var graphic = new Label("✦");
            if (custom) graphic.setStyle("-fx-text-fill: #9565df; -fx-font-size: 21px;");
            current = new PlusTrayNotification(owner, title, detail, tone,
                custom ? graphic : null);
            current.setAnimation(animation);
            if (custom) current.setAccent(Color.web("#9565df"));
            current.setOnShown(() -> status.setText("一个独立 JavaFX 窗口已打开。"));
            current.setOnDismissed(reason -> status.setText("桌面通知已关闭：" + reason));
            current.showFor(duration);
        }
    }

    private static PlusNotification.Options options(String title, Node body, Node icon, Duration duration,
                                                   boolean close, boolean progress, Runnable onClick) {
        return new PlusNotification.Options(title, "鼠标停在通知上可暂停计时。", Tone.INFO, Position.TOP_RIGHT,
            duration, 12, close, body, icon, null, onClick, null, progress);
    }

    private static Button button(String text, Runnable action) {
        var button = new Button(text);
        button.setOnAction(_ -> action.run());
        return button;
    }
}
