/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.*;
import io.github.aevorineon.atlantafxplus.controls.*;
import io.github.aevorineon.atlantafxplus.samples.TableDocExamples;
import javafx.application.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.scene.robot.Robot;
import javafx.stage.*;
import java.util.*;
import java.util.concurrent.*;

/** 检查实际窄窗和宽窗中的跨列、换行、焦点恢复与 RTL。 */
public class DescriptionsReflowProbe {
    static Stage stage; static StackPane root; static VBox frame; static AtlantaDescriptions grid;
    public static void main(String[] args)throws Exception {
        var started=new CountDownLatch(1);Platform.startup(started::countDown);
        if(!started.await(90,TimeUnit.SECONDS))throw new AssertionError("FX 初始化");
        try{
            fx(()->{
                Application.setUserAgentStylesheet(args.length>0&&args[0].equals("dark")?
                    new PrimerDark().getUserAgentStylesheet():new PrimerLight().getUserAgentStylesheet());
                frame=new VBox();root=new StackPane(frame);root.setAlignment(Pos.TOP_CENTER);
                stage=new Stage();var scene=new Scene(root,1100,950);
                scene.getStylesheets().add(AtlantaTable.class.getResource("table.css").toExternalForm());
                stage.setScene(scene);stage.show();stage.toFront();
            });
            for(var example:TableDocExamples.examples("descriptions")){
                fx(()->{width(940);var node=example.preview().get();frame.getChildren().setAll(node);pulse();grid=(AtlantaDescriptions)node.lookup(".atp-descriptions");});
                verify(example.id(),3);fx(()->width(310));verify(example.id(),1);
                fx(()->width(475));verify(example.id(),2);fx(()->width(940));verify(example.id(),3);
            }
            var note=new TextField("状态不会丢失 0123456789");
            fx(()->{
                width(900);grid=new AtlantaDescriptions();
                grid.setHeader(new Label("描述布局交互验证"),null);
                grid.setItems(List.of(new AtlantaDescriptions.Item("超长中文标签".repeat(10),"需要完整换行的业务说明".repeat(9)),
                    new AtlantaDescriptions.Item("负责人",note,2),
                    new AtlantaDescriptions.Item("跨度组合",new Label("两行"),1,2),new AtlantaDescriptions.Item("状态","处理中")));
                frame.getChildren().setAll(grid);pulse();
            });
            verify("long wide",3);
            fx(()->{
                var b=note.getBoundsInLocal();var r=new Robot();
                r.mouseMove(note.localToScreen(b.getCenterX(),b.getCenterY()));r.mouseClick(MouseButton.PRIMARY);
            });until("实际输入获得焦点",note::isFocused);
            fx(()->{note.selectRange(2,5);width(290);});
            verify("long narrow",1);until("重排后焦点与选区",()->note.isFocused()&&note.getAnchor()==2&&note.getCaretPosition()==5);
            fx(()->{
                var val=(Label)grid.getItems().getFirst().value();check(val.getHeight()>40,"长值重新换行");
                check("状态不会丢失 0123456789".equals(note.getText()),"数据被重建");
                grid.setDirection(AtlantaDescriptions.Direction.VERTICAL);grid.setSize(AtlantaDescriptions.Size.SMALL);
                check(note==grid.getItems().get(1).value(),"编辑节点不能替换");
            });verify("vertical narrow",1);
            fx(()->{width(920);grid.setDirection(AtlantaDescriptions.Direction.HORIZONTAL);grid.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);});
            verify("RTL",3);
            fx(()->{var val=grid.getItems().getFirst().value();var label=val.getParent().lookup(".atp-description-label");
                check(label.localToScene(label.getBoundsInLocal()).getMinX()>val.localToScene(val.getBoundsInLocal()).getMinX(),"RTL 标签未镜像");});
            System.out.println("DESCRIPTIONS REFLOW PASS: five real variants narrow/medium/wide, wrapping, native caret, RTL, no overlap");
        }finally{if(stage!=null)fx(stage::hide);Platform.exit();}
    }
    static void width(double w){frame.setMinWidth(w);frame.setPrefWidth(w);frame.setMaxWidth(w);pulse();}
    static void pulse(){root.applyCss();root.requestLayout();root.layout();}
    static void verify(String name,int expected)throws Exception {
        until(name+" 应为 "+expected+" 列",()->{pulse();return grid.getEffectiveColumns()==expected;});
        fx(()->{
            var outer=grid.getBoundsInLocal();var tiles=grid.lookupAll(".atp-description-cell").stream().toList();
            check(tiles.size()==grid.getItems().size(),"丢失信息");
            for(int i=0;i<tiles.size();i++){
                var a=tiles.get(i).getBoundsInParent();
                check(a.getMinX()>=outer.getMinX()-1&&a.getMaxX()<=outer.getMaxX()+1,name+" 横向越界");
                for(int j=i+1;j<tiles.size();j++){
                    var b=tiles.get(j).getBoundsInParent();
                    check(Math.min(a.getMaxX(),b.getMaxX())-Math.max(a.getMinX(),b.getMinX())<1.1||
                        Math.min(a.getMaxY(),b.getMaxY())-Math.max(a.getMinY(),b.getMinY())<1.1,name+" 单元重叠");
                }
            }
        });
    }
    static void fx(Runnable r)throws Exception{var f=new FutureTask<Void>(r,null);Platform.runLater(f);f.get(90,TimeUnit.SECONDS);}
    static void until(String why,java.util.function.BooleanSupplier predicate)throws Exception{
        for(int i=0;i<100;i++){
            var f=new FutureTask<Boolean>(predicate::getAsBoolean);
            Platform.runLater(f);if(f.get(90,TimeUnit.SECONDS))return;Thread.sleep(35);
        }throw new AssertionError(why);
    }
    static void check(boolean valid,String why){if(!valid)throw new AssertionError(why);}
}
