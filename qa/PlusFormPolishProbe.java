/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;
import javax.imageio.ImageIO;

/** 对齐使用真实字形位置，照片墙验证真实文件、焦点、预览与删除。 */
public final class PlusFormPolishProbe extends Application {
    private boolean passed;
    private Path image;
    private Stage stage;
    private PlusForm form;
    private PlusInputTag tags;
    private Upload upload;
    private TextField first;
    private TextField second;
    private AtomicInteger previews;
    @Override public void start(Stage stage) throws Exception {
        this.stage=stage;
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        form=new PlusForm(); form.setLabelWidth(125);
        first=new TextField(); second=new TextField();
        form.addField("first","短",first,null); form.addField("second","比较长的标签名称",second,null);
        form.setFieldAppearance("first",new PlusForm.Appearance(null,null,true,null,null,null));
        tags=new PlusInputTag(); tags.getTags().setAll("研发","设计","运营");
        image=Files.createTempFile("plus-upload-", ".png");
        var art=new BufferedImage(32,24,BufferedImage.TYPE_INT_RGB);
        var g=art.createGraphics(); g.setColor(java.awt.Color.BLUE); g.fillRect(0,0,32,24); g.dispose();
        ImageIO.write(art,"png",image.toFile());
        upload=new Upload(); upload.setListType(Upload.ListType.PICTURE_CARD); upload.addFiles(java.util.List.of(image));
        previews=new AtomicInteger(); upload.setOnPreview(e -> { if (e.getPath().equals(image)) previews.incrementAndGet(); });
        var scene=new Scene(new VBox(12,form,tags,upload),730,510);
        PlusStyles.install(scene);
        stage.setScene(scene); stage.show();
        later(this::left);
    }
    private void left() {
        double left=labelTextX();
        check(Math.abs(x(first)-x(second))<1,"不同标签长度的编辑器同列");
        check(tags.lookup(".plus-input-tag-colored")==null,"默认不配色");
        form.setLabelPosition(PlusForm.LabelPosition.RIGHT);
        later(() -> right(left));
    }
    private void right(double left) {
        check(labelTextX()-left>34,"真实标签字形移到右侧");
        check(Math.abs(x(first)-x(second))<1,"右对齐时编辑器仍同列");
        form.setFieldAppearance("second",new PlusForm.Appearance(PlusForm.LabelPosition.TOP,null,false,null,null,null));
        tags.setAutomaticColors(true);
        var palette=tags.getPaletteForTag("设计");
        check(PlusTagPalette.contrast(palette.background(),palette.foreground())>=4.5,"可访问配色");
        tags.moveTag(1,0);
        check(palette.equals(tags.getPaletteForTag("设计")),"重排不改变色板");
        tags.setTagPalette(tag -> tag.equals("研发")?PlusTagPalette.on(Color.DARKBLUE,Color.DARKBLUE):null);
        check(tags.getPaletteForTag("研发").foreground().equals(Color.WHITE),"深色定制自动选白字");
        setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        stage.setWidth(560);
        later(this::dark);
    }
    private void dark() {
        Node caption=form.getFieldContext("second").label();
        check(caption.localToScene(caption.getLayoutBounds()).getMaxY()<=y(second),"顶部覆盖不受全表右对齐影响");
        check(tags.lookupAll(".plus-input-tag-colored").size()==3,"深色主题保留 3 枚颜色标签");
        var frame=upload.lookup(".plus-upload-picture-frame");
        check(frame!=null && frame.getLayoutBounds().getWidth()>=120,"窄窗口照片卡片尺寸");
        var art=frame.lookupAll(".image-view").stream().filter(ImageView.class::isInstance).map(ImageView.class::cast)
            .anyMatch(iv -> iv.getImage()!=null && iv.getImage().getWidth()>0 && !iv.getImage().isError());
        check(art,"真实 PNG 已解码，非空白占位");
        var preview=(Button)frame.lookup(".plus-upload-picture-trigger");
        var remove=(Button)frame.lookup(".plus-upload-card-remove");
        preview.requestFocus();
        later(() -> {
            check(preview.isFocused() && frame.isFocusWithin(),"照片墙的动作可键盘聚焦");
            check(preview.getAccessibleText().contains(image.getFileName().toString()),"预览可访问名称包含文件");
            preview.fire(); check(previews.get()==1,"预览事件针对实际文件");
            upload.setOnPreview(null);
            preview.fire();
            later(() -> {
                var lightbox=Window.getWindows().stream().filter(w -> w!=stage && w.isShowing()
                    && w.getScene()!=null && w.getScene().getRoot().lookup(".image-view") instanceof ImageView)
                    .findFirst().orElseThrow(() -> new AssertionError("默认预览必须打开实际图片窗口"));
                var full=(ImageView)lightbox.getScene().getRoot().lookup(".image-view");
                check(full.getImage()!=null && !full.getImage().isError(),"预览窗口中的 PNG 确实解码");
                lightbox.hide();
                remove.fire();
                later(() -> {
                    check(upload.getEntries().isEmpty(),"删除照片移除真实队列项");
                    passed=true;
                    System.out.println("PASS Form 字形/列对齐、InputTag 对比度/稳定色板、Upload 缩略图/焦点/真实预览窗口/删除");
                    stage.close(); Platform.exit();
                });
            });
        });
    }
    private double labelTextX() {
        return form.getFieldContext("first").label().lookupAll(".text").stream()
            .filter(Text.class::isInstance).map(Text.class::cast).filter(t -> t.getText().equals("短"))
            .mapToDouble(PlusFormPolishProbe::x).findFirst().orElseThrow();
    }
    private static double x(Node n) { return n.localToScene(n.getLayoutBounds()).getMinX(); }
    private static double y(Node n) { return n.localToScene(n.getLayoutBounds()).getMinY(); }
    private static void check(boolean ok,String msg) { if(!ok) throw new AssertionError(msg); }
    private static void later(Runnable task) {
        var p=new PauseTransition(Duration.millis(350));
        p.setOnFinished(event -> { try { task.run(); } catch(Throwable error) { error.printStackTrace(); Platform.exit(); } });
        p.play();
    }
    @Override public void stop() throws Exception { if (image!=null) Files.deleteIfExists(image); if(!passed) System.exit(1); }
    public static void main(String[] args) { launch(args); }
}
