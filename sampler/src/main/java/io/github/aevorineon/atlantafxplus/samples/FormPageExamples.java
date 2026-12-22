/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.samples;
import io.github.aevorineon.atlantafxplus.controls.*; import javafx.beans.property.*; import javafx.scene.Node; import javafx.scene.control.*; import javafx.scene.layout.*;
import java.time.*; import java.math.BigDecimal; import java.util.*; import java.util.concurrent.*; import java.util.function.*;
final class FormPageExamples {
    static List<PlusExample> examples() { return List.of(
        e("basic-form","基础活动表单","日期、时间、即时配送、类型、资源及说明均可提交和重置。",1,FormPageExamples::basic),
        e("inline-form","行内查询","多项查询条件，窄窗内原生换行。",2,FormPageExamples::inline),
        e("alignment","标签对齐","全表左、右、顶部标签和独立覆盖。",3,FormPageExamples::alignment),
        e("validation","提交校验","逐项验证，明确错误和复位。",4,FormPageExamples::validation),
        e("custom-validation","自定义规则","确认密码依赖原密码；年龄规则模拟后台。",5,FormPageExamples::custom),
        e("form-items","增删动态项目","真实嵌套属性和稳定行标识。",6,FormPageExamples::dynamic),
        e("number-validate","数字校验","区分数字、整数、有效年龄和空值。",7,FormPageExamples::number),
        e("size-control","尺寸","全表尺寸和字段独立覆盖。",8,FormPageExamples::size),
        e("accessibility","可访问输入名称","组合表单项的内部输入具有独立名称。",9,FormPageExamples::accessibility),
        OrderFormExample.example()); }
    private static PlusExample e(String id,String title,String summary,int marker,Supplier<Node> preview) { return new PlusExample(id,title,summary,preview,FormPageExamples.class,marker); }
    //snippet_1:start
    private static Node basic() {
        var f=new PlusForm(); f.setLabelWidth(100); text(f,"name","活动名称",null);
        var region=choice("上海","北京"); region.setPromptText("请选择地区"); f.bindField("region","区域",region,region.valueProperty(),List.of());
        var date=new DatePicker(); date.setPromptText("选择日期"); f.bindField("date","活动日期",date,date.valueProperty(),List.of());
        var time=new ComboBox<LocalTime>(); time.setPromptText("选择时间");
        for(int h=0;h<24;h++) { time.getItems().add(LocalTime.of(h,0)); time.getItems().add(LocalTime.of(h,30)); }
        f.bindField("time","活动时间",time,time.valueProperty(),List.of());
        var delivery=new ToggleButton("即时配送"); f.bindField("delivery","配送",delivery,delivery.selectedProperty(),List.of());
        var types=List.of("线上活动","推广活动","线下活动","品牌曝光").stream().map(CheckBox::new).toList();
        var chosen=new SimpleObjectProperty<List<String>>(List.of()); var syncing=new java.util.concurrent.atomic.AtomicBoolean();
        types.forEach(box->box.selectedProperty().addListener(o->{ if(!syncing.get()) chosen.set(types.stream().filter(CheckBox::isSelected).map(CheckBox::getText).toList()); }));
        chosen.addListener((o,old,next)->{ syncing.set(true); try { types.forEach(box->box.setSelected(next.contains(box.getText()))); } finally { syncing.set(false); } });
        var choices=new FlowPane(8,8); choices.getChildren().setAll(types); f.bindField("types","活动类型",choices,chosen,List.of()); f.setFieldLabelTarget("types",types.getFirst());
        var sponsor=new RadioButton("赞助商"); var venue=new RadioButton("场地"); var group=new ToggleGroup(); sponsor.setToggleGroup(group); venue.setToggleGroup(group);
        var resource=new SimpleObjectProperty<String>(); group.selectedToggleProperty().addListener((o,old,next)->resource.set(next instanceof RadioButton r?r.getText():null));
        resource.addListener((o,old,next)->group.selectToggle("赞助商".equals(next)?sponsor:"场地".equals(next)?venue:null));
        var radios=new HBox(8,sponsor,venue); f.bindField("resource","资源",radios,resource,List.of()); f.setFieldLabelTarget("resource",sponsor);
        var desc=new TextArea(); desc.setPrefRowCount(2); desc.setWrapText(true); f.bindField("desc","活动说明",desc,desc.textProperty(),List.of()); return submitted(f,"创建");
    }
    //snippet_1:end
    //snippet_2:start
    private static Node inline() {
        var f=new PlusForm(); f.setInline(true); f.setLabelWidth(64); text(f,"user","审批人",null).setPrefColumnCount(8);
        var zone=choice("区域一","区域二"); zone.setPromptText("活动区域"); f.bindField("region","区域",zone,zone.valueProperty(),List.of());
        var out=label("等待查询。"); return panel(f,row(button("查询",()->out.setText("查询条件："+f.getModelValues())),button("清除",()->f.reset())),out);
    }
    //snippet_2:end
    //snippet_3:start
    private static Node alignment() {
        var form=new PlusForm();
        form.setLabelWidth(124);
        var name=text(form,"name","活动名称",null); name.setPromptText("例如：夏日工作坊");
        var place=choice("上海","北京","在线"); place.setPromptText("请选择活动区域");
        form.bindField("zone","活动区域（较长标签）",place,place.valueProperty(),List.of());
        text(form,"fixed","独立顶部标签",null).setPromptText("始终显示在输入框上方");
        form.setFieldAppearance("name",new PlusForm.Appearance(null,null,true,null,null,null));
        form.setFieldAppearance("fixed",new PlusForm.Appearance(PlusForm.LabelPosition.TOP,null,false,null,null,null));
        var group=new ToggleGroup(); var bar=new FlowPane(8,8);
        for (var position:PlusForm.LabelPosition.values()) {
            var tab=new ToggleButton(switch(position) {
                case LEFT -> "标签左对齐"; case RIGHT -> "标签右对齐"; case TOP -> "标签置顶";
            });
            tab.setToggleGroup(group);
            tab.setSelected(position==PlusForm.LabelPosition.LEFT);
            tab.setOnAction(event -> { tab.setSelected(true); form.setLabelPosition(position); });
            bar.getChildren().add(tab);
        }
        return panel(bar,form);
    }
    //snippet_3:end
    //snippet_4:start
    private static Node validation() {
        var f=new PlusForm(); f.setStatusIcon(true); text(f,"name","活动名称",v->v.length()<3?"至少三个字。":null);
        var zone=choice("区域一","区域二"); f.bindField("region","区域",zone,zone.valueProperty(),List.of(PlusForm.Rule.sync(v->v==null?"请选择区域。":null,PlusForm.Trigger.CHANGE)));
        var desc=new TextArea(); desc.setPrefRowCount(2); f.bindField("desc","活动说明",desc,desc.textProperty(),List.of(PlusForm.Rule.sync(v->v.isBlank()?"请输入说明。":null,PlusForm.Trigger.BLUR))); return submitted(f,"校验并创建");
    }
    //snippet_4:end
    //snippet_5:start
    private static Node custom() {
        var f=new PlusForm(); f.setStatusIcon(true); var pass=new PasswordField(); var confirm=new PasswordField(); var age=new TextField();
        f.bindField("pass","密码",pass,pass.textProperty(),List.of(PlusForm.Rule.sync(v->v.length()<4?"密码至少四位。":null,PlusForm.Trigger.BLUR)));
        f.bindField("confirm","确认密码",confirm,confirm.textProperty(),List.of(PlusForm.Rule.sync(v->v.isBlank()?"请再次输入。":v.equals(pass.getText())?null:"两次输入不一致。",PlusForm.Trigger.BLUR)));
        pass.textProperty().addListener((o,old,next)->{ if(!confirm.getText().isBlank()) f.validateFieldAsync("confirm"); });
        f.bindField("age","年龄",age,age.textProperty(),List.of(PlusForm.Rule.async(v->CompletableFuture.supplyAsync(()->ageError(v),CompletableFuture.delayedExecutor(350,TimeUnit.MILLISECONDS)),PlusForm.Trigger.BLUR)));
        var out=label("本地规则，不记录密码。"); return panel(f,row(button("校验",()->f.validateAsync().thenAccept(ok->out.setText(ok?"校验通过。":"请修正标记字段。"))),button("重置",()->f.reset())),out);
    }
    //snippet_5:end
    //snippet_6:start
    private static Node dynamic() {
        var f=new PlusForm(); f.setStatusIcon(true); var model=new PlusFormModel(Map.of("domains",List.of())); var path=PlusFormModel.Path.of("domains");
        var ids=new ArrayList<String>(); var seq=new java.util.concurrent.atomic.AtomicInteger(); var out=label("可在异步校验等待期间删除。");
        Consumer<String> add=init->{
            int index=model.append(path,Map.of("value",init)); var id="row-"+seq.incrementAndGet(); ids.add(id); var editor=new TextField();
            var remove=button("删除",()->{ int at=ids.indexOf(id); f.removeField(id); model.removeIndex(path,at); ids.remove(at); });
            var up=button("上移",()->{ int at=ids.indexOf(id); if(at<1)return; model.moveIndex(path,at,at-1); ids.add(at-1,ids.remove(at)); f.moveField(id,at-1); });
            var controls=new HBox(8,editor,remove,up); HBox.setHgrow(editor,Priority.ALWAYS);
            f.bindStableModelField(id,model,PlusFormModel.Path.of("domains",Integer.toString(index),"value"),String.class,"域名",controls,editor.textProperty(),List.of(PlusForm.Rule.async(v->CompletableFuture.supplyAsync(()->v.contains(".")?null:"请输入域名。",CompletableFuture.delayedExecutor(450,TimeUnit.MILLISECONDS))))); f.setFieldLabelTarget(id,editor);
        }; add.accept("example.test"); add.accept("");
        return panel(f,row(button("增加域名",()->add.accept("")),button("校验",()->f.validateFields(List.copyOf(ids)).thenAccept(result->{ if(!result.superseded()) out.setText(result.valid()?model.snapshot().toString():result.errors().toString()); })),button("重置",()->f.reset())),out);
    }
    //snippet_6:end
    //snippet_7:start
    private static Node number() { var f=new PlusForm(); f.setStatusIcon(true); text(f,"age","年龄",FormPageExamples::ageError).setPromptText("例如 17.5、abc、17 或 18"); return submitted(f,"校验数字"); }
    private static String ageError(String v) { if(v==null || v.isBlank())return "请输入年龄。"; try {var n=new BigDecimal(v.strip()); if(n.stripTrailingZeros().scale()>0)return "年龄必须为整数。"; return n.compareTo(BigDecimal.valueOf(18))<0?"年龄必须满 18 岁。":null;}catch(NumberFormatException invalid){return "请使用数字。";} }
    //snippet_7:end
    //snippet_8:start
    private static Node size() {
        var f=new PlusForm(); text(f,"regular","随全表尺寸",null); text(f,"fixed","固定字段",null);
        var sizes=choice(PlusForm.Size.values()); sizes.setValue(PlusForm.Size.DEFAULT); sizes.valueProperty().addListener((o,old,next)->f.setSize(next));
        var override=new CheckBox("第二项固定大尺寸"); override.setSelected(true); f.setFieldSize("fixed",PlusForm.Size.LARGE);
        override.selectedProperty().addListener((o,old,next)->f.setFieldSize("fixed",next?PlusForm.Size.LARGE:null)); return panel(row(sizes,override),f);
    }
    //snippet_8:end
    //snippet_9:start
    private static Node accessibility() {
        var f=new PlusForm(); var city=choice("上海","北京"); city.setAccessibleText("活动城市"); f.bindField("city","地区",city,city.valueProperty(),List.of()); f.setFieldLabelTarget("city",city);
        var first=new DatePicker(); first.setAccessibleText("活动开始日期"); var end=new DatePicker(); end.setAccessibleText("活动结束日期"); var model=new SimpleObjectProperty<List<LocalDate>>(Arrays.asList(null,null));
        first.valueProperty().addListener((o,old,next)->model.set(Arrays.asList(next,end.getValue()))); end.valueProperty().addListener((o,old,next)->model.set(Arrays.asList(first.getValue(),next)));
        f.bindField("dates","活动区间",new FlowPane(8,8,first,new Label("至"),end),model,List.of()); f.setFieldLabelTarget("dates",null); return panel(f,label("Tab 依次聚焦，开始和结束有独立的可访问名称。"));
    }
    //snippet_9:end
    private static TextField text(PlusForm f,String id,String label,Function<String,String> rule) { var i=new TextField(); f.bindField(id,label,i,i.textProperty(),rule==null?List.of():List.of(PlusForm.Rule.sync(rule,PlusForm.Trigger.BLUR))); return i; }
    @SafeVarargs private static <T> ComboBox<T> choice(T... values) { var i=new ComboBox<T>(); i.getItems().setAll(values); return i; }
    private static Node submitted(PlusForm f,String title) { var out=label("尚未提交。"); return panel(f,row(button(title,()->f.validateAsync().thenAccept(ok->out.setText(ok?"已提交："+f.getModelValues():"请检查标记字段。"))),button("重置",()->{f.reset();out.setText("已恢复初始值。");})),out); }
    private static Button button(String t,Runnable a) { var b=new Button(t); b.setOnAction(e->a.run()); return b; }
    private static Label label(String t) { var l=new Label(t); l.setWrapText(true); return l; }
    private static VBox panel(Node... n) { return new VBox(12,n); }
    private static FlowPane row(Node... n) { return new FlowPane(8,8,n); }
}
