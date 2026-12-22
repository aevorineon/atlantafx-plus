/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.ModalPane;
import atlantafx.base.controls.Spin;
import io.github.aevorineon.atlantafxpuls.controls.PulsLoading;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import atlantafx.base.theme.PrimerDark;
import atlantafx.sampler.Launcher;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.page.puls.PulsFeedbackPage;
import atlantafx.sampler.theme.SamplerTheme;
import atlantafx.sampler.theme.ThemeManager;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuBar;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;

/** 通过真的 Launcher 测试模态方向、菜单和加载覆盖区域，不改变生产布局。 */
public final class FeedbackPanelsProbe {
    private static Stage stage;
    private static Parent root;
    private static Parent page;
    private static ScrollPane document;

    public static void main(String[] args) throws Exception {
        var started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        need(started.await(30, TimeUnit.SECONDS), "未启动 JavaFX");
        try {
            fx(() -> {
                stage = new Stage();
                new Launcher().start(stage);
                return null;
            });
            until("原采样器显示", stage::isShowing);
            fx(() -> {
                if (args.length > 0 && "dark".equals(args[0])) {
                    ThemeManager.getInstance().setTheme(new SamplerTheme(new PrimerDark()));
                }
                root = stage.getScene().getRoot();
                DefaultEventBus.getInstance().publish(new NavEvent(PulsFeedbackPage.class));
                return null;
            });
            until("反馈页面挂载", () -> root.lookup("#puls-feedback-page") instanceof Parent);
            fx(() -> {
                page = (Parent) root.lookup("#puls-feedback-page");
                document = (ScrollPane) page.lookup(".scroll-pane");
                return null;
            });

            for (String side : List.of("top", "right", "bottom", "left")) directions(side);
            fx(() -> {
                var toc = page.lookup(".outline");
                var top = toc.lookupAll(".label").stream().filter(n -> n instanceof Label l && ("Top".equals(l.getText()) || "顶部".equals(l.getText())))
                    .findFirst().orElseThrow();
                click(top);
                return null;
            });
            until("恢复目录原层及实际跳转", () -> document.getVvalue()<.025);
            styleStates();
            fullLoader();
            dataLoader();
            System.out.println("FEEDBACK PANELS PASS: all four edge bounds + real menu/input, full window and data mask + fixed/unknown progress.");
        } finally {
            try { fx(() -> { stage.hide(); return null; }); } finally { Platform.exit(); }
        }
    }

    private static void directions(String side) throws Exception {
        reveal("puls-feedback-edge-" + side);
        var modal = fx(() -> (ModalPane) page.lookup("#puls-feedback-modal"));
        double scroll = fx(() -> document.getVvalue());
        fx(() -> { click(find("puls-feedback-edge-" + side)); return null; });
        until("模态开启 " + side, modal::isDisplay);
        Thread.sleep(320);
        fx(() -> {
            var panel = bounds(find("puls-feedback-edge-panel"));
            var viewport = bounds(modal);
            var toc = outlineLayer(modal);
            need(modal.getViewOrder() < toc.getViewOrder(),
                "右侧目录遮住了工作面板");
            need(switch (side) {
                case "top" -> near(panel.getMinY(), viewport.getMinY()) && panel.getWidth() > 0.8 * viewport.getWidth();
                case "right" -> near(panel.getMaxX(), viewport.getMaxX()) && panel.getHeight() > 0.8 * viewport.getHeight();
                case "bottom" -> near(panel.getMaxY(), viewport.getMaxY()) && panel.getWidth() > 0.8 * viewport.getWidth();
                default -> near(panel.getMinX(), viewport.getMinX()) && panel.getHeight() > 0.8 * viewport.getHeight();
            }, "工作面板几何 " + side + " " + panel + " / " + viewport);
            var bar = (MenuBar) find("puls-feedback-edge-menu");
            bar.getMenus().getFirst().getItems().getFirst().fire();
            var input = (TextField) find("puls-feedback-edge-input");
            need(!input.getText().isEmpty() && input.isEditable(), "菜单真实填入文本");
            if ("right".equals(side)) screenshot("feedback-right");
            input.requestFocus();
            input.end();
            new Robot().keyType(KeyCode.A);
            return null;
        });
        until("输入真实按键", () -> ((TextField)find("puls-feedback-edge-input")).getText().endsWith("a"));
        fx(() -> { click(find("puls-feedback-edge-save")); return null; });
        until("模态结束及目录层还原", () -> !modal.isDisplay() && outlineLayer(modal).getViewOrder() == -20.0);
        fx(() -> {
            need(((Label)find("puls-feedback-edge-value")).getText().endsWith("a"), "保存实际输入");
            need(Math.abs(document.getVvalue()-scroll)<.025, "后台翻到另一段");
            return null;
        });
    }

