import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.ImageCropPane;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Slider;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/** 实窗中验证原图像素选区与真实缩放控件。 */
public final class ImageCropProbe extends Application {
    private static Throwable failure;
    @Override public void start(Stage stage) {
        try {
            setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
            var crop=new ImageCropPane(); var scene=new Scene(new StackPane(crop),600,480);
            stage.setScene(scene);stage.show();
            var source=new WritableImage(200,100); crop.setSource(source);
            need(crop.selection().equals(new Rectangle2D(50,0,100,100)),"居中");
            var zoom=(Slider)crop.lookup("#ap-crop-zoom");zoom.setValue(2);
            need(crop.selection().equals(new Rectangle2D(75,25,50,50)),"缩放");
            ((Slider)crop.lookup("#ap-crop-horizontal")).setValue(1);
            ((Slider)crop.lookup("#ap-crop-vertical")).setValue(0);
            need(crop.selection().equals(new Rectangle2D(150,0,50,50)),"原图像素位置");
            need(source.getWidth()==200&&source.getHeight()==100,"原图未修改");
            crop.setSource(null);need(zoom.isDisabled(),"空图停用");
            try{crop.selection();throw new AssertionError("空图应拒绝裁切");}catch(IllegalStateException expected){}
            System.out.println("IMAGE CROP PASS: centered/zoom/move exact source pixels, preserves source, empty state");
        }catch(Throwable e){failure=e;e.printStackTrace();}
        finally{stage.close();Platform.exit();}
    }
    static void need(boolean value,String desc){if(!value)throw new AssertionError(desc);}
    public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}
