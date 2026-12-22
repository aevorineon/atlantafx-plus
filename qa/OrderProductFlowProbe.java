/* SPDX-License-Identifier: MIT */
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.CatalogProduct;
import io.github.aevorineon.atlantafxpuls.controls.Cascader;
import io.github.aevorineon.atlantafxpuls.controls.PulsForm;
import io.github.aevorineon.atlantafxpuls.controls.PulsInputTag;
import io.github.aevorineon.atlantafxpuls.controls.Upload;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

/** 在真实原生窗口验证商品工作台和持久化；文件选择通过公开队列 API 注入本地图片。 */
public final class OrderProductFlowProbe {
    private static Stage window;
    private static Robot robot;
    public static void main(String[] args) throws Exception {
        Path directory=Files.createTempDirectory("puls-products-native-");
        Path workspace=directory.resolve("work.dat"), cover=directory.resolve("test.png");
        var example=new BufferedImage(352,325,BufferedImage.TYPE_INT_ARGB);
        example.setRGB(15,15,0xff006abd);
        ImageIO.write(example,"PNG",cover.toFile());
        System.setProperty("puls.orders.file",workspace.toString());
        var start=new FutureTask<>(()->{Platform.setImplicitExit(false);return null;});
        Platform.startup(start);
        start.get(20,TimeUnit.SECONDS);
        try {
            fx(()->{window=new Stage();new OrderManagementApp().start(window);window.toFront();robot=new Robot();return null;});
            click("orders-nav-products");
            await(()->lookup("products-table")!=null,"实际商品页未打开");
            click("products-new");
            await(()->lookup("product-sku")!=null,"新建商品窗口未打开");
            fx(()->{
                button("commerce-save").fire();
                check(((PulsForm)lookup("products-form")).getErrors().containsKey("sku"),"空 SKU 未被拒绝");
                text("product-sku","NATIVE-QA");text("product-name","验收测试商品");
                text("product-price-editor","12.50");text("product-stock-editor","5");text("product-reorder-editor","6");
                @SuppressWarnings("unchecked") var category=(Cascader<String>)lookup("product-category");
                check(category.selectValues(List.of("tech","tech/cables")),"类目选择失败");
                check(((PulsInputTag)lookup("product-tags")).addTag("唯一路由验收"),"标签保存失败");
                check(((Upload)lookup("product-cover-upload")).addFiles(List.of(cover))==1,"图片未入队");
                return null;
            });
            await(()->((Upload)lookup("product-cover-upload")).getEntries().getFirst().getStatus()==Upload.Status.COMPLETE,"本地处理未完成");
            fx(()->{
                button("products-preview-cover").fire();
                check(lookup("ap-image-close")!=null,"没有真实预览层");
                button("ap-image-close").fire();
                button("products-crop-cover").fire();
                check(lookup("product-image-crop")!=null,"裁切窗口未打开");
                button("commerce-dialog-close").fire();
                button("products-crop-cover").fire();
                button("products-apply-crop").fire();
                button("commerce-save").fire();
                return null;
            });
            await(()->lookup("products-notice")!=null && lookup("products-notice").isVisible(),"保存没有成功反馈");
            var saved=OrderStore.open(workspace).catalogProducts().stream().filter(p->p.product().sku().equals("NATIVE-QA")).findFirst().orElseThrow();
            check(saved.details().hasCover()&&saved.details().tags().equals(List.of("唯一路由验收"))&&saved.needsReorder()&&saved.product().stock()==5,"重开数据不一致");
            var savedCover=ImageIO.read(new java.io.ByteArrayInputStream(saved.details().cover()));
            check(savedCover.getWidth()==325 && savedCover.getHeight()==325,"裁切结果未保存");
            fx(()->{
                text("products-search","唯一路由验收");
                @SuppressWarnings("unchecked") var table=(TableView<CatalogProduct>)lookup("products-table");
                check(table.getItems().size()==1,"实际标签过滤错误");
                table.getSelectionModel().selectFirst();
                button("products-details").fire();
                check(lookup("products-view-cover")!=null,"描述面板没有预览");
                button("products-view-cover").fire();
                check(lookup("ap-image-close")!=null,"已保存封面无法预览");
                button("ap-image-close").fire();
                button("commerce-dialog-close").fire();
                return null;
            });
            System.out.println("ORDER PRODUCT FLOW PASS: shop route, real product form and validation, category+tag, bounded asynchronous image import, cancel/commit crop, preview before and after persistence, low stock and visible filter");
        } finally {
            fx(()->{for(var w:List.copyOf(Window.getWindows()))w.hide();return null;});
            Platform.exit();
            try(var files=Files.list(directory)) {for(var item:files.toList()) Files.deleteIfExists(item);}
            Files.deleteIfExists(directory);
        }
    }
    private static void text(String key,String value){((TextField)lookup(key)).setText(value);}
    private static Button button(String key){return (Button)lookup(key);}
    private static Node lookup(String key){
        var windows=List.copyOf(Window.getWindows());
        for(int i=windows.size()-1;i>=0;i--){
            var stage=windows.get(i);
            if(stage.isShowing()&&stage.getScene()!=null){
                var root=stage.getScene().getRoot();root.applyCss();root.layout();
                var item=root.lookup("#"+key);
                if(item!=null) return item;
            }
        }
        return null;
    }
    private static void click(String key) throws Exception {
        fx(()->{
            var target=lookup(key);
            check(target!=null,"没有按钮 "+key);
            var bounds=target.localToScreen(target.getBoundsInLocal());
            robot.mouseMove(bounds.getCenterX(),bounds.getCenterY());
            robot.mouseClick(MouseButton.PRIMARY);
            return null;
        });
    }
    private static void await(Callable<Boolean> predicate,String error) throws Exception {
        for(int i=0;i<100;i++){
            if(fx(predicate)) return;
            Thread.sleep(55);
        }
        throw new AssertionError(error);
    }
    private static <T> T fx(Callable<T> task) throws Exception {
        var call=new FutureTask<>(task);Platform.runLater(call);return call.get(20,TimeUnit.SECONDS);
    }
    private static void check(boolean value,String error){if(!value)throw new AssertionError(error);}
}
