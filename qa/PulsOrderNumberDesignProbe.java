/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.*;
import io.github.aevorineon.atlantafxpuls.samples.OrderFormExample;
import java.math.BigDecimal;
import javafx.animation.PauseTransition;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 检查订单行字形坐标以及数字输入只由一个控件外围绘制边框。 */
public final class PulsOrderNumberDesignProbe extends Application {
    private boolean passed;
    private PulsForm form;
    private PulsInputNumber number;
    private Stage stage;
    @Override public void start(Stage stage) {
        this.stage=stage;
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var order=OrderFormExample.create();
        form=(PulsForm)order.lookup("#order-form");
        number=new PulsInputNumber();
        var viewport=new ScrollPane(new VBox(15,number,order));
        viewport.setFitToWidth(true);
        var s=new Scene(viewport,840,660);
        PulsStyles.install(s);
        stage.setScene(s); stage.show();
        later(() -> {
            geometry();
            frame();
            number.setControlsPosition(PulsInputNumber.ControlsPosition.RIGHT);
            stage.setWidth(490);
            setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
            later(() -> {
                geometry();
                frame();
                check(number.lookup(".puls-number-stepper")!=null,"右侧按钮真实出现");
                number.setControlsPosition(PulsInputNumber.ControlsPosition.HIDDEN);
                later(() -> {
                    frame();
                    check(number.lookup(".puls-number-plus")==null,"隐藏控件不占位");
                    numeric();
                });
            });
        });
    }
    private void geometry() {
        for(String id : java.util.List.of("delivery","notify","signature","agreement")) {
            var f=form.getFieldContext(id);
            Node labelGlyph=text(f.label(),f.label().getText());
            Node target=f.label().getLabelFor();
            Node controlGlyph=target.lookupAll(".text").stream().filter(n -> n instanceof Text t && !t.getText().isBlank()).findFirst().orElse(target);
            double gap=Math.abs(center(labelGlyph)-center(controlGlyph));
            System.out.printf("row %s: label %.1f / control %.1f (delta %.1f)%n",id,center(labelGlyph),center(controlGlyph),gap);
            check(gap <= 2.0,id+" 标签与单选/复选/开关字形未垂直居中: "+gap);
        }
    }
    private void frame() {
        check(number.getBorder()!=null,"单一外框由数字输入容器绘制");
        var editor=number.getEditor();
        check(editor.getBorder()==null || editor.getBorder().getStrokes().stream().allMatch(s -> s.getWidths().getLeft()==0),"内编辑器不再绘制原生边框");
        check(editor.getBackground()==null || editor.getBackground().getFills().stream().allMatch(f->f.getFill().equals(Color.TRANSPARENT)),"内部编辑器透明、无原生底框");
    }
    private void numeric() {
        number.setBounds(BigDecimal.ZERO,BigDecimal.TEN);
        number.setStep(new BigDecimal("0.25"));
        number.setStepStrictly(true);
        number.setPrecision(2);
        number.getEditor().setText("0.38");
        check(number.commit()&&number.getValue().equals(new BigDecimal("0.50")),"键入小数按步进和精度提交");
        number.increment();
        check(number.getValue().equals(new BigDecimal("0.75")),"步进加一档");
        number.getEditor().setText("-");
        check(!number.commit()&&number.isInvalid()&&number.getValue().equals(new BigDecimal("0.75")),"非法草稿保留上次有效模型");
        number.setValueOnClear(new BigDecimal("1.25"));
        number.getEditor().clear();
        check(number.commit()&&number.getValue().equals(new BigDecimal("1.25")),"清空后可配置恢复值");
        number.setValue(BigDecimal.TEN);
        number.increment();
        check(number.getValue().compareTo(BigDecimal.TEN)==0,"上限不被按钮穿透");
        number.setTextAlignment(HPos.RIGHT);
        number.focus();
        later(() -> {
            check(number.getEditor().isFocused() && number.getEditor().getAlignment()==Pos.CENTER_RIGHT,
                "真实键盘焦点和文本右对齐");
            frame();
            number.blur();
            later(() -> {
                check(!number.getEditor().isFocused(),"原生编辑器实际失焦");
                check(form.focusField("agreement") && stage.getScene().getFocusOwner()==form.getField("agreement"),
                    "表单焦点进入实际确认复选框");
                passed=true;
                System.out.println("PASS 订单四行字形与布局、数字单一边框/模式、暗色窄窗、步进舍入、清空策略与焦点");
                stage.close(); Platform.exit();
            });
        });
    }
    private static Node text(Label label,String caption) {
        return label.lookupAll(".text").stream().filter(n -> n instanceof Text t && caption.equals(t.getText())).findFirst().orElseThrow();
    }
    private static double center(Node n){var b=n.localToScene(n.getLayoutBounds());return (b.getMinY()+b.getMaxY())/2;}
    private static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
    private static void later(Runnable r){var p=new PauseTransition(Duration.millis(400));p.setOnFinished(e->{try{r.run();}catch(Throwable t){t.printStackTrace();Platform.exit();}});p.play();}
    @Override public void stop(){if(!passed)System.exit(1);}
    public static void main(String[] args){launch(args);}
}
