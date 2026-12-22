/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxplus.controls.*;
import io.github.aevorineon.atlantafxplus.samples.ChoiceExamples;
import io.github.aevorineon.atlantafxplus.samples.ChoiceDocExamples;
import javafx.stage.Popup;
import javafx.stage.Window;
import java.util.List;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.AccessibleAction;
import javafx.scene.AccessibleAttribute;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

public class ChoiceControlsProbe extends Application {
    private final StackPane root=new StackPane();
    private Stage stage;
    private boolean passed;
    private int docCount;

    @Override public void start(Stage window) {
        this.stage=window;
        var scene=new Scene(root,950,630);
        var css=Autocomplete.class.getResource("choices.css");
        if(css!=null)scene.getStylesheets().add(css.toExternalForm());
        root.setStyle("-color-bg-default: white; -color-border-default:#cbcdd0; -color-accent-emphasis:#176bca;"
            + "-color-fg-muted:#485360; -color-warning-emphasis:#ad6500;");
        stage.setScene(scene);stage.show();stage.requestFocus();
        pulse(this::shortChecks);
    }
    private void shortChecks() {
        for(var id:List.of("autocomplete","cascader","mention","rate","transfer")) {
            var page=ChoiceExamples.create(id); mount(page);
            check(page.getBoundsInParent().getWidth()>0,"empty example "+id);
            var examples=ChoiceDocExamples.examples(id);
            check(examples.size()>=5,"缺少文档示例 "+id);
            for (var example:examples) {
                var card=example.preview().get(); mount(card);
                check(card.getBoundsInParent().getWidth()>0,"未渲染示例 "+example.id());
                docCount++;
            }
        }
        var tree=new Cascader<String>();
        tree.setOptions(List.of(new Cascader.Option<>("A","A",List.of(new Cascader.Option<>("A1","A1"))),
            new Cascader.Option<>("B","B",List.of(new Cascader.Option<>("B1","B1"))),
            new Cascader.Option<>("X","X",List.of(),true)));
        mount(tree);
        check(tree.selectValues(List.of("A","A1")) && "A1".equals(tree.getValue()),"cascader leaf");
        check(!tree.selectValues(List.of("X")) && "A1".equals(tree.getValue()),"disabled cascader must preserve path");
        @SuppressWarnings("unchecked") var parent=(ComboBox<Cascader.Option<String>>)tree.getChildren().getFirst();
        parent.getSelectionModel().select(1);
        check(tree.getPath().size()==1 && tree.getValue()==null,"ancestor clears child");
        tree.setAllowBranchSelection(true);
        check("B".equals(tree.getValue()),"optional branch value");
        check(tree.acceptCurrentPath()&&!tree.acceptCurrentPath(),"去重同路径");
        check(tree.selectValues(List.of("A","A1")) && tree.acceptCurrentPath(),"可确认第二条独立路径");
        check(tree.getAcceptedPaths().size()==2 && tree.findPaths("A / A1",5).equals(List.of(List.of("A","A1")))
            && tree.findPaths("X",5).isEmpty(),"可搜索完整路径，排除禁用");
        tree.clear();
        check(tree.getAcceptedPaths().size()==2 && tree.removeAcceptedPath(tree.getAcceptedPaths().getFirst())
            && tree.getAcceptedPaths().size()==1,"清空浏览不删除已确认条目");
        var rate=new Rate(4);rate.setGlyphShape(Rate.Shape.HEART);rate.setAllowHalf(true);
        mount(rate);
        var button=(Button)rate.getChildren().getFirst();
        press(button,KeyCode.RIGHT);
        check(rate.getValue()==.5 && ((Double)rate.queryAccessibleAttribute(AccessibleAttribute.VALUE))==.5,"key half step/accessibility");
        rate.setGlyphFactory(i->new Label("◆"));
        check(button.getGraphic().lookup(".label")!=null,"custom graphic");
        var graphic=(javafx.scene.layout.Region)button.getGraphic();
        rate.setGlyphSize(38);root.layout();
        check(graphic.getPrefWidth()==38,"应调整实际评分图标宽度");
        rate.setReadOnly(true);rate.executeAccessibleAction(AccessibleAction.INCREMENT);
        check(rate.getValue()==.5,"read-only intercept accessibility write");
        var transfer=new Transfer<String>();
        transfer.getItems().setAll("A","B","system");transfer.setDisabledItems("system"::equals);
        mount(transfer);
        transfer.getAvailableSelectionModel().select(0);
        transfer.getAvailableSelectionModel().select(2);
        press(transfer.lookup(".plus-transfer-available"),KeyCode.ENTER);
        check(transfer.getChosenItems().equals(List.of("A")),"enter moves enabled rows only");
        transfer.setTargetOrder(Transfer.TargetOrder.UNSHIFT);
        transfer.moveToChosen(List.of("B","system"));
        check(transfer.getChosenItems().equals(List.of("B","A")),"移入首部，过滤禁用项");
        transfer.setTargetOrder(Transfer.TargetOrder.ORIGINAL);
        check(transfer.getChosenItems().equals(List.of("A","B")),"目标列表按数据源恢复顺序");
        var auto=new Autocomplete();
        var header=new Label("建议标题");
        var footer=new Label("建议页脚");
        auto.setPopupHeader(header); auto.setPopupFooter(footer);
        auto.setSuggestionNodeFactory(item->{var l=new Label("岗位："+item);l.setId("probe-choice-row");return l;});
        auto.setSuggestions(List.of("Alpha","Beta","Gamma"));
        mount(auto);auto.getEditor().requestFocus();
        pulse(()-> {
            check(auto.getEditor().isFocused(),"focus editor");
            auto.setText("Bet");auto.getEditor().end();
            pulse(()-> {
                check(auto.isSuggestionsShowing(),"popup opened");
                check(header.getScene()!=null && header.getScene()==footer.getScene()
                    && header.getScene().getWindow() instanceof Popup
                    && header.getScene().getRoot().lookup("#probe-choice-row")!=null,"行、页首、页尾应在实际弹层");
                press(auto.getEditor(),KeyCode.DOWN);press(auto.getEditor(),KeyCode.ENTER);
                check("Beta".equals(auto.getText()) && "Beta".equals(auto.getSelectedSuggestion()),"keyboard choice");
                mention();
            });
        });
    }
    private void mention() {
        var control=new Mention();control.setTriggers('@','#');control.setSuggestions(List.of("alice","release"));
        mount(control);control.getEditor().requestFocus();
        pulse(()->{
            control.setText("通知 (@al)，然后发布。");control.getEditor().positionCaret(control.getText().indexOf(')'));
            pulse(()->{
                check(control.isSuggestionsShowing(),"mention selected token");
                press(control.getEditor(),KeyCode.DOWN);press(control.getEditor(),KeyCode.ENTER);
                check("通知 (@alice)，然后发布。".equals(control.getText()),"mention preserves punctuation");
                control.setWhole(true);
                press(control.getEditor(),KeyCode.BACK_SPACE);
                check("通知 ()，然后发布。".equals(control.getText()),"完整提及删除时保留相邻标点");
                control.setText("未选择 @未知 "); control.getEditor().end();
                press(control.getEditor(),KeyCode.BACK_SPACE);
                check("未选择 @未知".equals(control.getText()),"未确认文本的退格仅删除单字");
                async();
            });
        });
    }
    private void async() {
        var input=new Autocomplete();
        var futures=new HashMap<String,CompletableFuture<List<String>>>();
        input.setDebounce(Duration.millis(15));
        input.setAsyncSuggestionProvider(q->futures.computeIfAbsent(q,k->new CompletableFuture<>()));
        mount(input);input.getEditor().requestFocus();
        pulse(()-> {
            input.setText("old");input.getEditor().end();
            pulse(()-> {
                check(futures.containsKey("old"),"provider called old");
                input.setText("new");input.getEditor().end();
                pulse(()-> {
                    check(futures.containsKey("new"),"provider called current");
                    futures.get("new").complete(List.of("newer"));futures.get("old").complete(List.of("older"));
                    pulse(()-> {
                        press(input.getEditor(),KeyCode.DOWN);press(input.getEditor(),KeyCode.ENTER);
                        check("newer".equals(input.getSelectedSuggestion()),"stale suggestions must not override newer");
                        passed=true;
                        System.out.println("PASS 5 live JavaFX sampler pages and "+docCount+" docs examples; native popup row/header/footer; strict Cascader multi/search; half/size/read-only rate; Transfer ordering and disabled rows; Mention whole deletion; async supersession");
                        stage.close();Platform.exit();
                    });
                });
            });
        });
    }
    private void mount(Node node) { root.getChildren().setAll(node);root.applyCss();root.layout(); }
    private static void press(Node node,KeyCode code) {
        Event.fireEvent(node,new KeyEvent(KeyEvent.KEY_PRESSED,"","",code,false,false,false,false));
    }
    private void pulse(Runnable step) {
        var time=new PauseTransition(Duration.millis(330));
        time.setOnFinished(e->{
            try{step.run();}
            catch(Throwable problem){problem.printStackTrace();stage.close();Platform.exit();}
        });
        time.play();
    }
    private static void check(boolean pass,String message){if(!pass)throw new AssertionError(message);}
    @Override public void stop(){if(!passed)System.exit(1);}
    public static void main(String[] args){launch(args);}
}
