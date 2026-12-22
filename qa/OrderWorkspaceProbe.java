/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.Calendar;
import atlantafx.base.controls.SelectableTextFlow;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.AtlantaDescriptions;
import io.github.aevorineon.atlantafxpuls.controls.PulsForm;
import io.github.aevorineon.atlantafxpuls.controls.Steps;
import io.github.aevorineon.atlantafxpuls.controls.Timeline;
import io.github.aevorineon.atlantafxpuls.controls.Transfer;
import atlantafx.orders.OrderWorkspace;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Product;
import atlantafx.orders.domain.OrderStore.Status;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** 触发真实界面按钮和原生子对话框；模型断言只读，实际业务写入全部经过可见 UI。 */
public final class OrderWorkspaceProbe {
    public static void main(String[] args) throws Exception {
        var directory=Files.createTempDirectory("puls-order-workspace-probe");
        var file=directory.resolve("orders.db");
        var store=OrderStore.open(file);
        var start=new FutureTask<>(()->null);
        Platform.startup(start);
        start.get(20,TimeUnit.SECONDS);
        try {
            fx(()->{run(store);return null;});
            var reloaded=OrderStore.open(file);
            check(reloaded.orders().size()==1 && reloaded.orders().getFirst().status()==Status.COMPLETED,"文件重新打开保留订单状态");
            check(reloaded.products().stream().noneMatch(p->p.sku().equals("QA-REMOVE")),"文件保留已删除记录");
            check(product(reloaded,"QA-STOCK").stock()==2 && product(reloaded,"QA-STOCK").reserved()==0,"文件保留发货后的库存");
            check(reloaded.orders().getFirst().note().equals("客服记录 #QA-STOCK"),"文件保留实际 SKU 备注");
        } finally { Platform.exit(); }
        System.out.println("ORDER WORKSPACE PASS: product CRUD, validation, filter, order draft, price preview parity after catalog reprice, confirm/ship/complete, stock, real Transfer draft SKU choices, form errors, detail rows, date filtering and reopen");
    }

