/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.samples;

import atlantafx.base.controls.ToggleSwitch;
import io.github.aevorineon.atlantafxplus.controls.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/** 本地模拟下单，可用正式表单组件操作，不对外发送订单、附件或验证码。 */
public final class OrderFormExample {
    private OrderFormExample() {}
    static PlusExample example() {
        return new PlusExample("complex-order", "订单工作台", "商品、收货、结算、协作和附件在同一个表单内。可校验、定位、保存草稿或重置。", OrderFormExample::create, OrderFormExample.class, 1);
    }

    //snippet_1:start
    public static Node create() {
        var form=new PlusForm();
        form.setId("order-form");
        form.setLabelWidth(118);
        form.setLabelPosition(PlusForm.LabelPosition.RIGHT);
        form.setStatusIcon(true);
        form.setScrollToError(true);

        var feedback=new Label("本地演示：提交不联网，也不保存验证码。");
        feedback.setId("order-feedback"); feedback.setWrapText(true);
        var events=new Label(); events.setWrapText(true);
        var total=new Label(); total.setId("order-total");
        var approvalRows=new ArrayList<String>();
        var validationCount=new int[]{0};
        form.setOnValidate(event -> events.setText("已产生 "+(++validationCount[0])+" 次字段校验反馈。"));

        section(form,"01　商品与金额");
        var sku=new Autocomplete();
        sku.getEditor().setPromptText("例如：护腕");
        sku.setSuggestionProvider(query -> List.of("护腕支架","便携工具箱","会议套装","黑色工牌").stream()
            .filter(item -> item.contains(query.strip())).toList());
        required(form,"sku","商品",sku,sku.textProperty(),text -> text==null || text.isBlank()?"请输入或选取商品。":null);
        form.setFieldLabelTarget("sku",sku.getEditor());
        var quantity=new PlusInputNumber(); quantity.setBounds(BigDecimal.ONE,BigDecimal.valueOf(99)); quantity.setValue(BigDecimal.ONE);
        var count=link(quantity.valueProperty(),quantity::setValue);
        form.bindField("quantity","采购数量",quantity,count,List.of());
        form.setFieldLabelTarget("quantity",quantity.getEditor());
        var price=new PlusInputNumber(); price.setBounds(BigDecimal.ZERO,new BigDecimal("100000")); price.setPrecision(2); price.setValue(new BigDecimal("199.00"));
        var unitPrice=link(price.valueProperty(),price::setValue);
        form.bindField("price","未税单价",price,unitPrice,List.of());
        form.setFieldLabelTarget("price",price.getEditor());
        var slider=new Slider(0,30,0); slider.setShowTickLabels(true); slider.setMajorTickUnit(10);
        form.bindField("discount","折扣 (%)",slider,slider.valueProperty(),List.of());
        total.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(() ->
            "预计金额：¥ "+safe(count.get()).multiply(safe(unitPrice.get()))
                .multiply(BigDecimal.ONE.subtract(BigDecimal.valueOf(slider.getValue()/100.0)))
                .setScale(2,java.math.RoundingMode.HALF_UP),count,unitPrice,slider.valueProperty()));
        section(form,"02　收货与配送");
        var name=new TextField(); name.setPromptText("收货人姓名");
        required(form,"recipient","收货人",name,name.textProperty(),text -> text.isBlank()?"请输入收货人。":null);
        var phone=new TextField(); phone.setPromptText("6–20 位电话号码");
        required(form,"phone","联系电话",phone,phone.textProperty(),text -> text.matches("[+0-9 ]{6,20}") && text.chars().filter(Character::isDigit).count()>=6
            ?null:"请输入有效电话号码。");
        var area=new Cascader<String>();
        area.setOptions(List.of(new Cascader.Option<>("华东","华东",List.of(new Cascader.Option<>("上海","上海"),new Cascader.Option<>("杭州","杭州"))),
            new Cascader.Option<>("华南","华南",List.of(new Cascader.Option<>("广州","广州"),new Cascader.Option<>("深圳","深圳")))));
        var areaPath=link(area.pathProperty(),items -> { if(items==null||items.isEmpty()) area.clear(); else area.selectValues(items.stream().map(Cascader.Option::value).toList()); });
        required(form,"area","地区",area,areaPath,items -> items==null || items.isEmpty()?"请选择省市。":null);
        var address=new TextArea(); address.setPrefRowCount(2); address.setPromptText("街道、门牌、楼层");
        required(form,"address","详细地址",address,address.textProperty(),text -> text.isBlank()?"请输入详细地址。":null);
        var date=new DatePicker(LocalDate.now().plusDays(2));
        form.bindField("date","到货日期",date,date.valueProperty(),List.of(PlusForm.Rule.sync(d -> d==null || d.isBefore(LocalDate.now())?"不得早于今天。":null,PlusForm.Trigger.CHANGE)));
        var time=new ComboBox<String>(); time.getItems().setAll(List.of(LocalTime.of(9,0).toString(),"13:30","16:00")); time.setValue("09:00");
        form.bindField("time","到货时间",time,time.valueProperty(),List.of());
        var method=new ToggleGroup();
        var ground=new RadioButton("标准配送"); ground.setToggleGroup(method); ground.setUserData("标准配送"); ground.setSelected(true);
        var express=new RadioButton("加急配送"); express.setToggleGroup(method); express.setUserData("加急配送");
        form.bindField("delivery","配送方式",new FlowPane(10,5,ground,express),link(method.selectedToggleProperty(),method::selectToggle),List.of());
        form.setFieldLabelTarget("delivery",ground);
        var receipt=new ToggleSwitch("到货时通知"); receipt.setSelected(true);
        form.bindField("notify","到货通知",receipt,receipt.selectedProperty(),List.of());
        var extras=new CheckBox("需要收货人签字");
        form.bindField("signature","签收要求",extras,extras.selectedProperty(),List.of());

