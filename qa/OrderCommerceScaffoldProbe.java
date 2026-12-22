/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.Calendar;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.ThemeManager;
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.CatalogProduct;
import io.github.aevorineon.atlantafxpuls.controls.Upload;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.DialogPane;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;
import javax.imageio.ImageIO;

/** 在真实窄窗上验证共用的商务工具栏、跨页筛选和更换封面。 */
public final class OrderCommerceScaffoldProbe {
    private static Stage stage;
    private static Robot robot;
    private static OrderManagementApp app;

    public static void main(String[] args) throws Exception {
        var scratch=Files.createTempDirectory("qa-commerce-scaffold-");
        var ledger=scratch.resolve("data.dat");
        var red=scratch.resolve("first.png");
        var blue=scratch.resolve("latest.png");
        image(red, 0xffc01021);
        image(blue, 0xff1039d0);
        var seed=OrderStore.open(ledger);
        for(int i=0;i<13;i++) {
            String sku="QA-%02d".formatted(i);
            seed.createProduct(sku,"货品验收 "+sku, BigDecimal.TEN,30);
            seed.createDraft("订单客户 "+sku,"",Map.of(sku,1));
        }
        System.setProperty("puls.orders.file",ledger.toString());
        var startup=new FutureTask<>(()->{Platform.setImplicitExit(false);return null;});
        Platform.startup(startup);
        startup.get(20,TimeUnit.SECONDS);
        try {
            fx(()->{
                app=new OrderManagementApp();
                stage=new Stage();
                app.start(stage); stage.setWidth(820); stage.setHeight(575); stage.centerOnScreen();
                stage.toFront(); stage.requestFocus();robot=new Robot();
                ThemeManager.instance().setTheme(new PrimerDark());
                return null;
            });
            click("orders-nav-products");
            await(()->main("products-table")!=null,"商品页未展示");
            fx(()->{
                geometry("products");
                setText("products-search","QA-");
                var table=products();
                @SuppressWarnings("unchecked")
                var sku=(TableColumn<CatalogProduct,String>)table.getColumns().stream()
                    .filter(column->"SKU".equals(column.getText())).findFirst().orElseThrow();
                sku.setSortType(TableColumn.SortType.DESCENDING);
                table.getSortOrder().setAll(List.of(sku));
                check(firstSku().equals("QA-12"),"全量排序未在分页前进行");
                ((Button)main("products-next")).fire();
                check(firstSku().equals("QA-02"),"跨页全量排序失效");
                var stock=(ComboBox<?>)main("products-stock-filter");
                stock.getSelectionModel().select(2); // 无可售
                check(table.getItems().isEmpty() && !main("products-pagination").isVisible(),"筛选无记录仍显示翻页按钮");
                ((Button)main("products-reset-filters")).fire();
                check(((TextField)main("products-search")).getText().isEmpty() && stock.getSelectionModel().getSelectedIndex()==0 &&
                    table.getItems().size()==10 && table.getSortOrder().contains(sku) &&
                    sku.getSortType()==TableColumn.SortType.DESCENDING &&
                    table.getComparator().compare(table.getItems().get(0),table.getItems().get(1))<=0,
                    "重置筛选未恢复第一页或丢失排序");
                return null;
            });
            click("products-new");
            await(()->find("product-cover-upload")!=null,"商品表单未显示");
            fx(()->{
                setText("product-sku","ZZ-QA-LATEST");
                setText("product-name","快速替换封面测试");
                setText("product-price-editor","12.50");
                setText("product-stock-editor","5");
                setText("product-reorder-editor","2");
                var upload=(Upload)find("product-cover-upload");
                check(upload.addFiles(List.of(red))==1,"首张封面未入队");
                check(upload.abort()==1,"读取任务没有公开的取消能力");
                check(upload.addFiles(List.of(blue))==1,"停止旧任务后无法选择新封面");
                return null;
            });
            await(()->{
                var upload=(Upload)find("product-cover-upload");
                return upload!=null && upload.getEntries().size()==1 &&
                    upload.getEntries().getFirst().getPath().equals(blue) &&
                    upload.getEntries().getFirst().getStatus()==Upload.Status.COMPLETE;
            },"最新图片未完成本地处理");
            fx(()->{((Button)find("commerce-save")).fire();return null;});
            await(()->find("product-cover-upload")==null,"保存商品弹窗未关闭");
            check("ZZ-QA-LATEST".equals(fx(OrderCommerceScaffoldProbe::firstSku)),"保存后未定位到可见的新商品");
            var cover=OrderStore.open(ledger).catalogProducts().stream().filter(it->it.product().sku().equals("ZZ-QA-LATEST"))
                .findFirst().orElseThrow().details().cover();
            try(var bytes=new ByteArrayInputStream(cover)){
                var saved=ImageIO.read(bytes);
                check(saved!=null && (saved.getRGB(saved.getWidth()/2,saved.getHeight()/2)&0xff)>150,
                    "旧封面覆盖了最新选择");
            }

            click("orders-nav-orders");
            await(()->main("orders-table")!=null,"订单页未展示");
            fx(()->{
                geometry("orders");
                var table=(TableView<?>)main("orders-table");
                check(table.getItems().size()==10,"订单未分页");
                setText("orders-search","QA-");
                var statuses=(ChoiceBox<?>)main("orders-status-filter");
                statuses.getSelectionModel().select(1);
                var date=(MenuButton)main("orders-date-filter");
                var menu=(CustomMenuItem)date.getItems().getFirst();
                var menuContent=menu.getContent();
                var calendar=(Calendar)menuContent.lookup("#orders-created-calendar");
                calendar.setValue(LocalDate.now().minusYears(2));
                ((Button)menuContent.lookup("#orders-date-apply")).fire();
                check(table.getItems().isEmpty() && !main("orders-next").getParent().isVisible(),"零匹配仍显示翻页");
                ((Button)main("orders-reset-filters")).fire();
                check(statuses.getSelectionModel().getSelectedIndex()==0 && calendar.getValue()==null &&
                    "创建日期".equals(date.getText()) && table.getItems().size()==10,"订单重置没有同时清空日期与状态");
                return null;
            });
            click("orders-new");
            await(()->find("order-edit-form")!=null,"订单表单未显示");
            fx(()->{
                var form=find("order-edit-form");
                var pane=(DialogPane)form.getScene().getRoot();
                check(pane.lookupAll(".commerce-dialog-body").size()==1 &&
                    pane.lookupAll(".order-dialog-scroll").size()==1,"订单表单出现多层弹窗正文或滚动框");
                var footer=pane.lookup(".button-bar");
                check(footer!=null && footer.getBoundsInParent().getMaxY() <= pane.getHeight()+1.0,"操作栏超出窄窗");
                ((Button)find("commerce-save")).fire();
                check(find("commerce-form-error").isVisible() && pane.getScene().getWindow().isShowing(),
                    "空表单未出现可见校验，或错误关闭了弹窗");
                ((Button)find("commerce-dialog-close")).fire();
                return null;
            });
        } finally {
            fx(()->{for(var window:List.copyOf(Window.getWindows()))window.hide();app.stop();return null;});
            Platform.exit();
            try(var paths=Files.walk(scratch)){
                for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);
            }
        }
        System.out.println("ORDER COMMERCE SCAFFOLD PASS: dark 820x575 page gutters/frames, global sort/paging, combined reset, newest cover persisted, one scroll body and visible validation");
    }

    private static void image(Path path,int rgb) throws Exception {
        var data=new BufferedImage(96,65,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<data.getHeight();y++)for(int x=0;x<data.getWidth();x++)data.setRGB(x,y,rgb);
        check(ImageIO.write(data,"png",path.toFile()),"未生成合成测试图片");
    }
    private static void geometry(String id) {
        var page=(Region)main(id+"-page");
        var table=(Region)main(id+"-table");
        var bounds=table.getBoundsInParent();
        check(page.getInsets().getLeft()>=18 && bounds.getMinX()>=17 &&
            page.getWidth()-bounds.getMaxX()>=17, "页面边界缺少留白 "+id);
        check(table.getStyleClass().contains("admin-table-boundary") && table.getBorder()!=null &&
            !table.getBorder().getStrokes().isEmpty(), "表格边框未生效 "+id);
        check(main(id+"-filters").getBoundsInParent().getMaxY()<=main(id+"-actions").getBoundsInParent().getMinY(),
            "筛选与动作工具栏相互重叠 "+id);
    }
    @SuppressWarnings("unchecked")
    private static TableView<CatalogProduct> products(){return (TableView<CatalogProduct>)main("products-table");}
    private static String firstSku(){return products().getItems().getFirst().product().sku();}
    private static void setText(String id,String value){((TextField)find(id)).setText(value);}
    private static Node main(String id){
        var root=stage.getScene().getRoot();root.applyCss();root.layout();return root.lookup("#"+id);
    }
    private static Node find(String id){
        for(var window:List.copyOf(Window.getWindows()).reversed()){
            if(window.isShowing() && window.getScene()!=null){
                var root=window.getScene().getRoot();root.applyCss();root.layout();
                var node=root.lookup("#"+id);if(node!=null)return node;
            }
        }
        return null;
    }
    private static void click(String id) throws Exception {
        fx(()->{
            var node=find(id);check(node!=null,"缺少 "+id);
            var bounds=node.localToScreen(node.getBoundsInLocal());check(bounds!=null,"不可点击 "+id);
            robot.mouseMove(bounds.getCenterX(),bounds.getCenterY());robot.mouseClick(MouseButton.PRIMARY);return null;
        });
    }
    private static <T>T fx(Callable<T> operation) throws Exception {
        var task=new FutureTask<>(operation);Platform.runLater(task);return task.get(30,TimeUnit.SECONDS);
    }
    private static void await(Callable<Boolean> condition,String message) throws Exception {
        for(int i=0;i<124;i++){if(fx(condition))return;Thread.sleep(50);}
        throw new AssertionError(message);
    }
    private static void check(boolean truth,String message){if(!truth)throw new AssertionError(message);}
}
