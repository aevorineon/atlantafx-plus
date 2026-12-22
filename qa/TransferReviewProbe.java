/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.Transfer;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.*;

public class TransferReviewProbe extends Application {
    record Row(String key,String name,boolean disabled) {}
    private static final Row A=new Row("A","番茄",false),B=new Row("B","荔枝",false),
        F=new Row("F","不可选",true),R=new Row("R","预选",false),X=new Row("X","锁定",true);
    private final Transfer<Row> transfer=new Transfer<>();
    private final VBox root=new VBox(16);
    private final List<Transfer.Movement<Row>> moved=new ArrayList<>();
    private final List<Transfer.CheckChange> left=new ArrayList<>(),right=new ArrayList<>();
    private final List<List<Row>> validated=new ArrayList<>();
    private Stage stage;
    private int run;
    private boolean passed;

    @Override public void start(Stage window) {
        stage=window;
        transfer.setKeyFactory(Row::key);
        transfer.setTextFactory(Row::name);
        transfer.setDisabledItems(Row::disabled);
        transfer.setFilterable(true);
        transfer.setOnMove(moved::add);
        transfer.setOnValidate(validated::add);
        transfer.setOnAvailableCheckChange(left::add);
        transfer.setOnChosenCheckChange(right::add);
        root.setPadding(new javafx.geometry.Insets(15));
        root.getChildren().setAll(transfer);
        stage.setScene(new Scene(root,760,340));
        stage.show();stage.requestFocus();
        phase(this::reset,390);
    }

    private void reset() {
        boolean dark=run==1;
        Application.setUserAgentStylesheet(dark?new PrimerDark().getUserAgentStylesheet():new PrimerLight().getUserAgentStylesheet());
        stage.setWidth(dark?455:760);
        transfer.setTargetOrder(Transfer.TargetOrder.UNSHIFT);
        transfer.getItems().setAll(A,B,F,R,X);
        transfer.setChosenKeys(List.of("R","X"));
        transfer.setAvailableCheckedKeys(List.of());
        transfer.setChosenCheckedKeys(List.of());
        text("available").clear();text("chosen").clear();
        moved.clear();left.clear();right.clear();validated.clear();
        root.applyCss();root.layout();
        phase(()->{
            var disabled=checkbox("available","不可选");
            need(disabled.isDisabled(),"禁用行错误地可勾选");
            click(checkbox("available","番茄"));
            phase(()->{
                click(checkbox("available","荔枝"));
                phase(this::checkFilter,150);
            },150);
        },450);
    }

    private void checkFilter() {
        need(new HashSet<>(transfer.getAvailableCheckedKeys()).equals(Set.of("A","B")),"普通鼠标多选不应互相清除");
        need(left.size()>=2,"没有左右勾选变化回调");
        text("available").setText("荔枝");
        need(transfer.getAvailableCheckedKeys().size()==2,"过滤丢失不可见勾选");
        transfer.getItems().set(1,new Row("B","荔枝（新名称）",false));
        need(transfer.getAvailableCheckedKeys().contains("B"),"同一业务键刷新丢失状态");
        text("available").clear();
        phase(()->{
            click(stage.getScene().lookup("#plus-transfer-to-chosen"));
            phase(this::checkMove,160);
        },160);
    }

    private void checkMove() {
        need(transfer.getChosenKeys().equals(List.of("A","B","R","X")),"左移右业务顺序或锁定数据错误");
        need(validated.size()==1&&validated.getFirst().size()==4,"成功移动未触发宿主表单验证");
        var first=moved.getFirst();
        need(first.direction()==Transfer.Direction.TO_CHOSEN&&first.moved().size()==2
            && first.moved().getLast().name().equals("荔枝（新名称）"),"移动回调或业务键换行失败");
        var locked=checkbox("chosen","锁定");
        need(locked.isDisabled(),"右侧锁定项应不可勾选");
        click(checkbox("chosen","荔枝（新名称）"));
        phase(()->{
            click(stage.getScene().lookup("#plus-transfer-to-available"));
            phase(this::checkReturn,170);
        },150);
    }

