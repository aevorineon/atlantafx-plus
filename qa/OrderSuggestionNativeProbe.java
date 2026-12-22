/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.orders.OrderWorkspace;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Product;
import io.github.aevorineon.atlantafxplus.controls.Autocomplete;
import io.github.aevorineon.atlantafxplus.controls.MentionArea;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.input.KeyCode;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.nio.file.Files;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** 在真实窗口中按 Enter 选择历史客户和真实 SKU，再打开文件核对持久化。 */
public final class OrderSuggestionNativeProbe extends Application {
    private static final String EXISTING="Historic Retail East";
    private static final String SKU="CABLE-003";
    private final AtomicReference<Throwable> failed=new AtomicReference<>();
    private boolean passed;

    @Override public void start(Stage stage) throws Exception {
        boolean dark=getParameters().getRaw().contains("dark");
        setUserAgentStylesheet((dark?new PrimerDark():new PrimerLight()).getUserAgentStylesheet());
        var file=Files.createTempDirectory("order-suggestions").resolve("orders.dat");
        var store=OrderStore.open(file);
        store.createDraft(EXISTING,"以前的订单",Map.of(SKU,1));
        var page=new OrderWorkspace(store, new atlantafx.orders.scaffold.access.AccessSession(atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile.DEMO_ADMIN.principal())).ordersView();
        stage.setScene(new Scene(page,900,700));
        stage.show();
        stage.requestFocus();
        later(150,()->Platform.runLater(()->{
            later(260,()->startChoices(stage));
            button(page,"orders-new").fire();
            try {
                if(failed.get()!=null) throw new AssertionError("在真实订单表单中选择候选失败",failed.get());
                var reopened=OrderStore.open(file);
                need(reopened.orders().size()==2,"必须成功写入新草稿");
                need(reopened.orders().stream().anyMatch(o->o.customer().equals(EXISTING)
                    && o.note().equals("换线参考 #"+SKU)), "客户和订单 SKU 备注原样持久化");
                passed=true;
                System.out.println("ORDER SUGGESTIONS PASS: "+(dark?"dark":"light")+
                    " historical customer and SKU suggestions, real Enter, persisted note");
            } catch(Throwable error) { error.printStackTrace(); }
            finally { stage.close(); }
        }));
    }

    private void startChoices(Stage owner) {
        var dialog=Window.getWindows().stream().filter(w->w instanceof Stage stage
            && stage.getOwner()==owner && w.isShowing()).map(w->(Stage)w).findFirst().orElseThrow();
        var pane=dialog.getScene().getRoot();
        checked(dialog,()->{
            var customer=lookup(pane,"order-customer-autocomplete",Autocomplete.class);
            customer.getEditor().requestFocus();
            customer.setText("Historic");
            customer.getEditor().positionCaret(customer.getText().length());
            later(350,()->checked(dialog,()->{
                need(customer.isSuggestionsShowing(),"历史客户候选未打开");
                var robot=new Robot();
                robot.keyType(KeyCode.DOWN);
                later(80,()->checked(dialog,()->robot.keyType(KeyCode.ENTER)));
                later(240,()->checked(dialog,()->{
                    need(customer.getText().equals(EXISTING),"Down/Enter 没有选中历史客户");
                    var note=lookup(pane,"order-note-mentions",MentionArea.class);
                    note.getEditor().requestFocus();
                    note.getEditor().setText("换线参考 #CABLE");
                    note.getEditor().positionCaret(note.getEditor().getLength());
                    later(350,()->checked(dialog,()->{
                        need(note.isSuggestionsShowing(),"订单备注 SKU 候选未打开");
                        new Robot().keyType(KeyCode.ENTER);
                        later(140,()->checked(dialog,()->{
                            need(note.getEditor().getText().equals("换线参考 #"+SKU+" "),
                                "Enter 没有在订单备注插入 SKU");
                            choose(pane);
                            button(pane,"order-add-line").fire();
                            button(pane,"commerce-save").fire();
                            need(!dialog.isShowing(),"保存后表单未关闭");
                        }));
                    }));
                }));
            }));
        });
    }

    private void checked(Stage dialog,Runnable callback) {
        try {callback.run();}
        catch(Throwable problem) {failed.set(problem);dialog.hide();}
    }

    @SuppressWarnings("unchecked")
    private static void choose(Parent pane) {
        var picker=(ComboBox<Product>)lookup(pane,"order-product-picker",ComboBox.class);
        picker.setValue(picker.getItems().stream().filter(p->p.sku().equals(SKU)).findFirst().orElseThrow());
    }

    private static void later(int ms,Runnable work) {
        var pause=new PauseTransition(Duration.millis(ms));
        pause.setOnFinished(_->work.run());pause.play();
    }

    private static Button button(Parent root,String id) { return lookup(root,id,Button.class); }

    private static <T> T lookup(Parent root,String id,Class<T> type) {
        return type.cast(java.util.Objects.requireNonNull(root.lookup("#"+id),id));
    }

    private static void need(boolean condition,String error) { if(!condition) throw new AssertionError(error); }
    @Override public void stop() { if(!passed) System.exit(1); }
    public static void main(String... args) { launch(args); }
}
