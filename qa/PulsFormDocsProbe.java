import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.*;
import io.github.aevorineon.atlantafxpuls.samples.*;
import javafx.application.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.layout.*; import javafx.stage.*;
import java.nio.file.*; import java.math.BigDecimal; import java.util.*;
public final class PulsFormDocsProbe extends Application {
    private final BorderPane root=new BorderPane();
    @Override public void start(Stage stage) {
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var scene=new Scene(root,800,600); scene.getStylesheets().add(PulsForm.class.getResource("forms.css").toExternalForm());
        stage.setScene(scene); stage.show();
        try {
            var counts=Map.of("form",10,"input-number",10,"input-tag",12,"input-otp",8,"upload",10);
            for(var pair:counts.entrySet()) {
                var variants=FormDocExamples.examples(pair.getKey());
                need(variants.size()==pair.getValue(),pair.getKey()+" count");
                var ids=new HashSet<String>();
                for(var variant:variants) { need(ids.add(variant.id()),"duplicate slug"); mount(variant.preview().get()); }
            }
            var n=(PulsInputNumber)mount(example("input-number","formatter")).lookup(".puls-input-number");
            need(n.getEditor().getText().startsWith("$"),"initial currency display");
            n.getEditor().setText("$2,000.50"); need(n.commit() && n.getValue().compareTo(new BigDecimal("2000.50"))==0,"currency parser commit");
            n.getEditor().setText("$x"); need(!n.commit() && n.getValue().compareTo(new BigDecimal("2000.50"))==0,"invalid currency retains old value");
            var t=(PulsInputTag)mount(example("input-tag","collapse")).lookup(".puls-input-tag");
            need(t.getTags().size()==4 && t.lookupAll(".puls-input-tag-chip").size()==3,"collapse leaves full tag model");
            var basic=mount(example("form","basic-form"));
            var f=(PulsForm)basic.lookup(".puls-form");
            need(f.getModelValues().keySet().containsAll(List.of("name","region","date","time","delivery","types","resource","desc")),"all actual fields");
            ((TextField)f.getField("name")).setText("自动化联调");
            ((DatePicker)f.getField("date")).setValue(java.time.LocalDate.of(2026,12,18));
            @SuppressWarnings("unchecked") var time=(ComboBox<java.time.LocalTime>)f.getField("time");
            time.setValue(java.time.LocalTime.of(13,30));
            ((ToggleButton)f.getField("delivery")).fire();
            var types=(FlowPane)f.getField("types");
            ((CheckBox)types.getChildren().getFirst()).fire(); ((CheckBox)types.getChildren().get(2)).fire();
            ((RadioButton)((HBox)f.getField("resource")).getChildren().getLast()).fire();
            ((TextArea)f.getField("desc")).setText("样例说明");
            press(basic,"创建");
            need(basic.lookupAll(".label").stream().filter(Label.class::isInstance).map(Label.class::cast).map(Label::getText)
                .anyMatch(line->line.startsWith("已提交：") && line.contains("13:30") && line.contains("delivery=true") &&
                    line.contains("[线上活动, 线下活动]") && line.contains("场地") && line.contains("样例说明")),"mixed form actual submit");
            press(basic,"重置");
            need(f.getModelValues().get("types").equals(List.of()) && time.getValue()==null && f.getModelValues().get("resource")==null,"actual reset");
            var cards=mount(example("upload","custom-thumbnail"));
            var chooser=(Upload)cards.lookup(".puls-upload");
            press(cards,"载入合成样图");
            root.applyCss(); root.layout();
            need(chooser.getEntries().size()==2 && chooser.lookupAll(".label").stream().filter(Label.class::isInstance)
                .map(Label.class::cast).anyMatch(label->"本地图像".equals(label.getText())),"custom thumbnail nodes from real local fixtures");
            var work=Files.createTempDirectory("puls-upload-docs-"); var nested=Files.createDirectory(work.resolve("inner"));
            Files.writeString(work.resolve("a.txt"),"test"); Files.writeString(nested.resolve("b.txt"),"test");
            Files.createSymbolicLink(work.resolve("symbol.txt"),work.resolve("a.txt"));
            var upload=new Upload(); mount(upload);
            upload.addDirectory(work,4).whenComplete((count,failure)->{
                try {
                    need(failure==null && count==2 && upload.getEntries().size()==2,"bounded directory no symlink");
                    try(var paths=Files.walk(work)) { for(var item:paths.toList().reversed()) Files.delete(item); }
                    System.out.println("PULS FORM DOCS PASS: 50 variants (49 official + order); formatter, tag collapse, mixed Form submit/reset, custom thumbnails, bounded real directory scan");
                    Platform.exit();
                } catch(Throwable error) { fail(error); }
            });
        } catch(Throwable error) { fail(error); }
    }
    private static void press(Node panel,String title) {
        panel.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(button->title.equals(button.getText())).findFirst().orElseThrow().fire();
    }
    private Node example(String page,String id) { return FormDocExamples.examples(page).stream().filter(e->e.id().equals(id)).findFirst().orElseThrow().preview().get(); }
    private Node mount(Node node) { root.setCenter(node); root.applyCss(); root.layout(); return node; }
    private static void need(boolean yes,String title) { if(!yes) throw new AssertionError(title); }
    private static void fail(Throwable error) { error.printStackTrace(); System.exit(1); }
    public static void main(String[] args) { launch(args); }
}
