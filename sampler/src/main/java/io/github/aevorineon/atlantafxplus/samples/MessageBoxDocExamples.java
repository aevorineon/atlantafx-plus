/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.samples;

import io.github.aevorineon.atlantafxplus.controls.MessageBox;
import io.github.aevorineon.atlantafxplus.controls.PlusMessageToast;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

/** Element Plus MessageBox 文档场景的 JavaFX 原生示例。 */
public final class MessageBoxDocExamples {
    private MessageBoxDocExamples() { }

    public static List<PlusExample> examples() {
        return List.of(
            e("alert", "消息提示", "确认知晓；默认不响应 Esc 或遮罩。", MessageBoxDocExamples::alert, 1),
            e("confirm", "确认消息", "警告样式与删除／保留的不同后续动作。", MessageBoxDocExamples::confirm, 2),
            e("prompt", "提交内容", "邮箱格式错误时停留在输入框，可修改后重试。", MessageBoxDocExamples::prompt, 3),
            e("use-vnode", "自定义节点", "原生富文本用不同的字重强调关键信息。", MessageBoxDocExamples::node, 4),
            e("use-vnode-dynamic", "自定义节点：实时状态", "复选项和说明由 JavaFX 属性实时同步。", MessageBoxDocExamples::dynamic, 5),
            e("use-vnode-with-action-handlers", "自定义节点：自带操作", "自定义按钮调用同样的确认、取消、关闭流程。", MessageBoxDocExamples::actions, 6),
            e("customization", "个性化：异步关闭守卫", "第一次确认模拟暂不可用，第二次成功。请求中禁用重复操作。", MessageBoxDocExamples::custom, 7),
            e("use-html", "富文本（JavaFX 安全替代）", "可信排版用 TextFlow，用户输入仅当文本；不会执行 HTML。", MessageBoxDocExamples::rich, 8),
            e("distinguishable-close-cancel", "区分取消与关闭", "保存、放弃并继续、留在当前页面，三种结果。", MessageBoxDocExamples::distinguish, 9),
            e("centered-content", "内容居中", "图标、消息、操作居中，按钮使用大号圆角。", MessageBoxDocExamples::center, 10),
            e("customized-icon", "自定义图标", "图标工厂替换状态图标和关闭图标。", MessageBoxDocExamples::icons, 11),
            e("draggable", "可拖放：限制在宿主内", "拖动标题来移动；改变窗口大小时仍保留可操作区域。", () -> drag(false), 12),
            e("draggable-overflow", "可拖放：允许越界", "与上例比较：显式允许拖到宿主边缘外。", () -> drag(true), 12),
            e("draggable-styled", "可拖放：自定义样式", "拖动到不同位置，观察独立边框与拖动状态。", MessageBoxDocExamples::styledDrag, 13));
    }

    private static PlusExample e(String id, String title, String note, Supplier<Node> demo, int snippet) {
        return new PlusExample(id, title, note, demo, MessageBoxDocExamples.class, snippet);
    }

    //snippet_1:start
    private static Node alert() {
        return demo("打开消息提示", (owner, status) ->
            MessageBox.alert(owner, "备份已写入本地，可从备份页面查看。", "备份完成",
                o -> o.confirmButtonText("知道了").callback(r -> publish(status, r, resultText(r)))));
    }
    //snippet_1:end

    //snippet_2:start
    private static Node confirm() {
        return demo("确认是否移除", (owner, status) ->
            MessageBox.confirm(owner, "这会从清单移除选中的演示记录。", "移除记录",
                o -> o.type(MessageBox.Tone.WARNING).confirmButtonText("移除").cancelButtonText("保留"))
                .result().thenAccept(r -> publish(status, r, r.action() == MessageBox.Action.CONFIRM ? "演示记录已移除" : "保留记录")));
    }
    //snippet_2:end

