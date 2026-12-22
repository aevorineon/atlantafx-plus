/* SPDX-License-Identifier: MIT */

import atlantafx.base.theme.PrimerDark;
import atlantafx.sampler.Launcher;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.page.puls.PulsFeedbackPage;
import atlantafx.sampler.theme.SamplerTheme;
import atlantafx.sampler.theme.ThemeManager;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Popup;
import javafx.stage.Window;

/** 打开真实 Sampler 并用原生鼠标和 Esc 验证几个反馈浮层的颜色、焦点和内容。 */
public final class FeedbackSurfaceStyleProbe {
    private static Stage stage;
    private static Parent root;
    private static Parent page;
    private static ScrollPane document;

    public static void main(String[] args) throws Exception {
        var ready = new CountDownLatch(1);
        Platform.startup(ready::countDown);
        need(ready.await(30, TimeUnit.SECONDS), "JavaFX 启动");
        try {
            fx(() -> {
                stage = new Stage();
                new Launcher().start(stage);
                return null;
            });
            until(stage::isShowing, "Sampler 窗口");
            fx(() -> {
                if (args.length > 0 && args[0].equals("dark")) {
                    ThemeManager.getInstance().setTheme(new SamplerTheme(new PrimerDark()));
                }
                root = stage.getScene().getRoot();
                DefaultEventBus.getInstance().publish(new NavEvent(PulsFeedbackPage.class));
                return null;
            });
            until(() -> root.lookup("#puls-feedback-modal-open") != null, "真实反馈页面");
            fx(() -> {
                page = (Parent) root.lookup("#puls-feedback-page");
                document = (ScrollPane) page.lookup(".scroll-pane");
                return null;
            });
            activate("puls-feedback-modal-open");
            until(() -> root.lookup("#puls-feedback-center-surface") instanceof Region && focused("#puls-feedback-modal-close"),
                "正文模态卡片与关闭焦点");
            fx(() -> {
                var surface = (Region) root.lookup("#puls-feedback-center-surface");
                var description = (Label) surface.lookup(".puls-feedback-surface-copy");
                requireContrast(description, surface);
                requireFocusPaint((Region) root.lookup("#puls-feedback-modal-close"), surface);
                new Robot().keyType(KeyCode.ESCAPE);
                return null;
            });
            until(() -> root.lookup("#puls-feedback-center-surface") == null, "Esc 关闭正文模态");
            activate("puls-feedback-popover-open");
            until(() -> floating(".puls-feedback-popover-content") != null, "实际 Popover");
            Thread.sleep(420); // 等默认动画停止，避免 Robot 在过渡坐标点击。
            fx(() -> {
                var content = floating(".puls-feedback-popover-content");
                need(content.getInsets().getTop() >= 8, "弹出层读取 scoped CSS 内边距");
                var dismiss = (Button) content.lookup("#puls-feedback-popover-close");
                need(dismiss.getText().equals("关闭提示"), "保留清楚的关闭文字");
                click(dismiss.localToScreen(dismiss.getBoundsInLocal()));
                return null;
            });
            until(() -> floating(".puls-feedback-popover-content") == null, "Popover 真实关闭");
            System.out.println("Native modal + Popover pass");
            verifyTooltip("puls-feedback-tooltip-anchor", false);
            verifyTooltip("puls-feedback-tooltip-show", true);
            verifyMessagePositions();
            verifyAtlantaMessagePositions();
            activate("puls-feedback-dialog-open");
            until(() -> root.lookup(".puls-feedback-window-dialog") != null, "自定义窗口内确认");
            until(() -> root.lookup(".puls-feedback-window-dialog").lookupAll(".button").stream()
                .anyMatch(n -> n instanceof Button b && b.getText().equals("取消") && b.isFocused()), "对话框默认聚焦取消");
            fx(() -> {
                var surface = root.lookup(".puls-feedback-window-dialog");
                need(surface.lookupAll(".button").stream().anyMatch(n -> n instanceof Button b && b.getText().equals("确认")),
                    "窗口动作使用本地语言，不显示空白文字");
                new Robot().keyType(KeyCode.ESCAPE);
                return null;
            });
            until(() -> root.lookup(".puls-feedback-window-dialog") == null && focused("#puls-feedback-dialog-open"),
                "窗口内确认关闭与焦点归位");
            need(fx(() -> toasts().isEmpty()), "取消反馈不创建成功消息");
            activate("puls-feedback-dialog-open");
            until(() -> root.lookup(".puls-feedback-window-dialog") != null, "第二次打开确认");
            fx(() -> {
                var confirm = root.lookup("#message-box-confirm");
                click(confirm.localToScreen(confirm.getBoundsInLocal()));
                return null;
            });
            until(() -> root.lookup(".puls-feedback-window-dialog") == null && toasts().stream()
                .anyMatch(card -> ((Label) card.lookup(".ap-message-toast-text")).getText().equals("已确认本次操作")),
                "实际确认显示成功消息");
            fx(() -> {
                toasts().stream().filter(card -> ((Label) card.lookup(".ap-message-toast-text")).getText().equals("已确认本次操作"))
                    .forEach(FeedbackSurfaceStyleProbe::requireUniformToastBorder);
                return null;
            });
            activate("puls-feedback-fullscreen-loading-open");
            until(() -> focused("#puls-feedback-fullscreen-loading-stop"), "加载层取消焦点");
            fx(() -> {
                var mask = root.lookup("#puls-feedback-fullscreen-loading-mask");
                var card = (Region) mask.lookup(".ap-loading-card");
                need(card.getBackground() == null && card.getBorder() == null, "加载指示不使用实底卡片");
                var cancel = (Region) root.lookup("#puls-feedback-fullscreen-loading-stop");
                requireContrast((Label) card.lookup(".ap-loading-text"), cancel);
                requireFocusPaint(cancel, cancel);
                new Robot().keyType(KeyCode.ESCAPE);
                return null;
            });
            until(() -> root.lookup("#puls-feedback-fullscreen-loading-mask") == null, "加载层解除");
            System.out.println("FEEDBACK_SURFACES_PASS: Puls + AtlantaFX nine-position messages/replacement/expiry; two Tooltip pointers; "
                + "custom MessageBox and transparent Loading; text/focus contrast; Esc and focus restoration");
        } finally {
            try { fx(() -> { stage.hide(); return null; }); } finally { Platform.exit(); }
        }
    }

