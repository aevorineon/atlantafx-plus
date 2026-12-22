/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxplus.controls.MessageBox;
import io.github.aevorineon.atlantafxplus.samples.MessageBoxDocExamples;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;

public class MessageBoxNativeProbe extends Application {
    private StackPane root;
    private Scene scene;
    private Button trigger;
    private Robot robot;
    private boolean pass;
    @Override public void start(Stage stage) {
        trigger = new Button("打开");
        root = new StackPane(trigger);
        scene = new Scene(root, 548, 420);
        var theme = System.getProperty("message-box.probe.theme", "");
        if (!theme.isBlank()) scene.setUserAgentStylesheet(theme);
        stage.setScene(scene);
        stage.show();
        robot = new Robot();
        trigger.requestFocus();
        later(this::alert);
    }

    private void alert() {
        var calls = new AtomicInteger();
        var box = MessageBox.alert(root, "看到之后请确认", "消息提示", o -> o.callback(r -> calls.incrementAndGet()));
        later(() -> {
            check(control("#message-box-confirm").isFocused(), "默认焦点");
            var paneHeight = ((javafx.scene.layout.Region) control("#message-box-card")).getHeight();
            check(paneHeight >= 100 && paneHeight < 220, "短文本消息不填满窗口：" + paneHeight);
            if (Boolean.getBoolean("message-box.probe.dark")) {
                var card = (javafx.scene.layout.Region) control("#message-box-card");
                var paint = (javafx.scene.paint.Color) card.getBackground().getFills().getFirst().getFill();
                check(paint.getBrightness() < .28, "消息弹框主题继承：暗色底板 " + paint);
            }
            press(KeyCode.ESCAPE);
            click(12,12);
            later(() -> {
                check(box.isShowing(), "alert 忽略 Esc 和遮罩");
                activate("#message-box-confirm");
                later(() -> {
                    check(result(box).action() == MessageBox.Action.CONFIRM && calls.get() == 1, "确认只通知一次");
                    check(trigger.isFocused(), "焦点还给宿主");
                    prompt();
                });
            });
        });
    }

    private void prompt() {
        var box = MessageBox.prompt(root, "联系邮箱", "填写", o -> o
            .inputPlaceholder("a@example.test").inputPattern(Pattern.compile("^[^@]+@example\\.test$"))
            .inputErrorMessage("格式不匹配").inputValidator(value -> value.startsWith("busy") ? MessageBox.Decision.reject("邮箱已占用") : MessageBox.Decision.allow()));
        later(() -> {
            check(control("#message-box-input").isFocused(), "prompt 自动聚焦输入");
            check(control("#message-box-input").localToScreen(control("#message-box-input").getBoundsInLocal()).getHeight() >= 24, "真实输入可见");
            activate("#message-box-confirm");
            later(() -> {
                check(box.isShowing() && err().equals("格式不匹配"), "模式验证保留弹框");
                var input = (TextField) control("#message-box-input");
                input.setText("busy@example.test");
                press(KeyCode.ENTER);
                later(() -> {
                    check(box.isShowing() && err().equals("邮箱已占用"), "业务校验与 Enter");
                    input.setText("ok@example.test");
                    activate("#message-box-confirm");
                    later(() -> {
                        check(result(box).value().orElseThrow().equals("ok@example.test"), "确认携带输入");
                        asyncGuard();
                    });
                });
            });
        });
    }

    private void asyncGuard() {
        var first = new CompletableFuture<MessageBox.Decision>();
        var second = new CompletableFuture<MessageBox.Decision>();
        var count = new AtomicInteger();
        var box = MessageBox.confirm(root, "执行提交", "异步守卫", o -> o
            .beforeClose(a -> count.getAndIncrement() == 0 ? first : second));
        later(() -> {
            activate("#message-box-confirm");
            later(() -> {
                check(control("#message-box-confirm").isDisabled() && control("#message-box-cancel").isDisabled(), "等待期间锁定操作");
                press(KeyCode.ESCAPE);
                new Thread(() -> first.complete(MessageBox.Decision.reject("可以再试"))).start();
                later(() -> {
                    check(count.get() == 1 && box.isShowing() && err().equals("可以再试"), "异步拒绝可重试");
                    activate("#message-box-confirm");
                    later(() -> {
                        second.complete(MessageBox.Decision.allow());
                        check(count.get() == 2 && result(box).action() == MessageBox.Action.CONFIRM, "允许后仅确认一次");
                        closeReasons();
                    });
                });
            });
        });
    }

