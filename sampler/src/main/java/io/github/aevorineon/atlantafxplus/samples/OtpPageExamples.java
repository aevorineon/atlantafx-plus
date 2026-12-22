package io.github.aevorineon.atlantafxplus.samples;
import io.github.aevorineon.atlantafxplus.controls.PlusInputOtp;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
import java.util.function.*;
final class OtpPageExamples {
    static List<PlusExample> examples() {
        return List.of(e("basic","基础用法","输入验证码，完成事件不回显内容。",1,OtpPageExamples::basic),
            e("custom-length","长度","切换长度保留前缀。",2,OtpPageExamples::length),
            e("types","外观","轮廓、填充、下划线。",3,OtpPageExamples::types),
            e("sizes","尺寸","小、常规、大三个可编辑输入。",4,OtpPageExamples::sizes),
            e("disabled","禁用与只读","两种状态保留已设置值。",5,OtpPageExamples::disabled),
            e("mask","遮蔽","PasswordField 隐藏字符。",6,OtpPageExamples::mask),
            e("separator","分隔节点","自定义位之间的 JavaFX 节点。",7,OtpPageExamples::separator),
            e("validator","字符规则","前三位字母，后三位数字。",8,OtpPageExamples::validator));
    }
    private static PlusExample e(String id,String title,String summary,int marker,Supplier<Node> preview) {
        return new PlusExample(id,title,summary,preview,OtpPageExamples.class,marker);
    }
    //snippet_1:start
    private static Node basic() {
        var otp=new PlusInputOtp(); otp.setAccessibleText("身份验证短码");
        var done=new Label("等待录入");
        otp.setOnGroupFocus(() -> done.setText("已进入短码组。"));
        otp.setOnComplete(code -> done.setText("已录入 "+code.codePointCount(0,code.length())+" 位。"));
        otp.setOnChange(code -> done.setText("已离开短码组，长度为 "+code.codePointCount(0,code.length())+"。"));
        return new VBox(8,otp,done);
    }
    //snippet_1:end
    //snippet_2:start
    private static Node length() {
        var otp=new PlusInputOtp(4); otp.setCode("0327"); var sizes=new ChoiceBox<Integer>(); sizes.getItems().setAll(4,6,8); sizes.setValue(4);
        sizes.valueProperty().addListener((o,old,next)->otp.setLength(next)); return new VBox(8,sizes,otp);
    }
    //snippet_2:end
    //snippet_3:start
    private static Node types() {
        var box=new VBox(8);
        for(var type:PlusInputOtp.Variant.values()) { var otp=new PlusInputOtp(4); otp.setVariant(type); box.getChildren().add(new HBox(8,new Label(type.name()),otp)); }
        return box;
    }
    //snippet_3:end
    //snippet_4:start
    private static Node sizes() {
        var box=new VBox(8);
        for(var size:PlusInputOtp.Size.values()) { var otp=new PlusInputOtp(4); otp.setSize(size); box.getChildren().add(new HBox(8,new Label(size.name()),otp)); }
        return box;
    }
    //snippet_4:end
    //snippet_5:start
    private static Node disabled() {
        var first=new PlusInputOtp(4); first.setCode("0345"); first.setDisable(true);
        var second=new PlusInputOtp(4); second.setCode("0004"); second.setReadOnly(true);
        return new VBox(8,new HBox(8,new Label("禁用"),first),new HBox(8,new Label("只读"),second));
    }
    //snippet_5:end
    //snippet_6:start
    private static Node mask() {
        var otp=new PlusInputOtp(4); otp.setCode("0327"); otp.setMasked(true);
        var mask=new CheckBox("遮蔽"); mask.setSelected(true); mask.selectedProperty().addListener((o,old,next)->otp.setMasked(next)); return new VBox(8,otp,mask);
    }
    //snippet_6:end
    //snippet_7:start
    private static Node separator() {
        var simple=new PlusInputOtp(4); simple.setSeparator(() -> new Label("·"));
        var paired=new PlusInputOtp(6); paired.setIndexedSeparator(index -> index%2==1?new Label("—"):null);
        return new VBox(8,simple,paired,new Label("每两位的分隔符不参与输入值。"));
    }
    //snippet_7:end
    //snippet_8:start
    private static Node validator() {
        var otp=new PlusInputOtp(6); otp.setValidator((point,index)->index<3?Character.isLetter(point.codePointAt(0)):Character.isDigit(point.codePointAt(0)));
        var status=new Label("例如 AbC007"); status.textProperty().bind(otp.completeProperty().map(done->done?"六位格式正确":"前三位字母、后三位数字")); return new VBox(8,otp,status);
    }
    //snippet_8:end
}
