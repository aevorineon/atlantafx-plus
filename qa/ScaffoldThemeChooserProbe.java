/* SPDX-License-Identifier: MIT */

import atlantafx.sampler.Launcher;
import atlantafx.sampler.layout.ThemeThumbnail;
import atlantafx.sampler.theme.ThemeManager;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.List;

/** Opens the actual upstream Sampler chooser with Ctrl+T, then selects every new theme. */
public final class ScaffoldThemeChooserProbe extends Launcher {
    private static final List<String> NEW_NAMES = List.of(
        "清透日常", "专注绿洲", "琥珀复核", "深海夜航", "石墨夜幕", "雾蓝晨光"
    );

    private boolean passed;

    @Override
    public void start(Stage stage) {
        super.start(stage);
        later(500, () -> {
            var robot = new Robot();
            robot.keyPress(KeyCode.CONTROL);
            robot.keyPress(KeyCode.T);
            robot.keyRelease(KeyCode.T);
            robot.keyRelease(KeyCode.CONTROL);
            later(400, () -> {
                var root = stage.getScene().getRoot();
                var dialog = root.lookup("#theme-dialog");
                check(dialog != null && dialog.isVisible(), "Ctrl+T did not show upstream chooser");
                check(dialog.lookupAll(".theme-thumbnail").size() == 13, "expected 7 upstream + 6 palette cards");
                choose(stage, dialog, 0);
            });
        });
    }

    private void choose(Stage stage, Node dialog, int index) {
        if (index == NEW_NAMES.size()) {
            passed = true;
            System.out.println("PASS actual Sampler Ctrl+T chooser, 13 visible entries and all six native theme changes");
            stage.close();
            Platform.exit();
            return;
        }

        String name = NEW_NAMES.get(index);
        var card = dialog.lookupAll(".theme-thumbnail").stream()
            .map(ThemeThumbnail.class::cast)
            .filter(t -> t.getChildren().getFirst() instanceof Label label && name.equals(label.getText()))
            .findFirst().orElseThrow(() -> new AssertionError("missing palette card " + name));

        card.setSelected(true);
        later(900, () -> {
            var applied = ThemeManager.getInstance().getTheme();
            check(applied != null && name.equals(applied.getName()), "chooser did not apply " + name);
            check(applied.isProjectTheme(), "chooser treated native stylesheet as external " + name);
            check(applied.getResource().internal(), "stylesheet does not use bundled classpath " + name);
            check(applied.getUserAgentStylesheet().contains("scaffold-"), "wrong native stylesheet " + name);
            choose(stage, dialog, index + 1);
        });
    }

    private static void later(int millis, Runnable action) {
        var timer = new PauseTransition(Duration.millis(millis));
        timer.setOnFinished(_ -> {
            try {
                action.run();
            } catch (Throwable failure) {
                failure.printStackTrace();
                Platform.exit();
            }
        });
        timer.play();
    }

    private static void check(boolean actual, String message) {
        if (!actual) {
            throw new AssertionError(message);
        }
    }

    @Override
    public void stop() {
        if (!passed) {
            System.exit(1);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
