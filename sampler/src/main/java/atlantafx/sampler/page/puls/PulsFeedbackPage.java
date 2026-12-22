/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page.puls;

import atlantafx.base.controls.Message;
import atlantafx.base.controls.Notification;
import atlantafx.base.controls.Popover;
import atlantafx.base.controls.Spin;
import atlantafx.base.theme.Styles;
import atlantafx.sampler.Resources;
import atlantafx.sampler.page.ExampleBox;
import atlantafx.sampler.page.OutlinePage;
import atlantafx.sampler.page.Snippet;
import atlantafx.spins.BarsScaleSpin;
import io.github.aevorineon.atlantafxpuls.controls.BubblePlacement;
import io.github.aevorineon.atlantafxpuls.controls.Popconfirm;
import io.github.aevorineon.atlantafxpuls.controls.MessageBox;
import io.github.aevorineon.atlantafxpuls.controls.PulsStyles;
import io.github.aevorineon.atlantafxpuls.controls.PulsMessageToast;
import io.github.aevorineon.atlantafxpuls.controls.Tour;
import io.github.aevorineon.atlantafxpuls.samples.NotificationExamples;
import java.net.URI;
import java.util.List;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Pane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2OutlinedAL;

/** 并列演示 AtlantaFX 与 Puls 的原生反馈；所有动作仅影响本页。 */
public final class PulsFeedbackPage extends OutlinePage {
    private final FeedbackPanels feedbackPanels = new FeedbackPanels();
    public PulsFeedbackPage() {
        setId("puls-feedback-page");
        enableResponsiveContent();
        addViewportOverlay(feedbackPanels.pane(), true);
        sceneProperty().addListener((_, old, scene) -> {
            if (scene != null) {
                PulsStyles.install(scene);
            } else {
                feedbackPanels.closeOnDetach();
            }
        });
        addPageHeader();
        addFormattedText("选择一项查看真实反馈。消息与通知用于呈现结果，模态层用于聚焦操作，"
            + "气泡用于锚定局部提示、确认或多步引导。此页不联网，也不修改外部文件。");
        addSection("AtlantaFX · 消息与严重程度", example("message", 1, messages(),
            "切换提示、成功、警告和错误，观察同一宿主内的语义配色和可关闭消息。"));
        addSection("Puls · 九方向消息", example("message-toast", 10, messagePositions(),
            "选择提示类型，再点击九宫格的任意位置。短消息在当前窗口内显示，不改变正文滚动。"));
        addSection("AtlantaFX · 九方向原生消息", example("atlanta-message-positions",
            new Snippet(AtlantaMessagePositions.class, 1), AtlantaMessagePositions.create(),
            "用与上方严重程度示例相同的 AtlantaFX Message 在当前窗口九个位置显示消息。可定时关闭、手动关闭或清空。"));
        addSection("AtlantaFX · 持久与自动关闭通知", example("notification", 2, notifications(),
            "比较自动关闭与常驻通知，使用关闭按钮可结束任一通知。"));
        var notification = NotificationExamples.examples("notification").getFirst();
        addSection("Puls · 应用内通知", example("puls-notification",
            new Snippet(notification.sourceClass(), notification.snippetId()), notification.preview().get(),
            notification.summary() + "独立 Notification 页面还有四角、偏移、富文本与剩余时间。"));
        addSection("AtlantaFX · 模态反馈", example("modal", 3, modal(),
            "遮罩覆盖整个反馈正文视口，按 Esc 关闭；切换持久选项可比较点击遮罩时的行为。"));
        addSection("AtlantaFX · 四方向工作面板", advanced("edge-panels", 1, feedbackPanels.directions(),
            "上、右、下、左各有真实菜单、输入和保存操作；遮罩不滚动页面。"));
        addSection("AtlantaFX · 锚点弹出提示", example("popover", 4, popover(),
            "从触发按钮打开带箭头的 Popover；点击外部或关闭即可返回。"));
        addSection("AtlantaFX · 进度与加载动画", example("progress", 7, progress(),
            "可开始和停止本地模拟进度，同时比较百分比与不确定状态。"));
        addSection("AtlantaFX · 多样式进度", advanced("progress-variants", 2, FeedbackPanels.progressStyles(),
            "比较紧凑条、完成、等待、中断、圆环与总量未知。"));
        addSection("Puls · 全窗口加载", advanced("fullscreen-loading", 3, feedbackPanels.fullLoader(),
            "遮罩覆盖原窗口（含左侧导航），可以取消；本地任务完成后自动收起。"));
        addSection("Puls · 局部数据加载", advanced("data-loading", 4, FeedbackPanels.dataLoader(),
            "自定义旋转指示与遮罩颜色，只覆盖列表；完成后替换数据，取消保留现有记录。"));
        addSection("AtlantaFX · 悬浮提示", example("tooltip", 8, tooltip(),
            "鼠标停留或主动触发都可以看到当前的提示内容。"));
        addSection("Puls · 窗口内确认框", example("dialog", 9, dialog(),
            "同一窗口中的主题确认框，不创建原生标题栏；按钮只记录演示结果。"));
        addSection("Puls · 气泡确认", example("confirm", 5, confirm(),
            "观察确认、取消与外部关闭的不同结果，不会真的删除项目。"));
        addSection("Puls · 分步引导", example("tour", 6, tour(),
            "在两个锚点之间前进、后退或退出；结束后显示当前结果。"));
        addSection("API · Loading", atlantafx.sampler.page.PulsApiReference.create("loading"));
    }