        section(form,"03　结算与协作");
        var billing=new ComboBox<String>(); billing.getItems().setAll("在线付款","对公转账","月结"); billing.setValue("在线付款");
        form.bindField("payment","付款方式",billing,billing.valueProperty(),List.of());
        var invoice=new TextField(); invoice.setPromptText("发票抬头（本地模拟异步重复检查）");
        form.bindField("invoice","发票抬头",invoice,invoice.textProperty(),List.of(PlusForm.Rule.async(text ->
            CompletableFuture.supplyAsync(() -> text.equalsIgnoreCase("重复")?"该抬头已归档，请更换。":null,
                CompletableFuture.delayedExecutor(220,TimeUnit.MILLISECONDS)),PlusForm.Trigger.BLUR)));
        var color=new ColorPicker(Color.STEELBLUE);
        form.bindField("color","项目颜色",color,color.valueProperty(),List.of());
        var priority=new Rate(); priority.setAllowHalf(true); priority.setValue(3);
        form.bindField("priority","紧急程度",priority,priority.valueProperty(),List.of());
        var tags=new PlusInputTag(); tags.setAutomaticColors(true); tags.setMaxTags(8); tags.getTags().add("标准采购");
        form.bindField("tags","订单标签",tags,listLink(tags.getTags(),tags.getTags()::setAll),List.of());
        form.setFieldLabelTarget("tags",tags.getEditor());
        var mention=new MentionArea(); mention.setSuggestions(List.of("采购-林","仓储-王","财务-陈")); mention.getEditor().setPromptText("输入 @ 通知审批人");
        form.bindField("mention","协作说明",mention,mention.getEditor().textProperty(),List.of());
        form.setFieldLabelTarget("mention",mention.getEditor());
        var transfer=new Transfer<String>(); transfer.getItems().setAll("采购负责人","财务主管","仓库主管","客服"); transfer.setChosenItems(List.of("采购负责人"));
        transfer.setFilterable(true); transfer.setPrefHeight(218);
        form.bindField("reviewers","审批人员",transfer,listLink(transfer.getChosenItems(),transfer::setChosenItems),List.of());