    private static Node outlineLayer(ModalPane modal) {
        var toc = page.lookup(".outline");
        while (toc != null && toc.getParent() != null && toc.getParent() != modal.getParent()) toc = toc.getParent();
        need(toc != null && toc.getParent() == modal.getParent(), "右侧目录不在正文层");
        return toc;
    }

    private static void styleStates() throws Exception {
        reveal("puls-feedback-progress-ring");
        fx(() -> {
            need(((ProgressIndicator)find("puls-feedback-progress-ring")).getProgress()==.72, "圆环");
            need(((ProgressBar)find("puls-feedback-meter-success")).getProgress()==1, "完成");
            need(((ProgressBar)find("puls-feedback-meter-warning")).getProgress()==.68, "待确认");
            need(((ProgressBar)find("puls-feedback-meter-danger")).getProgress()==.52, "异常");
            need(((ProgressBar)find("puls-feedback-meter-unknown")).isIndeterminate(), "未知");
            return null;
        });
    }

    private static void fullLoader() throws Exception {
        reveal("puls-feedback-fullscreen-loading-open");
        var open = fx(() -> find("puls-feedback-fullscreen-loading-open"));
        double scroll = fx(document::getVvalue);
        fx(() -> { click(open); return null; });
        String maskId = "#puls-feedback-fullscreen-loading-mask";
        until("全窗口覆盖", () -> root.lookup(maskId) != null);
        until("全窗口原生不确定进度", () -> root.lookup(maskId).lookup(".ap-loading-spinner") instanceof ProgressIndicator i
            && i.isIndeterminate());
        fx(() -> {
            var view = bounds(root.lookup(maskId));
            var shell = bounds(root);
            need(Math.abs(view.getWidth()-shell.getWidth())<3&&Math.abs(view.getHeight()-shell.getHeight())<3,
                "全窗口非整窗: " + view + " / " + shell);
            screenshot("feedback-fullscreen-loading");
            var robot = new Robot();
            robot.mouseMove(view.getMaxX()-100, view.getCenterY());
            robot.mouseWheel(4);
            return null;
        });
        Thread.sleep(220);
        fx(() -> {
            need(Math.abs(document.getVvalue() - scroll)<.001, "遮罩覆盖期间正文不应滚动");
            new Robot().keyType(KeyCode.ESCAPE);
            return null;
        });
        until("全窗口停止", () -> root.lookup(maskId) == null
            && ((Label)find("puls-feedback-fullscreen-loading-result")).getText().startsWith("已取消"));
        until("关闭后返回来源焦点", () -> stage.getScene().getFocusOwner() == open);
    }