    private static void run(OrderStore store) {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var stage=new Stage();
        var app=new OrderWorkspace(store, new atlantafx.orders.scaffold.access.AccessSession(atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile.DEMO_ADMIN.principal()));
        var changes=new java.util.concurrent.atomic.AtomicInteger();
        app.setOnChanged(changes::incrementAndGet);
        var products=app.productsView();
        var orders=app.ordersView();
        stage.setScene(new Scene(products,900,640));
        stage.show();
        try {
            modal(stage,()->button(products,"products-new").fire(),pane->{
                text(pane,"product-sku","QA-STOCK");
                text(pane,"product-name","验收笔记本");
                text(pane,"product-price","2.345");
                text(pane,"product-stock","5");
                button(pane,"commerce-save").fire();
                check(find(pane,"commerce-form-error",Label.class).isVisible(),"invalid money stays in form");
                text(pane,"product-price","12.50");
                button(pane,"commerce-save").fire();
            });
            check(product(store,"QA-STOCK").price().compareTo(new BigDecimal("12.50"))==0,"保存商品");
            text(products,"products-search","QA-STOCK");
            var goods=find(products,"products-table",TableView.class);
            check(goods.getItems().size()==1,"商品搜索过滤");
            goods.getSelectionModel().select(0);
            modal(stage,()->button(products,"products-edit").fire(),pane->{
                text(pane,"product-name","验收记事本");
                button(pane,"commerce-save").fire();
            });
            check(product(store,"QA-STOCK").name().equals("验收记事本"),"编辑商品");
            text(products,"products-search","");
            modal(stage,()->button(products,"products-new").fire(),pane->{
                text(pane,"product-sku","QA-REMOVE");
                text(pane,"product-name","待删商品");
                text(pane,"product-price","1");
                text(pane,"product-stock","0");
                button(pane,"commerce-save").fire();
            });
            modal(stage,()->button(products,"products-delete").fire(),pane->button(pane,"commerce-save").fire());
            check(store.products().stream().noneMatch(p->p.sku().equals("QA-REMOVE")),"确认后删除");

            stage.getScene().setRoot(orders);
            modal(stage,()->button(orders,"orders-new").fire(),pane->{
                button(pane,"commerce-save").fire();
                check(find(pane,"order-edit-form",PulsForm.class).getErrors().containsKey("customer"),
                    "空客户必须触发真实 PulsForm 字段级错误");
                check(store.orders().isEmpty(),"不合法时不得写入草稿");
                text(pane,"order-customer","验收客户");
                find(pane,"order-note",TextArea.class).setText("客服记录 #QA-STOCK");
                var editor=(Stage)pane.getScene().getWindow();
                modal(editor,()->button(pane,"order-bulk-lines").fire(),chooser->{
                    var transfer=transfer(chooser);
                    transfer.setAvailableCheckedKeys(List.of("QA-STOCK"));
                    button(chooser,"puls-transfer-to-chosen").fire();
                    check(transfer.getChosenKeys().equals(List.of("QA-STOCK")),"穿梭选择真实商品");
                    button(chooser,"commerce-save").fire();
                });
                var total=find(pane,"order-edit-total",Label.class);
                check(total.getText().contains("12.50"),"批量选品应将商品加入草稿且默认一件");
                chooseProduct(pane,"QA-STOCK");
                text(pane,"order-quantity","1.5");
                button(pane,"order-add-line").fire();
                check(total.getText().contains("12.50"),"分数数量不能被静默舍入后加入");
                text(pane,"order-quantity","2");
                button(pane,"order-add-line").fire();
                button(pane,"commerce-save").fire();
            });
            check(store.orders().size()==1 && store.orders().getFirst().status()==Status.DRAFT,"创建草稿");
            check(product(store,"QA-STOCK").available()==5,"草稿不影响库存");
            text(orders,"orders-search","验收客户");
            var table=find(orders,"orders-table",TableView.class);
            check(table.getItems().size()==1,"订单搜索按客户");
            expandOrder(orders);
            var date=store.orders().getFirst().createdAt().atZone(ZoneId.systemDefault()).toLocalDate();
            filterDate(orders,date.plusDays(1));
            check(table.getItems().isEmpty(),"不同日期排除订单");
            filterDate(orders,date);
            check(table.getItems().size()==1,"当地日期命中之前保存的订单");
            filterDate(orders,null);
            // 目录改价后，草稿编辑器和最终账面仍使用原行价格。
            stage.getScene().setRoot(products);
            text(products,"products-search","QA-STOCK");
            goods.getSelectionModel().select(0);
            modal(stage,()->button(products,"products-edit").fire(),pane->{
                text(pane,"product-name","目录新名称");
                text(pane,"product-price","99.00");
                button(pane,"commerce-save").fire();
            });
            check(product(store,"QA-STOCK").price().equals(new BigDecimal("99.00")),"目录改价生效");
            stage.getScene().setRoot(orders);
            table.getSelectionModel().select(0);
            modal(stage,()->button(orders,"orders-edit").fire(),pane->{
                var total=find(pane,"order-edit-total",Label.class);
                check(total.getText().contains("25.00"),"草稿已存商品预览旧价： "+total.getText());
                chooseProduct(pane,"QA-STOCK");
                text(pane,"order-quantity","3");
                button(pane,"order-add-line").fire();
                check(total.getText().contains("37.50"),"改数量沿用旧价："+total.getText());
                button(pane,"commerce-save").fire();
            });
            check(store.orders().getFirst().total().equals(new BigDecimal("37.50")),"保存金额与预览一致");
            check(store.orders().getFirst().lines().getFirst().name().equals("验收记事本"),"保留历史商品名");
            change(stage,orders,"confirmed");
            check(product(store,"QA-STOCK").available()==2 && product(store,"QA-STOCK").stock()==5,"确认预留库存");
            change(stage,orders,"shipped");
            check(product(store,"QA-STOCK").stock()==2 && product(store,"QA-STOCK").reserved()==0,"发货扣减库存");
            change(stage,orders,"completed");
            check(find(orders,"orders-transition",MenuButton.class).isDisabled(),"终态禁止改变");
            check(button(orders,"orders-edit").isDisabled(),"终态禁止编辑草稿");
            check(changes.get()==5,"仅创建、编辑、确认、发货、完成成功后通知宿主");
            modal(stage,()->button(orders,"orders-detail").fire(),pane->{
                var model=store.orders().getFirst();
                var summary=find(pane,"order-record-summary",AtlantaDescriptions.class);
                check(summary.getItems().stream().anyMatch(item->item.label().equals("客户")),"描述组件读取真实字段");
                var copy=find(pane,"order-copy-reference",SelectableTextFlow.class);
                copy.selectAll();
                check(copy.getSelectedRangeAsString().equals(model.id()),"订单号可以完整选择");
                check(find(pane,"order-fulfillment-steps",Steps.class).isComplete(),"完成后真实步骤条终态");
                var timeline=find(pane,"order-record-timeline",Timeline.class);
                check(timeline.getEntries().size()==2,"记录仅显示已知时间，不虚构中间步骤");
                check(find(pane,"order-record-lines",TableView.class).getItems().equals(model.lines()),"详情表格读取成交快照");
                button(pane,"commerce-dialog-close").fire();
            });
        } finally { stage.hide(); }
    }

