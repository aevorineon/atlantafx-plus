/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.AtlantaTable;
import io.github.aevorineon.atlantafxplus.samples.TableDocExamples;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.skin.TableColumnHeader;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

public class PinnedAtlantaTableProbe {
    static AtlantaTable<Integer> table;
    static StackPane root;
    static Stage stage;
    static TableColumn<Integer,?> left,right;
    static AtomicInteger action=new AtomicInteger(-1);

    public static void main(String[] args)throws Exception {
        var init=new CountDownLatch(1);
        Platform.startup(init::countDown);
        if(!init.await(30,TimeUnit.SECONDS))throw new AssertionError("FX startup");
        try {
            fx(()->{
                table=new AtlantaTable<>();
                table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
                table.setRowFactory(t->new TableRow<>() {
                    @Override protected void updateItem(Integer value,boolean empty) {
                        super.updateItem(value,empty);
                        setPrefHeight(empty||value==null?31:(value%2==0?54:31));
                    }
                });
                table.setItems(FXCollections.observableArrayList(IntStream.rangeClosed(1,300).boxed().toList()));
                var name=col("编号",104);
                var code=col("次序",95);
                var group=new TableColumn<Integer,String>("标识组");
                group.getColumns().setAll(List.of(name,code));
                left=group;
                var controls=col("操作",106);
                controls.setCellFactory(unused->new TableCell<>(){
                    final Button view=new Button("检查");
                    { view.setOnAction(e->action.set((Integer)getItem())); }
                    @Override protected void updateItem(Integer value,boolean empty){super.updateItem(value,empty);setGraphic(empty?null:view);}
                });
                right=controls;
                table.getColumns().add(group);
                for(int i=0;i<8;i++)table.getColumns().add(col("预算 "+(i+1),120));
                table.getColumns().add(controls);
                table.setPinnedColumns(List.of(group),List.of(controls));
                root=new StackPane(table);
                stage=new Stage();stage.setScene(new Scene(root,850,530));
                Application.setUserAgentStylesheet(args.length>0&&"dark".equals(args[0])
                    ?new PrimerDark().getUserAgentStylesheet():new PrimerLight().getUserAgentStylesheet());
                stage.getScene().getStylesheets().add(AtlantaTable.class.getResource("table.css").toExternalForm());
                stage.show();pulse();
                return null;
            });
            until("native pins became active",table::isPinsActive);
            var points=fx(()->{
                var row=row(0);
                var first=cell(row,left.getColumns().getFirst());
                var last=cell(row,right);
                var group=header(left);
                check(group!=null&&group.getStyleClass().contains("atp-frozen-header"),"pinned parent header is required");
                check(row(1).getHeight()-row.getHeight()>10,"native variable height not observed");
                check(sortBar().isVisible(),"native horizontal scroll bar missing");
                table.getSelectionModel().select(1);
                return new double[]{x(first),x(last),x(group),x(header(table.getColumns().get(1)))};
            });
            fx(()->{var h=sortBar();h.setValue(h.getMax()*.84);return null;});
            until("native center header really moved",()->Math.abs(x(header(table.getColumns().get(1)))-points[3])>80);
            fx(()->{
                check(Math.abs(x(cell(row(0),left.getColumns().getFirst()))-points[0])<1.6,"left cell drift after scroll");
                check(Math.abs(x(cell(row(0),right))-points[1])<1.6,"right cell drift after scroll");
                check(Math.abs(x(header(left))-points[2])<1.6,"compound group header drift");
                check(table.getSelectionModel().getSelectedItem()==2,"horizontal move changed selection");
                click(cell(row(0),right).lookup(".button"));
                return null;
            });
            until("right real native button reached",()->action.get()==1);
            fx(()->{click(header(left.getColumns().getFirst()));return null;});
            until("pinned native header hit sort",()->!table.getSortOrder().isEmpty());
            fx(()->{click(header(left.getColumns().getFirst()));return null;});
            until("descending sort delivered model",()->table.getItems().getFirst()==300);
            fx(()->{table.scrollTo(268);return null;});
            until("virtual scroll rendered target row",()->row(268)!=null);
            fx(()->{
                var row=row(268);
                check(Math.abs(x(cell(row,left.getColumns().getFirst()))-points[0])<1.6,"recycled left cell drift");
                check(Math.abs(x(cell(row,right))-points[1])<1.6,"recycled right cell drift");
                stage.setWidth(255);
                return null;
            });
            until("tiny viewport bounds",()->stage.getWidth()<270);
            until("narrow fallback disengaged pins",()->!table.isPinsActive());
            fx(()->{stage.setWidth(850);return null;});
            until("pins resumed when there was room",table::isPinsActive);
            fx(()->{
                table.refresh();
                return null;
            });
            until("refresh recreated frozen native cells",()->table.lookupAll(".atp-frozen-cell").size()>5);
            for(String caseId:List.of("fixed-column","fixed-column-and-header","fixed-column-and-group-header")) {
                fx(()->{
                    var demo=TableDocExamples.examples("table").stream().filter(e->e.id().equals(caseId))
                        .findFirst().orElseThrow().preview().get();
                    root.getChildren().setAll(demo);pulse();
                    table=(AtlantaTable<Integer>)root.lookup(".atp-table");
                    return null;
                });
                until(caseId+" actual gallery fixed nodes",()->table.isPinsActive()
                    &&table.lookupAll(".atp-frozen-header").size()>=2);
                fx(()->{var h=sortBar();h.setValue(h.getMax());return null;});
                until(caseId+" real scrollbar reached horizontal endpoint",()->sortBar().getValue()>0);
            }
            System.out.println("NATIVE PIN PASS: one table, left/group and right physical anchors, variable row heights, native action and sort hits, virtual scroll, refresh, narrow fallback and all three actual gallery cases");
        }finally{if(stage!=null)fx(()->{stage.hide();return null;});Platform.exit();}
    }
    static TableColumn<Integer,Integer> col(String name,double w){
        var column=new TableColumn<Integer,Integer>(name);
        column.setCellValueFactory(r->new ReadOnlyObjectWrapper<>(r.getValue()));
        column.setPrefWidth(w);
        return column;
    }
    static TableRow<?> row(int index){
        return table.lookupAll(".table-row-cell").stream()
            .filter(n->n instanceof TableRow<?> r&&!r.isEmpty()&&r.getIndex()==index&&r.isVisible())
            .map(n->(TableRow<?>)n).findFirst().orElse(null);
    }
    static TableCell<?,?> cell(TableRow<?> row,TableColumn<?,?> column){
        return row.getChildrenUnmodifiable().stream().filter(n->n instanceof TableCell<?,?> c&&c.getTableColumn()==column)
            .map(n->(TableCell<?,?>)n).findFirst().orElseThrow();
    }
    static TableColumnHeader header(TableColumn<?,?> column){
        return java.util.stream.Stream.concat(table.lookupAll(".column-header").stream(),table.lookupAll(".nested-column-header").stream())
            .filter(n->n instanceof TableColumnHeader h&&h.getTableColumn()==column)
            .map(TableColumnHeader.class::cast).min(java.util.Comparator.comparingInt(h->{int i=0;for(Node n=h;n!=null;n=n.getParent())i++;return i;})).orElse(null);
    }
    static ScrollBar sortBar(){
        return table.lookupAll(".scroll-bar").stream().filter(n->n instanceof ScrollBar b&&b.getOrientation()==Orientation.HORIZONTAL)
            .map(ScrollBar.class::cast).findFirst().orElseThrow();
    }
    static double x(Node n){return n.localToScreen(n.getLayoutBounds()).getMinX();}
    static void click(Node n){
        var p=n.getLayoutBounds();
        var r=new Robot();r.mouseMove(n.localToScreen(p.getCenterX(),p.getCenterY()));
        r.mouseClick(MouseButton.PRIMARY);
    }
    static void pulse(){root.applyCss();root.requestLayout();root.layout();}
    static <T>T fx(Callable<T> work)throws Exception{
        var task=new FutureTask<>(work);Platform.runLater(task);return task.get(30,TimeUnit.SECONDS);
    }
    static void until(String label,Callable<Boolean> test)throws Exception {
        for(int i=0;i<100;i++){if(fx(()->{pulse();return test.call();}))return;Thread.sleep(35);}
        throw new AssertionError(label);
    }
    static void check(boolean yes,String name){if(!yes)throw new AssertionError(name);}
}