    private static void dataLoader() throws Exception {
        reveal("puls-feedback-data-loading-open");
        fx(() -> { click(find("puls-feedback-data-loading-open")); return null; });
        String maskId = "#puls-feedback-data-loading-mask";
        var table = fx(() -> (TableView<?>)find("puls-feedback-loading-table"));
        until("数据遮罩显示", () -> root.lookup(maskId) != null);
        reveal("puls-feedback-data-loading-stop");
        fx(() -> {
            var overlay = bounds(root.lookup(maskId));
            var data = bounds(table);
            need(near(overlay.getMinX(),data.getMinX()) && near(overlay.getMinY(),data.getMinY())
                && near(overlay.getMaxX(),data.getMaxX()) && near(overlay.getMaxY(),data.getMaxY())
                && overlay.getHeight() < document.getHeight(), "数据遮罩尺寸不对");
            need(!table.isDisabled() && table.getItems().getFirst().equals("初始记录 A"), "读取中应保留旧数据及原可用属性");
            need(root.lookup(maskId).lookup(".ap-loading-spinner") instanceof atlantafx.base.controls.Spin,
                "没用自定义图形");
            var mask = (javafx.scene.layout.StackPane) root.lookup(maskId);
            var fill = ((Region) mask.getChildren().getFirst()).getBackground().getFills().getFirst().getFill();
            need(mask.getAccessibleText().equals("正在读取示例表格")
                && fill.equals(javafx.scene.paint.Color.rgb(81, 113, 150, .45)), "自定义提示和遮罩背景生效");
            screenshot("feedback-data-loading");
            click(find("puls-feedback-data-loading-stop"));
            return null;
        });
        until("取消后旧数据", () -> root.lookup(maskId) == null && table.getItems().size()==2 && !table.isDisabled());
        reveal("puls-feedback-data-loading-custom");
        fx(() -> { click(find("puls-feedback-data-loading-custom")); return null; });
        reveal("puls-feedback-data-loading-open");
        fx(() -> { click(find("puls-feedback-data-loading-open")); return null; });
        until("关掉自定义后改用标准旋转指示", () -> root.lookup(maskId) != null
            && root.lookup(maskId).lookup(".ap-loading-spinner") instanceof ProgressIndicator i && i.isIndeterminate());
        until("第二轮加载后数据替换", () -> root.lookup(maskId) == null && table.getItems().size()==3);
    }

    private static void reveal(String id) throws Exception {
        fx(() -> {
            root.applyCss();
            root.layout();
            var item = find(id);
            var content = document.getContent();
            var box = content.sceneToLocal(bounds(item));
            double extent = content.getLayoutBounds().getHeight() - document.getViewportBounds().getHeight();
            if (extent > 0) document.setVvalue(Math.clamp((box.getMinY()-92)/extent,0.0,1.0));
            root.applyCss();
            root.layout();
            return null;
        });
        Thread.sleep(160);
    }

    private static Bounds bounds(Node node) { return node.localToScene(node.getLayoutBounds()); }
    private static Node find(String id) {
        var n=root.lookup("#" + id);
        if (n == null) throw new AssertionError("缺少 " + id);
        return n;
    }

    private static void screenshot(String name) {
        var folder = System.getProperty("puls.feedback.screens", "");
        if (folder.isBlank()) return;
        try {
            var path = java.nio.file.Path.of(folder);
            java.nio.file.Files.createDirectories(path);
            var image = stage.getScene().snapshot(null);
            javax.imageio.ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(image, null), "png",
                path.resolve(name + ".png").toFile());
        } catch (java.io.IOException error) {
            throw new java.io.UncheckedIOException(error);
        }
    }

    private static boolean near(double a,double b) { return Math.abs(a-b)<19; }
    private static void click(Node n) {
        var b=n.localToScreen(n.getBoundsInLocal());
        var robot=new Robot();
        robot.mouseMove(b.getCenterX(),b.getCenterY());
        robot.mouseClick(MouseButton.PRIMARY);
    }

    private static <T> T fx(Callable<T> task) throws Exception {
        var future=new FutureTask<>(task);
        Platform.runLater(future);
        return future.get(45, TimeUnit.SECONDS);
    }

    private static void until(String label,BooleanSupplier ready) throws Exception {
        for(int tries=0;tries<135;tries++) {
            if(fx(ready::getAsBoolean)) return;
            Thread.sleep(40);
        }
        throw new AssertionError(label);
    }

    private static void need(boolean test,String message) { if(!test) throw new AssertionError(message); }
}