        section(form,"04　附件与提交校验");
        var upload=new Upload(); upload.setAutoUpload(false); upload.setSubmitButtonVisible(false);
        upload.setMaxBytes(8L*1024*1024); upload.setMaxFiles(4);
        var attachments=new SimpleObjectProperty<List<Path>>(List.of());
        upload.getEntries().addListener((ListChangeListener<Upload.Entry>) change -> attachments.set(
            upload.getEntries().stream().map(Upload.Entry::getPath).toList()));
        attachments.addListener((obs,before,after) -> {
            if(!upload.getEntries().stream().map(Upload.Entry::getPath).toList().equals(after)) upload.setFiles(after);
        });
        form.bindField("attachments","本地附件",upload,attachments,List.of());
        var otp=new PlusInputOtp(4); otp.setMasked(true); otp.setAccessibleText("演示验证码");
        required(form,"otp","演示验证码",otp,link(otp.codeProperty(),otp::setCode),text -> "1234".equals(text)?null:"请输入演示码 1234。");
        form.setFieldLabelTarget("otp",otp.getCell(0));
        var agreements=new CheckBox("已确认订单内容");
        required(form,"agreement","确认下单",agreements,agreements.selectedProperty(),ok -> Boolean.TRUE.equals(ok)?null:"请确认订单。");
        var multiple=new FlowPane(7,6);
        var rowId=new int[]{0};
        var add=button("order-add-note","添加附加说明",() -> {
            String id="note-"+(++rowId[0]); approvalRows.add(id);
            var note=new TextField(); note.setPromptText("可填写包装、到货或售后要求");
            form.bindField(id,"附加说明 "+rowId[0],note,note.textProperty(),List.of());
            form.scrollToField(id); note.requestFocus();
        });
        var remove=button("order-remove-note","移除最后一条说明",() -> { if(!approvalRows.isEmpty()) form.removeField(approvalRows.removeLast()); });
        multiple.getChildren().addAll(add,remove);
        var actions=new FlowPane(8,6,
            button("order-submit","模拟提交",() -> form.validateAsync().thenAccept(ok -> {
                if (!ok) { feedback.setText("尚未提交："+form.getErrors().size()+" 项需要修改。"); return; }
                feedback.setText("模拟下单成功｜"+sku.getText()+"｜"+safe(count.get())+" 件｜"+total.getText()+"｜附件 "+attachments.get().size()+" 项");
            })),
            button("order-reset","整单重置",() -> { form.reset(); feedback.setText("已恢复本地草稿基准。"); }),
            button("order-draft","记为草稿基准",() -> { form.captureInitialValues(form.getFieldIds().stream().filter(id -> !id.equals("otp") && !id.equals("agreement")).toArray(String[]::new)); feedback.setText("基准已更新（不含验证码和确认状态）。"); }),
            button("order-validate-recipient","校验收货人",() -> form.validateFieldAsync("recipient").thenAccept(ok -> feedback.setText(ok?"收货人有效。":"收货人未通过校验。"))),
            button("order-clear","清除校验结果",() -> { form.clearValidation(); feedback.setText("已清除反馈，输入未改变。"); }),
            button("order-scroll","定位验证码",() -> form.focusField("otp")),
            button("order-inspect","检查字段",() -> feedback.setText("已登记 "+form.getFieldContexts().size()+" 个字段。商品字段状态："+form.getFieldContext("sku").status().get())));
        var bottomStatus=new Label();
        bottomStatus.setWrapText(true);
        bottomStatus.textProperty().bind(feedback.textProperty());
        var bottom=new FlowPane(8,6,
            button("order-bottom-submit","模拟提交",() -> ((Button)actions.lookup("#order-submit")).fire()),
            button("order-bottom-reset","整单重置",() -> ((Button)actions.lookup("#order-reset")).fire()));
        var heading=new Label("采购订单　•　单据编辑"); heading.getStyleClass().add("title-3");
        return new VBox(11,heading,feedback,total,actions,form,multiple,bottom,bottomStatus,events);
    }
    //snippet_1:end

    private static BigDecimal safe(BigDecimal n) { return n==null ? BigDecimal.ZERO : n; }
    private static void section(PlusForm form,String name) { var label=new Label(name); label.getStyleClass().add("title-4"); form.getChildren().add(label); }
    private static Button button(String id,String label,Runnable action) {
        var button=new Button(label); button.setId(id); button.setOnAction(event -> action.run()); return button;
    }
    private static <T> void required(PlusForm form,String id,String label,Node node,Property<T> p,Function<T,String> check) {
        form.bindField(id,label,node,p,List.of(PlusForm.Rule.sync(check,PlusForm.Trigger.BLUR)));
        form.setFieldAppearance(id,new PlusForm.Appearance(null,null,true,null,null,null));
    }
    private static <T> SimpleObjectProperty<T> link(ObservableValue<T> source,Consumer<T> writer) {
        var model=new SimpleObjectProperty<>(source.getValue());
        source.addListener((obs,old,next) -> { if(!java.util.Objects.equals(next,model.get())) model.set(next); });
        model.addListener((obs,old,next) -> { if(!java.util.Objects.equals(next,source.getValue())) writer.accept(next); });
        return model;
    }
    private static <T> SimpleObjectProperty<List<T>> listLink(ObservableList<T> source,Consumer<List<T>> writer) {
        var model=new SimpleObjectProperty<>(List.copyOf(source));
        source.addListener((ListChangeListener<T>) change -> model.set(List.copyOf(source)));
        model.addListener((obs,old,next) -> { if(!source.equals(next)) writer.accept(next); });
        return model;
    }
}
