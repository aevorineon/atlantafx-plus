/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import io.github.aevorineon.atlantafxplus.controls.Autocomplete;
import io.github.aevorineon.atlantafxplus.controls.MentionArea;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.skin.TextAreaSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.robot.Robot;
import javafx.stage.PopupWindow;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

public class PlusAtlantaCompatibilityProbe extends Application {
    private record Request(MentionArea.Query query, CompletableFuture<List<String>> result) {}
    private final ArrayList<Request> requests = new ArrayList<>();
    private Robot robot;
    private MentionArea mention;
    private Scene scene;

    @Override public void start(Stage stage) {
        ThemeManager.instance().setTheme(new PrimerLight());
        var choice = new Autocomplete();
        var stock = new atlantafx.base.controls.ToggleSwitch("原版 AtlantaFX");
        var nativeButton = new Button("标准 JavaFX");
        var label = new Label("同时使用三种控件");
        mention = new MentionArea();
        var root = new StackPane(new VBox(14, label, stock, nativeButton, choice, mention));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-padding: 16;");
        scene = new Scene(root, 690, 550);
        stage.setScene(scene);

        var area = PlusStyles.stylesheet(PlusStyles.Area.CHOICES);
        scene.getStylesheets().add(area);
        scene.getStylesheets().add(area);
        PlusStyles.install(scene, PlusStyles.Area.CHOICES);
        PlusStyles.install(scene, PlusStyles.Area.CHOICES);
        check(scene.getStylesheets().stream().filter(area::equals).count() == 1, "Plus CSS 重复清理");
        stage.show();
        stage.toFront();
        stage.requestFocus();
        robot = new Robot();
        var themes = new ArrayList<Theme>(ScaffoldThemes.all());
        themes.add(new PrimerLight());
        themes.add(new PrimerDark());
        for (Theme current : themes) {
            ThemeManager.instance().setTheme(current);
            root.applyCss();
            root.layout();
            check(stock.getSkin() != null && nativeButton.getSkin() != null && choice.getEditor().getSkin() != null,
                "原版和扩展控件同时获得有效皮肤");
            check(scene.getStylesheets().stream().filter(area::equals).count() == 1, "切换主题不丢扩展样式");
        }
        scene.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        mention.setTriggers('@', '#');
        mention.setDebounce(Duration.millis(45));
        mention.setAsyncSuggestionProvider(query -> {
            var future = new CompletableFuture<List<String>>();
            requests.add(new Request(query, future));
            return future;
        });
        later(() -> first(stage));
    }

    private void first(Stage stage) {
        select("第一行\n检查 @陈\n第三行");
        until(() -> requests.size() >= 1, () -> {
            check(requests.size() == 1 && requests.getFirst().query().prefix() == '@', "实际请求第一个前缀，requests=" + requests + ", focus=" + mention.getEditor().isFocused()
                + ", caret=" + mention.getEditor().getCaretPosition() + ", text=" + mention.getEditor().getText());
            select("第一行\n检查 #排\n第三行");
            until(() -> requests.size() >= 2, () -> second(stage));
        });
    }

    private void second(Stage stage) {
        check(requests.size() == 2 && requests.getLast().query().prefix() == '#', "实际请求第二个前缀");
        requests.getFirst().result().complete(List.of("旧查询"));
        requests.getLast().result().complete(List.of("排期"));
        until(mention::isSuggestionsShowing, () -> {
            var overlay = Window.getWindows().stream().filter(PopupWindow.class::isInstance)
                .map(PopupWindow.class::cast).filter(Window::isShowing).findFirst().orElseThrow();
            var editor = mention.getEditor();
            var nativeBounds = ((TextAreaSkin)editor.getSkin()).getCaretBounds();
            var anchor = editor.localToScreen(nativeBounds.getMinX(), nativeBounds.getMaxY() + 3);
            check(Math.abs(overlay.getAnchorY() - anchor.getY()) < 3 && Math.abs(overlay.getAnchorX() - anchor.getX()) < 3,
                "候选锚定当前原生光标：" + overlay.getAnchorY() + " / " + anchor.getY());
            check(overlay.getAnchorY() < editor.localToScreen(editor.getBoundsInLocal()).getMaxY(),
                "第二行候选不再固定在编辑区底部");
            var rows = (ListView<?>)overlay.getScene().lookup(".plus-suggestion-list");
            check(rows != null && rows.getItems().equals(List.of("排期")), "丢弃旧异步结果");
            var dark = new PrimerDark().getUserAgentStylesheet();
            scene.setUserAgentStylesheet(dark);
            later(() -> {
                check(dark.equals(overlay.getScene().getUserAgentStylesheet()), "打开的浮层立即跟随局部主题");
                robot.keyType(KeyCode.ENTER);
                later(() -> {
                    check(editor.getText().equals("第一行\n检查 #排期\n第三行"), "真实键盘只替换当前提及");
                    check(!mention.isSuggestionsShowing() && !mention.isLoading(), "提交释放浮层");
                    System.out.println("PLUS_ATLANTA_COMPAT_PASS: native/OpenJFX/AtlantaFX in same scene, 8 live themes, scoped popup follows local user-agent theme, async stale rejection and caret");
                    stage.close();
                    Platform.exit();
                });
            });
        });
    }

    private void select(String text) {
        var editor = mention.getEditor();
        editor.setText(text);
        editor.positionCaret(text.lastIndexOf('\n'));
        editor.requestFocus();
    }

    private static void until(BooleanSupplier condition, Runnable task) {
        until(condition, task, 16);
    }

    private static void until(BooleanSupplier condition, Runnable task, int remaining) {
        later(() -> {
            if (condition.getAsBoolean() || remaining == 0) task.run();
            else until(condition, task, remaining - 1);
        });
    }

    private static void later(Runnable task) {
        var delay = new PauseTransition(Duration.millis(400));
        delay.setOnFinished(_ -> {
            try { task.run(); }
            catch (Throwable error) { error.printStackTrace(); System.exit(1); }
        });
        delay.play();
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }

    public static void main(String[] args) { launch(args); }
}
