package io.github.aevorineon.atlantafxpuls.samples;

import io.github.aevorineon.atlantafxpuls.controls.*;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javafx.beans.binding.Bindings;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

/** 原生选择控件的可操作示例，不使用外部服务。 */
public final class ChoiceExamples {
    private ChoiceExamples() {}

    public static Node create(String id) {
        return switch (id) {
            case "autocomplete" -> autocomplete();
            case "cascader" -> cascader();
            case "mention" -> mention();
            case "rate" -> rate();
            case "transfer" -> transfer();
            default -> throw new IllegalArgumentException("Unknown choice example: "+id);
        };
    }

    private static VBox sample(String title,String guidance,Node... content) {
        var heading=new Label(title);
        heading.getStyleClass().add("puls-choice-heading");
        var hint=new Label(guidance);hint.setWrapText(true);
        var box=new VBox(10,heading,hint);
        box.getChildren().addAll(content);
        return box;
    }
    private static Node autocomplete() {
        var sync=new Autocomplete();
        sync.getEditor().setPromptText("例如：Bei、Hong 或 北");
        sync.setSuggestions(List.of("Beijing 北京","Shanghai 上海","Hangzhou 杭州","Hong Kong 香港","Nanjing 南京","Guangzhou 广州"));
        sync.setSuggestOnEmpty(true);
        var current=new Label("尚未选择");
        sync.setOnSuggestionSelected(e->current.setText("已选择 "+e.getSuggestion()));
        var async=new Autocomplete();
        async.getEditor().setPromptText("模拟异步检索，例如 a、ja");
        async.setDebounce(Duration.millis(220));
        async.setAsyncSuggestionProvider(query -> CompletableFuture.supplyAsync(
            ()->List.of("Java","JavaFX","Gradle","Cascader","Kotlin","Maven").stream()
                .filter(text->text.toLowerCase(java.util.Locale.ROOT).contains(query.toLowerCase(java.util.Locale.ROOT))).toList(),
            CompletableFuture.delayedExecutor(220,TimeUnit.MILLISECONDS)));
        var status=new Label();
        status.textProperty().bind(Bindings.when(async.loadingProperty()).then("正在查找本地模拟数据").otherwise("快速改变输入，旧结果不会覆盖新查询。"));
        return sample("自动补全","上下键选择候选，Enter 确认，Esc 关闭。",
            new Label("本地建议"),sync,current,new Label("防抖和异步建议"),async,status);
    }
    private static Node cascader() {
        var control=new Cascader<String>();
        control.setOptions(List.of(
            new Cascader.Option<>("east","华东",List.of(
                new Cascader.Option<>("jiangsu","江苏",List.of(new Cascader.Option<>("nj","南京"),new Cascader.Option<>("sz","苏州"))),
                new Cascader.Option<>("shanghai","上海"))),
            new Cascader.Option<>("south","华南",List.of(new Cascader.Option<>("gz","广州"),new Cascader.Option<>("sz2","深圳"))),
            new Cascader.Option<>("offline","暂停配送",List.of(),true)));
        var status=new Label("尚未选择");
        status.textProperty().bind(Bindings.createStringBinding(
            ()->"路径："+control.getPath().stream().map(Cascader.Option::label).reduce((a,b)->a+" / "+b).orElse("—")+
                "；值："+java.util.Objects.toString(control.getValue(),"—"),control.pathProperty(),control.valueProperty()));
        var branch=new CheckBox("中间层也可作为最终值");control.allowBranchSelectionProperty().bind(branch.selectedProperty());
        var reset=new Button("清空");reset.setOnAction(e->control.clear());
        var preset=new Button("预设江苏 / 南京");preset.setOnAction(e->control.selectValues(List.of("east","jiangsu","nj")));
        return sample("多级选择","分层选取配送地址，切换上一级时旧下级会清除。",control,new HBox(8,branch,preset,reset),status);
    }
    private static Node mention() {
        var mention=new Mention();
        mention.setTriggers('@','#');
        mention.setSuggestions(List.of("alice","bob","陈晓","release","设计组"));
        var insert=new Button("载入含标点的草稿");
        insert.setOnAction(e->{
            String draft="同步给 (@al)，然后标记 #release。";
            mention.setText(draft);mention.getEditor().requestFocus();
            mention.getEditor().positionCaret(draft.indexOf(')'));
        });
        var picked=new Label("尚未插入");
        mention.setOnSuggestionSelected(e->picked.setText("已插入 "+e.getSuggestion()));
        return sample("在文本中提及成员","支持 @ 和 #；按 Enter 替换当前词，不修改括号、标点或其它内容。",mention,insert,picked);
    }
    private static Node rate() {
        var score=new Rate();
        var shapes=new ComboBox<Rate.Shape>();
        shapes.getItems().setAll(Rate.Shape.values()); shapes.setValue(Rate.Shape.STAR);
        score.glyphShapeProperty().bind(shapes.valueProperty());
        var half=new CheckBox("半格");half.setSelected(true);score.allowHalfProperty().bind(half.selectedProperty());
        var readonly=new CheckBox("只读");score.readOnlyProperty().bind(readonly.selectedProperty());
        var text=new Label();text.textProperty().bind(Bindings.format("评分：%.1f / 5",score.valueProperty()));
        score.setValue(3.5);
        var custom=new Rate(4);custom.setGlyphFactory(i->new Label("◆"));custom.setValue(2);
        return sample("可替换评分图案","试试星星、爱心、钻石、圆点和点赞，也可以提供每格新的 JavaFX 节点。方向键调整分数。",
            new HBox(8,shapes,half,readonly),score,text,new Label("自定义 JavaFX 图案"),custom);
    }
    private static Node transfer() {
        var selection=new Transfer<String>();
        selection.getItems().setAll("图片","剪贴板","全局搜索","待办","只读系统项","预览","脚本日志");
        selection.setChosenItems(List.of("剪贴板"));
        selection.setDisabledItems("只读系统项"::equals);
        var filterable=new CheckBox("显示筛选输入");filterable.setSelected(true);
        selection.filterableProperty().bind(filterable.selectedProperty());
        selection.setTitles("可用插件","已启用插件");
        var status=new Label();
        status.textProperty().bind(Bindings.createStringBinding(
            ()->"已启用："+String.join("、",selection.getChosenItems()),selection.getChosenItems()));
        return sample("双栏穿梭框","多选后点击方向箭头、双击或按 Enter；禁用项不能移动。",filterable,selection,status);
    }
}
