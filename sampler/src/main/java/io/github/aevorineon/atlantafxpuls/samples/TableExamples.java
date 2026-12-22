package io.github.aevorineon.atlantafxpuls.samples;
import io.github.aevorineon.atlantafxpuls.controls.*;import javafx.beans.Observable;import javafx.beans.property.*;import javafx.collections.FXCollections;import javafx.scene.Node;import javafx.scene.control.*;import javafx.scene.control.cell.TextFieldTableCell;import javafx.scene.layout.*;import java.util.List;import java.util.stream.IntStream;
public final class TableExamples {
 private TableExamples(){}
 public static Node create(String id){return switch(id){case "table"->table();case "descriptions"->descriptions();default->throw new IllegalArgumentException(id);};}
 private record Order(int id,StringProperty label,String team,int total,boolean archived){}
 private static Order sample(int id){return new Order(id,new SimpleStringProperty("预算事项 "+id),id%2==0?"研发":"运营",id*100,id%4==0);}
 private static Node table(){
  var orders=FXCollections.<Order>observableArrayList(row->new Observable[]{row.label()});orders.setAll(IntStream.rangeClosed(1,12).mapToObj(TableExamples::sample).toList());
  var table=new AtlantaTable<Order>();table.setId("puls-sample-table");table.setPrefHeight(375);table.setEditable(true);table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
  var pipeline=table.filteredData(orders,Order::id);var checked=table.addCheckboxColumn(Order::id);checked.setSelectable(row->!row.archived());checked.setReserveSelection(true);
  table.addDetails(Order::id,o->new Label("预算记录 "+o.id()+" · "+o.team()+" · "+(o.archived()?"已归档":"等候审核")),48);
  var id=table.addColumn("编号",Order::id);id.setPrefWidth(60);
  var label=table.addObservableColumn("事项（可编辑）",Order::label);label.setPrefWidth(150);label.setCellFactory(TextFieldTableCell.forTableColumn());label.setOnEditCommit(e->{if(e.getNewValue()!=null&&!e.getNewValue().isBlank())e.getRowValue().label().set(e.getNewValue().strip());else table.refresh();});
  var team=table.addColumn("部门",Order::team);team.setPrefWidth(145);var total=table.addColumn("预算",Order::total);total.setPrefWidth(92);
  var notes=table.addOverflowColumn("状态和详情",Order::archived,a->a?"已归档：凭据锁定，仍支持查看预算":"可操作：等待核对项目进展、费用明细与验收报告");notes.setPrefWidth(130);
  var group=new TableColumn<Order,String>("项目信息");table.getColumns().removeAll(label,team);group.getColumns().setAll(List.of(label,team));table.getColumns().add(3,group);
  var filter=new TableColumnFilter<>("部门",pipeline,Order::team,List.of(new TableColumnFilter.Option<>("研发","研发"),new TableColumnFilter.Option<>("运营","运营")));filter.setId("puls-sample-team");team.setGraphic(filter);
  var search=new TextField();search.setPromptText("按事项搜索");search.textProperty().addListener((o,a,b)->pipeline.setFilter(b.isBlank()?null:row->row.label().get().contains(b.strip())));
  var refresh=new Button("反序重载");refresh.setOnAction(e->pipeline.replaceRows(IntStream.rangeClosed(1,12).mapToObj(i->sample(13-i)).toList()));
  var count=new Label("已勾选 0");count.setId("puls-sample-checked");checked.checkedKeysProperty().addListener((o,a,b)->count.setText("已勾选 "+b.size()));var footer=table.summaryFooter();footer.setId("puls-sample-summary");footer.setValue(label,pipeline.summary(rows->"匹配 "+rows.size()+" 行"));footer.setValue(total,pipeline.summary(rows->"¥"+rows.stream().mapToInt(Order::total).sum()));
  return new VBox(8,new FlowPane(8,6,search,refresh,count),table,footer,new Label("列头可排序，部门可筛选；勾选区别于行高亮，双击事项可编辑。"));
 }
 private static Node descriptions(){
  var d=new AtlantaDescriptions();d.setId("puls-descriptions-grid");var note=new TextField("随布局刷新保留");note.setId("puls-description-note");
  d.setItems(List.of(new AtlantaDescriptions.Item("项目编号","FX-2402"),new AtlantaDescriptions.Item("阶段","待验收"),new AtlantaDescriptions.Item("变更说明",note,2),new AtlantaDescriptions.Item("负责人","产品研发"),new AtlantaDescriptions.Item("备注",new Label("审核意见和阅读信息可以横跨多个单元格。"),3)));
  var v=new CheckBox("纵向标题");v.setId("puls-desc-vertical");v.selectedProperty().addListener((o,a,b)->d.setDirection(b?AtlantaDescriptions.Direction.VERTICAL:AtlantaDescriptions.Direction.HORIZONTAL));
  var border=new CheckBox("带边框");border.setSelected(true);border.selectedProperty().addListener((o,a,b)->d.setBordered(b));var n=new ComboBox<Integer>(FXCollections.observableArrayList(1,2,3,4));n.setId("puls-desc-columns");n.setValue(3);n.valueProperty().addListener((o,a,b)->{if(b!=null)d.setColumns(b);});return new VBox(10,new HBox(10,v,border,n),d);
 }
}