    //snippet_3:start
    private static Node prompt() {
        return demo("输入联系邮箱", (owner, status) ->
            MessageBox.prompt(owner, "用于发送这份演示报告；不会发送邮件。", "联系邮箱", o -> o
                .inputPlaceholder("name@example.com").inputValue("")
                .inputPattern(Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
                .inputErrorMessage("请输入有效的邮箱地址。"))
                .result().thenAccept(r -> publish(status, r, r.value().map(v -> "已记录：" + v).orElse("已取消输入"))));
    }
    //snippet_3:end

    //snippet_4:start
    private static Node node() {
        return demo("打开自定义消息", (owner, status) -> MessageBox.show(owner, new MessageBox.Options()
            .title("原生节点正文").content(actions -> {
                var emphasis = new Text("仅保存到本机");
                emphasis.setStyle("-fx-font-weight: bold;");
                return richFlow(new Text("此份报告"), emphasis, new Text("，不会上传。"));
            }).callback(r -> publish(status, r, resultText(r)))));
    }
    //snippet_4:end

    //snippet_5:start
    private static Node dynamic() {
        return demo("设置归档内容", (owner, status) -> MessageBox.show(owner, new MessageBox.Options()
            .title("报告选项").content(actions -> {
                var include = new CheckBox("附带摘要");
                var explain = new Label();
                explain.textProperty().bind(include.selectedProperty().map(on -> on ? "正文和摘要均会保留。" : "仅归档正文。"));
                return new VBox(8, include, explain);
            }).callback(r -> publish(status, r, resultText(r)))));
    }
    //snippet_5:end

    //snippet_6:start
    private static Node actions() {
        return demo("打开自定义操作", (owner, status) -> MessageBox.show(owner, new MessageBox.Options()
            .title("自定义操作栏").showConfirmButton(false).showCancelButton(false)
            .distinguishCancelAndClose(true).content(actions -> {
                var accept = new Button("同意");
                var decline = new Button("拒绝");
                var dismiss = new Button("关闭");
                accept.setOnAction(e -> actions.confirm());
                decline.setOnAction(e -> actions.cancel());
                dismiss.setOnAction(e -> actions.close());
                return new HBox(8, accept, decline, dismiss);
            }).callback(r -> publish(status, r, resultText(r)))));
    }
    //snippet_6:end

    //snippet_7:start
    private static Node custom() {
        return demo("演示异步提交", (owner, status) -> {
            var attempts = new java.util.concurrent.atomic.AtomicInteger();
            MessageBox.confirm(owner, "提交前等待演示任务返回结果。", "保存文档", o -> o
                .confirmButtonText("提交").cancelButtonText("返回").roundButton(true)
                .confirmButtonLoadingIcon(() -> {
                    var spinner = new ProgressIndicator();
                    spinner.setPrefSize(16, 16);
                    spinner.setMaxSize(16, 16);
                    return spinner;
                }).beforeClose(attempt -> {
                    if (attempt.action() != MessageBox.Action.CONFIRM)
                        return CompletableFuture.completedFuture(MessageBox.Decision.allow());
                    var verdict = new CompletableFuture<MessageBox.Decision>();
                    var delay = new PauseTransition(Duration.millis(700));
                    delay.setOnFinished(e -> verdict.complete(attempts.incrementAndGet() == 1
                        ? MessageBox.Decision.reject("演示任务暂时不可用，请再试一次。")
                        : MessageBox.Decision.allow()));
                    delay.play();
                    return verdict;
                }).callback(r -> publish(status, r, resultText(r))));
        });
    }
    //snippet_7:end

    //snippet_8:start
    private static Node rich() {
        return demo("预览富文本", (owner, status) -> MessageBox.alert(owner, "", "富文本排版", o -> o
            .content(actions -> {
                var strong = new Text("注意：");
                strong.setStyle("-fx-font-weight: bold;");
                var emphasis = new Text("源文本 <demo> 会按字面展示。");
                emphasis.setStyle("-fx-font-style: italic;");
                return richFlow(strong, emphasis);
            }).callback(r -> publish(status, r, resultText(r)))));
    }
    //snippet_8:end

    //snippet_9:start
    private static Node distinguish() {
        return demo("处理未保存内容", (owner, status) ->
            MessageBox.confirm(owner, "离开前如何处理未保存的演示表单？", "未保存内容", o -> o
                .distinguishCancelAndClose(true).confirmButtonText("保存并离开").cancelButtonText("放弃并离开"))
                .result().thenAccept(r -> publish(status, r, switch (r.action()) {
                    case CONFIRM -> "已保存，继续下一步。";
                    case CANCEL -> "未保存，继续下一步。";
                    case CLOSE -> "留在当前页面。";
                })));
    }
    //snippet_9:end

    //snippet_10:start
    private static Node center() {
        return demo("打开居中确认框", (owner, status) -> MessageBox.confirm(owner,
            "变更仅影响当前演示。", "居中布局", o -> o.center(true)
                .type(MessageBox.Tone.WARNING).roundButton(true).buttonSize(MessageBox.Size.LARGE)
                .callback(r -> publish(status, r, resultText(r)))));
    }
    //snippet_10:end

    //snippet_11:start
    private static Node icons() {
        return demo("打开自定义图标", (owner, status) ->
            MessageBox.confirm(owner, "复核演示文档是否标记完成。", "文档复核", o -> o
                .type(MessageBox.Tone.WARNING).icon(() -> {
                    var icon = new Label("✓");
                    icon.setStyle("-fx-background-color: #287854; -fx-background-radius: 8; -fx-text-fill: white; -fx-padding: 5 9;");
                    icon.setAccessibleText("复核");
                    return icon;
                }).closeIcon(() -> new Label("✕"))
                .callback(r -> publish(status, r, resultText(r)))));
    }
    //snippet_11:end

    //snippet_12:start
    private static Node drag(boolean overflow) {
        return demo(overflow ? "打开可越界弹框" : "打开有边界弹框", (owner, status) ->
            MessageBox.confirm(owner, "按住标题栏，向窗口边缘拖动。", "拖动消息弹框",
                o -> o.type(MessageBox.Tone.INFO).draggable(true).overflow(overflow)
                    .callback(r -> publish(status, r, resultText(r)))));
    }
    //snippet_12:end

    //snippet_13:start
    private static Node styledDrag() {
        return demo("打开自定义拖动样式", (owner, status) -> MessageBox.confirm(owner, "拖动时边框切换为虚线。", "自定义拖动",
            o -> o.draggable(true).customClass("review-message-box").customStyle("-fx-border-color: #657be8; -fx-border-width: 2px;")
                .callback(r -> publish(status, r, resultText(r)))));
    }
    //snippet_13:end

    private static TextFlow richFlow(Text... content) {
        var flow = new TextFlow(content);
        flow.getStyleClass().add("ap-message-box-rich");
        return flow;
    }

    private static String resultText(MessageBox.Result result) {
        return switch (result.action()) {
            case CONFIRM -> "已确认";
            case CANCEL -> "已取消";
            case CLOSE -> "已关闭";
        };
    }
    private static void publish(Label status, MessageBox.Result result, String message) {
        status.setText(message);
        // 只有已完成动作才提示；无效输入、等待校验以及宿主关闭均不产生提示。
        if (status.getScene() == null || result.reason() == MessageBox.Reason.OWNER_REMOVED) return;
        var tone = result.action() == MessageBox.Action.CONFIRM
            ? PlusMessageToast.Tone.SUCCESS : PlusMessageToast.Tone.INFO;
        PlusMessageToast.show(status, message, tone, PlusMessageToast.Position.TOP_CENTER, Duration.seconds(3));
    }

    private static Node demo(String caption, BiConsumer<Pane, Label> operation) {
        var button = new Button(caption);
        button.setId("message-box-example-trigger");
        var result = new Label("等待操作");
        result.setId("message-box-example-result");
        result.setWrapText(true);
        var row = new VBox(8, button, result);
        row.setAlignment(Pos.CENTER_LEFT);
        button.setOnAction(e -> operation.accept((Pane) button.getScene().getRoot(), result));
        return row;
    }
}
