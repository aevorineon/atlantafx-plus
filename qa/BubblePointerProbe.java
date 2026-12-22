import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.BubblePlacement;
import io.github.aevorineon.atlantafxplus.controls.Popconfirm;
import io.github.aevorineon.atlantafxplus.controls.Tour;
import java.util.List;
import java.util.concurrent.*;
import javafx.application.*;
import javafx.geometry.Bounds;
import javafx.geometry.Side;
import javafx.scene.*;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.stage.*;

/** 在真实窗口中测量气泡箭头的几何、可见像素和方向。 */
public class BubblePointerProbe {
    static Stage stage;
    static Button top,bottom,mid;
    static Popconfirm prompt;
    static Tour tour;
    public static void main(String[] args)throws Exception {
        var started=new CountDownLatch(1); Platform.startup(started::countDown);
        if(!started.await(120,TimeUnit.SECONDS))throw new AssertionError("JavaFX 未启动");
        try {
            fx(()->{
                Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
                var screen=Screen.getPrimary().getVisualBounds();
                top=new Button("右上角");bottom=new Button("左下角");mid=new Button("中央位置");
                var root=new Pane(top,bottom,mid);root.setPrefSize(screen.getWidth()-80,screen.getHeight()-80);
                top.relocate(screen.getWidth()-190,35);
                bottom.relocate(22,screen.getHeight()-158);
                mid.relocate(screen.getWidth()/2-30,screen.getHeight()/2-30);
                stage=new Stage();stage.setX(screen.getMinX()+24);stage.setY(screen.getMinY()+24);
                stage.setScene(new Scene(root));stage.show();stage.toFront();
                root.applyCss();root.layout();
                prompt=new Popconfirm("确定提交本次改动？");
                prompt.setPlacement(BubblePlacement.BELOW);
                top.setOnAction(e->need(prompt.show(top),"上方按钮打开失败"));
            });
            Thread.sleep(450);
            fx(()->{stage.requestFocus();top.requestFocus();click(top);});
            Thread.sleep(250);
            fx(()->{if(!prompt.isShowing())top.fire();});
            checkEventually(top,Side.BOTTOM);
            fx(()->{prompt.dismiss();need(prompt.show(bottom),"下方按钮打开失败");});
            checkEventually(bottom,Side.TOP);
            fx(()->{prompt.dismiss();tour=new Tour(List.of(new Tour.Stop(bottom,"第一步","请在左侧查看。")));
                tour.setPlacement(BubblePlacement.BELOW);
                need(tour.start(),"漫游未启动");});
            checkEventually(bottom,Side.TOP);
            fx(()->{tour.dismiss();prompt.setPlacement(BubblePlacement.RIGHT_START);need(prompt.show(mid),"中央右侧未打开");});
            checkEventually(mid,Side.RIGHT);
            fx(()->{prompt.dismiss();prompt.setPlacement(BubblePlacement.LEFT_END);need(prompt.show(mid),"中央左侧未打开");});
            checkEventually(mid,Side.LEFT);
            fx(()->{prompt.dismiss();prompt.setPlacement(BubblePlacement.RIGHT);need(prompt.show(top),"右侧避让未打开");});
            checkEventually(top,Side.LEFT);
            fx(()->prompt.dismiss());
            System.out.println("BUBBLE POINTER PASS: Popconfirm all four sides with alignment/auto-flip, Tour auto-flip, paint/pixel, anchor alignment, screen clamp");
        }finally { if(stage!=null)fx(stage::close);Platform.exit(); }
    }
    static void checkEventually(Button anchor,Side side)throws Exception {
        for(int i=0;i<36;i++){
            var test=new FutureTask<Boolean>(()->inspect(anchor,side));Platform.runLater(test);
            if(test.get(120,TimeUnit.SECONDS))return;Thread.sleep(45);
        }
        throw new AssertionError("指针未正确显示："+anchor.getText()+" 方向="+side);
    }
    static boolean inspect(Button anchor,Side side) {
        var popup=Window.getWindows().stream().filter(w->w instanceof PopupWindow&&w.isShowing()).findFirst().orElse(null);
        if(popup==null){ if(Boolean.getBoolean("debugPointer"))System.out.println("No popup "+Window.getWindows()); return false; }
        var root=popup.getScene().getRoot();
        var fill=(Polygon)root.lookup(".ap-pointer-fill");var edge=(Path)root.lookup(".ap-pointer-edge");
        Node body=root.lookup(".ap-anchored-card");
        if(fill==null||edge==null||body==null||fill.getPoints().size()!=6
            ||!(fill.getFill() instanceof Color color)||color.getOpacity()<.95
            ||!(edge.getStroke() instanceof Color stroke)||stroke.getOpacity()<.8){
              if(Boolean.getBoolean("debugPointer"))System.out.println("Missing paint/geometry: "+fill+" "+edge+" body="+body);
              return false;
            }
        var points=fill.getPoints();double x=points.get(2),y=points.get(3);var apex=fill.localToScreen(x,y);
        Bounds a=anchor.localToScreen(anchor.getBoundsInLocal()),b=body.localToScreen(body.getBoundsInLocal());
        var s=Screen.getPrimary().getVisualBounds();
        double testX=(points.get(0)+points.get(4)+2*x)/4, testY=(points.get(1)+points.get(5)+2*y)/4;
        var pix=fill.localToScreen(testX,testY);
        var actual=new javafx.scene.robot.Robot().getPixelColor(pix.getX(),pix.getY());
        if(Boolean.getBoolean("debugPointer")) System.out.println("anchor="+a+" body="+b+" apex="+apex
            +" sample="+actual+" fill="+color+" edge="+stroke+" polygon="+points);
        boolean correct=switch(side) {
            case TOP -> apex.getY()>b.getMaxY() && a.getMinY()-apex.getY()>0 && Math.abs(apex.getX()-a.getCenterX())<14;
            case BOTTOM -> apex.getY()<b.getMinY() && apex.getY()-a.getMaxY()>0 && Math.abs(apex.getX()-a.getCenterX())<14;
            case LEFT -> apex.getX()>b.getMaxX() && a.getMinX()-apex.getX()>0 && Math.abs(apex.getY()-a.getCenterY())<14;
            case RIGHT -> apex.getX()<b.getMinX() && apex.getX()-a.getMaxX()>0 && Math.abs(apex.getY()-a.getCenterY())<14;
        };
        return correct
            && b.getMinX()>=s.getMinX()+6&&b.getMaxX()<=s.getMaxX()-6
            && Math.abs(actual.getRed()-color.getRed())<.06
            && Math.abs(actual.getBlue()-color.getBlue())<.06;
    }
    static void click(Button anchor) {
        var bounds=anchor.localToScreen(anchor.getBoundsInLocal());
        var robot=new Robot();robot.mouseMove(bounds.getCenterX(),bounds.getCenterY());robot.mouseClick(MouseButton.PRIMARY);
    }
    static void fx(Runnable work)throws Exception { var task=new FutureTask<Void>(work,null);Platform.runLater(task);task.get(120,TimeUnit.SECONDS); }
    static void need(boolean result,String text){if(!result)throw new AssertionError(text);}
}
