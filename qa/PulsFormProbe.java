import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.*;
import io.github.aevorineon.atlantafxpuls.samples.FormExamples;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import javafx.application.*;
import javafx.css.CssParser;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.stage.*;
public class PulsFormProbe extends Application {
    private final BorderPane root=new BorderPane();
    @Override public void start(Stage stage) {
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var scene=new Scene(root,700,480); scene.getStylesheets().add(PulsForm.class.getResource("forms.css").toExternalForm());
        stage.setScene(scene); stage.show();
        try {
            int errors=CssParser.errorsProperty().size();
            for (String id:List.of("form","input-number","input-tag","input-otp")) mount(FormExamples.create(id));
            need(CssParser.errorsProperty().size()==errors,"scoped CSS parsed");
            var n=new PulsInputNumber(); mount(n);
            n.setBounds(BigDecimal.ZERO,new BigDecimal("100")); n.setPrecision(1); n.setStep(new BigDecimal(".5")); n.setStepStrictly(true); n.setValue(new BigDecimal("99.8"));
            need(n.getValue().compareTo(new BigDecimal("100"))==0,"decimal bound");
            n.decrement(); need(n.getValue().equals(new BigDecimal("99.5")),"decimal step");
            n.setControlsPosition(PulsInputNumber.ControlsPosition.RIGHT); n.setControlsPosition(PulsInputNumber.ControlsPosition.HIDDEN);
            need(n.getChildren().size()==1,"hidden controls"); n.setControlsPosition(PulsInputNumber.ControlsPosition.BOTH);
            n.setReadOnly(true); n.decrement(); need(!n.getEditor().isEditable() && n.getValue().equals(new BigDecimal("99.5")),"read only");
            var tags=new PulsInputTag(); mount(tags); tags.setDelimiter(Pattern.compile("[;,]")); tags.setTrigger(KeyCode.SPACE);
            tags.getEditor().setText("Alpha;Beta;Gamma");
            tags.getEditor().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED," "," ",KeyCode.SPACE,false,false,false,false));
            tags.getEditor().fireEvent(new KeyEvent(KeyEvent.KEY_TYPED," "," ",KeyCode.UNDEFINED,false,false,false,false));
            need(tags.getTags().equals(List.of("Alpha","Beta","Gamma")) && tags.getEditor().getText().isEmpty(),"delimited paste and Space");
            need(tags.moveTag(2,0) && tags.getTags().getFirst().equals("Gamma"),"reposition"); tags.setReadOnly(true);
            need(!tags.getEditor().isEditable() && tags.lookup(".puls-tag-remove")==null,"read-only no removal");
            checkAsync();
        } catch(Throwable error) { failed(error); }
    }
    private void checkAsync() {
        var form=new PulsForm(); var field=new TextField(); var late=new CompletableFuture<String>();
        form.bindField("reused","旧域名",field,field.textProperty(),List.of(PulsForm.Rule.async(v -> late)));
        var otp=new PulsInputOtp(6); otp.setValidator((v,i)->Character.isLetterOrDigit(v.codePointAt(0))); otp.setSeparator(() -> new Label("·"));
        mount(new VBox(12,form,otp));
        var old=form.validateFields(List.of("reused")).toCompletableFuture(); form.removeField("reused");
        var replacement=new TextField("new.example.test"); form.bindField("reused","新域名",replacement,replacement.textProperty(),List.of());
        need(old.join().superseded(),"deletion invalidates pending rule");
        otp.getCell(0).replaceText(0,0,"0A-19b7");
        CompletableFuture.runAsync(() -> late.complete("obsolete failure")).whenComplete((none,error) -> Platform.runLater(() -> {
            try {
                need(error==null && form.getErrors().isEmpty(),"worker late result cannot affect replacement");
                need(otp.isComplete() && otp.getCode().equals("0A19b7"),"custom multi-character OTP paste");
                otp.setMasked(true); otp.setReadOnly(true); otp.setVariant(PulsInputOtp.Variant.UNDERLINED);
                root.applyCss(); root.layout();
                need(otp.getCode().equals("0A19b7") && otp.getCell(0) instanceof PasswordField && !otp.getCell(0).isEditable(),"mask preserves code");
                System.out.println("ATLANTA PULS FORM PASS: Atlanta theme and four examples, decimal precision, tags, OTP and stale asynchronous validation");
                Platform.exit();
            } catch(Throwable ex) { failed(ex); }
        }));
    }
    private void mount(Node v) { root.setCenter(v); root.applyCss(); root.layout(); }
    private static void need(boolean yes,String why) { if (!yes) throw new AssertionError(why); }
    private static void failed(Throwable ex) { ex.printStackTrace(); System.exit(1); }
    public static void main(String[] args) { launch(args); }
}
