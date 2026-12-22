/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.Border;
import io.github.aevorineon.atlantafxpuls.controls.Borders;
import io.github.aevorineon.atlantafxpuls.controls.PulsConfig;
import io.github.aevorineon.atlantafxpuls.controls.Popconfirm;
import io.github.aevorineon.atlantafxpuls.controls.Tour;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.PopupWindow;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

public final class PulsFluentAndCenteredTourProbe extends Application {
    @Override public void start(Stage stage) {
        var root = new VBox(14);
        var scene = new Scene(root, 980, 660);
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        stage.setScene(scene);
        var preset = PulsConfig.of(Button.class).set(Button::setText, "原生按钮");
        var alternate = preset.set(Button::setText, "另一个变体").create(Button::new);
        var action = preset.create(Button::new);
        check("原生按钮".equals(action.getText()) && "另一个变体".equals(alternate.getText()), "配置变体相互独立");
        var count = new AtomicInteger();
        action.setOnAction(_ -> count.incrementAndGet());
        var builder = Borders.wrap(action).lineBorder().width(2).padding(7).build()
            .emptyBorder().padding(4).build()
            .lineBorder().style(Border.Variant.DASHED).color(Color.STEELBLUE).radius(10).build();
        var frame = (Border) builder.build();
        check(action.getParent().getParent().getParent() == frame, "真实三层装饰");
        var anchor = new Button("锚点");
        root.getChildren().addAll(frame, anchor);
        stage.show();
        root.applyCss();
        root.layout();
        var stroke = frame.getBorder().getStrokes().getFirst();
        check(stroke.getTopStroke().equals(Color.STEELBLUE), "颜色从 JavaFX CSS 真实生效");
        check(stroke.getTopStyle().getDashArray().size() == 2, "虚线从 JavaFX CSS 真实生效");
        action.fire();
        check(count.get() == 1, "包装不会替换按钮事件");
        expectIllegal(() -> builder.build());
        expectIllegal(() -> Borders.wrap(action).lineBorder().build().build());
        var tour = new Tour(List.of(new Tour.Stop("居中说明", "无箭头"),
            new Tour.Stop(anchor, "目标", "显示箭头"), new Tour.Stop("结束说明", "回到居中")));
        tour.setModal(true);
        check(tour.start(action), "无锚点开始");
        after(() -> {
            var popup = popup();
            check(Math.abs(popup.getX() + popup.getWidth() / 2 - (scene.getWindow().getX() + scene.getX() + scene.getWidth() / 2)) < 4,
                "居中卡片水平居中，popup=" + popup.getX() + " width=" + popup.getWidth()
                    + " scene=" + scene.getWindow().getX() + "/" + scene.getX() + "/" + scene.getWidth());
            check(Math.abs(popup.getY() + popup.getHeight() / 2 - (scene.getWindow().getY() + scene.getY() + scene.getHeight() / 2)) < 5,
                "居中卡片垂直居中，popup=" + popup.getY() + " height=" + popup.getHeight()
                    + " scene=" + scene.getWindow().getY() + "/" + scene.getY() + "/" + scene.getHeight());
            check(!popup.getScene().getRoot().lookup(".ap-pointer-fill").isVisible(), "居中无箭头");
            check(root.lookup("#ap-tour-mask") != null, "居中步骤有模态遮罩");
            find(popup, "下一步").fire();
            after(() -> {
                check(tour.getIndex() == 1 && popup().getScene().getRoot().lookup(".ap-pointer-fill").isVisible(),
                    "后续锚点恢复箭头");
                find(popup(), "下一步").fire();
                after(() -> {
                    check(tour.getIndex() == 2 && !popup().getScene().getRoot().lookup(".ap-pointer-fill").isVisible(),
                        "回到无锚点时正确隐藏箭头");
                    find(popup(), "完成").fire();
                    check(tour.getIndex() == -1 && root.lookup("#ap-tour-mask") == null, "清理模态");
                    testPopconfirm(stage, anchor);
                });
            });
        });
    }

    private static void testPopconfirm(Stage stage, Button anchor) {
        var confirmed = new AtomicInteger();
        var cancelled = new AtomicInteger();
        var alert = new Popconfirm("自定义图标和操作区");
        alert.setWidth(238);
        alert.setHideIcon(true);
        alert.setOnConfirm(confirmed::incrementAndGet);
        alert.setOnCancel(cancelled::incrementAndGet);
        alert.setActionsFactory(callbacks -> {
            var yes = new Button("应用");
            var no = new Button("返回");
            yes.setOnAction(_ -> callbacks.confirm().run());
            no.setOnAction(_ -> callbacks.cancel().run());
            return new javafx.scene.layout.HBox(8, no, yes);
        });
        check(alert.show(anchor), "打开自定义气泡");
        after(() -> {
            check(Math.abs(popup().getWidth() - 238) < 2 && alert.isHideIcon(), "指定宽度且隐藏默认图标");
            find(popup(), "返回").fire();
            check(cancelled.get() == 1 && confirmed.get() == 0 && !alert.isShowing(), "独立取消回调");
            check(alert.show(anchor), "气泡再次打开");
            after(() -> {
                find(popup(), "应用").fire();
                check(confirmed.get() == 1 && cancelled.get() == 1 && !alert.isShowing(), "独立确认回调");
                stage.close();
                System.out.println("PULS_FLUENT_CENTERED_TOUR_PASS");
                System.out.println("PULS_POPCONFIRM_CUSTOM_ACTIONS_PASS");
                Platform.exit();
            });
        });
    }

    private static void after(Runnable action) {
        var timer = new PauseTransition(Duration.millis(250));
        timer.setOnFinished(_ -> {
            try {
                action.run();
            } catch (Throwable error) {
                error.printStackTrace();
                System.exit(1);
            }
        });
        timer.play();
    }

    private static PopupWindow popup() {
        return Window.getWindows().stream().filter(w -> w instanceof PopupWindow && w.isShowing())
            .map(PopupWindow.class::cast).findFirst().orElseThrow();
    }

    private static Button find(PopupWindow popup, String text) {
        return popup.getScene().getRoot().lookupAll(".button").stream().filter(Button.class::isInstance)
            .map(Button.class::cast).filter(b -> text.equals(b.getText())).findFirst().orElseThrow();
    }

    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
    }

    private static void expectIllegal(Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("必须拒绝重复包装或直接抢占节点");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
