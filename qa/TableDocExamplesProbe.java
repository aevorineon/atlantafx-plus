import atlantafx.base.theme.*;
import io.github.aevorineon.atlantafxplus.controls.*;
import io.github.aevorineon.atlantafxplus.samples.*;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.util.concurrent.*;

public class TableDocExamplesProbe {
  static Stage stage; static VBox root;
  public static void main(String[] args)throws Exception {
    var started=new CountDownLatch(1);
    Platform.startup(started::countDown); if(!started.await(30,TimeUnit.SECONDS))throw new AssertionError("FX startup");
    try {
      fx(()->{
        Application.setUserAgentStylesheet(args.length>0&&args[0].equals("dark")?new PrimerDark().getUserAgentStylesheet():new PrimerLight().getUserAgentStylesheet());
        root=new VBox();
        stage=new Stage(); var scene=new Scene(root,880,560);
        scene.getStylesheets().add(AtlantaTable.class.getResource("table.css").toExternalForm());
        stage.setScene(scene);stage.show();
      });
      for(String id:new String[]{"table","descriptions"})for(var example:TableDocExamples.examples(id))fx(()->{
        var content=example.preview().get();root.getChildren().setAll(content); root.applyCss();root.layout();
        check(content.getBoundsInParent().getWidth()>0,example.id()+" did not mount");
      });
      fx(()->{
        mount("descriptions","rowspan");
        var pane=(AtlantaDescriptions)root.lookup("#doc-descriptions-span");
        var field=(TextField)pane.lookup("#doc-description-live");
        boolean actualSpan=pane.getChildren().stream().anyMatch(n->Integer.valueOf(2).equals(GridPane.getRowSpan(n))
          && n.getBoundsInParent().getHeight()>45);
        check(actualSpan,"rowspan is not represented in native layout");
        check(Integer.valueOf(2).equals(GridPane.getColumnSpan(field.getParent())),"columnspan");
        field.setText("保留输入");pane.setColumns(1);pane.setSize(AtlantaDescriptions.Size.SMALL);root.layout();
        check(field==pane.lookup("#doc-description-live")&&"保留输入".equals(field.getText()),"lost value or state");
        mount("table","tree-and-lazy");
        var tree=(TreeTableView<?>)root.lookup("#doc-table-tree");
        var branch=tree.getRoot().getChildren().getFirst();
        check(branch.getChildren().size()==1&&tree.getExpandedItemCount()==2,"expected lazy placeholder");
        branch.setExpanded(true);root.layout();
        check(tree.getExpandedItemCount()==4&&branch.getChildren().size()==2,"tree did not lazily expand");
        mount("table","custom-index");
        var table=(AtlantaTable<?>)root.lookup("#doc-table-index");
        var labels=table.lookupAll(".table-cell");
        check(labels.stream().anyMatch(n->n instanceof TableCell<?,?> c&&"第 1 行".equals(c.getText())),"native view index missing");
        mount("table","with-status");
        var state=(AtlantaTable<?>)root.lookup("#doc-table-status");
        check(state.lookupAll(".table-row-cell").stream().anyMatch(n->n.getPseudoClassStates().stream()
            .anyMatch(p->p.getPseudoClassName().equals("plus-row-warning"))),"row status was not applied");
      });
      fx(()->{
        mount("table","tooltip-formatter");
        var table=(AtlantaTable<?>)root.lookup("#doc-table-tooltip");
        var cell=overflowCell(table);
        check(cell.isTextTruncated()&&cell.getTooltip()!=null
            &&cell.getTooltip().getText().startsWith("记录 #8 · 预算 ¥1200"),"typed overflow text");
        var bounds=cell.getBoundsInLocal();
        new javafx.scene.robot.Robot().mouseMove(cell.localToScreen(bounds.getCenterX(),bounds.getCenterY()));
      });
      until("real tooltip hover did not open",()->{
        var table=(AtlantaTable<?>)root.lookup("#doc-table-tooltip");
        var tip=overflowCell(table).getTooltip();
        return tip!=null&&tip.isShowing();
      });
      fx(()->{
        var table=(AtlantaTable<?>)root.lookup("#doc-table-tooltip");
        var cell=overflowCell(table);
        check(cell.copyDisplayedText()&&cell.getText().equals(javafx.scene.input.Clipboard.getSystemClipboard().getString()),
          "copy must not pick up contextual annotation");
        table.getColumns().getLast().setPrefWidth(800);
        root.applyCss();root.requestLayout();root.layout();
      });
      until("widened cell retained a tooltip",()->{
        var table=(AtlantaTable<?>)root.lookup("#doc-table-tooltip");
        var cell=overflowCell(table);
        return !cell.isTextTruncated()&&cell.getTooltip()==null;
      });
      System.out.println("TABLE DOC EXAMPLES PASS: real Stage variants, rowspan/reflow, lazy tree, native index/status, hover-only typed tooltip and clipboard");
    } finally {if(stage!=null)fx(stage::hide);Platform.exit();}
  }
  static OverflowTableCell<?,?> overflowCell(AtlantaTable<?> table){
    return table.lookupAll(".atp-overflow-table-cell").stream()
      .filter(n->n instanceof OverflowTableCell<?,?> c&&!c.isEmpty())
      .map(n->(OverflowTableCell<?,?>)n).findFirst().orElseThrow();
  }
  static void until(String what,java.util.function.BooleanSupplier test)throws Exception{
    for(int i=0;i<100;i++){
      var f=new FutureTask<Boolean>(test::getAsBoolean);Platform.runLater(f);if(f.get(45,TimeUnit.SECONDS))return;
      Thread.sleep(35);
    }
    throw new AssertionError(what);
  }
  static void mount(String entry,String id){
    var variant=TableDocExamples.examples(entry).stream().filter(e->e.id().equals(id)).findFirst().orElseThrow();
    root.getChildren().setAll(variant.preview().get());root.applyCss();root.layout();
  }
  static void fx(Runnable action)throws Exception {
    var f=new FutureTask<Void>(action,null);Platform.runLater(f);f.get(45,TimeUnit.SECONDS);
  }
  static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
}
