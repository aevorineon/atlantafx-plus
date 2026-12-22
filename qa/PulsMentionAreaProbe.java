/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.MentionArea;
import io.github.aevorineon.atlantafxpuls.controls.PulsStyles;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 使用实窗验证多行候选仅替换当前提及，并区分 Enter 提交与换行。 */
public class PulsMentionAreaProbe extends Application {
    private boolean passed;

    @Override public void start(Stage stage) {
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var mention = new MentionArea();
        mention.setSuggestions(List.of("陈一", "白羽"));
        var editor = mention.getEditor();
        var scene = new Scene(mention, 420, 220);
        PulsStyles.install(scene);
        stage.setScene(scene);
        stage.show();
        stage.toFront();
        stage.requestFocus();
        var focus = new PauseTransition(Duration.millis(220));
        focus.setOnFinished(_ -> {
            editor.setText("第一行\n请 @陈\n第三行");
            editor.positionCaret(editor.getText().indexOf("陈") + 1);
            editor.requestFocus();
            var ready = new PauseTransition(Duration.millis(240));
            ready.setOnFinished(_event -> {
                try {
                    need(mention.isSuggestionsShowing(), "在第二行打开真实提及候选 Popup");
                    Event.fireEvent(editor, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER,
                        false, false, false, false));
                    need(editor.getText().equals("第一行\n请 @陈一\n第三行"), "Enter 只替换当前行提及");
                    need(!mention.isSuggestionsShowing(), "选择后关闭 Popup");
                    passed = true;
                    System.out.println("PULS_MENTION_AREA_PASS: actual multiline suggestion popup and Enter replacement");
                } finally {
                    stage.close();
                }
            });
            ready.play();
        });
        focus.play();
    }

    private static void need(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    @Override public void stop() {
        if (!passed) System.exit(1);
    }

    public static void main(String[] args) { launch(args); }
}
