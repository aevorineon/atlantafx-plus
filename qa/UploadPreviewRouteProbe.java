import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.Upload;
import io.github.aevorineon.atlantafxpuls.controls.PulsStyles;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;
import java.nio.file.Files;
import java.util.List;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

/** 用真实解码后的本地合成图片核对主窗口、降级窗口及宿主回调。 */
public final class UploadPreviewRouteProbe extends Application {
    private static Throwable failure;
    @Override public void start(Stage stage) throws Exception {
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var image=Files.createTempFile("upload-preview-route-", ".png");
        image.toFile().deleteOnExit();
        ImageIO.write(new BufferedImage(45,30,BufferedImage.TYPE_INT_RGB),"png",image.toFile());
        var upload=new Upload();
        upload.addFiles(List.of(image));
        var entry=upload.getEntries().getFirst();
        var content=new VBox(upload);
        var root=new StackPane(content);
        stage.setScene(new Scene(root,650,510));
        PulsStyles.install(stage.getScene());
        stage.show();
        final int[] custom={0};
        upload.setOnPreview(value -> custom[0]++);
        upload.preview(entry);
        check(custom[0]==1&&root.lookup("#ap-image-overlay")==null,"宿主回调优先且只执行一次");
        upload.setOnPreview(null);
        upload.preview(entry);
        await(stage, ()->root.lookup("#ap-image-overlay")!=null, ()->{
            check(Window.getWindows().stream().filter(Window::isShowing).count()==1,"同一宿主显示，无原生弹窗");
            var close=(Button)root.lookup("#ap-image-close");
            check(close.getStyleClass().contains("puls-close-button"),"同一公共关闭按钮");
            close.fire();
            check(root.lookup("#ap-image-overlay")==null,"关闭恢复宿主");
            root.getChildren().remove(content);
            stage.getScene().setRoot(content);
            upload.preview(entry);
            await(stage,()->fallback(stage)!=null,()->{
                var other=fallback(stage);
                check(other.getStyle()==StageStyle.UNDECORATED,"降级窗口无系统标题栏");
                check(other.getScene().getRoot().lookup("#ap-image-overlay")!=null,"降级窗口仍为同一控件");
                ((Button)other.getScene().getRoot().lookup("#ap-image-close")).fire();
                check(!other.isShowing(),"降级关闭不残留空窗口");
                System.out.println("UPLOAD_PREVIEW_ROUTE_OK");
                stage.close(); Platform.exit();
            },0);
        },0);
    }
    private static Stage fallback(Stage host) {
        return Window.getWindows().stream().filter(w->w instanceof Stage&&w!=host&&w.isShowing())
          .map(Stage.class::cast).filter(s->s.getScene()!=null&&s.getScene().getRoot().lookup("#ap-image-close")!=null).findFirst().orElse(null);
    }
    private void await(Stage stage,java.util.function.BooleanSupplier ready,Runnable then,int tryNum) {
        var poll=new PauseTransition(Duration.millis(140));
        poll.setOnFinished(e->{
            try{
                if(ready.getAsBoolean()) then.run();
                else if(tryNum<60) await(stage,ready,then,tryNum+1);
                else throw new AssertionError("等待本地预览超时");
            } catch(Throwable t){failure=t;t.printStackTrace();stage.close();Platform.exit();}
        });
        poll.play();
    }
    private static void check(boolean value,String message) {if(!value)throw new AssertionError(message);}
    public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}

