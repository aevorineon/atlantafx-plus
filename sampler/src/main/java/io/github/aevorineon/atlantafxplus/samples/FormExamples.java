package io.github.aevorineon.atlantafxplus.samples;
import io.github.aevorineon.atlantafxplus.controls.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
/** 在 AtlantaFX 中运行的表单示例，使用本地合成数据。 */
public final class FormExamples {
    private FormExamples() {}
    public static Node create(String id) {
        return switch(id) { case "form" -> form(); case "input-number" -> number(); case "input-tag" -> tags(); case "input-otp" -> otp(); default -> null; };
    }
    private static Node form() {
        var form=new PlusForm(); form.setLabelWidth(88); form.setStatusIcon(true); form.setLabelSuffix("：");
        var model=new PlusFormModel(Map.of("activity",Map.of("name",""),"domains",List.of()));
        var name=new TextField(); name.setPromptText("活动名称");
        form.bindModelField(model,"activity.name",String.class,"活动",name,name.textProperty(),List.of(
            PlusForm.Rule.sync(value -> value.isBlank()?"请填写活动名称。":null,PlusForm.Trigger.BLUR)));
        form.setFieldAppearance("activity.name",new PlusForm.Appearance(null,null,true,null,null,null));
        var selected=new ArrayList<String>(); var serial=new java.util.concurrent.atomic.AtomicInteger();
        var listPath=PlusFormModel.Path.parse("domains");
        java.util.function.Consumer<String> addRow=initial -> {
            int index=model.append(listPath,Map.of("value",initial)); String id="domain-"+serial.incrementAndGet(); selected.add(id);
            var input=new TextField(); var remove=new Button("删除"); var row=new HBox(8,input,remove); HBox.setHgrow(input,Priority.ALWAYS);
            form.bindStableModelField(id,model,PlusFormModel.Path.of("domains",Integer.toString(index),"value"),String.class,"域名",row,
                input.textProperty(),List.of(PlusForm.Rule.async(value -> CompletableFuture.supplyAsync(() ->
                    value.contains(".") && !value.equals("reserved.example.test") ? null : "域名无效或已占用。",
                    CompletableFuture.delayedExecutor(500,TimeUnit.MILLISECONDS)))));
            form.setFieldLabelTarget(id,input);
            remove.setOnAction(e -> { int current=selected.indexOf(id); form.removeField(id); model.removeIndex(listPath,current); selected.remove(current); });
        };
        addRow.accept("docs.example.test");
        var add=new Button("新增域名"); add.setOnAction(e -> addRow.accept(""));
        var status=new Label("模拟异步校验不联网。"); status.setWrapText(true);
        var submit=new Button("提交"); submit.setDefaultButton(true);
        submit.setOnAction(e -> form.validateAsync().thenAccept(ok -> status.setText(ok?"已提交："+model.snapshot():"请检查当前字段。")));
        var reset=new Button("重置"); reset.setOnAction(e -> { form.reset(); status.setText("已重置。"); });
        return panel(form,new FlowPane(8,8,add,submit,reset),status);
    }
    private static Node number() {
        var value=new PlusInputNumber(); value.setBounds(BigDecimal.ZERO,new BigDecimal("100.0"));
        value.setStep(new BigDecimal("0.5")); value.setStepStrictly(true); value.setPrecision(1); value.setValue(new BigDecimal("10.5"));
        var state=new Label(); state.textProperty().bind(value.valueProperty().map(number -> "精确金额："+number.toPlainString()).orElse("未设置金额"));
        var position=new ChoiceBox<PlusInputNumber.ControlsPosition>(); position.getItems().setAll(PlusInputNumber.ControlsPosition.values());
        position.setValue(PlusInputNumber.ControlsPosition.BOTH); position.valueProperty().addListener((o,old,next) -> value.setControlsPosition(next));
        var readonly=new CheckBox("只读"); readonly.selectedProperty().addListener((o,old,next) -> value.setReadOnly(next));
        return panel(new Label("步长 0.5，范围 0–100。上下方向键或按钮可调节。"),new FlowPane(8,8,position,readonly),value,state);
    }
    private static Node tags() {
        var input=new PlusInputTag(); input.setClearable(true); input.setMaxTags(8); input.setDraggable(true);
        input.setTrigger(KeyCode.SPACE); input.setDelimiter(Pattern.compile("[,，;；]")); input.getTags().setAll("AtlantaFX","JavaFX");
        var readonly=new CheckBox("只读"); readonly.selectedProperty().addListener((o,old,next) -> input.setReadOnly(next));
        var list=new Label(); Runnable sync=() -> list.setText("标签："+String.join(" / ",input.getTags()));
        input.getTags().addListener((javafx.collections.ListChangeListener<String>) e -> sync.run()); sync.run();
        return panel(new Label("用逗号、分号粘贴多项，按空格确认，拖动调整顺序。"),input,readonly,list);
    }
    private static Node otp() {
        var otp=new PlusInputOtp(6); otp.setSeparator(() -> new Label("·"));
        otp.setValidator((character,slot) -> Character.isLetterOrDigit(character.codePointAt(0)));
        var mask=new CheckBox("隐藏内容"); mask.selectedProperty().addListener((o,old,next) -> otp.setMasked(next));
        var readonly=new CheckBox("只读"); readonly.selectedProperty().addListener((o,old,next) -> otp.setReadOnly(next));
        var appearance=new ChoiceBox<PlusInputOtp.Variant>(); appearance.getItems().setAll(PlusInputOtp.Variant.values());
        appearance.setValue(PlusInputOtp.Variant.OUTLINED); appearance.valueProperty().addListener((o,old,next) -> otp.setVariant(next));
        var status=new Label(); status.textProperty().bind(otp.completeProperty().map(filled -> filled?"6 位已录入":"等待完整验证码"));
        var fill=new Button("填入演示码"); fill.setOnAction(e -> otp.setCode("03AB19"));
        var clear=new Button("清空"); clear.setOnAction(e -> otp.clear());
        return panel(new Label("支持粘贴或逐位输入，可测试变体、遮蔽与只读。"),otp,new FlowPane(8,8,appearance,mask,readonly,fill,clear),status);
    }
    private static VBox panel(Node... content) { return new VBox(12,content); }
}
