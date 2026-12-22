/* SPDX-License-Identifier: MIT */
import atlantafx.sampler.Resources;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.layout.ApplicationWindow;
import atlantafx.sampler.page.plus.PlusPages;
import atlantafx.sampler.theme.ThemeManager;
import io.github.aevorineon.atlantafxplus.controls.Transfer;
import java.nio.file.Path;
import java.util.Properties;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.Duration;

public class TransferGalleryVisibilityProbe extends Application {
    private Stage stage;
    private ApplicationWindow root;
    private Scene scene;
    private boolean pass;
    private int step, retries;
    @Override public void start(Stage window) throws Exception {
        var settings = new Properties();
        try(var stream=Resources.getResourceAsStream("application.properties")) { settings.load(stream); }
        settings.forEach((key,value)->System.setProperty(key.toString(),value.toString()));
        stage=window;
        root=new ApplicationWindow();
        scene=new Scene(root,1280,768);
        var manager=ThemeManager.getInstance();
        manager.setScene(scene);manager.setTheme(manager.getRepository().getAll().stream()
            .filter(theme->theme.getName().equals("Primer Light")).findFirst().orElseGet(manager::getDefaultTheme));
        scene.getStylesheets().add(Resources.resolve("assets/styles/index.css"));
        stage.setScene(scene);stage.show();
        later(()->{
            DefaultEventBus.getInstance().publish(new NavEvent(PlusPages.TransferPage.class));
            later(this::verify,600);
        },450);
    }
    private void verify(){
        root.applyCss();root.layout();
        var sample=root.lookup("#plus-example-basic");
        if(sample==null||sample.lookup(".plus-transfer")==null) {
            if(++retries>9)throw new AssertionError("默认预览未挂载");
            later(this::verify,320);return;
        }
        var transfer=(Transfer<?>)sample.lookup(".plus-transfer");
        var left=(ListView<?>)transfer.lookup(".plus-transfer-available");
        var right=(ListView<?>)transfer.lookup(".plus-transfer-chosen");
        var available=visibleLabels(left);
        var chosen=visibleLabels(right);
        System.out.println("Transfer " + Math.round(scene.getWidth()) + "px " + left.getWidth()+"x"+left.getHeight()+"/"+right.getWidth()+"x"+right.getHeight()
            +" models="+left.getItems().size()+"/"+right.getItems().size()+" cells="+available+" / "+chosen);
        String screenshots=System.getProperty("plus.transfer.screens","");
        if(!screenshots.isBlank())try {
            javax.imageio.ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(scene.snapshot(null),null),"png",Path.of(screenshots,"transfer-"+step+".png").toFile());
        }catch(Exception error){throw new IllegalStateException(error);}
        if(!available.contains("安娜")||!chosen.contains("陈一"))
            throw new AssertionError("有数据但默认预览不显示实际项目：" + available+" / "+chosen);
        if(Boolean.getBoolean("plus.transfer.polished")){
            if(transfer.lookupAll(".plus-transfer-header").size()!=2||transfer.lookupAll(".plus-transfer-arrow").size()!=2)
                throw new AssertionError("默认采样器未加载真实标题、计数及方向图形");
            long loaded=scene.getStylesheets().stream().filter(url->url.endsWith("/transfer.css")).count();
            if(loaded!=1)throw new AssertionError("采样器未恰好应用一份穿梭框独立样式："+loaded);
        }
        if(step++==0){stage.setWidth(810);later(this::verify,650);return;}
        if(step==2){
            var manager=ThemeManager.getInstance();
            manager.setTheme(manager.getRepository().getAll().stream()
                .filter(theme->theme.getName().equals("Primer Dark")).findFirst().orElseThrow());
            later(this::verify,1200);return;
        }
        if(step==3){stage.setWidth(1280);later(this::verify,650);return;}
        if(step==4){
            var manager=ThemeManager.getInstance();
            manager.setTheme(manager.getRepository().getAll().stream()
                .filter(theme->theme.getName().equals("Primer Light")).findFirst().orElseThrow());
            later(this::verify,1000);return;
        }
        pass=true;System.out.println("TRANSFER GALLERY VISIBILITY PASS real ApplicationWindow light/dark; wide/narrow labels and screenshots");
        Platform.exit();
    }
    private java.util.List<String> visibleLabels(ListView<?> list){
        var labels=new java.util.ArrayList<String>();
        var area=list.lookup(".clipped-container");
        if(area==null) return labels;
        var viewport=area.localToScene(area.getBoundsInLocal());
        var page=root.lookup("#plus-viewport-transfer");
        var docView=page.lookup(".viewport");
        if(docView==null)return labels;
        var document=docView.localToScene(docView.getBoundsInLocal());
        for(var node:list.lookupAll(".list-cell"))if(node instanceof ListCell<?> cell&&!cell.isEmpty()&&cell.isVisible()){
            Node text=cell.getGraphic()==null?cell.lookup(".text"):cell.getGraphic().lookup(".text");
            if(text==null)continue;
            var position=text.localToScene(text.getBoundsInLocal());
            if(position.getWidth()>2&&position.getHeight()>2&&position.intersects(viewport)&&position.intersects(document))
                labels.add(text instanceof javafx.scene.text.Text rendered?rendered.getText():cell.getText());
        }
        return labels;
    }
    private void later(Runnable task,int ms){
        var timer=new PauseTransition(Duration.millis(ms));timer.setOnFinished(e->{
            try{task.run();}catch(Throwable error){error.printStackTrace();Platform.exit();}
        });timer.play();
    }
    @Override public void stop(){if(!pass)System.exit(1);}
    public static void main(String[] args){launch(args);}
}
