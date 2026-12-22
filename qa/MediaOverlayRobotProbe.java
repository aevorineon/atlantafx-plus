import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.PrimerDark;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.geometry.Pos;
import javafx.geometry.Insets;
import io.github.aevorineon.atlantafxpuls.controls.ImageViewPane;
import javafx.animation.*;
import javafx.application.*;
import javafx.geometry.Bounds;
import javafx.scene.*;
import javafx.scene.control.Button;
import javafx.scene.image.WritableImage;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.List;
public final class MediaOverlayRobotProbe extends Application {
 private static Throwable failure;
 private StackPane host; private ImageViewPane original,overlay; private Robot robot; private Bounds close,next,tools; private boolean override, fixed;
 @Override public void start(Stage stage){
  Application.setUserAgentStylesheet((getParameters().getRaw().contains("--dark") ? new PrimerDark() : new PrimerLight()).getUserAgentStylesheet());
  var opens=new Button("打开");
  original=new ImageViewPane(List.of(new ImageViewPane.Item(new WritableImage(960,640),"portrait-1"),new ImageViewPane.Item(new WritableImage(720,920),"portrait-2")));
  var white=new Rectangle(24,24,Color.WHITE);
  var dark=new Rectangle(24,24,Color.rgb(24,48,72));
  for(var sample:List.of(white,dark)) sample.setMouseTransparent(true);
  host=new StackPane(new VBox(opens,original),white,dark);
  StackPane.setAlignment(white,Pos.BOTTOM_LEFT);StackPane.setMargin(white,new Insets(0,0,30,18));
  StackPane.setAlignment(dark,Pos.BOTTOM_LEFT);StackPane.setMargin(dark,new Insets(0,0,30,48));
  stage.setX(120);stage.setY(100);stage.setScene(new Scene(host,800,560));stage.show();stage.toFront();
  opens.setOnAction(e->override=original.showOverlay(host));robot=new Robot();
  sequence(stage,()->click(opens),()->{
   check(override,"打开透明预览");var shell=(StackPane)find("#ap-image-overlay");overlay=(ImageViewPane)shell.getChildren().getFirst();
   host.applyCss(); host.layout();
   Color gray=Color.rgb(130,130,130,.05);
   var fills=shell.getBackground().getFills();
   check(fills.size()==1&&fills.getFirst().getFill().equals(gray),"实际遮罩必须精确为 RGB 130/130/130、仅 5% 不透明："+fills);
   var capture=stage.getScene().snapshot(null);
   checkBlend(capture,white,gray);
   checkBlend(capture,dark,gray);
   check(find("#ap-image-close").getParent()==find("#ap-image-next").getParent(),"关闭与切图同一条工具栏");
   var closeControl=(Button)find("#ap-image-close");
   check(closeControl.getStyleClass().contains("puls-close-button"),"预览使用公共关闭按钮样式");
   check(Math.abs(closeControl.getWidth()-32)<1&&Math.abs(closeControl.getHeight()-32)<1,
       "预览关闭按钮保留工具栏的 32px 尺寸");
   var path=(javafx.scene.shape.SVGPath)closeControl.lookup(".ap-image-icon");
   check(Color.web("#f0f5ff").equals(path.getStroke()),"保留固定深色工具栏上的高对比线形图标");
   check(!original.showOverlay(host),"不能重复叠加");close=bounds(find("#ap-image-close"));next=bounds(find("#ap-image-next"));tools=bounds(find(".ap-image-floating-tools"));
   stage.requestFocus(); overlay.requestFocus();
  },()->{for(int i=0;i<8;i++)robot.keyType(KeyCode.EQUALS);robot.keyType(KeyCode.R);
  },()->{
   check(overlay.getZoom()>3&&overlay.getRotation()==90,"实际键盘已缩放和旋转");var canvas=bounds(overlay.lookup(".ap-image-viewport"));robot.mouseMove(canvas.getCenterX(),canvas.getCenterY());robot.mousePress(MouseButton.PRIMARY);robot.mouseMove(canvas.getCenterX()+110,canvas.getCenterY()+55);
  },()->robot.mouseRelease(MouseButton.PRIMARY),()->{
   check(same(close,bounds(find("#ap-image-close")))&&same(next,bounds(find("#ap-image-next")))&&same(tools,bounds(find(".ap-image-floating-tools"))),"变换后工具条和关闭/切换坐标不变");fixed=true;click(find("#ap-image-next"));
  },()->{check(fixed&&overlay.getIndex()==1&&original.getIndex()==0,"实际鼠标切换，仅预览状态改变");click(find("#ap-image-close"));},()->{
   check(host.lookup("#ap-image-overlay")==null,"实际鼠标关闭");click(opens);
  },()->robot.keyType(KeyCode.ESCAPE),()->check(host.lookup("#ap-image-overlay")==null,"Escape 回收预览"));
 }
 // 每一步分开等待一轮真实输入；避免繁忙系统将多个测试步骤压入同一脉冲。
 private void sequence(Stage stage,Runnable...checks){step(stage,checks,0);}
 private void step(Stage stage,Runnable[] checks,int index){
  var delay=new PauseTransition(Duration.millis(700));
  delay.setOnFinished(e->{try{
   checks[index].run();
   if(index+1<checks.length)step(stage,checks,index+1);
   else{System.out.println("MEDIA_OVERLAY_ROBOT_OK");stage.close();Platform.exit();}
  }catch(Throwable ex){failure=ex;ex.printStackTrace();stage.close();Platform.exit();}});
  delay.play();
 }
 private static void checkBlend(javafx.scene.image.WritableImage img,Rectangle chip,Color scrim){
  Bounds b=chip.localToScene(chip.getBoundsInLocal());
  Color rendered=img.getPixelReader().getColor((int)b.getCenterX(),(int)b.getCenterY());
  Color base=(Color)chip.getFill();
  Color expected=base.interpolate(Color.rgb(130,130,130),scrim.getOpacity());
  double margin=2.0/255;
  check(Math.abs(rendered.getRed()-expected.getRed())<=margin
    &&Math.abs(rendered.getGreen()-expected.getGreen())<=margin
    &&Math.abs(rendered.getBlue()-expected.getBlue())<=margin,"实际合成像素："+rendered+"，预期 "+expected);
 }
 private Node find(String selector){var node=host.lookup(selector);check(node!=null,"找不到: "+selector);return node;}
 private void click(Node node){var b=bounds(node);robot.mouseMove(b.getCenterX(),b.getCenterY());robot.mouseClick(MouseButton.PRIMARY);}
 private static Bounds bounds(Node n){return n.localToScreen(n.getBoundsInLocal());}
 private static boolean same(Bounds a,Bounds b){return Math.abs(a.getMinX()-b.getMinX())<1&&Math.abs(a.getMinY()-b.getMinY())<1&&Math.abs(a.getWidth()-b.getWidth())<1&&Math.abs(a.getHeight()-b.getHeight())<1;}
 private static void check(boolean valid,String text){if(!valid)throw new AssertionError(text);}
 public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}
