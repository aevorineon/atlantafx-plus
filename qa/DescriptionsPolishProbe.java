/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.AtlantaDescriptions;
import io.github.aevorineon.atlantafxpuls.controls.AtlantaTable;
import io.github.aevorineon.atlantafxpuls.samples.TableDocExamples;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.*;

public class DescriptionsPolishProbe {
    static Stage stage;
    static StackPane root;
    static AtlantaDescriptions grid;
    public static void main(String[] args)throws Exception {
        var ready=new CountDownLatch(1);
        Platform.startup(ready::countDown);
        if(!ready.await(30,TimeUnit.SECONDS))throw new AssertionError("FX startup");
        try {
            fx(()->{
                Application.setUserAgentStylesheet(args.length>0&&"dark".equals(args[0])
                    ?new PrimerDark().getUserAgentStylesheet():new PrimerLight().getUserAgentStylesheet());
                stage=new Stage();
                root=new StackPane();
                var scene=new Scene(root,800,620);
                scene.getStylesheets().add(AtlantaTable.class.getResource("table.css").toExternalForm());
                stage.setScene(scene);stage.show();
            });
            for(var item:TableDocExamples.examples("descriptions")){
                fx(()->{
                    root.getChildren().setAll(item.preview().get());pulse();
                    grid=(AtlantaDescriptions)root.lookup(".atp-descriptions");
                });
                until("visible values "+item.id(),()->grid.getItems().stream()
                    .allMatch(v->v.value() instanceof Region r&&r.getHeight()>=12));
                fx(()->{
                    var input=(TextField)grid.getItems().get(3).value();
                    check("确认信息".equals(input.getText()),"初始字段内容");
                    switch(item.id()){
                        case "basic-usage" -> {
                            check(!grid.isBordered(),"基础用法应不带边框");
                            var details=(Label)root.lookup(".atp-description-demo-detail");
                            var action=(ToggleButton)grid.getExtraNode();
                            check(!details.isVisible(),"说明应默认收起");
                            action.fire();check(details.isVisible(),"页头操作应展开真实内容");
                            action.fire();check(!details.isManaged(),"收起说明不应保留空白");
                        }
                        case "sizes" -> {
                            var field=(TextField)grid.getItems().get(3).value();
                            field.setText("更改后保留");
                            double initial=grid.prefHeight(grid.getWidth());
                            var chooser=(ComboBox<?>)root.lookup(".combo-box");
                            selectLarge(chooser);
                            pulse();
                            check(grid.getSize()==AtlantaDescriptions.Size.LARGE
                                &&grid.prefHeight(grid.getWidth())>initial+10,"原生大尺寸没有提高布局高度");
                            ((CheckBox)root.lookup(".check-box")).fire();
                            check(!grid.isBordered()&&"更改后保留".equals(field.getText()),"边框开关破坏输入");
                        }
                        case "vertical-list" -> check(grid.getDirection()==AtlantaDescriptions.Direction.VERTICAL,
                            "没有原生纵向布局");
                        case "rowspan" -> {
                            check(GridPane.getRowSpan(grid.getItems().getFirst().value().getParent())==2,
                                "没有真实跨行");
                            ((CheckBox)root.lookup(".check-box")).fire();
                            check(grid.getDirection()==AtlantaDescriptions.Direction.VERTICAL
                                &&GridPane.getRowSpan(grid.getItems().getFirst().value().getParent())==2,
                                "切换方向时失去真实跨度");
                        }
                        case "customized-style" -> check(grid.lookup(".atp-description-demo-status")!=null,
                            "自定义对齐或本地 CSS 没有挂到真实内容");
                    }
                    pulse();
                });
            }
            fx(()->stage.setWidth(480));
            until("narrow columns",()->grid.getEffectiveColumns()==2);
            if(args.length>1)fx(()->{try{capture(args[1]);}catch(Exception e){throw new RuntimeException(e);}});
            System.out.println("DESCRIPTIONS POLISH PASS: all five visual variants, live header details, size/border, vertical rowspan, styled value and narrow reflow");
        }finally{if(stage!=null)fx(stage::hide);Platform.exit();}
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    static void selectLarge(ComboBox<?> chooser){((ComboBox)chooser).setValue(AtlantaDescriptions.Size.LARGE);}
    static void pulse(){root.applyCss();root.requestLayout();root.layout();}
    static void capture(String file)throws Exception{
        var b=root.localToScreen(root.getBoundsInLocal());
        var image=new Robot().getScreenCapture(null,b.getMinX(),b.getMinY(),b.getWidth(),b.getHeight());
        var out=new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<out.getHeight();y++)for(int x=0;x<out.getWidth();x++)out.setRGB(x,y,image.getPixelReader().getArgb(x,y));
        ImageIO.write(out,"png",new File(file));
    }
    static void fx(Runnable r)throws Exception{var f=new FutureTask<Void>(r,null);Platform.runLater(f);f.get(40,TimeUnit.SECONDS);}
    static void until(String name,Callable<Boolean> p)throws Exception {
        for(int i=0;i<100;i++){var f=new FutureTask<Boolean>(p);Platform.runLater(f);if(f.get(40,TimeUnit.SECONDS))return;Thread.sleep(40);}
        throw new AssertionError(name);
    }
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
}
