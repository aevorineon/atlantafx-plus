/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.ModalPane;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.scaffold.ui.AdminDialogs;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Window;

/** 实窗核验窗口与场景内弹层的单层外框、自然高度、固定操作区及遮罩生命周期。 */
public final class AdminDialogsProbe {
    private static StackPane host;
    private static Stage stage;
    private static Dialog<ButtonType> compact;
    private static Dialog<ButtonType> tall;

    public static void main(String[] args) throws Exception {
        var started = new CountDownLatch(1);
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            started.countDown();
        });
        check(started.await(20, TimeUnit.SECONDS), "JavaFX did not start");
        try {
            for (Theme theme : List.of(new ScaffoldThemes.ClearDay(), new ScaffoldThemes.GraphiteNight())) {
                windowChrome(theme);
                modalChrome();
                System.out.println("ADMIN_DIALOGS_PASS " + theme.getName());
            }
        } finally {
            fx(() -> {
                List.copyOf(Window.getWindows()).forEach(Window::hide);
                return null;
            });
            Platform.exit();
        }
    }

    private static void windowChrome(Theme theme) throws Exception {
        fx(() -> {
            ThemeManager.instance().setTheme(theme);
            host = new StackPane(new Label("订单工作台"));
            stage = new Stage();
            stage.setScene(new Scene(host, 820, 575));
            AdminDialogs.install(stage.getScene());
            stage.show();
            var scroll = AdminDialogs.scrollBody(new Label("这是一行简短说明"), stage, 410);
            compact = AdminDialogs.window(stage, "查看订单摘要", scroll, 570);
            compact.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            compact.show();
            return null;
        });
        fx(() -> {
            var pane = compact.getDialogPane();
            pane.applyCss();
            pane.layout();
            var body = (StackPane) pane.getContent();
            check(body.getParent() == pane && body.getChildren().size() == 1,
                "Window body isn't one direct layout container");
            check(clear(body), "Window body painted a second dialog frame");
            check(body.getInsets().getLeft() >= 18 && body.getInsets().getRight() >= 18,
                "Window body is touching its outer frame");
            var scroll = (ScrollPane) body.getChildren().getFirst();
            check(clear(scroll) && clear((Region) scroll.lookup(".viewport")), "Scroll body painted a second frame");
            check(scroll.getHeight() > 10 && scroll.getHeight() < 110,
                "Short content forced a tall viewport: " + scroll.getHeight());
            check(pane.getBorder().getStrokes().size() == 1, "Window doesn't have one exterior border");
            check(maskCount() == 1, "First modal did not shade owner exactly once");
            var longContent = new Region();
            longContent.setMinHeight(760);
            longContent.setPrefHeight(760);
            var viewport = AdminDialogs.scrollBody(longContent, stage, 410);
            tall = AdminDialogs.window(stage, "修改订单", viewport, 575);
            tall.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
            tall.show();
            return null;
        });
        fx(() -> {
            var pane = tall.getDialogPane();
            pane.applyCss();
            pane.layout();
            var scroll = (ScrollPane) ((StackPane) pane.getContent()).getChildren().getFirst();
            Node footer = pane.lookup(".button-bar");
            Node header = pane.lookup(".commerce-dialog-heading");
            check(scroll.getHeight() > 200 && scroll.getHeight() <= 411, "Long content lacks a bounded viewport");
            check(footer != null && footer.getBoundsInParent().getMaxY() <= pane.getHeight() + 1,
                "Actions disappeared below viewport");
            check(header != null && ((Region) header).getBorder().getStrokes().getFirst().getWidths().getBottom() == 1,
                "Heading is not separated by a divider");
            check(maskCount() == 1, "Two sibling windows darkened the same owner twice");

            var previous = pane.getEffect();
            var nested = AdminDialogs.window(pane.getScene().getWindow(), "裁切预览", new Label("局部任务"), 320);
            nested.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            nested.show();
            check(pane.getEffect() instanceof ColorAdjust && pane.getEffect() != previous,
                "Nested dialog did not shade its immediate owner");
            nested.hide();
            check(pane.getEffect() == previous, "Nested dialog did not restore owner effect");

            tall.hide();
            check(maskCount() == 1, "Closing one sibling cleared the other sibling's owner scrim");
            compact.hide();
            check(maskCount() == 0, "Owner scrim remained after final close");
            return null;
        });
    }

    private static void modalChrome() throws Exception {
        var card = fx(() -> {
            var modal = new ModalPane();
            host.getChildren().add(modal);
            var button = new Button("知道了");
            var actions = new HBox(button);
            actions.setAlignment(Pos.CENTER_RIGHT);
            var result = AdminDialogs.modal(modal, "导出库存", new Label("只包含当前查询结果。"), actions, 420);
            AdminDialogs.show(modal, result);
            return result;
        });
        fx(() -> {
            host.applyCss();
            host.layout();
            check(card.lookupAll(".orders-modal-card").size() == 1,
                "Scene modal exposed more than one outer frame");
            var heading = (Region) card.lookup(".admin-dialog-heading");
            var body = (Region) card.lookup(".admin-dialog-body");
            var footer = (Region) card.lookup(".orders-modal-actions");
            check(heading != null && body != null && footer != null,
                "Scene modal is missing a semantic region");
            check(clear(body) && body.getInsets().getLeft() >= 18,
                "Scene modal body has a redundant frame or no gutter: " + body.getInsets());
            check(card.getBorder().getStrokes().size() == 1, "Scene modal outer frame not explicit");
            check(heading.getBoundsInParent().getMaxY() <= body.getBoundsInParent().getMinY()
                && body.getBoundsInParent().getMaxY() <= footer.getBoundsInParent().getMinY(),
                "Scene modal sections overlap");
            AdminDialogs.closeButton(card).fire();
            var modal = (ModalPane) host.getChildren().getLast();
            check(!modal.isDisplay() && modal.getContent() == null, "Close button did not release modal content");
            stage.hide();
            return null;
        });
    }

    private static long maskCount() {
        return host.getChildren().stream().filter(n -> n.getStyleClass().contains("orders-dialog-scrim")).count();
    }

    private static boolean clear(Region region) {
        return region != null && (region.getBorder() == null || region.getBorder().isEmpty())
            && (region.getBackground() == null || region.getBackground().getFills().stream()
                .allMatch(fill -> fill.getFill() instanceof Color c && c.getOpacity() == 0));
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        var job = new FutureTask<T>(action);
        Platform.runLater(job);
        return job.get(20, TimeUnit.SECONDS);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
