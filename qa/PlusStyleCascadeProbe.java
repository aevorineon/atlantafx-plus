/* SPDX-License-Identifier: MIT */
import atlantafx.sampler.Launcher;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.page.plus.PlusPages;
import atlantafx.sampler.theme.SamplerTheme;
import atlantafx.sampler.theme.ThemeManager;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 在真实采样器切换各内置主题，核对样式表顺序和实际按钮填充。 */
public final class PlusStyleCascadeProbe extends Application {
    private boolean passed;

    @Override public void start(Stage stage) {
        new Launcher().start(stage);
        var page = PlusPages.entries().stream().filter(entry -> "transfer".equals(entry.id())).findFirst().orElseThrow();
        DefaultEventBus.getInstance().publish(new NavEvent(page.pageClass()));
        later(stage, 450, () -> {
            var scene = stage.getScene();
            var manager = ThemeManager.getInstance();
            check(scene.getRoot().lookup("#plus-page-transfer") != null, "没有加载真实穿梭示例页");
            var themes = new ArrayList<>(manager.getRepository().getAll().stream().filter(SamplerTheme::isProjectTheme).toList());
            check(themes.size() == 13, "预期 7 套上游及 6 套扩展主题，实际 " + themes.size());
            themes.addFirst(manager.getTheme());
            themes.addLast(manager.getTheme());
            apply(stage, scene, manager, themes, 0, new HashSet<>());
        });
    }

    private void apply(Stage stage, Scene scene, ThemeManager manager, List<SamplerTheme> themes, int index, HashSet<Object> paints) {
        if (index == themes.size()) {
            check(paints.size() >= 3, "实窗没有响应主题颜色切换：" + paints);
            passed = true;
            System.out.printf("PLUS_STYLE_CASCADE_PASS: %d applications; 13 project themes; %d measured native palette signatures; no duplicate authored CSS%n",
                themes.size(), paints.size());
            stage.close();
            Platform.exit();
            return;
        }
        var theme = themes.get(index);
        manager.setTheme(theme);
        later(stage, 900, () -> {
            check(manager.getTheme() == theme, "主题未生效：" + theme.getName());
            check(theme.getUserAgentStylesheet().equals(Application.getUserAgentStylesheet()), "用户代理 CSS 未生效");
            var sheets = List.copyOf(scene.getStylesheets());
            check(new HashSet<>(sheets).size() == sheets.size(), "存在重复的场景样式表：" + theme.getName());
            for (var url : PlusStyles.stylesheets()) {
                check(sheets.stream().filter(url::equals).count() == 1, "样式丢失或重复：" + url);
            }
            for (var url : ThemeManager.APP_STYLESHEETS) {
                check(sheets.stream().filter(url::equals).count() == 1, "采样器样式丢失或重复：" + url);
            }
            var root = scene.getRoot();
            root.applyCss();
            root.layout();
            var button = (Button) root.lookup("#plus-page-transfer").lookup("#plus-transfer-to-chosen");
            check(button != null && button.localToScreen(button.getBoundsInLocal()) != null,
                "未挂接真正的穿梭按钮");
            paints.add(List.of(button.getTextFill(), button.getBackground(), ((javafx.scene.layout.Region) root).getBackground()));
            apply(stage, scene, manager, themes, index + 1, paints);
        });
    }

    private static void later(Stage stage, int delay, Runnable run) {
        var timer = new PauseTransition(Duration.millis(delay));
        timer.setOnFinished(_ -> {
            try {
                run.run();
            } catch (Throwable problem) {
                problem.printStackTrace();
                stage.close();
                Platform.exit();
            }
        });
        timer.play();
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    @Override public void stop() {
        if (!passed) System.exit(1);
    }

    public static void main(String[] args) { launch(args); }
}
