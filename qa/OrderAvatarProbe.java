/* SPDX-License-Identifier: MIT */
import atlantafx.orders.OrderManagementApp;
import io.github.aevorineon.atlantafxplus.controls.Avatar;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.robot.Robot;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javax.imageio.ImageIO;

/** 三次原生进程，同一隔离偏好目录使用模式 write、read-reset、defaults。通过真实拖放导入。 */
public final class OrderAvatarProbe {
    private static Stage stage, dragWindow;
    private static Robot robot;
    private static Path directory;
    private static Path workspace;
    private static Node dragSource;

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || System.getProperty("java.util.prefs.userRoot") == null
            || System.getProperty("plus.orders.file") == null) throw new IllegalArgumentException("使用隔离设置、订单路径及测试模式。");
        workspace = Path.of(System.getProperty("plus.orders.file"));
        directory = workspace.getParent();
        var ready = new FutureTask<>(() -> { Platform.setImplicitExit(false); return null; });
        Platform.startup(ready);
        ready.get(20, TimeUnit.SECONDS);
        try {
            fx(() -> {
                stage = new Stage();
                new OrderManagementApp().start(stage);
                stage.setX(310); stage.setY(40); stage.setWidth(950); stage.setHeight(730);
                stage.toFront(); stage.requestFocus();
                robot = new Robot();
                return null;
            });
            byte[] ledger = Files.readAllBytes(workspace);
            click(require("orders-nav-settings"));
            await(() -> lookup("orders-profile-avatar") != null, "未进入个人设置");
            switch (args[0]) {
                case "write" -> write();
                case "read-reset" -> readReset();
                case "defaults" -> check(fx(() -> !photo("orders-profile-avatar").isImageReady()
                    && !photo("orders-profile-summary-avatar").isImageReady()), "恢复默认后图片仍存在");
                default -> throw new IllegalArgumentException(args[0]);
            }
            check(Arrays.equals(ledger, Files.readAllBytes(workspace)), "修改头像不应改变订单文件");
            System.out.println("ORDER AVATAR PASS " + args[0]);
        } finally {
            fx(() -> { if (dragWindow != null) dragWindow.hide(); if (stage != null) stage.hide(); return null; });
            Platform.exit();
        }
    }

    private static void write() throws Exception {
        check(fx(() -> !photo("orders-profile-avatar").isImageReady()), "缺省应是名称缩写");
        var invalid = directory.resolve("invalid-portrait.png");
        Files.writeString(invalid, "not a png");
        drag(invalid);
        await(() -> status().contains("无法读取头像"), "损坏图片未拒绝");
        Path picture = fixture();
        drag(picture);
        await(() -> lookup("orders-profile-avatar-crop") != null, "图片未进入裁剪");
        screenshot("order-avatar-crop.png");
        clickCss(".orders-avatar-crop-cancel");
        await(() -> lookup("orders-profile-avatar-crop") == null, "取消未关闭裁剪");
        check(fx(() -> !photo("orders-profile-avatar").isImageReady()), "取消改了头像");
        drag(picture);
        await(() -> lookup("orders-profile-avatar-crop") != null, "重新导入未打开裁剪");
        fx(() -> { ((Slider) lookup("ap-crop-zoom")).setValue(2); ((Slider) lookup("ap-crop-horizontal")).setValue(1); return null; });
        clickCss(".orders-avatar-crop-apply");
        await(() -> photo("orders-profile-avatar").isImageReady(), "裁剪未更新草稿预览");
        check(fx(() -> !photo("orders-profile-summary-avatar").isImageReady()), "未保存已写到侧栏");
        var cropped = fx(() -> photo("orders-profile-avatar").getImage().getPixelReader().getArgb(30, 30));
        check((cropped & 0xff) > ((cropped >>> 16) & 0xff), "裁剪预览没有选中图片右侧");
        click(require("orders-settings-save"));
        await(() -> photo("orders-profile-summary-avatar").isImageReady(), "保存未写入侧栏");
        screenshot("order-avatar-saved.png");
    }

    private static void readReset() throws Exception {
        check(fx(() -> photo("orders-profile-avatar").isImageReady()
            && photo("orders-profile-summary-avatar").isImageReady()), "重启未恢复头像");
        click(require("orders-profile-avatar-remove"));
        check(fx(() -> !photo("orders-profile-avatar").isImageReady()
            && photo("orders-profile-summary-avatar").isImageReady()), "移除草稿提前影响了侧栏");
        click(require("orders-settings-discard"));
        check(fx(() -> photo("orders-profile-avatar").isImageReady()), "放弃未恢复已保存头像");
        click(require("orders-profile-avatar-remove"));
        click(require("orders-settings-save"));
        await(() -> !photo("orders-profile-summary-avatar").isImageReady(), "保存后的移除未应用到侧栏");
        drag(fixture());
        await(() -> lookup("orders-profile-avatar-crop") != null, "无法恢复头像并测试重置");
        clickCss(".orders-avatar-crop-apply");
        await(() -> photo("orders-profile-avatar").isImageReady(), "未恢复预览");
        click(require("orders-settings-save"));
        await(() -> photo("orders-profile-summary-avatar").isImageReady(), "未恢复已保存头像");
        click(require("orders-settings-reset"));
        await(() -> popup("恢复") != null, "没有打开恢复默认确认框");
        click(fx(() -> popup("恢复")));
        await(() -> !photo("orders-profile-summary-avatar").isImageReady()
            && !photo("orders-profile-avatar").isImageReady() && status().contains("已恢复默认"), "重置未清空已保存头像");
    }

    private static Path fixture() throws Exception {
        var file = directory.resolve("synthetic-profile.png");
        var image = new BufferedImage(360, 190, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 190; y++) for (int x = 0; x < 360; x++) {
            image.setRGB(x, y, x < 180 ? 0xfff54224 : 0xff145cef);
        }
        ImageIO.write(image, "PNG", file.toFile());
        return file;
    }

    private static void drag(Path path) throws Exception {
        fx(() -> {
            if (dragWindow != null) dragWindow.hide();
            dragWindow = new Stage(StageStyle.UNDECORATED);
            var text = new Label("QA local photo fixture");
            dragSource = new StackPane(text);
            dragSource.setOnDragDetected(event -> {
                var board = dragSource.startDragAndDrop(TransferMode.COPY);
                var files = new ClipboardContent();
                files.putFiles(List.of(path.toFile()));
                board.setContent(files);
                event.consume();
            });
            dragWindow.setScene(new Scene((StackPane)dragSource, 200, 70));
            dragWindow.setX(24); dragWindow.setY(120); dragWindow.show(); dragWindow.toFront();
            return null;
        });
        Thread.sleep(150);
        var from = fx(() -> bounds(dragSource));
        var to = fx(() -> bounds(lookup("orders-profile-avatar-drop")));
        fx(() -> { robot.mouseMove(from.getCenterX(), from.getCenterY()); robot.mousePress(MouseButton.PRIMARY); return null; });
        Thread.sleep(80);
        for (int i = 1; i <= 20; i++) {
            double t = i / 20.0;
            fx(() -> {
                robot.mouseMove(from.getCenterX() + (to.getCenterX() - from.getCenterX()) * t,
                    from.getCenterY() + (to.getCenterY() - from.getCenterY()) * t);
                return null;
            });
            Thread.sleep(22);
        }
        fx(() -> { robot.mouseRelease(MouseButton.PRIMARY); return null; });
        Thread.sleep(180);
        fx(() -> { dragWindow.hide(); stage.requestFocus(); return null; });
    }

    private static void screenshot(String name) throws Exception {
        String output = System.getProperty("plus.qa.avatar.screens");
        if (output == null) return;
        Thread.sleep(220);
        var image = fx(() -> stage.getScene().snapshot(null));
        var result = new BufferedImage((int) image.getWidth(), (int) image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < result.getHeight(); y++) for (int x = 0; x < result.getWidth(); x++) {
            result.setRGB(x, y, image.getPixelReader().getArgb(x, y));
        }
        ImageIO.write(result, "PNG", Path.of(output, name).toFile());
    }

    private static Node popup(String title) {
        return javafx.stage.Window.getWindows().stream().filter(w -> w != stage && w.isShowing() && w.getScene() != null)
            .flatMap(w -> w.getScene().getRoot().lookupAll(".button").stream())
            .filter(n -> n instanceof javafx.scene.control.Button b && title.equals(b.getText())).findFirst().orElse(null);
    }

    private static String status() { return ((Label) lookup("orders-settings-status")).getText(); }
    private static Avatar photo(String id) { return (Avatar) lookup(id); }
    private static Node lookup(String id) { return stage.getScene().getRoot().lookup("#" + id); }

    private static Node require(String id) throws Exception {
        await(() -> lookup(id) != null && lookup(id).isVisible(), "没有可用节点 " + id);
        return fx(() -> lookup(id));
    }

    private static Bounds bounds(Node node) { return node.localToScreen(node.getBoundsInLocal()); }

    private static void clickCss(String selector) throws Exception {
        await(() -> stage.getScene().getRoot().lookup(selector) != null, "找不到 " + selector);
        click(fx(() -> stage.getScene().getRoot().lookup(selector)));
    }

    private static void click(Node node) throws Exception {
        fx(() -> { var b = bounds(node); robot.mouseMove(b.getCenterX(), b.getCenterY()); robot.mouseClick(MouseButton.PRIMARY); return null; });
    }

    private static void await(Callable<Boolean> predicate, String error) throws Exception {
        for (int i = 0; i < 100; i++) {
            if (fx(predicate)) return;
            Thread.sleep(65);
        }
        throw new AssertionError(error);
    }

    private static <T> T fx(Callable<T> task) throws Exception {
        var call = new FutureTask<>(task); Platform.runLater(call); return call.get(20, TimeUnit.SECONDS);
    }

    private static void check(boolean valid, String message) { if (!valid) throw new AssertionError(message); }
}