    private static void verifyTooltip(String id, boolean manual) throws Exception {
        if (manual) activate(id);
        else {
            reveal(id);
            fx(() -> {
                var node = root.lookup("#" + id);
                var b = node.localToScreen(node.getBoundsInLocal());
                new Robot().mouseMove(b.getCenterX(), b.getCenterY());
                return null;
            });
        }
        until(() -> floating(".puls-feedback-tip-copy") != null && floating(".puls-feedback-tip-pointer") != null,
            "真实 Tooltip 正文及方向三角");
        fx(() -> {
            var copy = (Label) floating(".puls-feedback-tip-copy");
            var arrow = floating(".puls-feedback-tip-pointer");
            requireContrast(copy, copy);
            need(copy.getBorder() != null && !copy.getBorder().getStrokes().isEmpty(), "Tooltip 有主题轮廓");
            var control = root.lookup("#" + id);
            var target = control.localToScreen(control.getBoundsInLocal());
            var pointer = arrow.localToScreen(arrow.getBoundsInLocal());
            need(pointer != null && Math.abs(pointer.getCenterX() - target.getCenterX()) < 12,
                "提示指针指向实际触发按钮");
            new Robot().mouseMove(5, 5);
            new Robot().keyType(KeyCode.ESCAPE);
            return null;
        });
        until(() -> floating(".puls-feedback-tip-pointer") == null, "Tooltip 关闭");
    }

