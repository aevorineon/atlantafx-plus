import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.*;
import io.github.aevorineon.atlantafxpuls.samples.DataDocExamples;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

/** 启动实际窗口，检查数据示例与扩展接口。 */
public final class PulsDataDocsProbe extends Application {
    private static Throwable failure;
    private final VBox root=new VBox(10);

    @Override public void start(Stage stage) {
        setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        var scene=new Scene(root,880,600); PulsStyles.install(scene); stage.setScene(scene); stage.show();
        try {
            int count=0;
            for(String page:List.of("avatar","badge","timeline","statistic")) {
                var examples=DataDocExamples.examples(page);
                if(examples.isEmpty())throw new AssertionError(page);
                for(var ex:examples){Node node=ex.preview().get(); mount(node); check(node.getBoundsInParent().getHeight()>0,ex.id()); count++;}
            }
            check(count==19,"示例总数 "+count);
            var avatar=new Avatar("例",56); mount(avatar);
            avatar.setImage(new WritableImage(112,56));
            var photo=(ImageView)((StackPane)avatar.lookup(".puls-avatar-photo")).getChildren().getFirst();
            check(photo!=null && photo.getViewport().getMinX()==28 && photo.getViewport().getWidth()==56,"裁切居中");
            avatar.setImageFit(Avatar.Fit.CONTAIN);
            check(photo.getViewport()==null&&photo.isPreserveRatio()&&photo.getFitWidth()==56,"比例适应");
            avatar.setImageFit(Avatar.Fit.FILL);
            check(!photo.isPreserveRatio(),"强制填满");
            var errors=new AtomicInteger(); avatar.setOnImageError(ev->errors.incrementAndGet());
            avatar.setImage(new Image(new ByteArrayInputStream(new byte[]{1,4,7})));
            avatar.setImageFit(Avatar.Fit.NONE);
            check(!avatar.isImageReady()&&errors.get()==1,"降级与单次事件");
            var group=new AvatarGroup(); group.setMax(2); group.setOverlap(8); group.getAvatars().addAll(avatar,new Avatar("甲"),new Avatar("乙"));
            mount(group); check(group.getChildren().size()==3&&group.getSpacing()==-8&&group.getAvatars().size()==3,"折叠保留模型");
            var badge=new Badge(new Button("入口")); badge.setCount(2); mount(badge);
            var value=badge.lookup(".puls-badge-value");
            double oldX=value.getLayoutX(),oldY=value.getLayoutY();badge.setOffset(10,6);pulse();
            check(Math.abs(value.getLayoutX()-oldX-10)<1 && Math.abs(value.getLayoutY()-oldY-6)<1,"偏移");
            badge.setHidden(true); check(!value.isVisible(),"隐藏徽章而非宿主");
            var line=new Timeline();var live=new TextField("保留");line.getEntries().add(new Timeline.Entry("首项",live,Badge.Tone.SUCCESS));
            mount(line);line.setMode(Timeline.Mode.ALTERNATE);pulse();check(live.getScene()==scene&&live.getText().equals("保留"),"变更布局保留编辑节点");
            var stat=new Statistic("测试",new BigDecimal("1200.5"));stat.setLocale(Locale.US);stat.setGroupSeparator("·");stat.setDecimalSeparator("~");stat.setPrecision(2);
            check(stat.getFormattedValue().equals("1·200~50"),"自定义数字符号："+stat.getFormattedValue());
            var now=Instant.parse("2030-02-10T00:30:00Z");
            var countdown=new Countdown("测试",Clock.fixed(now,ZoneOffset.UTC));
            countdown.setFormat("HH:mm:ss"); countdown.setDeadline(now.plusSeconds(3661)); mount(countdown);
            check(countdown.getDisplayText().equals("01:01:01"),"固定时间源");
            var finished=new AtomicInteger();countdown.setOnFinished(finished::incrementAndGet);countdown.setDeadline(now.minusSeconds(1));
            check(countdown.isFinished()&&finished.get()==1&&countdown.getDisplayText().equals("00:00:00"),"截止完成");
            System.out.println("PULS DATA DOCS PASS: 19 runnable cases, real avatar fit/overflow, badge, live timeline, number format and deterministic countdown");
        } catch(Throwable error) {failure=error;error.printStackTrace();}
        finally {stage.close();Platform.exit();}
    }
    private void mount(Node node){root.getChildren().setAll(node);pulse();}
    private void pulse(){root.applyCss();root.requestLayout();root.layout();}
    private static void check(boolean pass,String reason){if(!pass)throw new AssertionError(reason);}
    public static void main(String[] args){launch(args);if(failure!=null)System.exit(1);}
}
