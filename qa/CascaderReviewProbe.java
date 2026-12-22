/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxplus.controls.Cascader;
import javafx.application.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.util.List;

/** 用真实 ComboBox 选择和清空级联路径。 */
public final class CascaderReviewProbe extends Application {
    private static Throwable failure;
    @Override public void start(Stage stage) {
        var picker=new Cascader<String>();
        picker.setOptions(List.of(new Cascader.Option<>("alpha","甲",List.of(new Cascader.Option<>("beta","乙"))),
            new Cascader.Option<>("disabled","停用",List.of(),true)));
        stage.setScene(new Scene(new VBox(picker),360,260));stage.show();
        Platform.runLater(()->{
            try{
                picker.setAllowBranchSelection(false);
                picker.setCheckOnClick(true);
                var first=(ComboBox<?>)picker.getChildren().getFirst();
                first.getSelectionModel().select(0);
                need(picker.getAcceptedPaths().isEmpty(),"仅叶子时不能收录父级");
                ((ComboBox<?>)picker.getChildren().get(1)).getSelectionModel().select(0);
                need(picker.getAcceptedPaths().size()==1,"选择有效叶子立即确认");
                picker.setClearGraphic(new Label("⌫"));
                ((Button)picker.getChildren().getLast()).fire();
                need(picker.getPath().isEmpty()&&picker.getAcceptedPaths().size()==1,"清空仅改变未提交浏览");
                ((ComboBox<?>)picker.getChildren().getFirst()).getSelectionModel().select(1);
                need(picker.getPath().isEmpty()&&picker.getAcceptedPaths().size()==1,"禁用项不可确认");
                exerciseLazy(stage,picker);
            }catch(Throwable ex){finish(stage,ex);}
        });
    }
    private void exerciseLazy(Stage stage,Cascader<String> picker) {
        var old= new java.util.concurrent.CompletableFuture<List<Cascader.Option<String>>>();
        var current= new java.util.concurrent.CompletableFuture<List<Cascader.Option<String>>>();
        picker.setBranchLoader(node->node.value().equals("root"),
            node->node.label().equals("旧目录")?old:current);
        picker.setOptions(List.of(new Cascader.Option<>("root","旧目录")));
        picker.selectValues(List.of("root"));
        need(picker.isLoadingBranch()&&picker.getValue()==null,"挂起分支不是有效叶子");
        picker.setOptions(List.of(new Cascader.Option<>("root","新目录")));
        picker.selectValues(List.of("root"));
        old.complete(List.of(new Cascader.Option<>("wrong","过时值")));
        current.complete(List.of(new Cascader.Option<>("fresh","新结果")));
        Platform.runLater(()->{
            try{
                need(!picker.isLoadingBranch() && picker.getValue()==null,"返回后分支仍不当作叶子");
                need(!picker.selectValues(List.of("root","wrong")),"旧加载器覆盖了新树");
                need(picker.selectValues(List.of("root","fresh"))&&"fresh".equals(picker.getValue()),"新子项不可选");
                System.out.println("CASCADER REVIEW PASS: real selector, immediate leaf confirm, custom clear, asynchronous stale generation rejected");
                finish(stage,null);
            }catch(Throwable ex){finish(stage,ex);}
        });
    }
    private static void finish(Stage stage,Throwable ex){failure=ex;if(ex!=null)ex.printStackTrace();stage.close();Platform.exit();}
    private static void need(boolean good,String reason){if(!good)throw new AssertionError(reason);}
    public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}