    private static void verifyMessagePositions() throws Exception {
        reveal("puls-feedback-toast-top-left");
        fx(() -> {
            var control = (CheckBox) root.lookup("#puls-feedback-example-message-toast").lookup(".check-box");
            if (!control.isSelected()) control.fire();
            return null;
        });
        var positions = java.util.List.of("top-left", "top-center", "top-right", "center-left", "center",
            "center-right", "bottom-left", "bottom-center", "bottom-right");
        for (int index=0; index<positions.size(); index++) {
            int count = index + 1;
            activate("puls-feedback-toast-" + positions.get(index));
            until(() -> toasts().size() == count, "显示九个独立位置：" + positions.get(index));
        }
        fx(() -> {
            var host = root.localToScreen(root.getLayoutBounds());
            var xs = new java.util.HashSet<Integer>();
            var ys = new java.util.HashSet<Integer>();
            var points = new java.util.HashSet<String>();
            for (var toast : toasts()) {
                var rect = toast.localToScreen(toast.getLayoutBounds());
                double relativeX = (rect.getCenterX()-host.getMinX())/host.getWidth();
                double relativeY = (rect.getCenterY()-host.getMinY())/host.getHeight();
                int x = relativeX < .33 ? 0 : relativeX > .67 ? 2 : 1;
                int y = relativeY < .33 ? 0 : relativeY > .67 ? 2 : 1;
                xs.add(x); ys.add(y); points.add(x + ":" + y);
                requireContrast((Label) toast.lookup(".ap-message-toast-text"), toast);
                requireUniformToastBorder(toast);
            }
            need(xs.size()==3 && ys.size()==3 && points.size()==9, "真实窗口内分布九宫格");
            return null;
        });
        var original = fx(() -> toasts().stream().filter(toast ->
            ((Label) toast.lookup(".ap-message-toast-text")).getText().startsWith("左上 ·")).findFirst().orElseThrow());
        activate("puls-feedback-toast-top-left");
        until(() -> toasts().size() == 9 && !toasts().contains(original), "同位置替换不泄漏旧消息");
        activate("puls-feedback-toast-clear");
        until(() -> toasts().isEmpty(), "关闭后不保留消息窗口");
        reveal("puls-feedback-toast-bottom-center");
        fx(() -> {
            var option = (CheckBox) root.lookup("#puls-feedback-example-message-toast").lookup(".check-box");
            option.fire();
            return null;
        });
        activate("puls-feedback-toast-bottom-center");
        until(() -> toasts().size() == 1, "实际短时消息");
        until(() -> toasts().isEmpty(), "短时消息自动消失");
    }

    private static void verifyAtlantaMessagePositions() throws Exception {
        reveal("atlanta-message-top-left");
        var ids = java.util.List.of("top-left", "top-center", "top-right", "center-left", "center", "center-right",
            "bottom-left", "bottom-center", "bottom-right");
        fx(() -> {
            ((CheckBox) root.lookup("#atlanta-message-manual")).fire();
            for (String id : ids) ((Button) root.lookup("#atlanta-message-" + id)).fire();
            return null;
        });
        until(() -> atlantaMessages().size() == 9, "九个真正的 AtlantaFX Message Popup");
        fx(() -> {
            var window = root.localToScreen(root.getLayoutBounds());
            var points = new java.util.HashSet<String>();
            for (var message : atlantaMessages()) {
                var bounds = message.localToScreen(message.getLayoutBounds());
                int col = (int) Math.clamp(3 * (bounds.getCenterX() - window.getMinX()) / window.getWidth(), 0, 2);
                int row = (int) Math.clamp(3 * (bounds.getCenterY() - window.getMinY()) / window.getHeight(), 0, 2);
                points.add(row + ":" + col);
                need(message.getGraphic() instanceof org.kordamp.ikonli.javafx.FontIcon, "原版控件拥有可见图标");
            }
            need(points.size() == 9 && toasts().isEmpty(), "原版控件单独在九宫格显示，不是 Puls Popup");
            return null;
        });
        var prior = fx(() -> atlantaMessages().stream().filter(m -> m.getTitle().startsWith("左上")).findFirst().orElseThrow());
        fx(() -> {
            ((Button) root.lookup("#atlanta-message-top-left")).fire();
            return null;
        });
        until(() -> atlantaMessages().size() == 9 && !atlantaMessages().contains(prior), "原版同一位置替换");
        fx(() -> {
            var close = atlantaMessages().stream().filter(m -> m.getTitle().startsWith("左上"))
                .findFirst().orElseThrow().lookup(".close-button");
            click(close.localToScreen(close.getBoundsInLocal()));
            return null;
        });
        until(() -> atlantaMessages().size() == 8, "原版消息真实点击关闭");
        fx(() -> {
            ((Button) root.lookup("#atlanta-message-clear")).fire();
            return null;
        });
        until(() -> atlantaMessages().isEmpty(), "批量关闭原版消息");
        fx(() -> {
            ((CheckBox) root.lookup("#atlanta-message-manual")).fire();
            ((Button) root.lookup("#atlanta-message-bottom-center")).fire();
            return null;
        });
        until(() -> atlantaMessages().size() == 1, "原版自动消息显示");
        until(() -> atlantaMessages().isEmpty(), "原版消息真实计时关闭");
    }