    private void checkReturn() {
        need(transfer.getChosenKeys().equals(List.of("A","R","X"))&&right.size()>0,"右移左未按所勾项返回");
        need(moved.getLast().direction()==Transfer.Direction.TO_AVAILABLE,"返回方向回调错误");
        transfer.setAvailableCheckedKeys(List.of("B","F"));
        need(transfer.getAvailableCheckedKeys().equals(List.of("B")),"默认勾选接受了锁定项");
        transfer.getItems().removeIf(row->row.key().equals("B"));
        need(transfer.getAvailableCheckedKeys().isEmpty(),"删除数据后有残留勾选");
        var available=stage.getScene().lookup("#plus-transfer-list-available");
        var chosen=stage.getScene().lookup("#plus-transfer-list-chosen");
        need(available.getBoundsInParent().getWidth()>75 && chosen.getBoundsInParent().getWidth()>75,"窄窗两侧列表不可用");
        // 页首只勾选当前有权限的行。不借助 Ctrl 多选。
        transfer.getItems().add(B);
        var observed=new ArrayList<String>();
        transfer.setRawFilter((query,row)->{observed.add(query);return true;});
        text("available").setText(" Ab ");
        need(observed.contains(" Ab "),"原样筛选接口丢失大小写或空格");
        var normalized=new ArrayList<String>();
        transfer.setFilter((query,row)->{normalized.add(query);return row.name().toLowerCase(Locale.ROOT).contains(query);});
        text("available").clear();
        need(normalized.contains("ab")&&normalized.contains(""),"旧筛选回调应继续接收归一化查询和空值");
        click(stage.getScene().lookup("#plus-transfer-all-available"));
        phase(this::keyboardChecks,160);
    }
    private void keyboardChecks(){
        need(transfer.getAvailableCheckedKeys().equals(List.of("B")),"全选应跳过停用项");
        var clearAll=stage.getScene().lookup("#plus-transfer-all-available");
        click(clearAll);
        phase(()->{
            need(transfer.getAvailableCheckedKeys().isEmpty(),"取消全选没有清空");
            var list=transfer.getAvailableList();
            list.requestFocus();list.getFocusModel().focus(list.getItems().indexOf(B));
            phase(()->{
                var robot=new Robot();robot.keyPress(KeyCode.SPACE);robot.keyRelease(KeyCode.SPACE);
                phase(()->{
                    need(transfer.getAvailableCheckedKeys().equals(List.of("B")),"空格未勾选当前行");
                    robot.keyPress(KeyCode.HOME);robot.keyRelease(KeyCode.HOME);
                    phase(()->{
                        need(transfer.getAvailableCheckedKeys().equals(List.of("B")),"仅移动键盘焦点不应改写勾选");
                        finish();
                    },170);
                },170);
            },160);
        },160);
    }
    private void finish(){
        if(++run<2){reset();return;}
        passed=true;
        System.out.println("TRANSFER ROBOT PASS light/dark and 760/455px: checked row mouse pairs, hidden-key retention, keyed refresh, disabled both sides, move/return ordering/events, removal cleanup, header select-all, keyboard focus and width");
        Platform.exit();
    }

    private TextField text(String side){return (TextField)stage.getScene().lookup("#plus-transfer-filter-"+side);}
    private CheckBox checkbox(String side,String label){
        var list=stage.getScene().lookup("#plus-transfer-list-"+side);
        return list.lookupAll(".check-box").stream().map(node->(CheckBox)node)
            .filter(node->label.equals(node.getText())).findFirst().orElseThrow(()->new AssertionError(side+" 找不到 "+label));
    }
    private static void click(Node node) {
        var bounds=node.localToScreen(node.getBoundsInLocal());
        need(bounds!=null,"没有显示的点击目标");
        var robot=new Robot();
        robot.mouseMove(bounds.getMinX()+Math.min(10,bounds.getWidth()/2),bounds.getMinY()+bounds.getHeight()/2);
        robot.mouseClick(MouseButton.PRIMARY);
    }
    private void phase(Runnable next,int ms) {
        var pause=new PauseTransition(Duration.millis(ms));
        pause.setOnFinished(event->{
            try{next.run();}catch(Throwable error){error.printStackTrace();Platform.exit();}
        });pause.play();
    }
    private static void need(boolean condition,String title){if(!condition)throw new AssertionError(title);}
    @Override public void stop(){if(!passed)System.exit(1);}
    public static void main(String[] args){launch(args);}
}
