/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.sampler.Launcher;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.page.plus.PlusPages;
import atlantafx.sampler.theme.SamplerTheme;
import atlantafx.sampler.theme.ThemeManager;
import io.github.aevorineon.atlantafxplus.controls.AtlantaDescriptions;
import io.github.aevorineon.atlantafxplus.controls.AtlantaSpanReport;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.*;
import javax.imageio.ImageIO;

/** 进入真正的 Launcher/OutlinePage，检查可见文字像素，不接受只有模型或皮肤节点。 */
public class DescriptionsSamplerVisibilityProbe {
    private static final List<String> CASES=List.of("basic-usage","sizes","vertical-list","rowspan","customized-style");

    public static void main(String[] args)throws Exception {
        var ready=new CountDownLatch(1);
        Platform.startup(ready::countDown);
        check(ready.await(45,TimeUnit.SECONDS),"FX startup");
        boolean dark=args.length>0&&"dark".equals(args[0]);
        var stage=fx(()->{var window=new Stage();new Launcher().start(window);return window;});
        try {
            until("Launcher Stage",stage::isShowing);
            if(dark) {
                fx(()->{ThemeManager.getInstance().setTheme(new SamplerTheme(new PrimerDark()));return null;});
                until("Primer Dark",()->ThemeManager.getInstance().getTheme().isDarkMode());
                Thread.sleep(1000);
            }
            navigate(stage,PlusPages.DescriptionsPage.class,"descriptions");
            for(int width:new int[]{1280,950,720}) {
                fx(()->{stage.setWidth(width);return null;});
                until("window width "+width,()->Math.abs(stage.getWidth()-width)<3);
                for(String example:CASES) {
                    reveal(stage,"descriptions",example);
                    var grid=fx(()->grid(stage,example));
                    check(grid!=null,"preview not mounted "+example);
                    until(example+"; natural height",()->grid.getHeight()+2>=grid.prefHeight(grid.getWidth()));
                    fx(()->{
                        check(grid.getItems().size()==5,"描述值模型丢失");
                        for(var item:grid.getItems()) {
                            check(under(item.value(),grid),"值节点没有挂到原始描述网格");
                            check(item.value() instanceof Region value && value.getHeight()>=12,
                                "值布局高度太小："+item.label()+" / "+item.value().getLayoutBounds());
                        }
                        var first=grid.getItems().getFirst().value();
                        check(ink(glyph(first,"FX-024"),first,viewport(stage,"descriptions"))>=6,
                              "未检测到 FX-024 字形像素 "+example+" "+width);
                        var team=grid.getItems().get(1).value();
                        check(ink(glyph(team,"研发"),team,viewport(stage,"descriptions"))>=6,
                              "未检测到研发字段像素 "+example+" "+width);
                        System.out.printf("%s %4.0f %s grid %.0f×%.0f cols %d: actual value pixels%n",
                            dark?"dark":"light",stage.getWidth(),example,grid.getWidth(),grid.getHeight(),grid.getEffectiveColumns());
                        if(args.length>1&&width==1280&&"basic-usage".equals(example)) {
                            capture(stage.getScene().getRoot(),Path.of(args[1]));
                        }
                        return null;
                    });
                }
            }

            reveal(stage,"descriptions","basic-usage");
            var actual=fx(()->grid(stage,"basic-usage"));
            var field=fx(()->(TextField)actual.getItems().get(3).value());
            fx(()->{
                var center=field.localToScreen(field.getWidth()/2,field.getHeight()/2);
                var robot=new Robot();robot.mouseMove(center);robot.mouseClick(MouseButton.PRIMARY);
                return null;
            });
            until("actual page input focus",field::isFocused);
            fx(()->{field.setText("图文测试 24680");field.selectRange(1,4);actual.setColumns(1);return null;});
            until("native caret persists after page cell reflow",
                ()->field.isFocused()&&field.getAnchor()==1&&field.getCaretPosition()==4);
            fx(()->{
                check(actual.getItems().get(3).value()==field&&"图文测试 24680".equals(field.getText()),"同一个输入值未保留");
                actual.setColumns(3);
                actual.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
                return null;
            });
            reveal(stage,"descriptions","basic-usage");
            fx(()->{
                var value=actual.getItems().getFirst().value();
                var caption=value.getParent().lookup(".atp-description-label");
                check(caption.localToScreen(caption.getBoundsInLocal()).getMinX()>
                    value.localToScreen(value.getBoundsInLocal()).getMinX(),"RTL 标签未镜像");
                check(ink(glyph(value,"FX-024"),value,viewport(stage,"descriptions"))>=6,"RTL 文本未绘制");
                return null;
            });

            navigate(stage,PlusPages.TablePage.class,"table");
            reveal(stage,"table","read-only-merged-report");
            fx(()->{
                var report=(AtlantaSpanReport)root(stage).lookup("#doc-atlanta-span-report");
                check(report!=null,"只读报表没有在真实采样器挂载");
                var first=report.getChildren().getFirst();
                check(GridPane.getRowSpan(first)==2&&GridPane.getColumnSpan(first)==2,"原生报表跨度错误");
                check(ink(glyph(first,"季度预算报表"),first,viewport(stage,"table"))>=6,"原生报表标题未绘制");
                return null;
            });
            System.out.println("PLUS DESCRIPTIONS SAMPLER PASS: 5 layouts × 3 actual widths, visible glyph pixels, live input/caret, RTL and read-only report.");
        } finally {
            fx(()->{stage.hide();return null;});
            Platform.exit();
        }
    }

