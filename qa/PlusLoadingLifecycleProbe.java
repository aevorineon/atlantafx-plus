/* SPDX-License-Identifier: MIT */

import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.PlusLoading;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;

/** 使用真实 Stage 验证初始化、关闭、卸载与非锁定鼠标操作。 */
public final class PlusLoadingLifecycleProbe {
    private static Stage window;
    private static StackPane sceneRoot;
    private static StackPane target;
    private static Button underlay;
    private static PlusLoading handle;
    private static final AtomicInteger clicks = new AtomicInteger();
    private static final AtomicInteger closed = new AtomicInteger();

    public static void main(String[] args) throws Exception {
        var ready = new CountDownLatch(1);
        Platform.startup(ready::countDown);
        need(ready.await(25, TimeUnit.SECONDS), "JavaFX 启动");
        Platform.setImplicitExit(false);
        try {
            fx(() -> {
                Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
                underlay = new Button("目标");
                underlay.setOnAction(_ -> clicks.incrementAndGet());
                target = new StackPane(underlay);
                sceneRoot = new StackPane(target);
                window = new Stage();
                window.setScene(new Scene(sceneRoot, 460, 260));
                window.show();
                underlay.requestFocus();
                var options = new PlusLoading.Options("正在加载", true, null, null, null, closed::incrementAndGet);
                handle = PlusLoading.show(target, options);
                need(PlusLoading.show(target, PlusLoading.Options.defaults("另一个任务")) == handle, "同目标返回原句柄");
                handle.setText("更新后的描述");
                need(handle.mask().lookup(".ap-loading-text") instanceof Label label
                    && label.getText().equals("更新后的描述")
                    && handle.mask().getAccessibleText().equals(label.getText()), "可更新可见/无障碍文本");
            });
            Thread.sleep(300);
            fx(() -> {
                clickUnderlying();
                need(!underlay.isDisabled(), "不改目标禁用属性");
            });
            Thread.sleep(180);
            need(clicks.get() == 0, "底层动作被锁定");
            fx(() -> {
                sceneRoot.getChildren().clear();
                need(!handle.isShowing() && handle.mask().getParent() == null && closed.get() == 1,
                    "脱离场景移除遮罩、只调用一次 closed");
                handle.close();
                need(closed.get() == 1, "重复关闭幂等");
                sceneRoot.getChildren().add(target);
                handle = PlusLoading.show(target, new PlusLoading.Options("非锁定演示", false,
                    null, null, null, closed::incrementAndGet));
            });
            Thread.sleep(260);
            fx(PlusLoadingLifecycleProbe::clickUnderlying);
            Thread.sleep(160);
            need(clicks.get() == 1, "非锁定模式真实鼠标可穿透视觉遮罩");
            fx(() -> {
                handle.close();
                need(closed.get() == 2 && target.getChildren().size() == 1, "关闭后只保留原内容");
            });
            System.out.println("PLUS_LOADING_LIFECYCLE_PASS: singleton/text, locking, unlocked input, detach and idempotent close");
        } finally {
            fx(() -> { if (window != null) window.hide(); });
            Platform.exit();
        }
    }

    private static void clickUnderlying() {
        var bounds = underlay.localToScreen(underlay.getLayoutBounds());
        need(bounds != null, "真实按钮坐标");
        var robot = new Robot();
        robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
        robot.mouseClick(MouseButton.PRIMARY);
    }

    private static void need(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void fx(Runnable action) throws Exception {
        var task = new FutureTask<Void>(action, null);
        Platform.runLater(task);
        task.get(20, TimeUnit.SECONDS);
    }
}
