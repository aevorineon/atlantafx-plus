/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.samples;
import io.github.aevorineon.atlantafxplus.controls.*;
import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import java.util.stream.Collectors;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
/** 原生选择示例；远程服务由本地延时模拟。 */
public final class ChoiceDocExamples {
 private static final List<String> PEOPLE=List.of("安娜","白羽","陈一","林夕","唐雨");
 private ChoiceDocExamples() {}
 private static PlusExample v(String id,String title,String detail,Supplier<Node> view,int snippet){return new PlusExample(id,title,detail,view,ChoiceDocExamples.class,snippet);}
 public static List<PlusExample> examples(String id) { return switch(id){
 case "autocomplete" -> List.of(v("autocomplete","基础用法","比较聚焦或输入后打开建议。",ChoiceDocExamples::autocompleteBasic,1),v("autocomplete-template","自定义建议模板","每个实际弹层建议显示姓名和岗位。",ChoiceDocExamples::autocompleteRows,27),v("remote-search","远程搜索","快速改词时，只有最后请求能接管结果。",()->autocompleteRemote(false),2),v("custom-loading","自定义加载","把真实 loading 状态绑定到加载区。",()->autocompleteRemote(true),3),v("custom-header-footer","自定义头部与底部","标题和说明属于实际建议弹层。",ChoiceDocExamples::autocompleteSections,28));
 case "cascader" -> List.of(v("basic","基础用法","逐级选择目录并观察完整路径。",()->cascade(0),4),v("option-disabling","有禁用选项","停用的特藏不能选中。",()->cascade(1),5),v("clearable","可清空","清空当前路径，保留选项树。",()->cascade(2),6),v("any-level","选择任意一级","可以允许把父级分支直接设成值。",()->cascade(3),7),v("last-level","仅显示最后一级","选择路径后在值摘要中切换完整路径或末级。",ChoiceDocExamples::cascadeLabel,29),v("multiple-selection","独立多选","逐次确认完整路径，可选多个叶子并单独移除，不联动父子节点。",ChoiceDocExamples::cascadeMultiple,30),v("filterable","可搜索","按完整标签路径找结果并点击定位；排除禁用分支。",ChoiceDocExamples::cascadeSearch,31),v("custom-content","自定义节点内容","每级弹出选项显示名称与子级数量。",ChoiceDocExamples::cascadeRows,32),v("clear-icon","自定义清除图标","清除当前路径，不变更已确认列表。",ChoiceDocExamples::cascadeCustomClear,34),v("check-on-click-node","选项点击确认","选中节点后立即加入独立列表。",ChoiceDocExamples::cascadeConfirmOnSelect,35),v("dynamic-loading","按需加载下一级","只在选择目录时模拟加载子项，可切换或重试。",ChoiceDocExamples::cascadeLazy,36),
   v("custom-suggestion-item","自定义建议项","建议行显示完整路径和末级标签；点击定位。",()->cascadeSuggestions(false),70),
   v("panel","级联面板","使用常驻多栏逐级选择，无须打开弹出框。",ChoiceDocExamples::cascadePanel,71),
   v("custom-tag","自定义标签","已确认项显示业务前缀，可单独撤回。",()->cascadeTagDisplay(false),72),
   v("show-checked-strategy","已勾选项显示策略","全部选择后，可在父级摘要和完整叶子之间切换。",()->cascadeTagDisplay(true),73),
   v("custom-header-footer","自定义头部与底部","在实际常驻面板中加入说明和清除按钮。",ChoiceDocExamples::cascadeChrome,74),
   v("virtual-scroll","虚拟滚动","两万条原生列表记录，可直接跳到最新编号。",ChoiceDocExamples::cascadeVirtual,75),
   v("fit-input-width","自定义建议区宽度","建议区可匹配搜索输入的宽度或固定宽度。",()->cascadeSuggestions(true),76));
 case "mention" -> List.of(v("basic","基础用法","输入 @ 查询并插入同事。",()->mention(0),8),v("label","自定义标签","候选同时显示姓名和部门，插入值不变。",()->mention(1),9),v("loading","加载远程选项","按当前词模拟异步查找。",()->mention(2),10),v("prefix","自定义触发字段","@ 查询人名，# 查询主题。",()->mention(3),11),v("form","在表单里使用","有有效提及才能提交。",()->mention(4),12),v("whole","整体删除","将光标移到完整提及后，Backspace 删除已知整词。",ChoiceDocExamples::mentionWhole,33),v("textarea","多行提及","候选跟随原生光标；支持 @ 和 # 及本地模拟的异步查询。",ChoiceDocExamples::mentionTextarea,60),v("props","提及属性","切换只读和空词建议，不清空原来的草稿。",ChoiceDocExamples::mentionProps,77));
 case "rate" -> List.of(v("basic-usage","基础用法","鼠标点击或键盘调分。",()->rate(0),13),v("sizes","尺寸","拖动滑块调整真实图标尺寸。",()->rate(1),14),v("allow-half","允许半选","可点图标左右半区。",()->rate(2),15),v("text","辅助文字","显示对应档位。",()->rate(3),16),v("clearable","可清空","重复点击同分归零。",()->rate(4),17),v("more-icons","更多图标","用圆点替代星号。",()->rate(5),18),v("readonly","只读","显示已有 3.5 分。",()->rate(6),19),v("style","自定义样式","切换局部强调色。",()->rate(7),20));
 case "transfer" -> List.of(v("basic","基础用法","移动值，停用成员不可加入。",()->transfer(0),21),v("filterable","可搜索过滤","按姓名或角色过滤。",()->transfer(1),22),v("customizable","自定义","自定义两边标题、显示文本和移动顺序。",()->transfer(2),23),v("empty-content","自定义空内容","空数据时显示业务提示。",()->transfer(3),24),v("prop-alias","数据项属性别名","显示工号以及姓名，保留业务对象。",()->transfer(4),25),v("virtual-scroll","虚拟滚动","浏览一万项，原生列表仅挂载可见行。",()->transfer(5),26));
 default -> List.of(); }; }
 private static Node autocompleteBasic(){
  //snippet_1:start
  var focus=new Autocomplete();focus.setSuggestions(PEOPLE);focus.setSuggestOnEmpty(true);focus.getEditor().setPromptText("聚焦时显示建议");
  var input=new Autocomplete();input.setSuggestions(PEOPLE);input.setSuggestOnEmpty(false);input.getEditor().setPromptText("输入后查询");
  //snippet_1:end
  return box(focus,input);
 }
 private static Node autocompleteRemote(boolean custom){
  //snippet_2:start
  var input=new Autocomplete();input.setDebounce(Duration.millis(90));input.setAsyncSuggestionProvider(q->delayed(q,PEOPLE));
  //snippet_2:end
  //snippet_3:start
  var loading=new FlowPane(8,8,new ProgressBar(-1),new Label("查询人员目录…"));
  loading.visibleProperty().bind(input.loadingProperty());loading.managedProperty().bind(loading.visibleProperty());
  //snippet_3:end
  input.getEditor().setPromptText("例如：陈");return custom?box(input,loading):box(input);
 }
 private static CompletableFuture<List<String>> delayed(String query,List<String> values){
  var result=new CompletableFuture<List<String>>();var timer=new PauseTransition(Duration.millis(query.length()==1?440:160));
  timer.setOnFinished(e->result.complete(matches(query,values)));timer.play();return result;
 }
 private static List<String> matches(String query,List<String> values){String key=query.toLowerCase(Locale.ROOT);return values.stream().filter(s->s.toLowerCase(Locale.ROOT).contains(key)).toList();}
 private static Node cascade(int mode){
  //snippet_4:start
  var picker=new Cascader<String>();picker.setOptions(options(false));var path=new Label();
  path.textProperty().bind(Bindings.createStringBinding(()->picker.getPath().stream().map(Cascader.Option::label).collect(java.util.stream.Collectors.joining(" / ")),picker.pathProperty()));
  //snippet_4:end
  //snippet_5:start
  if(mode==1)picker.setOptions(options(true));
  //snippet_5:end
  //snippet_6:start
  var clear=new Button("清空路径");clear.setOnAction(e->picker.clear());
  //snippet_6:end
  //snippet_7:start
  var branches=new CheckBox("允许直接选择父级");picker.setAllowBranchSelection(false);
  branches.selectedProperty().addListener((o,a,b)->picker.setAllowBranchSelection(b));
  //snippet_7:end
  if(mode==2)picker.selectValues(List.of("library","new"));
  if(mode==2)return box(picker,clear,path);if(mode==3)return box(branches,picker,path);return box(picker,path);
 }
 private static List<Cascader.Option<String>> options(boolean disabled){return List.of(
 new Cascader.Option<>("library","馆藏",List.of(new Cascader.Option<>("new","新书"),new Cascader.Option<>("rare","特藏",List.of(),disabled))),
 new Cascader.Option<>("events","活动",List.of(new Cascader.Option<>("reading","分享会"),new Cascader.Option<>("workshop","工作坊"))));}
 private static Node mention(int mode){
  //snippet_8:start
  var editor=new Mention();editor.setTriggers('@');editor.setSuggestions(PEOPLE);editor.setText("请联系 @");
  //snippet_8:end
  //snippet_9:start
  if(mode==1){var group=Map.of("安娜","设计组","陈一","运营组","白羽","开发组");editor.setSuggestions(group.keySet());editor.setSuggestionNodeFactory(name->new FlowPane(8,4,new Label(name),new Label(group.get(name))));}
  //snippet_9:end
  //snippet_10:start
  if(mode==2)editor.setAsyncSuggestionProvider(q->delayed(q,PEOPLE));
  //snippet_10:end
  //snippet_11:start
  if(mode==3){editor.setTriggers('@','#');editor.setSuggestionProvider(query->{int caret=editor.getEditor().getCaretPosition();String prefix=editor.getText().substring(0,Math.min(caret,editor.getText().length()));return matches(query,prefix.lastIndexOf('#')>prefix.lastIndexOf('@')?List.of("图书","活动","归档"):PEOPLE);});}
  //snippet_11:end
  //snippet_12:start
  var status=new Label("选择有效提及后提交");var save=new Button("提交审核");
  save.disableProperty().bind(Bindings.createBooleanBinding(()->PEOPLE.stream().noneMatch(person->editor.getText().contains("@"+person+" ")),editor.textProperty()));save.setOnAction(e->status.setText("已保存："+editor.getText()));
  //snippet_12:end
  return mode==4?box(editor,save,status):box(editor);
 }
 private static Node rate(int mode){
  //snippet_13:start
  var rate=new Rate(5);rate.setValue(2);var status=new Label();status.textProperty().bind(rate.valueProperty().asString("当前 %.1f 分"));
  //snippet_13:end
  //snippet_14:start
  var size=new Slider(12,40,24);size.valueProperty().addListener((o,a,b)->rate.setGlyphSize(b.doubleValue()));
  //snippet_14:end
  //snippet_15:start
  if(mode==2)rate.setAllowHalf(true);
  //snippet_15:end
  //snippet_16:start
  if(mode==3){var labels=List.of("未评分","待改进","一般","满意","很好","非常推荐");status.textProperty().unbind();status.textProperty().bind(Bindings.createStringBinding(()->labels.get((int)Math.round(rate.getValue())),rate.valueProperty()));}
  //snippet_16:end
  //snippet_17:start
  if(mode==4)rate.setClearable(true);
  //snippet_17:end
  //snippet_18:start
  var round=new CheckBox("使用圆点评分");round.selectedProperty().addListener((o,a,b)->rate.setGlyphFactory(b?index->new Circle(6):null));
  //snippet_18:end
  //snippet_19:start
  if(mode==6){rate.setReadOnly(true);rate.setAllowHalf(true);rate.setValue(3.5);}
  //snippet_19:end
  //snippet_20:start
  var color=new CheckBox("强调配色");color.selectedProperty().addListener((o,a,b)->rate.setStyle(b?"-color-warning-emphasis: #23775c;":""));
  //snippet_20:end
  return switch(mode){case 1->box(rate,size,status);case 5->box(rate,round,status);case 7->box(rate,color,status);default->box(rate,status);};
 }
 private record Person(int id,String name,String role){}
 private static Node transfer(int mode){
  //snippet_21:start
  var transfer=new Transfer<Person>();var starter=List.of(new Person(1,"陈一","编辑"),new Person(2,"安娜","审校"),new Person(3,"白羽","访客"),new Person(4,"林夕","编辑"));
  transfer.setItemMapping(new Transfer.ItemMapping<>(Person::id,Person::name,person->person.role().equals("访客")));
  transfer.setFilterable(false);
  transfer.getItems().setAll(starter);transfer.setChosenKeys(List.of(1));
  //snippet_21:end
  //snippet_22:start
  var clearQuery=new Button("清除待选搜索");
  if(mode==1||mode==5){
   transfer.setFilterable(true);
   transfer.setRawFilter((query,person)->{
    if(query.contains("!"))throw new IllegalArgumentException("查询不能含感叹号");
    return person.name().contains(query)||person.role().contains(query);
   });
   transfer.setFilterPrompts("按姓名或角色筛选","查询已选人员");
   clearQuery.setOnAction(e->transfer.clearQuery(Transfer.Side.AVAILABLE));
  }
  //snippet_22:end
  //snippet_23:start
  if(mode==2){
   transfer.setTitles("可分配成员","已分配成员");transfer.setButtonTexts("撤回","分配");transfer.setFilterable(true);
   transfer.setFilterPrompts("按姓名过滤","在已分配中查找");
   transfer.setRowFactory(person->new FlowPane(6,4,new Label(person.name()),new Label(person.role())));
   transfer.setCheckedSummary((checked,total)->checked+" 项 / 共 "+total+" 人");
   var message=new Label("等待分配");
   var validate=new CheckBox("移动后校验");validate.setSelected(true);
   transfer.validateOnMoveProperty().bind(validate.selectedProperty());
   transfer.setRightFooter(new FlowPane(8,5,message,validate));
   transfer.setLeftFooter(new Label("访客不可分配"));
   transfer.setAvailableCheckedKeys(List.of(2));
   transfer.setOnMove(move->message.setText("本次移动 "+move.moved().size()+" 人"));
   transfer.setOnValidate(result->message.setText("已校验："+result.size()+" 人"));
   transfer.setTargetOrder(Transfer.TargetOrder.PUSH);
  }
  //snippet_23:end
  //snippet_24:start
  var reset=new Button("加载可选名单");reset.setOnAction(e->transfer.getItems().setAll(starter));
  if(mode==3){transfer.getItems().clear();transfer.setEmptyTexts("还没有可分配人员","待分配名单为空");}
  //snippet_24:end
  //snippet_25:start
  var update=new Button("刷新姓名，保留工号");
  if(mode==4){
   transfer.setTextFactory(person->"工号 "+person.id()+"："+person.name());
   update.setOnAction(e->transfer.getItems().set(0,new Person(1,"陈一（新姓名）","编辑")));
  }
  //snippet_25:end
  //snippet_26:start
  if(mode==5){
   transfer.setItemHeight(28);
   transfer.getItems().setAll(java.util.stream.IntStream.range(0,10_000).mapToObj(i->new Person(100+i,"成员-"+i,i%2==0?"编辑":"审校")).toList());
  }
  //snippet_26:end
  var status=new Label();status.textProperty().bind(Bindings.size(transfer.getChosenItems()).asString("已选 %d 人"));
  return switch(mode) {
   case 1 -> box(transfer,clearQuery,status);
   case 3 -> box(transfer,reset,status);
   case 4 -> box(transfer,update,status);
   default -> box(transfer,status);
  };
 }
 private static Node autocompleteRows(){
  //snippet_27:start
  var input=new Autocomplete();
  var groups=Map.of("安娜","设计组","陈一","运营组","白羽","开发组");
  input.setSuggestions(groups.keySet());input.setSuggestOnEmpty(true);
  input.setSuggestionNodeFactory(person->new FlowPane(8,4,new Label(person),new Label(groups.get(person))));
  //snippet_27:end
  input.getEditor().setPromptText("聚焦后查看姓名和岗位");
  return box(input);
 }
 private static Node autocompleteSections(){
  //snippet_28:start
  var input=new Autocomplete();
  input.setSuggestions(PEOPLE);input.setSuggestOnEmpty(true);
  input.setPopupHeader(new Label("提及常用联系人"));
  input.setPopupFooter(new Label("方向键选择 · Enter 确认"));
  //snippet_28:end
  return box(input);
 }
 private static String labels(List<? extends Cascader.Option<?>> path){
  return path.stream().map(Cascader.Option::label).collect(Collectors.joining(" / "));
 }
 private static Node cascadeLabel(){
  //snippet_29:start
  var picker=new Cascader<String>();picker.setOptions(options(false));picker.selectValues(List.of("library","new"));
  var last=new CheckBox("仅显示最后一级");var value=new Label();
  value.textProperty().bind(Bindings.createStringBinding(()->picker.getPath().isEmpty()?"未选择":
    last.isSelected()?picker.getPath().getLast().label():labels(picker.getPath()),picker.pathProperty(),last.selectedProperty()));
  //snippet_29:end
  return box(last,picker,value);
 }
 private static Node cascadeMultiple(){
  //snippet_30:start
  var picker=new Cascader<String>();picker.setOptions(options(false));
  var add=new Button("确认此路径");
  add.disableProperty().bind(picker.valueProperty().isNull());
  add.setOnAction(e->picker.acceptCurrentPath());
  var chips=new FlowPane(7,6);
  picker.getAcceptedPaths().addListener((ListChangeListener<List<Cascader.Option<String>>>)change->{
   chips.getChildren().setAll(picker.getAcceptedPaths().stream().map(path->{
    var remove=new Button(labels(path)+" ×");
    remove.setAccessibleText("移除 "+labels(path));remove.setOnAction(e->picker.removeAcceptedPath(path));return remove;
   }).toList());
  });
  //snippet_30:end
  return box(picker,add,chips);
 }
 private static Node cascadeSearch(){
  //snippet_31:start
  var picker=new Cascader<String>();picker.setOptions(options(true));
  var search=new TextField();search.setPromptText("查找目录，例如 馆藏 / 新书");
  var items=new ListView<List<String>>();items.setPrefHeight(110);
  var names=Map.of("library","馆藏","new","新书","rare","特藏","events","活动","reading","分享会","workshop","工作坊");
  items.setCellFactory(view->new ListCell<>() {
   @Override protected void updateItem(List<String> row,boolean empty){
    super.updateItem(row,empty);setText(empty||row==null?null:row.stream().map(names::get).collect(Collectors.joining(" / ")));
   }
  });
  search.textProperty().addListener((o,a,b)->items.getItems().setAll(picker.findPaths(b,30)));
  items.getItems().setAll(picker.findPaths("",30));
  items.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{if(b!=null)picker.selectValues(b);});
  //snippet_31:end
  return box(search,items,picker);
 }
 private static Node cascadeRows(){
  //snippet_32:start
  var picker=new Cascader<String>();picker.setOptions(options(true));
  picker.setOptionNodeFactory(option -> new FlowPane(7,6,new Label(option.label()),
    new Label(option.children().isEmpty()?(option.disabled()?"停用":"末级"):option.children().size()+" 个子项")));
  //snippet_32:end
  return box(picker);
 }
 private static Node mentionWhole(){
  //snippet_33:start
  var editor=new Mention();editor.setSuggestions(PEOPLE);editor.setWhole(true);
  editor.setWholeTokenValidator(token -> PEOPLE.stream().anyMatch(person->token.equals("@"+person)));
  editor.setText("请审核 @陈一 ");
  //snippet_33:end
  return box(editor,new Label("在末尾按退格键；姓名整体移除，普通文字保留。"));
 }
 private static Node cascadeCustomClear(){
  //snippet_34:start
  var picker=new Cascader<String>();picker.setOptions(options(false));
  picker.selectValues(List.of("library","new"));
  picker.setClearGraphic(new Label("⌫"));
  var status=new Label();status.textProperty().bind(picker.pathProperty().map(path->path.isEmpty()?"路径已清空":labels(path)));
  //snippet_34:end
  return box(picker,status);
 }
 private static Node cascadeConfirmOnSelect(){
  //snippet_35:start
  var picker=new Cascader<String>();picker.setOptions(options(true));
  picker.setAllowBranchSelection(true);picker.setCheckOnClick(true);
  var accepted=new ListView<List<Cascader.Option<String>>>(picker.getAcceptedPaths());
  accepted.setPrefHeight(100);
  accepted.setCellFactory(view->new ListCell<>(){
   @Override protected void updateItem(List<Cascader.Option<String>> path,boolean empty){
    super.updateItem(path,empty);setText(empty||path==null?null:labels(path));
   }
  });
  //snippet_35:end
  return box(picker,accepted);
 }
 private static Node cascadeLazy(){
  //snippet_36:start
  var picker=new Cascader<String>();
  picker.setBranchLoader(node->node.value().endsWith("-root"), node->
    CompletableFuture.supplyAsync(()->List.of(
      new Cascader.Option<>(node.value()+"-a","开放区"),
      new Cascader.Option<>(node.value()+"-b","预约区")),
      CompletableFuture.delayedExecutor(450,java.util.concurrent.TimeUnit.MILLISECONDS)));
  picker.setOptions(List.of(new Cascader.Option<>("east-root","东馆"),new Cascader.Option<>("west-root","西馆")));
  var status=new Label();
  status.textProperty().bind(Bindings.createStringBinding(()->picker.isLoadingBranch()?"加载目录…":
    picker.branchLoadErrorProperty().get()!=null?"加载失败，可重试":picker.getValue()==null?"等待选择":"已选 "+labels(picker.getPath()),
    picker.loadingBranchProperty(),picker.branchLoadErrorProperty(),picker.valueProperty()));
  var retry=new Button("重试加载");retry.disableProperty().bind(picker.branchLoadErrorProperty().isNull());
  retry.setOnAction(e->picker.retryCurrentBranch());
  //snippet_36:end
  return box(picker,status,retry);
 }
 private static Node cascadeSuggestions(boolean widthControl){
  var picker=new Cascader<String>();picker.setOptions(options(true));
  var query=new TextField();query.setPromptText("例如：活动 / 分享会");
  var results=new ListView<List<String>>();results.setPrefHeight(118);results.setMinHeight(66);
  //snippet_70:start
  results.setCellFactory(view->new ListCell<>(){
   @Override protected void updateItem(List<String> keys,boolean empty){
    super.updateItem(keys,empty);
    if(empty||keys==null){setText(null);setGraphic(null);return;}
    var path=picker.describePath(keys);
    setText(null);setGraphic(new FlowPane(9,5,new Label(labels(path)),
     new Label(path.isEmpty()?"":("末级："+path.getLast().label()))));
   }
  });
  query.textProperty().addListener((obs,old,word)->results.getItems().setAll(picker.findPaths(word,25)));
  results.getSelectionModel().selectedItemProperty().addListener((obs,old,value)->{
   if(value!=null)picker.selectValues(value);
  });
  //snippet_70:end
  results.getItems().setAll(picker.findPaths("",25));
  //snippet_76:start
  var fixed=new CheckBox("固定为 245 px");
  results.maxWidthProperty().bind(Bindings.when(fixed.selectedProperty()).then(245.0).otherwise(query.widthProperty()));
  //snippet_76:end
  return widthControl?box(fixed,query,results,picker):box(query,results,picker);
 }
 private static Node cascadePanel(){
  //snippet_71:start
  var picker=new Cascader<String>();picker.setOptions(options(true));
  picker.setPanelMode(true);picker.setPanelMetrics(30,160);
  picker.selectValues(List.of("library"));
  //snippet_71:end
  return box(picker);
 }
 private static Node cascadeTagDisplay(boolean summaries){
  var picker=new Cascader<String>();picker.setOptions(options(false));
  //snippet_72:start
  var add=new Button("确认当前路径");add.disableProperty().bind(picker.valueProperty().isNull());
  add.setOnAction(e->picker.acceptCurrentPath());
  var tags=new FlowPane(7,7);
  //snippet_72:end
  //snippet_73:start
  var parentOnly=new CheckBox("全部选中时只显示父级");
  Runnable render=()->tags.getChildren().setAll(picker.displayAcceptedPaths(parentOnly.isSelected()).stream().map(path->{
   var tag=new Button((summaries?"":"已确认 · ")+labels(path)+" ×");
   tag.setOnAction(e->picker.getAcceptedPaths().stream()
    .filter(entry->entry.size()>=path.size()&&entry.subList(0,path.size()).equals(path))
    .toList().forEach(picker::removeAcceptedPath));
   return tag;
  }).toList());
  picker.getAcceptedPaths().addListener((ListChangeListener<List<Cascader.Option<String>>>) event->render.run());
  parentOnly.selectedProperty().addListener(o->render.run());
  //snippet_73:end
  if(summaries){picker.selectValues(List.of("library","new"));picker.acceptCurrentPath();
   picker.selectValues(List.of("library","rare"));picker.acceptCurrentPath();}
  return summaries?box(picker,add,parentOnly,tags):box(picker,add,tags);
 }
 private static Node cascadeChrome(){
  //snippet_74:start
  var picker=new Cascader<String>();picker.setOptions(options(false));picker.setPanelMode(true);
  var clear=new Button("清空当前路径");clear.setOnAction(e->picker.clear());
  picker.setPanelChrome(new Label("选择馆藏或活动目录"),clear);
  //snippet_74:end
  return box(picker);
 }
 private static Node cascadeVirtual(){
  //snippet_75:start
  var picker=new Cascader<String>();
  picker.setOptions(List.of(new Cascader.Option<>("books","馆藏编号",
    java.util.stream.IntStream.range(0,20_000).mapToObj(i->new Cascader.Option<>("id-"+i,"编号 "+i)).toList())));
  picker.setPanelMode(true);picker.setPanelMetrics(29,155);
  picker.selectValues(List.of("books","id-19999"));
  var last=new Button("定位最新编号");last.setOnAction(e->picker.selectValues(List.of("books","id-19999")));
  //snippet_75:end
  return box(picker,last);
 }
 private static Node mentionProps(){
  //snippet_77:start
  var mention=new Mention();mention.setSuggestions(PEOPLE);mention.setText("草稿 @");
  var locked=new CheckBox("只读");mention.getEditor().editableProperty().bind(locked.selectedProperty().not());
  var blank=new CheckBox("空查询也显示建议");
  mention.suggestOnEmptyProperty().bind(blank.selectedProperty());
  //snippet_77:end
  return box(locked,blank,mention);
 }
 private static VBox box(Node... nodes){return new VBox(10,nodes);}

 private static Node mentionTextarea() {
     //snippet_60:start
     var mention = new MentionArea();
     mention.setTriggers('@', '#');
     mention.setDebounce(Duration.millis(90));
     mention.setAsyncSuggestionProvider(query -> delayed(query.text(),
         query.prefix() == '#' ? List.of("讨论", "排期") : List.of("陈一", "白羽", "安娜")));
     var editor = mention.getEditor();
     editor.setText("第一行：阅读讨论\n请联系 @陈\n第三行：核对记录");
     var activate = new Button("在第二行查看建议");
     activate.setOnAction(_ -> {
         editor.positionCaret(editor.getText().indexOf("@陈") + 2);
         editor.requestFocus();
     });
     var loading = new Label("查找提及建议…");
     loading.managedProperty().bind(mention.loadingProperty());
     loading.visibleProperty().bind(mention.loadingProperty());
     //snippet_60:end
     return box(mention, activate, loading);
 }
}
