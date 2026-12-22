import io.github.aevorineon.atlantafxplus.controls.*;
import atlantafx.base.theme.PrimerLight;
import javafx.application.*;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.*;
import javafx.scene.layout.VBox;
import javafx.stage.*;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.ArrayList;
/** Live Stage verification of the original media canvas and native feedback popups. */
public final class ExtendedMediaProbe extends Application {
 private static Throwable failure;
 @Override public void start(Stage stage){
  setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
  var viewer=new ImageViewPane(List.of(new ImageViewPane.Item(new WritableImage(30,20),"first"),new ImageViewPane.Item(new Image(new ByteArrayInputStream(new byte[]{1,2,3})),"error")));
  var steps=new Steps(Orientation.HORIZONTAL,List.of(new Steps.Step("Prepare","Config"),new Steps.Step("Deploy","Review")));
  var left=new Button("first target");var right=new Button("second target");var root=new VBox(9,viewer,steps,left,right);root.getStylesheets().add(Border.stylesheet());stage.setScene(new Scene(root,470,480));stage.show();
  Platform.runLater(()->{try{
   verify(viewer.getIndex()==0,"first image");viewer.zoomBy(999);verify(viewer.getZoom()==16,"bounded zoom");viewer.rotateRight();verify(viewer.getRotation()==90,"rotation");verify(viewer.show(1)&&viewer.getRotation()==0&&viewer.getZoom()==1,"switch resets transform");verify(!viewer.show(2)&&viewer.getIndex()==1,"non-loop");viewer.setItems(List.of());verify(viewer.getIndex()==-1,"empty state");
   steps.setProgress(1,true);root.applyCss();root.layout();verify(steps.getActiveIndex()==1&&steps.isFailed(),"step error");verify(steps.lookupAll(".ap-step-row").stream().anyMatch(n->n.getPseudoClassStates().contains(PseudoClass.getPseudoClass("failed"))),"rendered status");steps.setProgress(2,false);verify(steps.isComplete(),"completion");
   var results=new ArrayList<Popconfirm.Result>();var confirm=new Popconfirm("Continue?");confirm.setOnResult(results::add);verify(confirm.show(left)&&!confirm.show(right),"one native confirm popup");button("取消").fire();verify(!confirm.isShowing(),"cancel hides popup");confirm.show(left);button("确认").fire();confirm.show(left);confirm.dismiss();confirm.dismiss();verify(results.equals(List.of(Popconfirm.Result.CANCELLED,Popconfirm.Result.CONFIRMED,Popconfirm.Result.DISMISSED)),"single result per popup and distinct dismissal");
   var tour=new Tour(List.of(new Tour.Stop(left,"First","Hint 1"),new Tour.Stop(right,"Second","Hint 2")));boolean[] ended={false};tour.setOnFinished(()->ended[0]=true);verify(tour.start()&&tour.getIndex()==0,"native tour start");button("下一步").fire();verify(tour.getIndex()==1,"next anchor");button("上一步").fire();verify(tour.getIndex()==0,"prior anchor");button("下一步").fire();button("完成").fire();verify(ended[0]&&tour.getIndex()==-1,"completion");System.out.println("EXTENDED_MEDIA_PROBE_OK");
  }catch(Throwable e){failure=e;e.printStackTrace();}finally{stage.hide();Platform.exit();}});
 }
 private static Button button(String label){return Window.getWindows().stream().filter(w->w instanceof PopupWindow&&w.isShowing()).flatMap(w->w.getScene().getRoot().lookupAll(".button").stream()).filter(Button.class::isInstance).map(Button.class::cast).filter(b->label.equals(b.getText())).findFirst().orElseThrow(()->new AssertionError("missing popup button: "+label));}
 private static void verify(boolean condition,String label){if(!condition)throw new AssertionError(label);}
 public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}
