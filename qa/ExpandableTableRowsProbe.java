/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.AtlantaTable;
import io.github.aevorineon.atlantafxplus.controls.ExpandableTableRows;
import io.github.aevorineon.atlantafxplus.samples.TableDocExamples;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableRow;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

/** 用真实窗口与鼠标覆盖行高、复用、禁用、排序及原生示例。 */
public final class ExpandableTableRowsProbe {
    private final AtlantaTable<Integer> table=new AtlantaTable<>();
    private ExpandableTableRows<Integer,Integer> details;
    private Stage stage;
    public static void main(String[] args) throws Exception {
        var start=new FutureTask<>(()->null);
        Platform.startup(start);
        start.get(12,TimeUnit.SECONDS);
        try { new ExpandableTableRowsProbe().run(args.length>0 && "dark".equals(args[0])); }
        finally { Platform.exit(); }
    }

    private void run(boolean dark) throws Exception {
        var column=fx(()->{
            Application.setUserAgentStylesheet(dark?new PrimerDark().getUserAgentStylesheet():new PrimerLight().getUserAgentStylesheet());
            var order=table.addColumn("编号",n->n);
            table.setItems(FXCollections.observableArrayList(IntStream.rangeClosed(1,250).boxed().toList()));
            details=table.addDetails(n->n,n->new Label("详情 "+n),44);
            details.setMultiple(true);
            details.setExpandable(n->n!=3);
            details.setExpandedKeys(List.of(1,2));
            stage=new Stage();
            stage.setScene(new Scene(table,640,400));
            stage.show();
            return order;
        });
        Thread.sleep(500);
        fx(()->{
            check(row(1).getHeight()>row(3).getHeight()+25 && row(2).getHeight()>row(3).getHeight()+25,"真实两行展开高度");
            check(button(3).isDisabled(),"不可展开按钮");
            var center=button(2).localToScreen(button(2).getWidth()/2,button(2).getHeight()/2);
            var robot=new Robot();
            robot.mouseMove(center);
            robot.mouseClick(MouseButton.PRIMARY);
            return null;
        });
        Thread.sleep(310);
        fx(()->{
            check(details.expandedKeysProperty().get().equals(Set.of(1)),"物理点击只折叠一条");
            check(row(2).getHeight()==row(3).getHeight(),"已折叠恢复行高");
            details.setExpandedKeys(List.of(1,2,3,250));
            column.setSortType(javafx.scene.control.TableColumn.SortType.DESCENDING);
            table.getSortOrder().setAll(List.of(column));
            table.scrollTo(0);
            return null;
        });
        Thread.sleep(350);
        fx(()->{
            check(row(250).getHeight()>row(249).getHeight()+25,"排序/虚拟行按键展开");
            table.scrollTo(249);
            return null;
        });
        Thread.sleep(300);
        fx(()->{
            check(row(1).getHeight()>row(3).getHeight()+25,"回滚后原键有效，无复用误展开");
            details.setExpandable(n->n<3);
            details.setMultiple(false);
            check(details.expandedKeysProperty().get().equals(Set.of(250)),"单行模式保留最近键");
            details.expandedKeyProperty().set(2);
            check(details.expandedKeysProperty().get().equals(Set.of(2)),"旧单行赋值兼容");
            details.expandedKeyProperty().set(null);
            check(details.expandedKeysProperty().get().isEmpty(),"旧单行清除兼容");
            var example=TableDocExamples.examples("table").stream()
                .filter(item->"expandable-row".equals(item.id())).findFirst().orElseThrow();
            stage.getScene().setRoot(new javafx.scene.layout.StackPane(example.preview().get()));
            return null;
        });
        Thread.sleep(350);
        fx(()->{
            var root=stage.getScene().getRoot();
            check(root.lookup("#doc-table-expandable") instanceof AtlantaTable<?>,"真实说明示例");
            var labels=root.lookupAll(".label").stream().filter(Label.class::isInstance).map(Label.class::cast)
                .filter(label->label.getText()!=null && label.getText().startsWith("展开 2 项")).count();
            check(labels==1,"真实示例显示两项已展开");
            stage.close();
            return null;
        });
        System.out.println("NATIVE TABLE MULTI EXPANSION PASS: two rows, Robot collapse, disabled predicate, sort, virtual reuse, legacy state and gallery");
    }

    private TableRow<?> row(int model) {
        return table.lookupAll(".table-row-cell").stream().filter(TableRow.class::isInstance).map(TableRow.class::cast)
            .filter(row->Integer.valueOf(model).equals(row.getItem()) && !row.isEmpty()).findFirst().orElseThrow();
    }
    private Button button(int model) {
        return row(model).lookupAll(".table-cell").stream().filter(TableCell.class::isInstance).map(TableCell.class::cast)
            .map(TableCell::getGraphic).filter(Button.class::isInstance).map(Button.class::cast).findFirst().orElseThrow();
    }
    private static <T> T fx(Callable<T> action) throws Exception {
        var task=new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(10,TimeUnit.SECONDS);
    }
    private static void check(boolean condition,String message) {
        if (!condition) throw new AssertionError(message);
    }
}
