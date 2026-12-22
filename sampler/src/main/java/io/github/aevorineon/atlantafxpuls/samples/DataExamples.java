package io.github.aevorineon.atlantafxpuls.samples;

import io.github.aevorineon.atlantafxpuls.controls.Avatar;
import io.github.aevorineon.atlantafxpuls.controls.Badge;
import io.github.aevorineon.atlantafxpuls.controls.Statistic;
import io.github.aevorineon.atlantafxpuls.controls.Timeline;
import io.github.aevorineon.atlantafxpuls.controls.Upload;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import javafx.animation.KeyFrame;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/** 数据演示采用原生 JavaFX；上传演示只模拟本地进度。 */
public final class DataExamples {
    private DataExamples() {}
    public static Node create(String id) {
        return switch (id) {
            case "avatar" -> avatar();
            case "badge" -> badge();
            case "timeline" -> timeline();
            case "statistic" -> statistic();
            case "upload" -> upload();
            default -> throw new IllegalArgumentException("Unknown data demo: " + id);
        };
    }

    private static Node avatar() {
        var user = new Avatar("林", 72);
        var sample = new Avatar("MO", 50);
        var guest = new Avatar("?", 40);
        var picture = new WritableImage(100, 72);
        for (int x=0;x<100;x++) for(int y=0;y<72;y++)
            picture.getPixelWriter().setColor(x,y,Color.hsb(175 + x * .7 + y, .49, .76 + x * .002));
        user.setImage(picture);
        var photo = new CheckBox("显示本地生成图像"); photo.setSelected(true);
        photo.selectedProperty().addListener((obs,o,n) -> user.setImage(n ? picture : null));
        var square = new CheckBox("方形");
        square.selectedProperty().addListener((obs,o,n) -> user.setAvatarShape(n ? Avatar.Shape.SQUARE : Avatar.Shape.CIRCLE));
        var size = new Slider(36,96,72);
        user.avatarSizeProperty().bind(size.valueProperty());
        return block("用户头像", "图像居中裁剪；没有可显示图像时，自动回到文字或自定义占位。",
            row(user,sample,guest), row(photo,square,new Label("尺寸"),size));
    }

    private static Node badge() {
        var inbox = new Button("站内信");
        var count = new Badge(inbox);
        count.setCount(12); count.setMaximum(20);
        var build = new Badge(new Button("构建记录"));
        build.setDot(true); build.setTone(Badge.Tone.SUCCESS);
        var beta = new Badge(new Label("部署工作台"));
        beta.setText("BETA"); beta.setTone(Badge.Tone.ACCENT);
        var amount = new Spinner<Integer>(0,100,12);
        count.countProperty().bind(amount.valueProperty());
        var zero = new CheckBox("显示 0"); count.showZeroProperty().bind(zero.selectedProperty());
        var status = new Label("覆盖标记不拦截按钮点击");
        inbox.setOnAction(e -> status.setText("已打开站内信"));
        return block("通知徽章", "数字上限、状态点、文字和槽位定位可独立配置。",
            row(count,build,beta),row(new Label("未读数量"),amount,zero),status);
    }

    private static Node timeline() {
        var timeline = new Timeline();
        timeline.getEntries().setAll(new Timeline.Entry("09:34", "登记工作项", Badge.Tone.NEUTRAL),
            new Timeline.Entry("10:02", "编辑附加说明后，可倒序查看，输入文本仍会保留。", Badge.Tone.ACCENT),
            new Timeline.Entry("10:25", new TextField("已通过第一轮检查"), Badge.Tone.SUCCESS));
        var reverse = new CheckBox("最新优先"); timeline.reverseProperty().bind(reverse.selectedProperty());
        var append = new Button("追加一个事件");
        append.setOnAction(e -> timeline.getEntries().add(new Timeline.Entry("刚刚", "进入下一阶段", Badge.Tone.WARNING)));
        return block("活动时间线", "连续展示活动节点，支持任意 JavaFX 节点和自定义标记。",
            row(reverse,append),timeline);
    }

    private static Node statistic() {
        var amount = new Statistic("本月入账", new BigDecimal("123456.78"));
        amount.setPrefix("¥ ");
        amount.setLocale(Locale.CHINA);
        var requests = new Statistic("已处理工单", 1280);
        requests.setLocale(Locale.CHINA);
        requests.setSuffix(" 笔");
        var locale = new CheckBox("切换为德国数字格式");
        locale.selectedProperty().addListener((obs,o,n) -> amount.setLocale(n ? Locale.GERMANY : Locale.CHINA));
        var plus = new Button("新增工单");
        plus.setOnAction(e -> requests.setValue(requests.getValue().intValue()+1));
        return block("关键指标", "保留 Number / BigDecimal 数值，格式与展示分离。", row(amount,requests),row(locale,plus));
    }

    private static Node upload() {
        var upload = new Upload();
        upload.setMaxFiles(8); upload.setMaxBytes(8 * 1024 * 1024); upload.setParallelism(2);
        var status = new Label("选择文件加入队列。提交仅模拟进度，不发送任何文件。");
        upload.setCancellableUploader((path, progress) -> {
            var end = new CompletableFuture<Void>();
            var animation = new javafx.animation.Timeline(
                new KeyFrame(Duration.millis(200), e -> progress.accept(.22)),
                new KeyFrame(Duration.millis(420), e -> progress.accept(.55)),
                new KeyFrame(Duration.millis(650), e -> progress.accept(.83)),
                new KeyFrame(Duration.millis(900), e -> { progress.accept(1); end.complete(null); }));
            animation.play();
            return new Upload.UploadTask(end, () -> { animation.stop(); end.cancel(false); });
        });
        upload.setOnStatusChanged(entry -> status.setText(entry.getPath().getFileName() + " · " + entry.getStatus()));
        upload.setOnRejected(reasons -> status.setText("未加入文件数：" + reasons.size() + "；首个原因：" + reasons.getFirst().reason()));
        var style = new ComboBox<Upload.ListType>();
        style.getItems().setAll(Upload.ListType.values()); style.setValue(Upload.ListType.TEXT);
        style.setOnAction(e -> upload.setListType(style.getValue()));
        var mock = new Button("加入示例文本");
        mock.setOnAction(e -> {
            try {
                Path fixture=Files.createTempFile("puls-upload-demo-", ".txt");
                fixture.toFile().deleteOnExit();
                Files.writeString(fixture,"本地上传队列演示。没有发送文件。\n");
                upload.addFiles(List.of(fixture));
            } catch (IOException failure) { status.setText("无法建立本地示例：" + failure.getMessage()); }
        });
        return block("上传队列", "选择或拖入文件；支持拒绝反馈、并行上限、取消与重试。示例没有配置真实网络传输。",
            row(new Label("队列样式"), style, mock), upload, status);
    }

    private static FlowPane row(Node... items) {
        var row = new FlowPane(18,14,items); row.setAlignment(Pos.CENTER_LEFT); return row;
    }
    private static VBox block(String title, String hint, Node... values) {
        var label = new Label(title); label.getStyleClass().add("title-3");
        var subtitle = new Label(hint); subtitle.setWrapText(true); subtitle.getStyleClass().add("text-muted");
        var box = new VBox(18,label,subtitle);
        box.getChildren().addAll(values);
        return box;
    }
}
