package io.github.aevorineon.atlantafxplus.samples;

import io.github.aevorineon.atlantafxplus.controls.*;
import java.math.BigDecimal;
import java.text.*;
import java.util.*;
import java.util.regex.Pattern;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

/** Element Plus 文档场景的 JavaFX 版本。 */
final class NumberPageExamples {
    static List<PlusExample> examples() {
        return List.of(
            new PlusExample("basic","基础步进","在输入框中编辑或用增减按钮。",NumberPageExamples::example1,NumberPageExamples.class,1),
            new PlusExample("disabled","禁用输入","禁用时保留已提交值。",NumberPageExamples::example2,NumberPageExamples.class,2),
            new PlusExample("steps","自定义步长","每次增减 2。",NumberPageExamples::example3,NumberPageExamples.class,3),
            new PlusExample("step-strictly","严格步进","输入 7，再按 Enter 观察对齐。",NumberPageExamples::example4,NumberPageExamples.class,4),
            new PlusExample("precision","小数精度","显示两位小数，步长为 0.1。",NumberPageExamples::example5,NumberPageExamples.class,5),
            new PlusExample("size","尺寸","在同一行中比较三种尺寸。",NumberPageExamples::example6,NumberPageExamples.class,6),
            new PlusExample("controlled","控制按钮布局","两侧、右侧和隐藏可实时切换。",NumberPageExamples::example7,NumberPageExamples.class,7),
            new PlusExample("custom","自定义图形","使用自定义 JavaFX 图形。",NumberPageExamples::example8,NumberPageExamples.class,8),
            new PlusExample("with-prefix-suffix","前缀和后缀","货币及计量单位不会写入数值。",NumberPageExamples::example9,NumberPageExamples.class,9),
            new PlusExample("formatter","自定义格式化","支持带分组的美元格式及直接数字输入。",NumberPageExamples::example10,NumberPageExamples.class,10)
        );
    }
    //snippet_1:start
    private static Node example1() {
        return show(value("1"));
    }
    //snippet_1:end

    //snippet_2:start
    private static Node example2() {
        var i=value("2"); var b=new CheckBox("禁用"); b.setSelected(true); i.disableProperty().bind(b.selectedProperty()); return show(i,b);
    }
    //snippet_2:end

    //snippet_3:start
    private static Node example3() {
        var i=value("2"); i.setStep(new BigDecimal("2")); return show(i);
    }
    //snippet_3:end

    //snippet_4:start
    private static Node example4() {
        var i=value("4"); i.setStep(new BigDecimal("2")); i.setStepStrictly(true); return show(i);
    }
    //snippet_4:end

    //snippet_5:start
    private static Node example5() {
        var i=value("1.10"); i.setStep(new BigDecimal("0.1")); i.setPrecision(2); return show(i);
    }
    //snippet_5:end

    //snippet_6:start
    private static Node example6() {
        var a=value("1"); var b=value("2"); var c=value("3"); a.setSize(PlusInputNumber.Size.SMALL); c.setSize(PlusInputNumber.Size.LARGE); return new FlowPane(9,9,a,b,c);
    }
    //snippet_6:end

    //snippet_7:start
    private static Node example7() {
        var i=value("1"); var p=new ChoiceBox<PlusInputNumber.ControlsPosition>(); p.getItems().setAll(PlusInputNumber.ControlsPosition.values()); p.setValue(i.getControlsPosition()); p.valueProperty().addListener((o,old,c)->i.setControlsPosition(c)); return show(i,p);
    }
    //snippet_7:end

    //snippet_8:start
    private static Node example8() {
        var i=value("1"); i.setControlsGraphics(new Label("▲"),new Label("▼")); return show(i);
    }
    //snippet_8:end

    //snippet_9:start
    private static Node example9() {
        var i=value("25"); i.setAffixes(new Label("¥"),new Label("/ 件")); return show(i);
    }
    //snippet_9:end

    //snippet_10:start
    private static Node example10() {
        var i=value("1234.50"); i.setPrecision(2);
        i.setBounds(BigDecimal.ZERO,new BigDecimal("1000000"));
        var format=(DecimalFormat)NumberFormat.getCurrencyInstance(Locale.US); format.setParseBigDecimal(true);
        i.setFormatter(new StringConverter<BigDecimal>() {
            @Override public String toString(BigDecimal value) { return format.format(value); }
            @Override public BigDecimal fromString(String text) {
                if(!text.startsWith("$")) return new BigDecimal(text);
                var at=new ParsePosition(0); var taken=format.parse(text,at);
                if (!(taken instanceof BigDecimal result) || at.getIndex()!=text.length()) throw new NumberFormatException("金额无效");
                return result;
            }
        });
        return show(i,new Label("例如 $1,234.50 或 1234.50。"));
    }
    //snippet_10:end

    private static PlusInputNumber value(String v) { var i=new PlusInputNumber(); i.setValue(new BigDecimal(v)); return i; }
    private static Node show(PlusInputNumber i, Node... extra) {
        var text=new Label(); text.textProperty().bind(i.valueProperty().map(v->"提交值："+v.toPlainString()).orElse("未提交"));
        var pane=new VBox(8,i,text); pane.getChildren().addAll(extra); return pane;
    }
}
