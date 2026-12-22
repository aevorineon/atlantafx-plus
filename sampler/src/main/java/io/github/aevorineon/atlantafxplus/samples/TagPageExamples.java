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
final class TagPageExamples {
    static List<PlusExample> examples() {
        return List.of(
            new PlusExample("basic","基础标签","输入并按 Enter 添加。",TagPageExamples::example1,TagPageExamples.class,1),
            new PlusExample("trigger","切换触发键","按空格添加。",TagPageExamples::example2,TagPageExamples.class,2),
            new PlusExample("max","数量上限","最多可提交三个。",TagPageExamples::example3,TagPageExamples.class,3),
            new PlusExample("collapse","折叠标签","其余项保留，可悬浮查看。",TagPageExamples::example4,TagPageExamples.class,4),
            new PlusExample("disabled","禁用标签","禁用时保持内容和顺序。",TagPageExamples::example5,TagPageExamples.class,5),
            new PlusExample("clearable","清空全部","用清空按钮同时清除全部标签。",TagPageExamples::example6,TagPageExamples.class,6),
            new PlusExample("clear-icon","清除按钮图形","用独立节点替换默认叉号。",TagPageExamples::example7,TagPageExamples.class,7),
            new PlusExample("draggable","拖动排序","拖放会更新模型顺序。",TagPageExamples::example8,TagPageExamples.class,8),
            new PlusExample("delimiter","多种分隔符","分号、逗号、顿号均可提交。",TagPageExamples::example9,TagPageExamples.class,9),
            new PlusExample("size","尺寸","比较三种大小。",TagPageExamples::example10,TagPageExamples.class,10),
            new PlusExample("tag","标签内容工厂","用原生节点绘制图标和名称。",TagPageExamples::example11,TagPageExamples.class,11),
            new PlusExample("prefix-suffix","前缀与后缀","展示标签数实时联动。",TagPageExamples::example12,TagPageExamples.class,12)
        );
    }
    //snippet_1:start
    private static Node example1() {
        return show(tags("AtlantaFX","JavaFX"));
    }
    //snippet_1:end

    //snippet_2:start
    private static Node example2() {
        var i=tags("已有"); i.setTrigger(KeyCode.SPACE); return show(i);
    }
    //snippet_2:end

    //snippet_3:start
    private static Node example3() {
        var i=tags("第一项","第二项"); i.setMaxTags(3); return show(i);
    }
    //snippet_3:end

    //snippet_4:start
    private static Node example4() {
        var i=tags("Java","CSS","Sass","Kotlin"); i.setVisibleTagLimit(2); i.setCollapsedTooltip(true); return show(i);
    }
    //snippet_4:end

    //snippet_5:start
    private static Node example5() {
        var i=tags("测试","审核"); var off=new CheckBox("禁用"); off.setSelected(true); i.disableProperty().bind(off.selectedProperty()); return show(i,off);
    }
    //snippet_5:end

    //snippet_6:start
    private static Node example6() {
        var i=tags("草稿","待审"); i.setClearable(true); return show(i);
    }
    //snippet_6:end

    //snippet_7:start
    private static Node example7() {
        var i=tags("草稿","待审"); i.setClearable(true); i.setClearGraphic(new Label("⌫")); return show(i);
    }
    //snippet_7:end

    //snippet_8:start
    private static Node example8() {
        var i=tags("需求","开发","验收"); i.setDraggable(true); return show(i);
    }
    //snippet_8:end

    //snippet_9:start
    private static Node example9() {
        var i=tags(); i.setDelimiter(Pattern.compile("[,，;；、]")); var paste=new Button("录入示例"); paste.setOnAction(e->i.getEditor().setText("需求、开发；验收，发布,")); return show(i,paste);
    }
    //snippet_9:end

    //snippet_10:start
    private static Node example10() {
        var a=tags("小"); var b=tags("默认"); var c=tags("大"); a.setSize(PlusInputTag.Size.SMALL); c.setSize(PlusInputTag.Size.LARGE); return new VBox(8,a,b,c);
    }
    //snippet_10:end

    //snippet_11:start
    private static Node example11() {
        var i=tags("研发","设计","运营"); i.setTagFactory(v->new HBox(4,new Label("◆"),new Label(v)));
        i.setAutomaticColors(true);
        i.setTagPalette(tag -> tag.equals("研发")
            ? PlusTagPalette.on(javafx.scene.paint.Color.web("#dbeafe"),javafx.scene.paint.Color.web("#70a7e9"))
            : null);
        var automatic=new CheckBox("为其他标签自动配色"); automatic.setSelected(true);
        automatic.selectedProperty().addListener((obs,old,value) -> i.setAutomaticColors(value));
        return new VBox(8,automatic,show(i));
    }
    //snippet_11:end

    //snippet_12:start
    private static Node example12() {
        var i=tags("研发","设计"); var n=new Label(); Runnable update=()->n.setText(i.getTags().size()+" 项"); i.getTags().addListener((javafx.collections.ListChangeListener<String>)c->update.run()); update.run(); i.setAffixes(new Label("#"),n); return show(i);
    }
    //snippet_12:end

    private static PlusInputTag tags(String... values) { var i=new PlusInputTag(); i.getTags().setAll(values); return i; }
    private static Node show(PlusInputTag i, Node... extra) {
        var text=new Label(); text.setWrapText(true); Runnable update=()->text.setText("当前标签："+i.getTags());
        i.getTags().addListener((javafx.collections.ListChangeListener<String>)c->update.run()); update.run();
        var pane=new VBox(8,i,text); pane.getChildren().addAll(extra); return pane;
    }
}
