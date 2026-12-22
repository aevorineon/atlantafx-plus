/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxpuls.controls.Cascader;
import io.github.aevorineon.atlantafxpuls.controls.Mention;
import io.github.aevorineon.atlantafxpuls.samples.ChoiceDocExamples;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

public class ChoiceLayoutProbe extends Application {
    private final StackPane root=new StackPane();
    private Stage stage;
    private boolean passed;
    private int count;
    @Override public void start(Stage window){
        stage=window;stage.setScene(new Scene(root,810,580));stage.show();stage.requestFocus();
        next(this::mountExamples);
    }
    private void mountExamples() {
        for(String group:List.of("autocomplete","cascader","mention","rate","transfer"))
            for(var sample:ChoiceDocExamples.examples(group)){
                Node page=sample.preview().get();mount(page);count++;
                if(group.equals("transfer") && sample.id().equals("virtual-scroll")) {
                    var transfer=(io.github.aevorineon.atlantafxpuls.controls.Transfer<?>)page.lookup(".puls-transfer");
                    var list=transfer.getAvailableList();
                    need(list.getItems().size()==10000&&list.getFixedCellSize()==28
                        &&list.lookupAll(".list-cell").size()<100,"穿梭列表未保持实际虚拟化与配置行高");
                }
            }
        need(count==45,"缺少可执行样例："+count);
        var picker=new Cascader<String>();
        var old=new CompletableFuture<List<Cascader.Option<String>>>();
        var live=new CompletableFuture<List<Cascader.Option<String>>>();
        picker.setOptions(List.of(new Cascader.Option<>("old","旧")));
        picker.setPanelMode(true);
        var header=new Label("探针页首");var footer=new Label("探针页尾");
        picker.setPanelChrome(header,footer);
        picker.setBranchLoader(row->new java.util.HashSet<>(List.of("old","new")).contains(row.value()),row->row.value().equals("old")?old:live);
        mount(picker);
        picker.selectValues(List.of("old"));
        need(picker.isLoadingBranch()&&picker.getValue()==null,"加载前不允许把空分支当叶");
        picker.setOptions(List.of(new Cascader.Option<>("new","新")));
        picker.selectValues(List.of("new"));
        old.complete(List.of(new Cascader.Option<>("stale","过期")));
        live.complete(List.of(new Cascader.Option<>("A","一"),new Cascader.Option<>("B","二")));
        next(()->{
            need(picker.findPaths("过期",15).isEmpty()&&!picker.isLoadingBranch()&&picker.findPaths("二",15).size()==1,"旧响应污染了新选项树");
            need(header.getScene()==stage.getScene()&&footer.getScene()==stage.getScene(),"页首/页尾未嵌在真实常驻面板");
            picker.selectValues(List.of("new","A"));picker.acceptCurrentPath();
            picker.selectValues(List.of("new","B"));picker.acceptCurrentPath();
            need(picker.displayAcceptedPaths(true).size()==1&&picker.getAcceptedPaths().size()==2,"父级摘要不应修改完整选中路径");
            picker.setOptions(List.of(new Cascader.Option<>("large","大目录",java.util.stream.IntStream.range(0,20000)
                .mapToObj(i->new Cascader.Option<>("record-"+i,"记录 "+i)).toList())));
            picker.selectValues(List.of("large"));root.applyCss();root.layout();
            var large=picker.lookupAll(".list-view").stream().filter(node->node instanceof ListView<?> list&&list.getItems().size()==20000).findFirst().orElseThrow();
            need(large.lookupAll(".list-cell").size()<100,"虚拟面板挂载了过多单元格");
            readonlyMention();
        });
    }
    private void readonlyMention(){
        var mention=new Mention();
        mention.setSuggestions(List.of("陈一"));
        mount(mention);mention.getEditor().requestFocus();
        next(()->{
            mention.setText("请联系 @陈");mention.getEditor().end();
            next(()->{
                need(mention.isSuggestionsShowing(),"切换只读前应有实际建议弹层");
                mention.getEditor().setEditable(false);
                press(mention.getEditor(),KeyCode.DOWN);press(mention.getEditor(),KeyCode.ENTER);
                need(!mention.isSuggestionsShowing()&&mention.getText().equals("请联系 @陈"),
                    "只读应关闭弹层且禁止建议重写文本");
                mention.setText("宿主通过模型更新");
                need(mention.getText().equals("宿主通过模型更新"),"只读不能阻止外部模型");
                multiline();
            });
        });
    }
    private void multiline(){
        var mention=new io.github.aevorineon.atlantafxpuls.controls.MentionArea();
        mention.setSuggestions(List.of("陈一","白羽"));
        mount(mention);
        mention.getEditor().requestFocus();
        next(()->{
            var text="第一行\n请 @陈\n第三行";
            mention.getEditor().setText(text);
            mention.getEditor().positionCaret(text.indexOf("陈")+1);
            next(()->{
                need(mention.isSuggestionsShowing(),"多行弹层未开启");
                press(mention.getEditor(),KeyCode.ENTER);
                need(mention.getEditor().getText().equals("第一行\n请 @陈一\n第三行"),"提及修改其他行");
                passed=true;
                System.out.println("CHOICE REVIEW PASS "+count+" native examples; lazy branch and stale generation; real panel header/footer and virtualized 20000 rows; non-mutating checked strategy; virtualized Transfer 10000 items; readonly Mention keeps text/model contract; multiline Mention preserves adjacent lines");
                Platform.exit();
            });
        });
    }
    private void mount(Node node){root.getChildren().setAll(node);root.applyCss();root.layout();}
    private void next(Runnable task){
        var wait=new PauseTransition(Duration.millis(450));
        wait.setOnFinished(e->{try{task.run();}catch(Throwable t){t.printStackTrace();Platform.exit();}});
        wait.play();
    }
    private static void press(Node node,KeyCode key){Event.fireEvent(node,new KeyEvent(KeyEvent.KEY_PRESSED,"","",key,false,false,false,false));}
    private static void need(boolean truth,String error){if(!truth)throw new AssertionError(error);}
    @Override public void stop(){if(!passed)System.exit(1);}
    public static void main(String[] args){launch(args);}
}
