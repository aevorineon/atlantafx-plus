import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.BubblePlacement;
import io.github.aevorineon.atlantafxplus.controls.Popconfirm;
import io.github.aevorineon.atlantafxplus.samples.MediaDocExamples;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.stage.PopupWindow;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;
import java.util.List;
import java.util.Locale;

/** 在真实的窄示例窗口中逐一确认每个方向的动作按钮完整可见。 */
public final class PopconfirmLayoutProbe extends Application {
    private static Throwable failed;
    private VBox root;
    private Button anchor;
    private int index;
    @Override public void start(Stage stage) {
        setUserAgentStylesheet((getParameters().getRaw().contains("--dark")?new PrimerDark():new PrimerLight()).getUserAgentStylesheet());
        var example=MediaDocExamples.examples("popconfirm").stream().filter(x->x.id().equals("placement")).findFirst().orElseThrow();
        anchor=new Button("文本长度压力测试");
        root=new VBox(12,example.preview().get(),anchor);
        root.setPadding(new Insets(14));
        stage.setScene(new Scene(root,328,320));
        stage.show();stage.centerOnScreen();
        later(stage,()->{
            var triggers=root.lookupAll(".button").stream().filter(n->n.getId()!=null&&n.getId().startsWith("popconfirm-placement-")).toList();
            require(triggers.size()==13,"十二个方向加自动");
            require(triggers.stream().map(n->n.localToScene(n.getBoundsInLocal()).getMinY()).distinct().count()>1,"窄窗口内换行，而不是挤在一排");
            verifyNext(stage);
        });
    }
    private void verifyNext(Stage stage) {
        var positions=BubblePlacement.values();
        if(index>=positions.length){
            var p=new Popconfirm("操作按钮长度约束");
            p.setWidth(150);
            p.setConfirmText("确认并继续处理全部订单");
            p.setCancelText("取消并返回订单列表");
            p.setPlacement(BubblePlacement.RIGHT_END);
            require(p.show(anchor),"较长文本的新气泡");
            later(stage,()->{
                checkActions("取消并返回订单列表","确认并继续处理全部订单",true);
                ((Button)popup().getScene().getRoot().lookupAll(".button").stream().filter(n->n instanceof Button b&&b.getText().startsWith("取消")).findFirst().orElseThrow()).fire();
                require(!p.isShowing(),"长文案按钮可操作");
                System.out.println("POPCONFIRM_LAYOUT_OK: 12 directions + AUTO, 328px host, long Chinese labels");
                stage.close();Platform.exit();
            });
            return;
        }
        var trigger=(Button)root.lookup("#popconfirm-placement-"+positions[index].name().toLowerCase(Locale.ROOT).replace('_','-'));
        require(trigger!=null&&trigger.getText().matches("[\\p{IsHan}]+"),"方向显示中文 "+positions[index]);
        require(trigger.getWidth()+1>=trigger.prefWidth(-1),"触发按钮不会压缩："+trigger.getText());
        trigger.fire();
        later(stage,()->{
            checkActions("取消","确认",false).fire();
            require(Window.getWindows().stream().noneMatch(w->w instanceof PopupWindow&&w.isShowing()),"气泡正确关闭："+positions[index]);
            index++;
            later(stage,()->verifyNext(stage));
        });
    }
    private static Button checkActions(String left, String right,boolean wide){
        var popup=popup();
        var nodes=popup.getScene().getRoot();
        nodes.applyCss();nodes.layout();
        require(popup.getWidth()>=(wide?230:150),"气泡未挤压："+popup.getWidth());
        var buttons=nodes.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
        var cancel=find(buttons,left);var confirm=find(buttons,right);
        var body=nodes.lookup(".ap-anchored-card").localToScreen(nodes.lookup(".ap-anchored-card").getBoundsInLocal());
        for(var b:List.of(cancel,confirm)){
            var r=b.localToScreen(b.getBoundsInLocal());
            require(b.getWidth()+1>=b.prefWidth(-1)&&b.getHeight()>20,"文字空间："+b.getText()+" 实际 "+b.getWidth()+" vs "+b.prefWidth(-1));
            require(r.getMinX()>=body.getMinX()+2&&r.getMaxX()<=body.getMaxX()-2&&r.getMaxY()<=body.getMaxY(),"实际按钮完全位于气泡内容区："+b.getText());
        }
        return cancel;
    }
    private static PopupWindow popup(){return (PopupWindow)Window.getWindows().stream().filter(w->w instanceof PopupWindow&&w.isShowing()).findFirst().orElseThrow();}
    private static Button find(List<Button> buttons,String value){return buttons.stream().filter(b->value.equals(b.getText())).findFirst().orElseThrow();}
    private void later(Stage stage,Runnable runnable){
        var delay=new PauseTransition(Duration.millis(75));
        delay.setOnFinished(e->{try{runnable.run();}catch(Throwable t){failed=t;t.printStackTrace();stage.close();Platform.exit();}});
        delay.play();
    }
    private static void require(boolean result,String message){if(!result)throw new AssertionError(message);}
    public static void main(String[] args){launch(args);if(failed!=null)System.exit(1);}
}

