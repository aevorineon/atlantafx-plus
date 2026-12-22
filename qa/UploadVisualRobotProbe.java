import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import io.github.aevorineon.atlantafxplus.controls.Upload;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;

/** 验证同一条原生文件行和照片卡片在待机、悬停、键盘焦点时的外观与动作。 */
public final class UploadVisualRobotProbe extends Application {
    private static Throwable failure;
    private Robot robot;
    private int previews;
    private VBox root;
    @Override public void start(Stage stage) throws Exception {
        setUserAgentStylesheet((getParameters().getRaw().contains("--dark") ? new PrimerDark() : new PrimerLight()).getUserAgentStylesheet());
        Path file=Files.createTempFile("upload-visual-", ".png");
        file.toFile().deleteOnExit();
        var raster=new BufferedImage(120,90,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<90;y++) for(int x=0;x<120;x++) raster.setRGB(x,y, (x+y)%30<15?0x99b8cf:0xadc5d7);
        ImageIO.write(raster,"png",file.toFile());
        var rows=upload(Upload.ListType.TEXT,file);
        rows.setDragEnabled(false);
        var photos=upload(Upload.ListType.PICTURE_CARD,file);
        photos.setDragEnabled(true);
        photos.setOnPreview(entry -> previews++);
        var outside=new Button("保持鼠标在外部");
        root=new VBox(12,outside,rows,photos);root.setPadding(new Insets(12));PlusStyles.install(root,PlusStyles.Area.DATA);
        stage.setScene(new Scene(root,720,690));stage.setX(100);stage.setY(65);stage.show(); stage.toFront();
        robot=new Robot();
        run(stage,0,List.of(
            ()->{outside.requestFocus();move(outside);},
            ()->{
                snap("idle");
                check(rows.getEntries().getFirst().getStatus()==Upload.Status.COMPLETE,"文本模拟已完成");
                check(found(rows,".plus-upload-file-success").isVisible()&&opacity(rows,".plus-upload-file-success")==1&&opacity(rows,".plus-upload-file-remove")==0,"待机只有绿色圆勾："+opacity(rows,".plus-upload-file-success")+" / "+opacity(rows,".plus-upload-file-remove")+" / "+root.getScene().getFocusOwner());
                check(found(photos,".plus-upload-corner").isVisible()&&opacity(photos,".plus-upload-picture-actions")==0,"照片待机只有角标");
                check(!found(rows,".plus-upload-cloud").isVisible()&&found(photos,".plus-upload-cloud").isVisible(),"只在拖拽区域绘制云");
                move(found(rows,".plus-upload-file-row"));
            },
            ()->{
                check(opacity(rows,".plus-upload-file-success")==0&&opacity(rows,".plus-upload-file-remove")==1,"真实鼠标使圆勾切到移除");
                var remove=(Button)found(rows,".plus-upload-file-remove");
                check(remove.getBorder()==null||remove.getBorder().isEmpty(),"移除无按钮边框");
                var cell=(Region)found(rows,".plus-upload-file-cell:filled");
                check(cell.getBackground()!=null&&!cell.getBackground().isEmpty(),"文件行有浅背景");
                snap("row-hover");
                move(found(photos,".plus-upload-picture-frame"));
            },
            ()->{
                check(!found(photos,".plus-upload-corner").isVisible()&&opacity(photos,".plus-upload-picture-actions")==1,"真实悬停切到预览与移除");
                var overlay=found(photos,".plus-upload-picture-actions");
                var b=overlay.localToScene(overlay.getBoundsInLocal());
                var a=found(photos,".plus-upload-picture-frame").localToScene(found(photos,".plus-upload-picture-frame").getBoundsInLocal());
                check(Math.abs(a.getCenterY()-b.getCenterY())<2&&b.getHeight()>=146,"全照片遮罩和居中操作层");
                snap("photo-hover");
                click(found(photos,".plus-upload-picture-actions .plus-upload-picture-trigger"));
            },
            ()->{
                check(previews==1,"实际点击预览触发原回调一次");
                move(outside);
                found(rows,".plus-upload-file-remove").requestFocus();
            },
            ()->{
                check(opacity(rows,".plus-upload-file-remove")==1,"键盘焦点显示移除");
                outside.requestFocus();click(found(photos,".plus-upload-picture-frame"));
                move(found(photos,".plus-upload-picture-frame"));
            },
            ()->click(found(photos,".plus-upload-picture-actions .plus-upload-card-remove")),
            ()->check(photos.getEntries().isEmpty(),"实际移除照片，文本保留")
        ));
    }
    private static Upload upload(Upload.ListType type,Path file){
        var upload=new Upload();upload.setListType(type);upload.setUploader(path->CompletableFuture.completedFuture(null));
        upload.setAutoUpload(true);upload.addFiles(List.of(file));return upload;
    }
    private void run(Stage stage,int step,List<Runnable> work){
        var pause=new PauseTransition(Duration.millis(620));
        pause.setOnFinished(e->{try{
            work.get(step).run();
            if(step+1<work.size())run(stage,step+1,work);
            else{System.out.println("UPLOAD_VISUAL_ROBOT_OK");stage.close();Platform.exit();}
        }catch(Throwable t){failure=t;t.printStackTrace();stage.close();Platform.exit();}});
        pause.play();
    }
    private void snap(String state){
        String out=getParameters().getNamed().get("out");
        if(out==null)return;
        try{
            var img=root.getScene().snapshot(null);int w=(int)img.getWidth(),h=(int)img.getHeight();
            var png=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
            int[] pixels=new int[w*h];img.getPixelReader().getPixels(0,0,w,h,javafx.scene.image.PixelFormat.getIntArgbInstance(),pixels,0,w);
            png.setRGB(0,0,w,h,pixels,0,w);ImageIO.write(png,"png",Path.of(out+"-"+state+".png").toFile());
        }catch(Exception e){throw new IllegalStateException(e);}
    }
    private static Node found(Node root,String css){var n=root.lookup(css);check(n!=null,"缺失选择器 "+css);return n;}
    private static double opacity(Node root,String css){return found(root,css).getOpacity();}
    private void move(Node n){var b=n.localToScreen(n.getBoundsInLocal());robot.mouseMove(b.getCenterX(),b.getCenterY());}
    private void click(Node n){move(n);robot.mouseClick(MouseButton.PRIMARY);}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}