    private void closeReasons() {
        var explicitCancel = MessageBox.confirm(root, "待处理", "一", o -> o.distinguishCancelAndClose(true));
        later(() -> {
            activate("#message-box-cancel");
            later(() -> {
                check(result(explicitCancel).action() == MessageBox.Action.CANCEL &&
                    result(explicitCancel).reason() == MessageBox.Reason.CANCEL_BUTTON, "显式取消原因");
                var close = MessageBox.confirm(root, "待处理", "二", o -> o.distinguishCancelAndClose(true));
                later(() -> {
                    press(KeyCode.ESCAPE);
                    later(() -> {
                        check(result(close).action() == MessageBox.Action.CLOSE && result(close).reason() == MessageBox.Reason.ESCAPE, "ESC 与取消区分");
                        var backdrop = MessageBox.confirm(root, "遮罩关闭", "三");
                        later(() -> {
                            click(12,12);
                            later(() -> {
                                check(result(backdrop).reason() == MessageBox.Reason.BACKDROP && result(backdrop).action() == MessageBox.Action.CANCEL, "默认归并关闭但保留来源");
                                closeButton();
                            });
                        });
                    });
                });
            });
        });
    }

    private void closeButton() {
        var box = MessageBox.confirm(root, "关闭图标", "关闭", o -> o.distinguishCancelAndClose(true));
        later(() -> {
            activate("#message-box-close");
            later(() -> {
                check(result(box).reason() == MessageBox.Reason.CLOSE_BUTTON, "物理关闭按钮保留原因");
                dragAndContent();
            });
        });
    }

    private void dragAndContent() {
        var box = MessageBox.show(root, new MessageBox.Options().title("拖动标题").draggable(true)
            .showConfirmButton(false).showCancelButton(false).distinguishCancelAndClose(true).content(actions -> {
                var button = new Button("自定义关闭");
                button.setId("message-box-test-action");
                button.setOnAction(e -> actions.close());
                return button;
            }));
        later(() -> {
            var card = control("#message-box-card");
            var header = root.lookup(".ap-message-box-drag-handle");
            var pt = header.localToScreen(22, 10);
            robot.mouseMove(pt);
            robot.mousePress(MouseButton.PRIMARY);
            later(() -> {
                robot.mouseMove(pt.getX()+100, pt.getY()+39);
                later(() -> {
                    robot.mouseRelease(MouseButton.PRIMARY);
                    check(card.getTranslateX() > 0 && card.getTranslateX() < 100, "真实拖动与边界限制");
                    activate("#message-box-test-action");
                    later(() -> {
                        check(result(box).reason() == MessageBox.Reason.CONTENT && result(box).action() == MessageBox.Action.CLOSE, "自定义节点操作");
                        lifecycle();
                    });
                });
            });
        });
    }

    private void lifecycle() {
        var embedded = new StackPane();
        root.getChildren().add(embedded);
        var detached = MessageBox.confirm(embedded, "宿主会移除", "生命周期");
        root.getChildren().remove(embedded);
        check(result(detached).reason() == MessageBox.Reason.OWNER_REMOVED, "宿主移除有完成结果");
        var lower = MessageBox.confirm(root, "下层", "下层");
        var higher = MessageBox.confirm(root, "上层", "上层");
        MessageBox.closeAll(root);
        check(result(lower).reason() == MessageBox.Reason.PROGRAMMATIC && result(higher).reason() == MessageBox.Reason.PROGRAMMATIC,
            "全部关闭时结束所有结果");
        var demos = MessageBoxDocExamples.examples();
        check(demos.size() == 14 && demos.stream().map(e -> e.preview().get()).allMatch(Node::isVisible), "独立示例可构建");
        System.out.println("MESSAGE BOX NATIVE PASS: physical mouse/keys, alert defaults, prompt validation, async guard, cancel/escape/mask/content, drag, cleanup, 14 scenarios");
        pass = true;
        Platform.exit();
    }

    private String err() { return ((Label) control("#message-box-error")).getText(); }
    private Node control(String selector) {
        var node = root.lookup(selector);
        if (node == null) throw new AssertionError(selector);
        return node;
    }
    private static MessageBox.Result result(MessageBox.Session session) { return session.result().toCompletableFuture().join(); }
    private void activate(String selector) {
        var node = control(selector);
        var p = node.localToScreen(node.getBoundsInLocal());
        robot.mouseMove(p.getCenterX(),p.getCenterY());
        robot.mouseClick(MouseButton.PRIMARY);
    }
    private void click(double x,double y) {
        robot.mouseMove(root.localToScreen(x,y));
        robot.mouseClick(MouseButton.PRIMARY);
    }
    private void press(KeyCode key) { robot.keyPress(key); robot.keyRelease(key); }
    private static void check(boolean okay,String label) { if (!okay) throw new AssertionError(label); }
    private void later(Runnable run) {
        var delay = new PauseTransition(Duration.millis(170));
        delay.setOnFinished(e -> {
            try { run.run(); } catch (Throwable failure) { failure.printStackTrace(); Platform.exit(); }
        });
        delay.play();
    }
    @Override public void stop() { if (!pass) System.exit(1); }
    public static void main(String[] argv) { launch(argv); }
}
