/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.ImageViewPane;
import io.github.aevorineon.atlantafxpuls.controls.PulsStyles;
import io.github.aevorineon.atlantafxpuls.samples.MediaDocExamples;
import java.io.File;
import java.nio.file.Path;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Region;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;
import javax.imageio.ImageIO;

/** 从实际文件表格的入口打开窗口级透明遮罩；测量工具栏和变换。 */
public final class FileLightboxProbe extends Application {
    private static Throwable failure;
    private AnchorPane host;
    private Node preview,layer,rail,close,prev,next;
    private Bounds railAtOpen,closeAtOpen;
    private ImageViewPane viewer;
    private Robot mouse;
    private Stage stage;
    private int viewport;

    @Override public void start(Stage stage) {
        this.stage=stage;
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var e=MediaDocExamples.examples("image-view").stream().filter(x->x.id().equals("image-preview")).findFirst().orElseThrow();
        preview=e.preview().get();
        host=new AnchorPane(preview);
        AnchorPane.setTopAnchor(preview,18d); AnchorPane.setLeftAnchor(preview,18d); AnchorPane.setRightAnchor(preview,18d);
        stage.setTitle("Puls 文件图片预览实窗");
        var scene=new Scene(host,1024,720);PulsStyles.install(scene);
        stage.setScene(scene);stage.setX(160);stage.setY(90);stage.show();stage.toFront();mouse=new Robot();
        follow(0,
            ()->click(here("#workspace-preview-selected")),
            ()->{
                layer=here("#ap-image-overlay");rail=here("#ap-image-command-rail");
                close=here("#ap-image-close");prev=here("#ap-image-previous");next=here("#ap-image-next");
                for(Node n:new Node[]{close,prev,next})need(n.getParent()==rail,"所有按钮必须位于同一工具条");
                need(preview.isDisabled(),"背景交互未暂停");
                viewer=(ImageViewPane) here(".ap-image-overlay-viewer");
                need(viewer.getIndex()==1,"文件列表选择未传入预览");
                railAtOpen=bounds(rail);closeAtOpen=bounds(close);
                var extent=bounds(layer);
                need(Math.abs(railAtOpen.getCenterX()-extent.getCenterX())<1,"工具条未居中");
                need(Math.abs(railAtOpen.getWidth()-554)<5&&Math.abs(railAtOpen.getHeight()-44)<5,
                    "宽屏工具条规格 "+railAtOpen);
                need(Math.abs(extent.getMaxY()-railAtOpen.getMaxY()-18)<2,"宽屏底边距离");
                need(bounds(here(".ap-image-viewport")).getMaxY()<=railAtOpen.getMinY()+1,"图片区域不应占用工具条");
                Path screenshots=Path.of(System.getProperty("puls.qa.screenshots","."));
                capture(screenshots.resolve("file-lightbox-1024.png").toFile());
                viewer.zoomBy(3.75);viewer.rotateRight();
            },
            ()->{
                need(viewer.getRotation()==90&&viewer.getZoom()>3,"真实图像未变换");
                need(same(railAtOpen,bounds(rail))&&same(closeAtOpen,bounds(close)),"图片变换移动了工具条");
                click(prev);
            },
            ()->{
                need(viewer.getIndex()==0,"实际点击上一张失败");
                stage.setWidth(420);
            },
            ()->{
                var r=bounds(rail);
                viewport=(int)bounds(layer).getWidth();
                need(viewport<440,"窄窗口未应用");
                need(r.getWidth()<=viewport-10&&r.getHeight()>50,"窄屏应换行而非截断");
                for(var b:((javafx.scene.Parent)rail).getChildrenUnmodifiable()) {
                    var edge=bounds(b);
                    need(edge.getMinX()>=r.getMinX()-1&&edge.getMaxX()<=r.getMaxX()+1
                        &&edge.getMinY()>=r.getMinY()-1&&edge.getMaxY()<=r.getMaxY()+1,"窄屏按钮被裁掉");
                }
                capture(Path.of(System.getProperty("puls.qa.screenshots","."),"file-lightbox-narrow.png").toFile());
                click(close);
            },
            ()->{
                need(host.lookup("#ap-image-overlay")==null,"真实关闭失败");
                need(!preview.isDisabled(),"背景状态未恢复");
                click(here("#workspace-preview-selected"));
            },
            ()->mouse.keyType(KeyCode.ESCAPE),
            ()->need(host.lookup("#ap-image-overlay")==null,"Escape 不可关闭"));
    }

    private void follow(int n,Runnable... steps) {
        var delay=new PauseTransition(Duration.millis(680));
        delay.setOnFinished(e->{
            try {
                steps[n].run();
                if(n+1<steps.length)follow(n+1,steps);
                else{System.out.println("FILE LIGHTBOX PASS: native file selection, exact whole workspace, single glass rail, transform fixed, narrow wrap "+viewport+", real click/Esc");stage.close();Platform.exit();}
            } catch(Throwable ex){failure=ex;ex.printStackTrace();stage.close();Platform.exit();}
        });
        delay.play();
    }

    private void capture(File path) {
        try {
            var shot=mouse.getScreenCapture(null,host.localToScreen(host.getBoundsInLocal()).getMinX(),
                host.localToScreen(host.getBoundsInLocal()).getMinY(),host.getWidth(),host.getHeight(),false);
            ImageIO.write(SwingFXUtils.fromFXImage(shot,null),"png",path);
        }catch(Exception e){throw new IllegalStateException("截图保存失败",e);}
    }
    private Node here(String css){var n=host.lookup(css);need(n!=null,"找不到 "+css);return n;}
    private void click(Node n){var b=bounds(n);mouse.mouseMove(b.getCenterX(),b.getCenterY());mouse.mouseClick(MouseButton.PRIMARY);}
    private static Bounds bounds(Node n){return n.localToScreen(n.getBoundsInLocal());}
    private static boolean same(Bounds a,Bounds b){return Math.abs(a.getMinX()-b.getMinX())<1&&Math.abs(a.getMinY()-b.getMinY())<1&&Math.abs(a.getWidth()-b.getWidth())<1&&Math.abs(a.getHeight()-b.getHeight())<1;}
    private static void need(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}
