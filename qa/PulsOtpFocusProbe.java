/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxpuls.controls.PulsInputOtp;
import java.util.ArrayList;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 实际窗口验证组内焦点、整组失焦、改值通知和索引分隔符。 */
public final class PulsOtpFocusProbe extends Application {
    private boolean passed;
    @Override public void start(Stage stage) {
        var otp = new PulsInputOtp(4);
        var outside = new Button("下一步");
        var root = new VBox(12, otp, outside);
        var trace = new ArrayList<String>();
        otp.setAccessibleText("登录验证码");
        otp.setOnGroupFocus(() -> trace.add("聚焦"));
        otp.setOnGroupBlur(() -> trace.add("失焦"));
        otp.setOnComplete(code -> trace.add("完成：" + code));
        otp.setOnChange(code -> trace.add("变更：" + code));
        otp.setIndexedSeparator(index -> index == 1 ? new Label("—") : null);
        stage.setScene(new Scene(root, 520, 200));
        stage.show();
        outside.requestFocus();
        later(() -> {
            check(otp.getChildren().size() == 5 && otp.getCells().size() == 4, "仅创建一个条件分隔符");
            check(otp.getCell(2).getAccessibleText().startsWith("登录验证码"), "单元格使用宿主的准确无障碍名称");
            check(trace.isEmpty(), "初始焦点在下一步按钮");
            otp.focus();
            later(() -> {
                check(trace.equals(List.of("聚焦")) && otp.isGroupFocused(), "进入组只通知一次");
                for (int i = 0; i < otp.getLength(); i++) {
                    otp.getCell(i).replaceSelection(Integer.toString(i));
                }
                later(() -> {
                    check(trace.equals(List.of("聚焦","完成：0123")), "组内跳位、完成事件和前导零");
                    otp.setMasked(true);
                    later(() -> {
                        check(trace.size() == 2 && otp.isGroupFocused(), "切换遮蔽的内部重建不触发失焦");
                        otp.blur();
                        later(() -> {
                            check(trace.equals(List.of("聚焦","完成：0123","变更：0123","失焦")) && !otp.isGroupFocused(),
                                "实际移出才发布变更与失焦");
                            otp.focus();
                            later(() -> {
                                outside.requestFocus();
                                later(() -> {
                                    check(trace.equals(List.of("聚焦","完成：0123","变更：0123","失焦","聚焦","失焦")),
                                        "值未改动的退出无变更事件");
                                    passed = true;
                                    System.out.println("PASS 原生 Stage：整组焦点、变更、条件分隔符、无障碍名称");
                                    stage.close();
                                    Platform.exit();
                                });
                            });
                        });
                    });
                });
            });
        });
    }
    private static void later(Runnable task) {
        var pause = new PauseTransition(Duration.millis(80));
        pause.setOnFinished(ignored -> {
            try { task.run(); } catch (Throwable error) { error.printStackTrace(); Platform.exit(); }
        });
        pause.play();
    }
    private static void check(boolean condition, String detail) { if (!condition) throw new AssertionError(detail); }
    @Override public void stop() { if (!passed) System.exit(1); }
    public static void main(String[] args) { launch(args); }
}