    private static java.util.List<atlantafx.base.controls.Message> atlantaMessages() {
        return Window.getWindows().stream().filter(w -> w instanceof Popup p && p.getOwnerWindow() == stage && p.isShowing())
            .map(w -> w.getScene().lookup("#atlanta-nine-message"))
            .filter(atlantafx.base.controls.Message.class::isInstance)
            .map(atlantafx.base.controls.Message.class::cast).toList();
    }

    private static void requireUniformToastBorder(Region toast) {
        var edge = toast.getBorder().getStrokes().getFirst();
        var width = edge.getWidths();
        need(width.getTop() == 1 && width.getRight() == 1 && width.getBottom() == 1 && width.getLeft() == 1
                && edge.getTopStroke().equals(edge.getRightStroke()) && edge.getTopStroke().equals(edge.getBottomStroke())
                && edge.getTopStroke().equals(edge.getLeftStroke()),
            "九方向提示和确认成功消息使用统一的中性边框");
    }

    private static java.util.List<Region> toasts() {
        return Window.getWindows().stream().filter(w -> w instanceof Popup p && p.getOwnerWindow()==stage && p.isShowing())
            .map(w -> w.getScene().lookup("#puls-message-toast"))
            .filter(Region.class::isInstance).map(Region.class::cast).toList();
    }

    private static boolean focused(String selector) {
        var node = root.lookup(selector);
        return node != null && node.isFocused();
    }

    private static Region floating(String selector) {
        return Window.getWindows().stream().filter(w -> w != stage && w.isShowing() && w.getScene() != null)
            .flatMap(w -> w.getScene().getRoot().lookupAll(selector).stream())
            .filter(Region.class::isInstance).map(Region.class::cast)
            .filter(node -> !selector.equals(".puls-feedback-tooltip") || node instanceof Label)
            .findFirst().orElse(null);
    }

    private static void reveal(String id) throws Exception {
        fx(() -> {
            root.applyCss();
            root.layout();
            var node = root.lookup("#" + id);
            need(node != null, id);
            var content = document.getContent();
            var local = content.sceneToLocal(node.localToScene(node.getBoundsInLocal()));
            double extent = content.getLayoutBounds().getHeight() - document.getViewportBounds().getHeight();
            if (extent > 0) document.setVvalue(Math.clamp((local.getMinY() - 132)/extent, 0.0, 1.0));
            return null;
        });
        Thread.sleep(180);
    }

    private static void activate(String id) throws Exception {
        reveal(id);
        fx(() -> {
            var node = root.lookup("#" + id);
            click(node.localToScreen(node.getBoundsInLocal()));
            return null;
        });
    }

    private static void click(Bounds bounds) {
        need(bounds != null, "实际点击坐标");
        var robot = new Robot();
        robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
        robot.mouseClick(MouseButton.PRIMARY);
    }

    private static void requireContrast(Label text, Region paper) {
        var foreground = (Color) text.getTextFill();
        var background = (Color) paper.getBackground().getFills().getFirst().getFill();
        need(contrast(foreground, background) >= 4.5, "可见正文对比度");
    }

    private static void requireFocusPaint(Region control, Region paper) {
        var foreground = (Color) control.getBorder().getStrokes().getFirst().getTopStroke();
        var background = (Color) paper.getBackground().getFills().getFirst().getFill();
        need(foreground.getOpacity() >= .99 && contrast(foreground, background) >= 3.0, "键盘焦点对比度");
    }

    private static double contrast(Color a, Color b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x,y) + .05) / (Math.min(x,y) + .05);
    }

    private static double luminance(Color c) {
        return .2126 * linear(c.getRed()) + .7152 * linear(c.getGreen()) + .0722 * linear(c.getBlue());
    }

    private static double linear(double value) {
        return value <= .04045 ? value / 12.92 : Math.pow((value + .055) / 1.055, 2.4);
    }

    private static void until(BooleanSupplier condition, String checkpoint) throws Exception {
        for (int tries=0; tries<60; tries++) {
            if (fx(condition::getAsBoolean)) return;
            Thread.sleep(85);
        }
        throw new AssertionError(checkpoint);
    }

    private static <T> T fx(Callable<T> work) throws Exception {
        var task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(25, TimeUnit.SECONDS);
    }

    private static void need(boolean check, String message) {
        if (!check) throw new AssertionError(message);
    }
}