    private static void expandOrder(Parent root) {
        root.applyCss();
        root.layout();
        var table=find(root,"orders-table",TableView.class);
        var button=table.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(node->"展开详情".equals(node.getAccessibleText()) && !node.isDisabled()).findFirst().orElseThrow();
        button.fire();
        root.layout();
        check(table.lookupAll(".order-line-preview").stream().filter(Label.class::isInstance).map(Label.class::cast)
            .anyMatch(node->node.getText().equals("验收记事本 × 2")),"展开行从真实订单读取成交名称及数量");
        button.fire();
        root.layout();
    }

    private static void filterDate(Parent root,LocalDate value) {
        var menu=find(root,"orders-date-filter",MenuButton.class);
        menu.show();
        check(menu.isShowing(),"创建日期菜单未打开");
        var item=(javafx.scene.control.CustomMenuItem)menu.getItems().getFirst();
        var content=(Parent)item.getContent();
        find(content,"orders-created-calendar",Calendar.class).setValue(value);
        button(content,value==null?"orders-date-clear":"orders-date-apply").fire();
    }

    @SuppressWarnings("unchecked")
    private static Transfer<Product> transfer(Parent root) {
        return (Transfer<Product>) find(root,"order-bulk-transfer",Transfer.class);
    }

    @SuppressWarnings("unchecked")
    private static void chooseProduct(Parent pane,String sku) {
        var picker=(ComboBox<Product>)find(pane,"order-product-picker",ComboBox.class);
        picker.getSelectionModel().select(picker.getItems().stream().filter(p->p.sku().equals(sku)).findFirst().orElseThrow());
    }

    private static void change(Stage stage,Parent root,String id) {
        var menu=find(root,"orders-transition",MenuButton.class);
        var item=menu.getItems().stream().filter(i->("orders-to-"+id).equals(i.getId())).findFirst().orElseThrow();
        modal(stage,item::fire,pane->button(pane,"commerce-save").fire());
    }

    private static Product product(OrderStore store,String sku) {
        return store.products().stream().filter(item->item.sku().equals(sku)).findFirst().orElseThrow();
    }

    private static void modal(Stage owner,Runnable open,java.util.function.Consumer<Parent> interact) {
        var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();
        Platform.runLater(()->{
            var windows=Window.getWindows().stream().filter(w->w instanceof Stage target &&
                target.getOwner()==owner && w.isShowing()).toList();
            try {
                check(windows.size()==1,"原生弹窗没有显示");
                check(windows.getFirst() instanceof javafx.stage.Stage s
                        && s.getStyle() == javafx.stage.StageStyle.UNDECORATED, "业务弹窗不显示系统标题栏");
                check(windows.getFirst().getScene().getRoot().lookup("#commerce-dialog-close") instanceof Button,
                    "业务弹窗提供共享关闭图标");
                interact.accept(windows.getFirst().getScene().getRoot());
                check(!windows.getFirst().isShowing(),"提交后仍有错误或窗口未关闭");
            } catch(Throwable error){
                failure.set(error);
                windows.forEach(Window::hide);
            }
        });
        open.run();
        if(failure.get()!=null) throw new AssertionError("Dialog interaction failed",failure.get());
    }

    private static <T> T find(Parent root,String id,Class<T> type) {
        return type.cast(java.util.Objects.requireNonNull(root.lookup("#"+id),id));
    }
    private static Button button(Parent root,String id) {return find(root,id,Button.class);}
    private static void text(Parent root,String id,String value) {find(root,id,TextField.class).setText(value);}
    private static void check(boolean ok,String reason) {if(!ok) throw new AssertionError(reason);}
    private static <T> T fx(Callable<T> work) throws Exception {
        var task=new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(25,TimeUnit.SECONDS);
    }
}
