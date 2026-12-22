/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.Transfer;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import java.util.*;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 原生双面板的样式、错误、映射、移动、验证及极窄重排。 */
public class TransferPolishProbe extends Application {
    record Row(String id,String text,boolean locked) {}
    private final List<Row> rows=List.of(new Row("A","安娜",false),new Row("B","陈一",false),new Row("X","白羽",true));
    private final Transfer<Row> transfer=new Transfer<>();
    private final VBox content=new VBox();
    private Stage stage;
    private boolean good;
    private int phase;
    @Override public void start(Stage window) {
        stage=window;
        content.setPadding(new javafx.geometry.Insets(12));
        content.getChildren().add(transfer);
        transfer.setItemMapping(new Transfer.ItemMapping<>(Row::id,Row::text,Row::locked));
        transfer.getItems().setAll(rows);
        transfer.setChosenKeys(List.of("B"));
        transfer.setAvailableCheckedKeys(List.of("A"));
        transfer.setFilterable(true);
        var scene=new Scene(content,710,510);
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        PlusStyles.install(scene,PlusStyles.Area.TRANSFER);
        stage.setScene(scene);
        stage.show();stage.requestFocus();
        later(this::wide);
    }

    private void wide(){
        content.applyCss();content.layout();
        need(transfer.lookupAll(".plus-transfer-header").size()==2,"缺少边框充分的标题区域");
        need(transfer.lookupAll(".plus-transfer-arrow").size()==2,"箭头没有使用图形");
        need(width(transfer.getAvailableList())>180&&width(transfer.getChosenList())>180,"宽窗列表不可读");
        need(transfer.getAvailableList().getHeight()>=100&&transfer.getChosenList().getHeight()>=100,"低于列表最小可见高度");
        need(visible(transfer.getAvailableList(),"安娜")&&visible(transfer.getChosenList(),"陈一"),"标题正常但默认行不可读");
        need(transfer.getChosenKeys().equals(List.of("B"))&&transfer.getAvailableCheckedKeys().equals(List.of("A")),"业务字段映射或默认勾选异常");
        var header=transfer.lookup("#plus-transfer-all-available");
        need(header.getAccessibleText()!=null&&!header.getAccessibleText().isBlank(),"标题动作没有辅助技术标签");
        var count=transfer.lookupAll(".plus-transfer-count").stream().map(n->(Label)n).filter(l->l.getText().equals("1/2")).findFirst();
        need(count.isPresent()&&count.get().getAccessibleText().contains("已勾选 1"),"勾选计数不对或不可朗读");

        transfer.setRawFilter((s,row)->{if("!".equals(s))throw new IllegalArgumentException("sensitive example");return row.text().contains(s);});
        transfer.getChosenFilter().setText("陈");
        transfer.getAvailableFilter().setText("!");
        need(transfer.filterErrorProperty(Transfer.Side.AVAILABLE).get()!=null,"异常未暴露");
        need(transfer.filterErrorProperty(Transfer.Side.CHOSEN).get()==null,"左侧错误污染右侧");
        need(((Label)transfer.getAvailableList().getPlaceholder()).getText().equals("筛选失败，请检查查询条件"),"错误状态展示或泄露异常失败");
        need(transfer.lookup("#plus-transfer-to-chosen").isDisabled(),"左侧筛选失败时不应启动含隐藏项的移动");
        transfer.clearQuery(Transfer.Side.AVAILABLE);
        need(transfer.getQuery(Transfer.Side.AVAILABLE).isEmpty()&&transfer.getQuery(Transfer.Side.CHOSEN).equals("陈"),"清理左侧搜索污染右侧");
        need(transfer.filterErrorProperty(Transfer.Side.AVAILABLE).get()==null&&transfer.getAvailableCheckedKeys().equals(List.of("A")),"清除搜索未恢复之前勾选");
        transfer.getAvailableFilter().setText("不存在");
        need(((Label)transfer.getAvailableList().getPlaceholder()).getText().equals("没有匹配项"),"零匹配和无数据需要明确区分");
        transfer.clearQuery(Transfer.Side.AVAILABLE);transfer.clearQuery(Transfer.Side.CHOSEN);

        int[] validation={0};
        transfer.setOnValidate(rows->validation[0]++);
        transfer.setValidateOnMove(false);transfer.moveToChosen(List.of(rows.getFirst()));
        need(validation[0]==0&&transfer.getChosenKeys().equals(List.of("B","A")),"关闭校验不应阻止移动");
        transfer.setValidateOnMove(true);transfer.moveToAvailable(List.of(rows.getFirst()));
        need(validation[0]==1&&transfer.getChosenKeys().equals(List.of("B")),"宿主验证回调未正确触发");
        transfer.setAvailableCheckedKeys(List.of("A"));
        transfer.getAvailableFilter().requestFocus();
        stage.setWidth(333);
        later(this::narrow);
    }

    private void narrow(){
        content.applyCss();content.layout();
        var left=transfer.getAvailableList();
        var right=transfer.getChosenList();
        need(left.localToScene(left.getBoundsInLocal()).getMinY()<right.localToScene(right.getBoundsInLocal()).getMinY(),"极窄窗需要真实纵向布局");
        need(width(left)>200&&width(right)>200&&left.getHeight()>=100&&right.getHeight()>=100,"纵向列表太小");
        need(visible(left,"安娜")&&visible(right,"陈一"),"窄窗行内容不可读");
        need(transfer.getAvailableCheckedKeys().equals(List.of("A"))&&transfer.getAvailableFilter().isFocused(),"重排丢失勾选或焦点");
        if(phase++==0){
            setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
            stage.setWidth(710);
            later(this::wide);
            return;
        }
        good=true;
        System.out.println("TRANSFER POLISH PASS light/dark 710/333; visible rows, separate accessible headers/count, typed mapping, native error/no-match, side query clear, validation gate, stacked state/focus");
        Platform.exit();
    }
    private static double width(ListView<?> node){return node.getWidth();}
    private static boolean visible(ListView<?> list,String item){
        return list.lookupAll(".list-cell").stream().filter(n->n instanceof ListCell<?> cell&&!cell.isEmpty()&&cell.isVisible())
            .map(n->((ListCell<?>)n).getGraphic()).anyMatch(n->n instanceof CheckBox box&&item.equals(box.getText())&&box.getBoundsInParent().getWidth()>12);
    }
    private void later(Runnable action){
        var wait=new PauseTransition(Duration.millis(430));
        wait.setOnFinished(e->{try{action.run();}catch(Throwable failure){failure.printStackTrace();Platform.exit();}});
        wait.play();
    }
    private static void need(boolean condition,String detail){if(!condition)throw new AssertionError(detail);}
    @Override public void stop(){if(!good)System.exit(1);}
    public static void main(String[] args){launch(args);}
}
