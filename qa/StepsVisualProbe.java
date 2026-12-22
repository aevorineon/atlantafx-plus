import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.Steps;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import java.util.List;

/** 实窗检查水平、居中、垂直和简洁步进路径及动态状态。 */
public final class StepsVisualProbe extends Application {
    private static Throwable failure;
    @Override public void start(Stage stage) {
        setUserAgentStylesheet((getParameters().getRaw().contains("--dark")?new PrimerDark():new PrimerLight()).getUserAgentStylesheet());
        var values=List.of(new Steps.Step("创建阶段","填入项目名称与范围"),new Steps.Step("审核","核对负责人和范围"),new Steps.Step("归档","保留已完成的原件"));
        var horizontal=new Steps(Orientation.HORIZONTAL,values);
        horizontal.setProgress(1,false);
        var centered=new Steps(Orientation.HORIZONTAL,values);
        centered.setCentered(true);
        var vertical=new Steps(Orientation.VERTICAL,values);
        vertical.setMarkerFactory((i,step)->new Text(List.of("✎","✓","↗").get(i)));
        vertical.setProgress(1,true);
        var simple=new Steps(Orientation.HORIZONTAL,values);
        simple.setSimple(true);
        var root=new VBox(12,horizontal,centered,vertical,simple);
        stage.setScene(new Scene(root,345,525));
        stage.show();
        Platform.runLater(()->{
            try {
                root.applyCss();root.layout();
                var tracks=horizontal.lookupAll(".ap-step-track-horizontal").stream().filter(javafx.scene.Node::isVisible).toList();
                check(tracks.size()==2,"两个连接段");
                check(tracks.stream().allMatch(n->n.getBoundsInLocal().getWidth()>5&&n.getBoundsInLocal().getHeight()==2),"连线尺寸");
                check(tracks.stream().filter(n->n.getPseudoClassStates().contains(PseudoClass.getPseudoClass("done"))).count()==1,"已通过线段颜色状态");
                check(centered.lookupAll(".ap-step-track-horizontal").stream().filter(javafx.scene.Node::isVisible).count()==4,"居中两侧连接");
                check(vertical.lookupAll(".ap-step-track-vertical").stream().filter(javafx.scene.Node::isVisible).allMatch(n->n.getBoundsInLocal().getHeight()>=8),"垂直线段有长度");
                check(vertical.lookupAll(".ap-step-custom-marker").size()==3,"自定义标记保留");
                check(vertical.lookupAll(".ap-step-row:failed").size()==1,"实际失败态");
                check(simple.lookupAll(".ap-step-description").isEmpty()&&simple.lookupAll(".ap-step-next").size()==2,"简洁模式隐藏说明、保留箭头");
                if(getParameters().getNamed().containsKey("png")){
                    var snapshot=stage.getScene().snapshot(null);
                    var pixels=snapshot.getPixelReader();
                    int w=(int)snapshot.getWidth(),h=(int)snapshot.getHeight();
                    var image=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_ARGB);
                    for(int py=0;py<h;py++) for(int px=0;px<w;px++) image.setRGB(px,py,pixels.getArgb(px,py));
                    javax.imageio.ImageIO.write(image,"png",new java.io.File(getParameters().getNamed().get("png")));
                }
                horizontal.setProgress(3,false);root.applyCss();root.layout();check(horizontal.isComplete(),"完成状态更新");
                stage.setWidth(275);root.applyCss();root.layout();
                check(centered.lookupAll(".ap-step-marker").stream().allMatch(n->n.localToScene(n.getBoundsInLocal()).getMaxX()<=root.getWidth()+1),"窄窗标记在窗口内");
                System.out.println("STEPS_VISUAL_PROBE_OK");
            } catch(Throwable ex){failure=ex;ex.printStackTrace();}
            finally{stage.close();Platform.exit();}
        });
    }
    private static void check(boolean result,String message){if(!result)throw new AssertionError(message);}
    public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}

