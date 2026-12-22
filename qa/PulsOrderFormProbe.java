/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.Cascader;
import io.github.aevorineon.atlantafxpuls.controls.PulsForm;
import io.github.aevorineon.atlantafxpuls.controls.PulsInputNumber;
import io.github.aevorineon.atlantafxpuls.controls.PulsInputOtp;
import io.github.aevorineon.atlantafxpuls.controls.PulsStyles;
import io.github.aevorineon.atlantafxpuls.samples.OrderFormExample;
import java.math.BigDecimal;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 真实窗体检查订单的错误定位、动态字段、模拟提交和草稿恢复。 */
public final class PulsOrderFormProbe extends Application {
    private boolean passed;
    private Stage stage;
    private PulsForm form;
    private ScrollPane scroll;
    private Node page;
    @Override public void start(Stage stage) {
        this.stage=stage;
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        page=OrderFormExample.create();
        form=(PulsForm)page.lookup("#order-form");
        scroll=new ScrollPane(page); scroll.setFitToWidth(true);
        var scene=new Scene(scroll,890,680); PulsStyles.install(scene);
        stage.setScene(scene); stage.show();
        later(this::invalid);
    }
    private void invalid() {
        check(form.getFieldIds().size()>=21,"真实登记足够的业务字段");
        fire("order-submit");
        later(this::fill);
    }
    @SuppressWarnings("unchecked")
    private void fill() {
        check(status().contains("尚未提交") && form.getErrors().containsKey("recipient"),"无效订单真实拦截");
        fire("order-clear");
        check(form.getErrors().isEmpty(),"清空校验结果");
        ((io.github.aevorineon.atlantafxpuls.controls.Autocomplete)form.getField("sku")).setText("护腕支架");
        ((TextField)form.getField("recipient")).setText("测试收货人");
        ((TextField)form.getField("phone")).setText("13500000000");
        check(((Cascader<String>)form.getField("area")).selectValues(List.of("华东","上海")),"可选真实地区叶节点");
        ((TextArea)form.getField("address")).setText("测试街道 1 号");
        ((PulsInputNumber)form.getField("quantity")).setValue(BigDecimal.valueOf(3));
        check(((Label)page.lookup("#order-total")).getText().contains("597.00"),"改变采购数量实时重算总价");
        fire("order-draft");
        ((TextField)form.getField("recipient")).setText("临时名称");
        fire("order-reset");
        check(((TextField)form.getField("recipient")).getText().equals("测试收货人"),"重置使用保存的草稿值");
        fire("order-add-note");
        check(form.getFieldIds().contains("note-1"),"动态字段已加入");
        fire("order-remove-note");
        check(!form.getFieldIds().contains("note-1"),"动态字段已移除");
        scroll.setVvalue(0); fire("order-scroll");
        later(() -> {
            var otp=(PulsInputOtp)form.getField("otp");
            check(scroll.getVvalue()>0.35 && stage.getScene().getFocusOwner()==otp.getCell(0),"定位滚动并实际聚焦验证码");
            otp.setCode("1234");
            ((CheckBox)form.getField("agreement")).setSelected(true);
            fire("order-bottom-submit");
            later(() -> {
                check(status().contains("模拟下单成功") && status().contains("护腕支架"),"有效订单真的执行模拟提交");
                passed=true;
                System.out.println("PASS 真实订单表单：拒绝/逐项清空、地区、金额、草稿、动态字段、滚动焦点、异步模拟提交");
                stage.close(); Platform.exit();
            });
        });
    }
    private void fire(String id){ ((Button)page.lookup("#"+id)).fire(); }
    private String status(){return ((Label)page.lookup("#order-feedback")).getText();}
    private static void check(boolean ok,String detail){if(!ok)throw new AssertionError(detail);}
    private static void later(Runnable task){
        var pause=new PauseTransition(Duration.millis(480));
        pause.setOnFinished(e->{try{task.run();}catch(Throwable ex){ex.printStackTrace();Platform.exit();}});
        pause.play();
    }
    @Override public void stop(){if(!passed) System.exit(1);}
    public static void main(String[] args){launch(args);}
}