    @Override public String getName() { return "反馈效果示例"; }

    @Override public @Nullable URI getJavadocUri() { return null; }

    private ExampleBox example(String id, int code, Node content, String summary) {
        return example(id, new Snippet(PulsFeedbackPage.class, code), content, summary);
    }

    private ExampleBox advanced(String id, int code, Node content, String summary) {
        return example(id, new Snippet(FeedbackPanels.class, code), content, summary);
    }

    private ExampleBox example(String id, Snippet snippet, Node content, String summary) {
        var description = new Label(summary);
        description.setWrapText(true);
        var box = new ExampleBox(content, snippet, description,
            "预览", "Java 源码", "复制 Java 源码");
        box.setId("puls-feedback-example-" + id);
        box.setAllowDisable(false);
        return box;
    }

    private static Node messages() {
        //snippet_1:start
        var host = new VBox(8);
        host.setId("puls-feedback-message-host");
        var buttons = new FlowPane(8, 8);
        var captions = List.of("提示", "成功", "警告", "错误");
        var tones = List.of(Styles.ACCENT, Styles.SUCCESS, Styles.WARNING, Styles.DANGER);
        var keys = List.of("info", "success", "warning", "danger");
        for (int index = 0; index < tones.size(); index++) {
            String label = captions.get(index);
            String tone = tones.get(index);
            var trigger = new Button(label);
            trigger.setId("puls-feedback-message-trigger-" + keys.get(index));
            trigger.getStyleClass().add(tone);
            trigger.setOnAction(_ -> {
                var message = new Message(label, "这是页面内的 " + label + " 消息，不会中断其他操作。");
                message.getStyleClass().add(tone);
                message.setMaxWidth(Double.MAX_VALUE);
                message.setOnClose(_event -> host.getChildren().remove(message));
                host.getChildren().setAll(message);
            });
            buttons.getChildren().add(trigger);
        }
        //snippet_1:end
        return new VBox(10, buttons, host);
    }