    private static void navigate(Stage stage,Class<? extends atlantafx.sampler.page.Page> type,String id)throws Exception {
        fx(()->{DefaultEventBus.getInstance().publish(new NavEvent(type));return null;});
        until("navigation "+id,()->root(stage).lookup("#plus-page-"+id)!=null);
    }

    private static AtlantaDescriptions grid(Stage stage,String key){
        var preview=root(stage).lookup("#plus-preview-"+key);
        return preview==null?null:(AtlantaDescriptions)preview.lookup(".atp-descriptions");
    }

    private static void reveal(Stage stage,String page,String key)throws Exception {
        for(int i=0;i<4;i++) {
            fx(()->{
                var r=root(stage);r.applyCss();r.layout();
                var scroll=(ScrollPane)r.lookup("#plus-viewport-"+page);
                var box=r.lookup("#plus-example-"+key);
                var content=scroll.getContent();
                var b=content.sceneToLocal(box.localToScene(box.getBoundsInLocal()));
                double span=content.getLayoutBounds().getHeight()-scroll.getViewportBounds().getHeight();
                if(span>0)scroll.setVvalue(Math.clamp((b.getMinY()-8)/span,0,1));
                return null;
            });
            Thread.sleep(160);
        }
        until("mounted "+key,()->root(stage).lookup("#plus-preview-"+key) instanceof Parent p&&!p.getChildrenUnmodifiable().isEmpty());
    }

    private static Parent root(Stage stage){return stage.getScene().getRoot();}
    private static Node viewport(Stage stage,String page){return root(stage).lookup("#plus-viewport-"+page).lookup(".viewport");}
    private static Text glyph(Node owner,String text){
        return owner.lookupAll(".text").stream().filter(n->n instanceof Text t&&text.equals(t.getText()))
            .map(Text.class::cast).findFirst().orElseThrow(()->new AssertionError("皮肤没有生成完整文字："+text));
    }

    private static int ink(Text glyph,Node owner,Node viewport) {
        check(glyph.getFill() instanceof Color,"没有可采样的文本颜色");
        var foreground=(Color)glyph.getFill();
        Bounds text=glyph.localToScreen(glyph.getBoundsInLocal()),
            box=owner.localToScreen(owner.getLayoutBounds()), visible=viewport.localToScreen(viewport.getLayoutBounds());
        double x=Math.max(text.getMinX(),Math.max(box.getMinX(),visible.getMinX()));
        double y=Math.max(text.getMinY(),Math.max(box.getMinY(),visible.getMinY()));
        double w=Math.min(text.getMaxX(),Math.min(box.getMaxX(),visible.getMaxX()))-x;
        double h=Math.min(text.getMaxY(),Math.min(box.getMaxY(),visible.getMaxY()))-y;
        if(w<2 || h<2)return 0;
        var image=new Robot().getScreenCapture(null,x,y,w,h);
        var pixels=image.getPixelReader();
        int total=0,other=0;
        for(int yy=0;yy<(int)image.getHeight();yy++)for(int xx=0;xx<(int)image.getWidth();xx++){
            var c=pixels.getColor(xx,yy);
            double delta=Math.max(Math.abs(c.getRed()-foreground.getRed()),
               Math.max(Math.abs(c.getGreen()-foreground.getGreen()),Math.abs(c.getBlue()-foreground.getBlue())));
            if(delta<.33)total++;
            if(delta>.40)other++;
        }
        return other>=4?total:0;
    }

    private static void capture(Node node,Path file)throws Exception {
        var b=node.localToScreen(node.getBoundsInLocal());
        WritableImage image=new Robot().getScreenCapture(null,b.getMinX(),b.getMinY(),b.getWidth(),b.getHeight());
        var awt=new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<awt.getHeight();y++)for(int x=0;x<awt.getWidth();x++)awt.setRGB(x,y,image.getPixelReader().getArgb(x,y));
        ImageIO.write(awt,"png",file.toFile());
    }

    private static boolean under(Node child,Node root){for(Node n=child;n!=null;n=n.getParent())if(n==root)return true;return false;}
    private static <T>T fx(Callable<T> work)throws Exception {
        var task=new FutureTask<>(work);Platform.runLater(task);return task.get(55,TimeUnit.SECONDS);
    }
    private static void until(String reason,Callable<Boolean> ready)throws Exception {
        for(int i=0;i<100;i++){if(fx(ready))return;Thread.sleep(40);}
        throw new AssertionError(reason);
    }
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
}
