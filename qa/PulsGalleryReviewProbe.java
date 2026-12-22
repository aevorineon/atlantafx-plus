/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.Message;
import atlantafx.base.controls.ModalPane;
import atlantafx.base.controls.Notification;
import atlantafx.base.controls.Popover;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.Styles;
import atlantafx.sampler.Resources;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.ThemeEvent;
import atlantafx.sampler.layout.MainModel;
import atlantafx.sampler.layout.Nav;
import atlantafx.sampler.page.ExampleBox;
import atlantafx.sampler.page.Snippet;
import atlantafx.sampler.page.components.AccordionPage;
import atlantafx.sampler.page.puls.PulsFeedbackPage;
import atlantafx.sampler.page.puls.PulsPages;
import io.github.aevorineon.atlantafxpuls.samples.TableDocExamples;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TreeItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.PopupWindow;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

/** 真实 Stage 回归：超长源码、导航标签、主题及实际反馈行为。 */
public class PulsGalleryReviewProbe extends Application {
    private boolean success;
    private Stage stage;
    private VBox root;

    @Override public void start(Stage stage) {
        this.stage = stage;
        Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> fail(error));
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        root = new VBox();
        root.setMinWidth(0);
        var scene = new Scene(root, 700, 650);
        scene.getStylesheets().add(Resources.resolve("assets/styles/index.css"));
        stage.setScene(scene);
        stage.show();
        later(this::code);
    }

    private void code() {
        var snippet = new Snippet(TableDocExamples.class, 1);
        var source = snippet.getSourceCode();
        require(source.lines().mapToInt(String::length).max().orElse(0) > 2_000, "必须使用实际超长 Java 代码");
        var box = new ExampleBox(new Label("真实预览"), snippet);
        root.getChildren().setAll(box);
        layout();
        clickTab(box, "Code");
        layout();
        var area = (Snippet.SourcePane) box.lookup(".snippet");
        require(area != null && area.getHeight() >= 120 && area.lookup(".viewport") != null, "真实限高源码视口");
        require(area.getSourceText().equals(source), "源码字符和换行未被修改");
        double initial = area.getWidth();
        require(initial > 400 && area.getBoundsInParent().getWidth() <= box.getWidth() + 1, "宽窗口源码只能在框内");
        require(area.getFormattedText().lines().count() > source.lines().count(), "实际长源码增加语句换行");
        require(area.isFitToWidth() && !horizontal(area).isVisible()
            && area.getContent().getLayoutBounds().getWidth() <= area.getViewportBounds().getWidth() + 1,
            "正常窗口自动换行且不产生水平滚动条");
        shortcut(area, KeyCode.A);
        shortcut(area, KeyCode.C);
        require(source.equals(Clipboard.getSystemClipboard().getString()), "复制所选原始文字");
        var chinese = new Snippet.SourcePane("//" + "中文无分隔符源码".repeat(130));
        root.getChildren().setAll(chinese);
        stage.setWidth(235);
        later(() -> narrow(box, area, chinese, source, initial));
    }

    private void narrow(ExampleBox box, Snippet.SourcePane area, Snippet.SourcePane chinese,
                        String source, double initial) {
        layout();
        require(chinese.getWidth() < initial - 120 && chinese.getBoundsInParent().getWidth() <= root.getWidth() + 1,
            "中文长行在窄窗口仍被裁剪");
        require(horizontal(chinese).isVisible(), "窄窗口能够读取中文长行末尾");
        require(!chinese.isFitToWidth(), "极窄窗口使用水平滚动回退");
        stage.setWidth(403);
        root.getChildren().setAll(box);
        layout();
        var painted = styledText(area).stream().filter(text -> text.getText().equals("private")).findFirst().orElseThrow();
        require(painted.getFill() instanceof Color, "能在原生皮肤找到关键词文本节点");
        var visiblePaints = styledText(area).stream()
            .filter(text -> text.getText() != null && !text.getText().isBlank())
            .map(Text::getFill).distinct().toList();
        require(visiblePaints.size() > 1, "源码皮肤保留主题中的多种语法颜色");
        System.out.println("语法颜色样本：" + visiblePaints);
        clickTab(box, "Preview");
        clickTab(box, "Code");
        require(box.lookup(".snippet") == area, "切换预览和源码保留同一个编辑器实例");

        setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        DefaultEventBus.getInstance().publish(new ThemeEvent(ThemeEvent.EventType.THEME_CHANGE));
        later(() -> dark(box, area, source, visiblePaints));
    }

    private void dark(ExampleBox box, Snippet.SourcePane area, String source, List<javafx.scene.paint.Paint> visiblePaints) {
        layout();
        require(area.getSourceText().equals(source) && area.isFitToWidth() && !horizontal(area).isVisible()
            && area.getBoundsInParent().getWidth() <= box.getWidth() + 1, "暗色主题不破坏滚动、内容及边界");
        var darkPaints = styledText(area).stream()
            .filter(text -> text.getText() != null && !text.getText().isBlank())
            .map(Text::getFill).distinct().toList();
        var darkKeyword = styledText(area).stream().filter(text -> text.getText().equals("private"))
            .map(Text::getFill).findFirst().orElseThrow();
        require(darkPaints.size() > 1 && !visiblePaints.contains(darkKeyword), "暗色主题重新解析关键词的语法颜色");
        System.out.println("暗色语法颜色样本：" + darkPaints);
        require(new Snippet(AccordionPage.class, 1).render() instanceof Snippet.SourcePane, "原 AtlantaFX 示例共用安全源码视图");

        var nav = new MainModel().navTreeProperty().get();
        var puls = child(nav, "Puls");
        var feedback = child(child(puls, "Basic & Feedback"), "Feedback Gallery");
        require(feedback.getValue().pageClass() == PulsFeedbackPage.class && feedback.getValue().matches("反馈效果"),
            "反馈示例真实路由及中文搜索词");
        require(child(child(puls, "Form Controls"), "Input Number").getValue().matches("数字输入"), "英文侧栏，中文可检索");
        require(PulsPages.require("input-number").label().equals("数字输入") && child(nav, "Feedback") != null,
            "保留正文中文及原版反馈菜单");
        var page = new PulsPages.TablePage();
        stage.setWidth(620);
        root.getChildren().setAll(page);
        layout();
        require(page.lookup(".outline") != null && !page.lookup(".outline").isVisible(), "窄窗口不挤压正文的目录");
        stage.setWidth(980);
        later(() -> {
            layout();
            require(page.lookup(".outline").isVisible(), "宽度恢复后目录重新显示");
            setupFeedback();
        });
    }

    private void setupFeedback() {
        var gallery = new PulsFeedbackPage();
        root.getChildren().setAll(gallery);
        layout();
        reveal(gallery, "message");
        fire(gallery, "message-trigger-danger");
        var messageHost = gallery.lookup("#puls-feedback-message-host");
        require(messageHost instanceof VBox messages && messages.getChildren().getFirst() instanceof Message message
            && message.getStyleClass().contains(Styles.DANGER), "触发原生 AtlantaFX 危险消息");

        reveal(gallery, "modal");
        fire(gallery, "modal-open");
        var modal = (ModalPane) gallery.lookup("#puls-feedback-modal");
        require(modal.isDisplay() && modal.getContent() != null, "实际模态层已打开");
        modal.getContent().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE,
            false, false, false, false));
        require(!modal.isDisplay(), "Esc 关闭原生模态层");

        reveal(gallery, "confirm");
        fire(gallery, "confirm-open");
        var popup = Window.getWindows().stream().filter(window -> window instanceof PopupWindow && window.isShowing())
            .findFirst().orElseThrow(() -> new AssertionError("Puls 气泡确认没有打开独立 PopupWindow"));
        var confirm = popup.getScene().getRoot().lookupAll(".button").stream()
            .filter(node -> node instanceof Button button && button.getText().equals("确认"))
            .map(Button.class::cast).findFirst().orElseThrow();
        confirm.fire();
        require(((Label) gallery.lookup("#puls-feedback-confirm-result")).getText().startsWith("已确认"),
            "Puls 气泡真正执行了确认回调");

        reveal(gallery, "progress");
        fire(gallery, "progress-start");
        require(gallery.lookup("#puls-feedback-progress-spin").isVisible(), "Spin 有实际加载状态");
        fire(gallery, "progress-stop");
        require(!gallery.lookup("#puls-feedback-progress-spin").isVisible(), "Spin 可中止");
        reveal(gallery, "popover");
        fire(gallery, "popover-open");
        var popover = Window.getWindows().stream().filter(Popover.class::isInstance)
            .map(Popover.class::cast).filter(Window::isShowing).findFirst().orElseThrow();
        require(popover.getOwnerNode() == gallery.lookup("#puls-feedback-popover-open"), "Popover 锚定原按钮");
        ((Button) popover.getScene().getRoot().lookup("#puls-feedback-popover-close")).fire();

        reveal(gallery, "dialog");
        fire(gallery, "dialog-open");
        var dialog = Window.getWindows().stream().filter(Stage.class::isInstance)
            .map(Stage.class::cast).filter(window -> window != stage && window.isShowing())
            .filter(window -> window.getScene().getRoot() instanceof DialogPane
                || window.getScene().getRoot().lookup(".dialog-pane") instanceof DialogPane)
            .findFirst().orElseThrow();
        require(dialog.getOwner() == stage, "Dialog 保留正确的宿主窗口");
        var pane = dialog.getScene().getRoot() instanceof DialogPane d ? d
            : (DialogPane) dialog.getScene().getRoot().lookup(".dialog-pane");
        ((Button) pane.lookupButton(ButtonType.CANCEL)).fire();
        require(((Label) gallery.lookup("#puls-feedback-dialog-result")).getText().equals("未确认")
            && !dialog.isShowing(), "Dialog 取消按钮结束实际窗口");

        reveal(gallery, "tour");
        fire(gallery, "tour-open");
        var next = popupButton("下一步");
        require(((PopupWindow) next.getScene().getWindow()).getOwnerNode()
            == gallery.lookup("#puls-feedback-tour-first-target"), "Tour 第一步锚点");
        next.fire();
        var finish = popupButton("完成");
        require(((PopupWindow) finish.getScene().getWindow()).getOwnerNode()
            == gallery.lookup("#puls-feedback-tour-second-target"), "Tour 第二步切换真实锚点");
        finish.fire();
        require(((Label) gallery.lookup("#puls-feedback-tour-result")).getText().equals("引导完成"),
            "Tour 完成回调");

        reveal(gallery, "tooltip");
        fire(gallery, "tooltip-show");
        var tooltip = Window.getWindows().stream().filter(Tooltip.class::isInstance).map(Tooltip.class::cast)
            .filter(Window::isShowing).findFirst().orElseThrow();
        require(tooltip.getText().contains("模拟状态"), "原生 Tooltip 展示实际文字");
        var wait = new PauseTransition(Duration.millis(2200));
        wait.setOnFinished(_ -> {
            require(!tooltip.isShowing() && !popover.isShowing(), "Tooltip 自行关闭且 Popover 的关闭动作生效");
            notifications(gallery);
        });
        wait.play();
    }

    private void notifications(PulsFeedbackPage gallery) {
        reveal(gallery, "notification");
        fire(gallery, "notification-auto");
        var notifications = (VBox) gallery.lookup("#puls-feedback-notification-host");
        require(notifications.getChildren().getFirst() instanceof Notification, "触发真实通知");
        var after = new PauseTransition(Duration.millis(2450));
        after.setOnFinished(_ -> {
            require(notifications.getChildren().isEmpty(), "短时通知自动移除");
            fire(gallery, "notification-persistent");
            require(notifications.getChildren().getFirst() instanceof Notification, "常驻通知存在");
            var persistent = new PauseTransition(Duration.millis(2400));
            persistent.setOnFinished(_again -> {
                require(!notifications.getChildren().isEmpty(), "常驻通知不应自动消失");
                success = true;
                System.out.println("PULS_GALLERY_REVIEW_PASS: 2266-character line, Chinese, theme/resize/selection, English nav, AtlantaFX/Puls feedback");
                stage.close();
                Platform.exit();
            });
            persistent.play();
        });
        after.play();
    }

    private static Button popupButton(String expected) {
        return Window.getWindows().stream().filter(window -> window instanceof PopupWindow && window.isShowing())
            .flatMap(window -> window.getScene().getRoot().lookupAll(".button").stream())
            .filter(node -> node instanceof Button button && button.getText().equals(expected))
            .map(Button.class::cast).findFirst().orElseThrow(() -> new AssertionError("缺少弹层按钮：" + expected));
    }

    private void reveal(PulsFeedbackPage gallery, String section) {
        var scroll = (ScrollPane) gallery.lookup(".scroll-pane");
        var box = gallery.lookup("#puls-feedback-example-" + section);
        var content = scroll.getContent();
        var bounds = content.sceneToLocal(box.localToScene(box.getBoundsInLocal()));
        double span = content.getLayoutBounds().getHeight() - scroll.getViewportBounds().getHeight();
        if (span > 0) {
            scroll.setVvalue(Math.clamp((bounds.getMinY() - 22) / span, 0, 1));
        }
        layout();
    }

    private void layout() {
        root.applyCss();
        root.layout();
    }

    private static void shortcut(Node area, KeyCode key) {
        area.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, true, false, false));
    }

    private static List<Text> styledText(Node node) {
        if (node instanceof Text text) {
            return List.of(text);
        }
        if (node instanceof Parent parent) {
            return parent.getChildrenUnmodifiable().stream().flatMap(child -> styledText(child).stream()).toList();
        }
        return List.of();
    }

    private static ScrollBar horizontal(Snippet.SourcePane code) {
        return code.lookupAll(".scroll-bar").stream().filter(ScrollBar.class::isInstance).map(ScrollBar.class::cast)
            .filter(scroll -> scroll.getOrientation() == Orientation.HORIZONTAL).findFirst().orElseThrow();
    }

    private static TreeItem<Nav> child(TreeItem<Nav> root, String title) {
        return root.getChildren().stream().filter(node -> node.getValue().title().equals(title)).findFirst().orElseThrow();
    }

    private static void fire(Parent host, String id) {
        var button = (Button) host.lookup("#puls-feedback-" + id);
        require(button != null, "缺少实际动作：" + id);
        button.fire();
    }

    private static void clickTab(ExampleBox box, String title) {
        var tab = box.lookupAll(".label").stream().filter(node -> node instanceof Label label && label.getText().equals(title))
            .map(Label.class::cast).findFirst().orElseThrow();
        tab.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
    }

    private static void require(boolean value, String help) {
        if (!value) {
            throw new AssertionError(help);
        }
    }

    private void later(Runnable task) {
        Platform.runLater(() -> {
            try { task.run(); } catch (Throwable e) { fail(e); }
        });
    }

    private void fail(Throwable error) {
        error.printStackTrace();
        stage.close();
        Platform.exit();
    }

    @Override public void stop() {
        if (!success) {
            System.exit(1);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
