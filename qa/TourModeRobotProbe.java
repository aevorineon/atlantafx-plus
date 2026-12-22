import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.PrimerDark;
import io.github.aevorineon.atlantafxplus.controls.*;
import javafx.animation.*;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.Button;
import javafx.scene.layout.Pane;
import javafx.scene.robot.Robot;
import javafx.scene.input.*;
import javafx.stage.*;
import javafx.util.Duration;
import java.util.List;

/** 实际窗口中用 Robot 核对引导遮罩、底层点击、切步和焦点恢复。 */
public final class TourModeRobotProbe extends Application {
    private static Throwable failure;
    private Robot robot;
    private int clicks;
    @Override public void start(Stage stage) {
        boolean dark=getParameters().getRaw().contains("--dark");
        setUserAgentStylesheet((dark?new PrimerDark():new PrimerLight()).getUserAgentStylesheet());
        var background = button("底层动作", 480, 300);
        var start = button("开始引导", 30, 34);
        var first = button("选项一", 110, 115);
        var second = button("选项二", 240, 192);
        var root = new Pane(start, first, second, background);
        var tour = new Tour(List.of(new Tour.Stop(first, "第一步", "选择第一项"), new Tour.Stop(second, "第二步", "选择第二项")));
        background.setOnAction(e -> clicks++);
        start.setOnAction(e -> tour.start());
        stage.setScene(new Scene(root, 720, 460));
        stage.setX(85); stage.setY(75); stage.show(); stage.toFront();
        robot=new Robot();
        run(stage,
          ()->click(start),
          ()->{check(tour.getIndex()==0&&root.lookup("#ap-tour-mask")==null,"默认无模态遮罩"); click(background);},
          ()->{check(clicks==1&&tour.getIndex()==0,"默认背景仍可点击");tour.dismiss();tour.setModal(true);click(start);},
          ()->{check(tour.getIndex()==0&&root.lookup("#ap-tour-mask")!=null,"显示真实遮罩");click(background);},
          ()->{check(clicks==1,"模态模式拦截背景动作");click(popupButton("下一步"));},
          ()->{check(tour.getIndex()==1&&root.lookup("#ap-tour-mask")!=null,"气泡按钮切换仍工作");robot.keyType(KeyCode.ESCAPE);},
          ()->{check(tour.getIndex()==-1&&root.lookup("#ap-tour-mask")==null,"Escape 卸载遮罩");check(stage.getScene().getFocusOwner()==start,"恢复发起按钮焦点");click(background);},
          ()->{check(clicks==2,"退出后恢复背景点击");click(start);},
          ()->{check(tour.getIndex()==0,"重开成功");root.getChildren().remove(first);},
          ()->check(tour.getIndex()==-1&&root.lookup("#ap-tour-mask")==null,"当前锚点移除时释放遮罩"));
    }
    private void run(Stage stage, Runnable... actions) { runStep(stage, actions, 0); }
    private void runStep(Stage stage, Runnable[] actions, int step) {
        var pause = new PauseTransition(Duration.millis(650));
        pause.setOnFinished(event -> {
            try {
                actions[step].run();
                if (step + 1 < actions.length) runStep(stage, actions, step + 1);
                else {
                    System.out.println("TOUR_MODE_ROBOT_OK");
                    stage.close(); Platform.exit();
                }
            } catch (Throwable e) {
                failure = e; e.printStackTrace();
                stage.close(); Platform.exit();
            }
        });
        pause.play();
    }
    private static Button popupButton(String text){return Window.getWindows().stream().filter(w->w instanceof PopupWindow&&w.isShowing()).flatMap(w->w.getScene().getRoot().lookupAll(".button").stream()).filter(Button.class::isInstance).map(Button.class::cast).filter(b->text.equals(b.getText())).findFirst().orElseThrow();}
    private static Button button(String text,double x,double y){var b=new Button(text);b.relocate(x,y);return b;}
    private void click(Node n){var box=n.localToScreen(n.getBoundsInLocal());robot.mouseMove(box.getCenterX(),box.getCenterY());robot.mouseClick(MouseButton.PRIMARY);}
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}