    private static Node messagePositions() {
        //snippet_10:start
        var tone = new ComboBox<PulsMessageToast.Tone>();
        tone.getItems().setAll(PulsMessageToast.Tone.INFO, PulsMessageToast.Tone.SUCCESS,
            PulsMessageToast.Tone.WARNING, PulsMessageToast.Tone.DANGER);
        tone.setValue(PulsMessageToast.Tone.INFO);
        tone.setAccessibleText("消息类型");
        tone.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(PulsMessageToast.Tone value) {
                if (value == null) return "";
                return switch (value) {
                    case INFO -> "提示";
                    case PRIMARY -> "主要信息";
                    case SUCCESS -> "成功";
                    case WARNING -> "警告";
                    case DANGER -> "错误";
                };
            }
            @Override public PulsMessageToast.Tone fromString(String unused) { return null; }
        });
        var positionNames = List.of("左上", "上方居中", "右上", "左侧居中", "正中央",
            "右侧居中", "左下", "下方居中", "右下");
        var grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        var persistent = new CheckBox("手动关闭");
        var clear = button("关闭演示消息", "toast-clear");
        var active = new java.util.EnumMap<PulsMessageToast.Position, PulsMessageToast.Handle>(
            PulsMessageToast.Position.class);
        int index = 0;
        for (var position : PulsMessageToast.Position.values()) {
            String name = positionNames.get(index);
            var trigger = button(name, "toast-" + position.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-'));
            trigger.setMaxWidth(Double.MAX_VALUE);
            trigger.setOnAction(_ -> active.put(position, PulsMessageToast.show(grid,
                name + " · " + tone.getConverter().toString(tone.getValue()) + "消息",
                tone.getValue(), position, persistent.isSelected() ? Duration.ZERO : Duration.seconds(2.6))));
            grid.add(trigger, index % 3, index / 3);
            index++;
        }
        clear.setOnAction(_ -> { active.values().forEach(PulsMessageToast.Handle::close); active.clear(); });
        //snippet_10:end
        return new VBox(10, new FlowPane(8, 8, new Label("消息类型"), tone, persistent, clear), grid);
    }

    private static Node notifications() {
        //snippet_2:start
        var host = new VBox(8);
        host.setId("puls-feedback-notification-host");
        var auto = button("自动关闭", "notification-auto");
        var persistent = button("保留到手动关闭", "notification-persistent");
        var status = new Label("等待触发");
        status.setId("puls-feedback-notification-status");
        var timeout = new PauseTransition(Duration.millis(2200));
        java.util.function.Consumer<Boolean> show = automatic -> {
            timeout.stop();
            var icon = new FontIcon(automatic ? Material2OutlinedAL.CHECK_CIRCLE_OUTLINE : Material2OutlinedAL.INFO);
            var notification = new Notification(automatic ? "2.2 秒后自动关闭" : "通知会保留，直到点击右侧关闭。", icon);
            notification.getStyleClass().add(automatic ? Styles.SUCCESS : Styles.ACCENT);
            notification.setMaxWidth(Double.MAX_VALUE);
            Runnable close = () -> {
                timeout.stop();
                host.getChildren().remove(notification);
                status.setText(automatic ? "已结束自动通知" : "已手动关闭");
            };
            notification.setOnClose(_ -> close.run());
            timeout.setOnFinished(_ -> close.run());
            status.setText(automatic ? "自动计时中" : "常驻通知显示中");
            host.getChildren().setAll(notification);
            var fade = new FadeTransition(Duration.millis(170), notification);
            fade.setFromValue(0.3);
            fade.setToValue(1);
            fade.play();
            if (automatic) {
                timeout.playFromStart();
            }
        };
        auto.setOnAction(_ -> show.accept(true));
        persistent.setOnAction(_ -> show.accept(false));
        //snippet_2:end
        return new VBox(8, new FlowPane(8, 8, auto, persistent), host, status);
    }

    private Node modal() {
        //snippet_3:start
        var open = button("在正文中打开模态层", "modal-open");
        var persistent = new CheckBox("点击遮罩不关闭");
        var close = button("关闭模态层", "modal-close");
        close.getStyleClass().add("puls-feedback-action");
        var heading = new Label("操作确认");
        heading.getStyleClass().add(Styles.TITLE_3);
        var description = new Label("此示例只展示窗口内遮罩，不会执行其他操作。");
        description.setWrapText(true);
        description.getStyleClass().add("puls-feedback-surface-copy");
        var dialog = new VBox(12, heading, description, close);
        dialog.setId("puls-feedback-center-surface");
        dialog.getStyleClass().add("puls-feedback-center-surface");
        dialog.setAlignment(Pos.CENTER_LEFT);
        dialog.setMinWidth(0);
        dialog.setPrefWidth(326);
        dialog.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        close.setOnAction(_ -> feedbackPanels.pane().hide(true));
        var panel = new FlowPane(8, 8, open, persistent);
        open.setOnAction(_ -> feedbackPanels.show(dialog, open, close, null, persistent.isSelected()));
        //snippet_3:end
        return panel;
    }

    private static Node popover() {
        //snippet_4:start
        var open = button("打开锚点提示", "popover-open");
        var close = button("关闭提示", "popover-close");
        close.getStyleClass().add("puls-feedback-action");
        var text = new Label("不会阻止点击页面中的其他控件。");
        text.setWrapText(true);
        text.getStyleClass().add("puls-feedback-surface-copy");
        var content = new VBox(9, text, close);
        content.getStyleClass().add("puls-feedback-popover-content");
        content.getStylesheets().add(Resources.resolve("assets/styles/index.css"));
        var popup = new Popover(content);
        popup.setTitle("锚点提示");
        popup.setHeaderAlwaysVisible(true);
        popup.setCloseButtonEnabled(false);
        popup.setDetachable(false);
        popup.setAutoHide(true);
        popup.setHideOnEscape(true);
        close.setOnAction(_ -> popup.hide());
        open.setOnAction(_ -> popup.show(open));
        open.sceneProperty().addListener((_, old, scene) -> {
            if (scene == null) {
                popup.hide();
            }
        });
        //snippet_4:end
        return open;
    }

    private static Node confirm() {
        //snippet_5:start
        var anchor = button("模拟移除项目", "confirm-open");
        var result = new Label("尚未确认");
        result.setId("puls-feedback-confirm-result");
        var prompt = new Popconfirm("是否从演示清单移除此项目？");
        prompt.setPlacement(BubblePlacement.BELOW_START);
        prompt.setOnResult(action -> result.setText(switch (action) {
            case CONFIRMED -> "已确认（仅演示）";
            case CANCELLED -> "已取消";
            case DISMISSED -> "气泡已关闭";
        }));
        anchor.setOnAction(_ -> prompt.show(anchor));
        anchor.sceneProperty().addListener((_, old, scene) -> {
            if (scene == null) {
                prompt.dismiss();
            }
        });
        //snippet_5:end
        return new FlowPane(8, 8, anchor, result);
    }

    private static Node tour() {
        //snippet_6:start
        var first = button("第一个目标", "tour-first-target");
        var second = button("第二个目标", "tour-second-target");
        var open = button("开始分步引导", "tour-open");
        var result = new Label("未开始");
        result.setId("puls-feedback-tour-result");
        var tour = new Tour(List.of(
            new Tour.Stop(first, "第一步", "此步骤指向第一个可操作节点。"),
            new Tour.Stop(second, "第二步", "上一步能返回原锚点，完成会结束本次引导。")
        ));
        tour.setPlacement(BubblePlacement.BELOW_START);
        tour.setOnFinished(() -> result.setText("引导完成"));
        open.setOnAction(_ -> {
            if (tour.start()) {
                result.setText("引导进行中");
            }
        });
        open.sceneProperty().addListener((_, old, scene) -> {
            if (scene == null) {
                tour.dismiss();
            }
        });
        //snippet_6:end
        return new VBox(8, new FlowPane(8, 8, open, first, second), result);
    }

    private static Node progress() {
        //snippet_7:start
        var start = button("开始加载", "progress-start");
        start.getStyleClass().add(Styles.ACCENT);
        var stop = button("停止加载", "progress-stop");

        var heading = new Label("任务进度");
        heading.getStyleClass().add("puls-progress-heading");
        var percent = new Label();
        percent.setId("puls-feedback-progress-percent");
        percent.getStyleClass().add("puls-progress-percent");
        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var header = new HBox(8, heading, spacer, percent);
        header.setAlignment(Pos.CENTER_LEFT);

        var bar = new ProgressBar(0);
        bar.setId("puls-feedback-progress-bar");
        bar.getStyleClass().add("puls-progress-meter");
        bar.setMaxWidth(Double.MAX_VALUE);
        percent.textProperty().bind(bar.progressProperty().map(value -> Math.round(value.doubleValue() * 100) + "%"));
        bar.accessibleTextProperty().bind(percent.textProperty().map(value -> "任务进度 " + value));

        var status = new Label("等待开始 · 当前无活动");
        status.setId("puls-feedback-progress-status");
        status.getStyleClass().add("puls-progress-activity");
        status.setWrapText(true);
        status.setMinWidth(0);
        HBox.setHgrow(status, Priority.ALWAYS);
        var running = new SimpleBooleanProperty(false);
        var spin = new Spin(Duration.seconds(1.2));
        spin.setSkin(new BarsScaleSpin(spin, 18));
        spin.setId("puls-feedback-progress-spin");
        spin.getStyleClass().add("puls-progress-spin");
        spin.setAccessibleText("加载活动指示，不表示完成百分比");
        spin.autostart(false);
        spin.visibleProperty().bind(running);
        var activity = new HBox(6, spin, status);
        activity.setAlignment(Pos.CENTER_LEFT);

        var actions = new FlowPane(8, 8, start, stop);
        var card = new VBox(9, header, bar, activity, actions);
        card.setId("puls-feedback-progress-card");
        card.getStyleClass().add("puls-feedback-progress-card");
        var working = PseudoClass.getPseudoClass("puls-progress-running");
        var completed = PseudoClass.getPseudoClass("puls-progress-complete");
        running.addListener((_, old, active) -> card.pseudoClassStateChanged(working, active));
        start.disableProperty().bind(running);
        stop.disableProperty().bind(running.not());

        var work = new Timeline(new KeyFrame(Duration.ZERO, new KeyValue(bar.progressProperty(), 0)),
            new KeyFrame(Duration.millis(2800), new KeyValue(bar.progressProperty(), 1)));
        Runnable releaseAnimation = () -> {
            // 停止动画时，保留当前值，不将“中止”显示为完成。
            double captured = bar.getProgress();
            work.stop();
            bar.setProgress(captured);
            spin.stop();
            running.set(false);
        };
        Runnable stopWork = () -> {
            releaseAnimation.run();
            status.setText("已停止 · 保留当前进度");
        };
        work.setOnFinished(_ -> {
            releaseAnimation.run();
            bar.setProgress(1);
            card.pseudoClassStateChanged(completed, true);
            status.setText("加载完成 · 已处理全部任务");
            start.setText("重新加载");
        });
        start.setOnAction(_ -> {
            card.pseudoClassStateChanged(completed, false);
            bar.setProgress(0);
            running.set(true);
            spin.start();
            status.setText("正在加载 · 动画只表示活动");
            work.playFromStart();
        });
        stop.setOnAction(_ -> stopWork.run());
        card.sceneProperty().addListener((_, old, scene) -> {
            if (scene == null && running.get()) {
                stopWork.run();
            }
        });
        //snippet_7:end
        return card;
    }

    private static Node tooltip() {
        //snippet_8:start
        var anchor = button("悬停查看提示", "tooltip-anchor");
        var show = button("主动显示提示", "tooltip-show");
        var hoverTip = pointedTooltip(anchor, "悬停提示：消息已保存至本页。");
        var manualTip = pointedTooltip(show, "主动提示：这是本地模拟状态。");
        anchor.setTooltip(hoverTip);
        var hide = new PauseTransition(Duration.seconds(2));
        hide.setOnFinished(_ -> manualTip.hide());
        show.setOnAction(_ -> {
            var bounds = show.localToScreen(show.getBoundsInLocal());
            if (bounds != null) {
                hoverTip.hide();
                manualTip.show(show, bounds.getMinX(), bounds.getMaxY() + 5);
                positionPointedTooltip(manualTip, show);
                hide.playFromStart();
            }
        });
        anchor.sceneProperty().addListener((_, old, scene) -> {
            if (scene == null) {
                hide.stop();
                hoverTip.hide();
                manualTip.hide();
            }
        });
        return new FlowPane(8, 8, anchor, show);
    }

    private static Tooltip pointedTooltip(Button anchor, String text) {
        var tip = new Tooltip(text);
        tip.getStyleClass().add("puls-feedback-tooltip");
        tip.getScene().getStylesheets().add(Resources.resolve("assets/styles/index.css"));
        tip.setMaxWidth(285);
        tip.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        tip.setHideOnEscape(true);
        tip.setAutoFix(false);
        tip.setShowDelay(Duration.millis(280));
        tip.setShowDuration(Duration.seconds(2));
        var copy = new Label(text);
        copy.setWrapText(true);
        copy.setMaxWidth(260);
        copy.getStyleClass().add("puls-feedback-tip-copy");
        var pointer = new Region();
        pointer.setMinSize(14, 7);
        pointer.setPrefSize(14, 7);
        pointer.setMaxSize(14, 7);
        pointer.getStyleClass().add("puls-feedback-tip-pointer");
        var graphic = new VBox(-1, pointer, copy);
        graphic.setAlignment(Pos.CENTER);
        graphic.setMouseTransparent(true);
        tip.setGraphic(graphic);
        tip.setOnShown(_ -> Platform.runLater(() -> positionPointedTooltip(tip, anchor)));
        return tip;
    }

    private static void positionPointedTooltip(Tooltip tip, Button anchor) {
        if (!tip.isShowing()) return;
        var bounds = anchor.localToScreen(anchor.getBoundsInLocal());
        if (bounds == null || !Double.isFinite(tip.getWidth()) || !Double.isFinite(tip.getHeight())) return;
        var screen = Screen.getScreensForRectangle(bounds.getMinX(), bounds.getMinY(),
            bounds.getWidth(), bounds.getHeight()).stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
        var graphic = (VBox) tip.getGraphic();
        Node arrow = graphic.lookup(".puls-feedback-tip-pointer");
        Node copy = graphic.lookup(".puls-feedback-tip-copy");
        boolean below = bounds.getMaxY() + 5 + tip.getHeight() <= screen.getMaxY()
            || bounds.getMinY() - tip.getHeight() - 5 < screen.getMinY();
        graphic.getChildren().setAll(below ? List.of(arrow, copy) : List.of(copy, arrow));
        arrow.setRotate(below ? 0 : 180);
        double left = Math.clamp(bounds.getCenterX() - tip.getWidth() / 2, screen.getMinX(),
            Math.max(screen.getMinX(), screen.getMaxX() - tip.getWidth()));
        double arrowLimit = Math.max(0, tip.getWidth() / 2 - 14);
        arrow.setTranslateX(Math.clamp(bounds.getCenterX() - left - tip.getWidth() / 2, -arrowLimit, arrowLimit));
        tip.setAnchorX(left);
        tip.setAnchorY(below ? bounds.getMaxY() + 5 : bounds.getMinY() - tip.getHeight() - 5);
    }
    //snippet_8:end

    private static Node dialog() {
        //snippet_9:start
        var open = button("打开窗口级确认", "dialog-open");
        var result = new Label("尚未操作");
        result.setId("puls-feedback-dialog-result");
        var active = new MessageBox.Session[1];
        open.setOnAction(_ -> {
            if (active[0] != null || open.getScene() == null || !(open.getScene().getRoot() instanceof Pane owner)) return;
            var session = MessageBox.confirm(owner, "只更新此页的结果，不会保存到外部文件。",
                "结束本次模拟操作？", options -> options.type(MessageBox.Tone.WARNING)
                    .customClass("puls-feedback-window-dialog")
                    .confirmButtonText("确认").cancelButtonText("取消"));
            active[0] = session;
            Platform.runLater(() -> {
                if (!session.isShowing()) return;
                var card = owner.lookup(".puls-feedback-window-dialog");
                if (card != null && card.lookup("#message-box-cancel") instanceof Button cancel) cancel.requestFocus();
            });
            session.result().thenAccept(answer -> {
                active[0] = null;
                boolean confirmed = answer.action() == MessageBox.Action.CONFIRM;
                result.setText(confirmed ? "已确认" : "未确认");
                if (confirmed && open.getScene() != null && open.getScene().getWindow().isShowing()) {
                    PulsMessageToast.show(open, "已确认本次操作", PulsMessageToast.Tone.SUCCESS,
                        PulsMessageToast.Position.TOP_CENTER, Duration.seconds(2.6));
                }
            });
        });
        open.sceneProperty().addListener((_, old, scene) -> {
            if (scene == null && active[0] != null) active[0].close();
        });
        //snippet_9:end
        return new FlowPane(8, 8, open, result);
    }

    private static Button button(String label, String id) {
        var button = new Button(label);
        button.setId("puls-feedback-" + id);
        return button;
    }
}
