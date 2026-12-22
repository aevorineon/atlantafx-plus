/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxplus.controls.Transfer;
import java.util.List;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/** 验证筛选不会静默丢失已经勾选的项，禁用项也不会绕过规则。 */
public class TransferFilterProbe extends Application {
    private boolean passed;
    @Override public void start(Stage stage) {
        var control=new Transfer<String>();
        control.getItems().setAll("番茄","荔枝","黄梨","锁定");
        control.setFilterable(true);control.setDisabledItems("锁定"::equals);control.setChosenItems(List.of("锁定"));
        stage.setScene(new Scene(new StackPane(control),690,310));stage.show();
        Platform.runLater(()->{try{
            var root=stage.getScene().getRoot();root.applyCss();root.layout();
            var left=(TextField)control.getChildren().getFirst().lookup(".text-field");
            control.getAvailableSelectionModel().selectIndices(0,1);
            var before=List.copyOf(control.getAvailableSelectionModel().getSelectedItems());
            left.setText("荔枝");left.clear();
            var after=List.copyOf(control.getAvailableSelectionModel().getSelectedItems());
            need(before.equals(List.of("番茄","荔枝")),"初始多选");
            if(Boolean.getBoolean("plus.transfer.baseline")) {
                need(!after.equals(before),"旧版问题没有复现");
                System.out.println("TRANSFER REPRO prior: "+before+" -> "+after);
            } else {
                need(after.equals(before),"筛选后恢复多选");
                left.setText("荔枝");
                var buttons=control.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
                buttons.stream().filter(b->"›".equals(b.getText())).findFirst().orElseThrow().fire();
                need(control.getChosenItems().equals(List.of("锁定","番茄","荔枝")),"转移先勾选、后被隐藏的项目");
                control.moveToAvailable(List.of("锁定","荔枝"));
                need(control.getChosenItems().equals(List.of("锁定","番茄")),"保留禁用项，退回可用项");
                System.out.println("TRANSFER FILTER PASS: native multiple selection, filter retention, hidden marked move, disabled return");
            }
            passed=true;
        }catch(Throwable error){error.printStackTrace();}finally{stage.close();Platform.exit();}});
    }
    private static void need(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @Override public void stop(){if(!passed)System.exit(1);}
    public static void main(String[] args){launch(args);}
}
