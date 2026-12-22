/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.samples;
import io.github.aevorineon.atlantafxplus.controls.*;import javafx.collections.FXCollections;import javafx.scene.Node;import javafx.scene.control.*;import javafx.scene.control.cell.CheckBoxTreeTableCell;import javafx.scene.layout.*;import javafx.beans.property.ReadOnlyStringWrapper;import java.util.*;import java.util.function.Supplier;import java.util.stream.IntStream;
public final class TableDocExamples {
 private TableDocExamples(){} public static List<PlusExample> examples(String id){return switch(id){
 case "table"->List.of(ex("basic","基础表格","原生列值和可观察数据。",()->table("basic"),1),ex("striped","斑马纹","交替背景不改变选中状态。",()->table("stripe"),1),ex("with-border","带边框","显示主题网格线。",()->table("border"),1),ex("with-status","带状态","业务状态跟随真实表格行。",()->table("status"),1),ex("show-overflow-tooltip","文字溢出","只在截断时显示提示，右键复制完整值。",()->table("overflow"),1),ex("fixed-header","固定表头","滚动百行时保留表头。",()->table("head"),1),ex("fixed-column","左右固定列","横向滚动时，原生编号和操作仍固定在两侧。",()->fixedTable(false,false),8),ex("fixed-column-and-header","固定列与表头","同时竖向、横向滚动；表头和侧列始终可用。",()->fixedTable(true,false),8),ex("fixed-column-and-group-header","固定列分组表头","完整标识列分组随左固定列一起定位。",()->fixedTable(true,true),8),ex("fixed-header-with-fluid-header","适应高度","拖动分隔条后表头仍固定。",TableDocExamples::fluid,2),ex("grouping-header","多级表头","用父列和子列组织信息。",()->table("group"),1),ex("single-select","单选","选择当前行或显式清除。",()->table("single"),1),ex("multi-select","多选","支持禁选与保留业务主键。",TableDocExamples::compound,3),ex("sort","排序","点击列头重排。",()->table("sort"),1),ex("filter","筛选","结合部门菜单和全局文本。",TableDocExamples::compound,3),ex("custom-column","自定义单元格","用真实行按钮查看记录。",()->table("action"),1),ex("custom-header","自定义表头","列头可放置独立按钮。",()->table("header"),1),ex("expandable-row","展开行","同时查看多条详情，禁止展开无说明的数据行，按主键保留展开状态。",TableDocExamples::expandableRows,9),ex("tree-and-lazy","树形及按需展开","第一次展开才建立子行。",()->tree(false),4),ex("check-strictly","可勾选树","父子勾选联动。",()->tree(true),4),ex("summary","表尾合计","合计随匹配记录刷新。",TableDocExamples::compound,3),ex("custom-index","自定义序号","按已排序的视图位置编号。",()->table("index"),1),ex("table-layout","表格布局","切换约束或非约束列宽。",()->table("layout"),1),ex("tooltip-formatter","自定义溢出提示","悬停查看带预算与记录编号的额外说明；复制仍保留单元格原文。",TableDocExamples::tooltipFormatter,6),ex("read-only-merged-report","合并报表（只读替代）","真实跨行跨列。这是 GridPane 报表，不是 TableView 的合并能力。",TableDocExamples::mergedReport,7));
 case "descriptions"->List.of(ex("basic-usage","基础和额外操作","显示标题及可操作的按钮。",()->description("basic"),5),ex("sizes","不同尺寸","切换三种尺寸及边框。",()->description("size"),5),ex("vertical-list","垂直布局","标签在上、内容在下。",()->description("vertical"),5),ex("rowspan","跨行跨列","真实网格跳过已占用区域。",()->description("span"),5),ex("customized-style","自定义标签与对齐","设置标签宽度、样式及对齐。",()->description("style"),5));default->throw new IllegalArgumentException(id);};}
 private static PlusExample ex(String id,String name,String summary,Supplier<Node> preview,int snippet){return new PlusExample(id,name,summary,preview,TableDocExamples.class,snippet);}
 private record Row(int id,String name,int amount){}
 //snippet_1:start
 private static Node table(String mode){var t=new AtlantaTable<Row>();t.setId("doc-table-"+mode);t.setPrefHeight(265);VBox.setVgrow(t,Priority.ALWAYS);t.setItems(FXCollections.observableArrayList(IntStream.rangeClosed(1,100).mapToObj(i->new Row(i,"审批 "+i,100*(101-i))).toList()));if(mode.equals("index"))t.addIndexColumn("视图序号",i->"第 "+i+" 行");t.addColumn("编号",Row::id);var n=t.addColumn("事项",Row::name);var amount=t.addColumn("金额",Row::amount);t.setStriped(mode.equals("stripe"));t.setGridLines(mode.equals("border"));if(mode.equals("status"))t.setRowTone(r->switch(r.id()%4){case 0->AtlantaTable.RowTone.SUCCESS;case 1->AtlantaTable.RowTone.WARNING;case 2->AtlantaTable.RowTone.DANGER;default->AtlantaTable.RowTone.NONE;});if(mode.equals("group")){var g=new TableColumn<Row,String>("审批信息");t.getColumns().removeAll(n,amount);g.getColumns().setAll(List.of(n,amount));t.getColumns().add(g);}if(mode.equals("overflow"))t.addOverflowColumn("备注",Row::id,i->"审批编号 "+i+"：需要记录预算、验收与变更说明；长文本不会遮挡其他列。").setPrefWidth(170);if(mode.equals("sort")||mode.equals("index")){amount.setSortType(TableColumn.SortType.DESCENDING);t.getSortOrder().setAll(List.of(amount));}var hint=new Label("当前未执行操作");if(mode.equals("single")){t.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);t.getSelectionModel().selectedItemProperty().addListener((o,a,b)->hint.setText(b==null?"未选中":b.name()));var clear=new Button("清除当前行");clear.setOnAction(e->t.getSelectionModel().clearSelection());return new VBox(8,clear,t,hint);}if(mode.equals("action")){var action=t.addColumn("操作",Row::name);action.setCellFactory(c->new TableCell<>(){ final Button open=new Button("查看");{open.setOnAction(e->hint.setText("查看："+getItem()));}@Override protected void updateItem(String text,boolean empty){super.updateItem(text,empty);setGraphic(empty?null:open);}});}if(mode.equals("header")){var command=new Button("格式");command.setOnAction(e->hint.setText("当前显示人民币，不修改数据"));amount.setGraphic(command);}if(mode.equals("layout")){var resize=new CheckBox("把各列限制在表宽内");resize.setSelected(true);resize.selectedProperty().addListener((o,a,b)->t.setColumnResizePolicy(b?TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN:TableView.UNCONSTRAINED_RESIZE_POLICY));return new VBox(8,resize,t);}return new VBox(8,t,hint);}
 //snippet_1:end
 //snippet_2:start
 private static Node fluid(){var p=new SplitPane(table("head"),new Label("向上拖动手柄缩小表格视口"));p.setOrientation(javafx.geometry.Orientation.VERTICAL);p.setPrefHeight(360);p.setDividerPositions(.76);return p;}
 //snippet_2:end
 //snippet_3:start
 private static Node compound(){return TableExamples.create("table");}
 //snippet_3:end
 //snippet_4:start
 private static Node tree(boolean checkable){var root=new CheckBoxTreeItem<>("全部部门");root.setExpanded(true);for(String team:List.of("研发","运营")){var branch=new CheckBoxTreeItem<>(team);branch.getChildren().add(new CheckBoxTreeItem<>("…"));branch.expandedProperty().addListener((o,a,b)->{if(b&&branch.getChildren().size()==1&&"…".equals(branch.getChildren().getFirst().getValue())){var x=new CheckBoxTreeItem<>(team+"审批 1");var y=new CheckBoxTreeItem<>(team+"审批 2");if(branch.isSelected()){x.setSelected(true);y.setSelected(true);}branch.getChildren().setAll(List.of(x,y));}});root.getChildren().add(branch);}var view=new TreeTableView<>(root);view.setId("doc-table-tree");view.setShowRoot(false);view.setPrefHeight(285);var name=new TreeTableColumn<String,String>("名称");name.setCellValueFactory(r->new ReadOnlyStringWrapper(r.getValue().getValue()));if(checkable){var selected=new TreeTableColumn<String,Boolean>("勾选");selected.setCellValueFactory(row->((CheckBoxTreeItem<String>)row.getValue()).selectedProperty());selected.setCellFactory(CheckBoxTreeTableCell.forTreeTableColumn(selected));selected.setEditable(true);view.getColumns().add(selected);view.setEditable(true);}view.getColumns().add(name);view.setTreeColumn(name);view.setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);return view;}
 //snippet_4:end
 //snippet_5:start
 private static Node description(String mode) {
     var panel=new AtlantaDescriptions();
     panel.setId("doc-descriptions-"+mode);
     panel.getStyleClass().addAll("atp-description-demo","atp-description-demo-"+mode);
     panel.setBordered(!mode.equals("basic"));
     panel.setDirection(mode.equals("vertical")
         ?AtlantaDescriptions.Direction.VERTICAL:AtlantaDescriptions.Direction.HORIZONTAL);

     var details=new Label("这是只读的预算说明。编号与输入内容在切换布局后保持不变。");
     details.setWrapText(true);
     details.setVisible(false);
     details.managedProperty().bind(details.visibleProperty());
     details.getStyleClass().add("atp-description-demo-detail");
     var expand=new ToggleButton("展开说明");
     expand.setOnAction(event->{
         details.setVisible(expand.isSelected());
         expand.setText(expand.isSelected()?"收起说明":"展开说明");
     });
     var heading=new Label(mode.equals("span")?"跨行预算记录":"预算记录");
     heading.getStyleClass().add("atp-description-demo-title");
     panel.setHeader(heading,expand);

     var input=new TextField("确认信息");
     input.setId("doc-description-live");
     input.setAccessibleText("预算详情");
     var code=new Label("FX-024");
     code.getStyleClass().add("atp-description-demo-code");
     var review=new Label("复核中");
     review.getStyleClass().add("atp-description-demo-review");
     review.setMaxWidth(Region.USE_PREF_SIZE);

     // 只更改布局，字段值和可编辑输入始终使用同一组节点。
     panel.setItems(List.of(
         new AtlantaDescriptions.Item("编号",code,1,mode.equals("span")?2:1),
         new AtlantaDescriptions.Item("团队","研发"),
         new AtlantaDescriptions.Item("进度",review,1,1,0,null,
             javafx.geometry.Pos.CENTER_LEFT,null,"atp-description-demo-review-container"),
         new AtlantaDescriptions.Item("详情",input,2,1),
         mode.equals("style")
             ?new AtlantaDescriptions.Item("状态",new Label("自定义"),3,1,84,
                 javafx.geometry.Pos.CENTER_RIGHT,javafx.geometry.Pos.CENTER_LEFT,
                 "atp-description-accent","atp-description-demo-status")
             :new AtlantaDescriptions.Item("状态","正常")));
     if(mode.equals("style"))panel.setLabelWidth(92);

     var columns=new Label();
     columns.getStyleClass().add("atp-description-demo-meta");
     columns.textProperty().bind(panel.effectiveColumnsProperty().asString("当前布局：%d 列"));
     var preview=new VBox(10);
     if(mode.equals("size")) {
         var sizes=new ComboBox<>(FXCollections.observableArrayList(AtlantaDescriptions.Size.values()));
         sizes.setConverter(new javafx.util.StringConverter<AtlantaDescriptions.Size>() {
             @Override public String toString(AtlantaDescriptions.Size size) {
                 if(size==null)return "";
                 return switch(size){case SMALL->"小号";case DEFAULT->"默认";case LARGE->"大号";};
             }
             @Override public AtlantaDescriptions.Size fromString(String ignored){return sizes.getValue();}
         });
         sizes.setValue(AtlantaDescriptions.Size.DEFAULT);
         sizes.setAccessibleText("描述列表尺寸");
         sizes.valueProperty().addListener((o,a,b)->{if(b!=null)panel.setSize(b);});
         var border=new CheckBox("带边框");
         border.setSelected(true);
         border.selectedProperty().addListener((o,a,b)->panel.setBordered(b));
         preview.getChildren().add(new FlowPane(8,6,sizes,border));
     }
     if(mode.equals("span")) {
         var align=new CheckBox("纵向查看跨行");
         align.selectedProperty().addListener((o,a,b)->panel.setDirection(b
             ?AtlantaDescriptions.Direction.VERTICAL:AtlantaDescriptions.Direction.HORIZONTAL));
         preview.getChildren().add(align);
     }
     preview.getChildren().addAll(panel,columns,details);
     return preview;
 }
 //snippet_5:end
 //snippet_6:start
 private static Node tooltipFormatter() {
     var grid=new AtlantaTable<Row>();
     grid.setId("doc-table-tooltip");
     grid.setPrefHeight(205);
     grid.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
     grid.setItems(FXCollections.observableArrayList(new Row(8,"待审核的年度采购资金明细和项目交接说明",1200)));
     grid.addColumn("编号",Row::id).setPrefWidth(65);
     var detail=grid.addOverflowColumn("事项",row->row,Row::name,
         row->"记录 #"+row.id()+" · 预算 ¥"+row.amount()+" · "+row.name());
     detail.setMinWidth(52);detail.setPrefWidth(114);
     return new VBox(8,new Label("把鼠标移到被截断的事项上，查看额外预算信息；也可拖宽列。"),grid);
 }
 //snippet_6:end

 //snippet_7:start
 private static Node mergedReport() {
     var view = new AtlantaSpanReport(4, 4);
     view.setId("doc-atlanta-span-report");
     view.setCells(List.of(
         new AtlantaSpanReport.Cell(0, 0, 2, 2, "季度预算报表", true),
         new AtlantaSpanReport.Cell(0, 2, 1, 2, "预算与执行", true),
         new AtlantaSpanReport.Cell(1, 2, 1, 1, "预算", true),
         new AtlantaSpanReport.Cell(1, 3, 1, 1, "执行", true),
         new AtlantaSpanReport.Cell(2, 0, 1, 2, "研发部门", false),
         new AtlantaSpanReport.Cell(2, 2, 1, 1, "¥ 46,800", false),
         new AtlantaSpanReport.Cell(2, 3, 1, 1, "¥ 37,100", false),
         new AtlantaSpanReport.Cell(3, 0, 1, 2, "运营部门", false),
         new AtlantaSpanReport.Cell(3, 2, 1, 1, "¥ 38,500", false),
         new AtlantaSpanReport.Cell(3, 3, 1, 1, "¥ 30,250", false)
     ));
     return new VBox(8, new Label("只读财务报表 · 原生跨行与跨列"), view);
 }
 //snippet_7:end
 //snippet_8:start
 private static Node fixedTable(boolean tall, boolean grouped) {
     var table=new AtlantaTable<Row>();
     table.setId(grouped?"doc-fixed-group":tall?"doc-fixed-axes":"doc-fixed-column");
     table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
     table.setPrefHeight(tall?320:245);
     table.setItems(FXCollections.observableArrayList(IntStream.rangeClosed(1,tall?120:7)
         .mapToObj(i->new Row(i,"季度审批 "+i,300*i)).toList()));

     var id=table.addColumn("编号",Row::id);
     id.setPrefWidth(94);
     TableColumn<Row,?> pin=id;
     if(grouped) {
         var group=new TableColumn<Row,String>("固定识别信息");
         var name=table.addColumn("事项",Row::name);
         name.setPrefWidth(125);
         table.getColumns().removeAll(id,name);
         group.getColumns().setAll(List.of(id,name));
         table.getColumns().addFirst(group);
         pin=group;
     }
     for(int n=1;n<=8;n++) {
         int month=n;
         table.addColumn(month+" 月预算",row->row.amount()+month*50).setPrefWidth(138);
     }
     var detail=new Label("点击右侧检查按钮查看记录");
     var action=table.addColumn("操作",Row::id);
     action.setPrefWidth(118);
     action.setCellFactory(unused->new TableCell<>() {
         private final Button check=new Button("检查");
         { check.setOnAction(event->detail.setText("检查记录：#"+getItem())); }
         @Override protected void updateItem(Integer value,boolean empty) {
             super.updateItem(value,empty);
             setGraphic(empty?null:check);
         }
     });
     table.setPinnedColumns(List.of(pin),List.of(action));
     var state=new Label();
     state.textProperty().bind(javafx.beans.binding.Bindings.when(table.pinsActiveProperty())
        .then("编号和操作列已固定").otherwise("空间不足时保留原生横向滚动"));
     return new VBox(8,table,state,detail);
 }
 //snippet_8:end
 //snippet_9:start
 private static Node expandableRows() {
     var table=new AtlantaTable<Row>();
     table.setId("doc-table-expandable");
     table.setPrefHeight(315);
     table.setItems(FXCollections.observableArrayList(IntStream.rangeClosed(1,60)
         .mapToObj(id->new Row(id,"采购记录 "+id,id%3==0?0:100*id)).toList()));
     table.addColumn("编号",Row::id);
     table.addColumn("记录",Row::name);
     table.addColumn("预算（元）",Row::amount);
     var details=table.addDetails(Row::id,row->new Label(
         row.name()+"：已收到报价，预算 "+row.amount()+" 元。"),42);
     details.setMultiple(true);
     details.setExpandable(row->row.amount()>0);
     details.setExpandedKeys(List.of(1,2));
     var status=new Label();
     status.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
         ()->"展开 "+details.expandedKeysProperty().get().size()+" 项 · 零预算记录无详情",
         details.expandedKeysProperty()));
     var close=new Button("收起全部");
     close.setOnAction(event->details.setExpandedKeys(List.of()));
     return new VBox(8,new HBox(12,close,status),table);
 }
 //snippet_9:end

}
