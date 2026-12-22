import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.Avatar;
import io.github.aevorineon.atlantafxplus.controls.Badge;
import io.github.aevorineon.atlantafxplus.controls.Statistic;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import io.github.aevorineon.atlantafxplus.controls.Timeline;
import io.github.aevorineon.atlantafxplus.controls.Upload;
import io.github.aevorineon.atlantafxplus.samples.DataExamples;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/** Graphical integration probe; runs under a Linux X display and uses no network. */
public final class PlusDataControlsProbe extends Application {
    private boolean passed;
    private Path scratch;
    @Override public void start(Stage stage) {
        Application.setUserAgentStylesheet(testTheme(false));
        var root = new VBox(18);
        var screen = new Scene(root, 860, 680);
        PlusStyles.install(screen, PlusStyles.Area.DATA);
        PlusStyles.install(screen, PlusStyles.Area.DATA);
        check(screen.getStylesheets().size() == 1, "no duplicate styles");
        stage.setScene(screen);
        stage.show();
        Platform.runLater(() -> launchTests(root));
    }
    private void launchTests(VBox root) {
        try {
            for (var id : List.of("upload","avatar","badge","timeline","statistic")) {
                Node page = DataExamples.create(id);
                root.getChildren().setAll(page);
                pulse(root);
                check(page.getBoundsInParent().getHeight() > 30, "sampler page " + id);
            }
            var avatar = new Avatar("周", 58);
            var badge = new Badge(new Button("Messages"));
            var timeline = new Timeline();
            var statistic = new Statistic("金额",new BigDecimal("1234.50"));
            var upload = new Upload();
            root.getChildren().setAll(new HBox(24,avatar,badge,statistic),timeline,upload);

            var picture = new WritableImage(120,80);
            avatar.setImage(picture); pulse(root);
            check(avatar.isImageReady() && avatar.getWidth() == 58,"avatar ready and sized");
            avatar.setAvatarShape(Avatar.Shape.SQUARE);
            avatar.setImage(new Image(new ByteArrayInputStream(new byte[]{1,2,3})));
            check(!avatar.isImageReady() && avatar.getInitials().equals("周"), "error fallback");
            avatar.setImage(null);

            badge.setMaximum(10); badge.setCount(12);
            pulse(root);
            var counter = (Label)badge.lookup(".plus-badge-value");
            check(counter.isVisible() && counter.isMouseTransparent() && "10+".equals(counter.getText()), "badge cap/overlay");
            badge.setCount(0); pulse(root);
            check(!counter.isVisible(),"badge hides zero");
            badge.setDot(true); pulse(root);
            check(counter.isVisible() && counter.getText().isEmpty(),"badge dot");

            var editable = new TextField("编辑保留");
            timeline.getEntries().setAll(new Timeline.Entry("先","登记",Badge.Tone.ACCENT),
                new Timeline.Entry("后",editable,Badge.Tone.SUCCESS));
            timeline.setReverse(true); pulse(root);
            check(((Label)timeline.getChildren().getFirst().lookup(".plus-timeline-time")).getText().equals("后")
                && editable.getScene()!=null && editable.getText().equals("编辑保留"),"timeline reverse/state");
            statistic.setLocale(Locale.GERMANY); statistic.setPrefix("€");
            check(statistic.getFormattedValue().equals("€1.234,5"),"localized exact figure");
            statistic.setValue(null);
            check(statistic.getFormattedValue().equals("—"),"empty figure");

            scratch=Files.createTempDirectory("plus-data-probe-");
            var first=Files.writeString(scratch.resolve("first.txt"),"first");
            var second=Files.writeString(scratch.resolve("second.txt"),"second");
            var unsupported=Files.writeString(scratch.resolve("no.bin"),"binary");
            var rejected=new ArrayList<Upload.RejectReason>();
            upload.setOnRejected(errors -> errors.forEach(e -> rejected.add(e.reason())));
            upload.setAccept(path -> path.toString().endsWith(".txt"));
            upload.setParallelism(1);
            upload.setMaxFiles(2);
            check(upload.addFiles(List.of(first,first,unsupported,second)) == 2
                && rejected.equals(List.of(Upload.RejectReason.DUPLICATE,Upload.RejectReason.TYPE)), "upload file validation");
            upload.submit();
            check(upload.getEntries().stream().allMatch(e -> e.getStatus()==Upload.Status.READY), "no transport means no work");
            var started=new ArrayList<Path>();
            var cancelled=new AtomicInteger();
            var firstAttempt=new CompletableFuture<Void>();
            var secondAttempt=new CompletableFuture<Void>();
            upload.setCancellableUploader((path, progress) -> {
                started.add(path);
                progress.accept(.25);
                return new Upload.UploadTask(path.equals(first) ? firstAttempt : secondAttempt,cancelled::incrementAndGet);
            });
            upload.setListType(Upload.ListType.PICTURE_CARD); pulse(root);
            check(upload.lookupAll(".plus-upload-picture-card").size() == 2, "picture card nodes");
            upload.submit();
            var a=upload.getEntries().get(0); var b=upload.getEntries().get(1);
            check(a.getStatus()==Upload.Status.RUNNING && b.getStatus()==Upload.Status.QUEUED,
                "parallelism");
            Platform.runLater(() -> finishUpload(root,upload,a,b,started,cancelled,first,second,firstAttempt,secondAttempt));
        } catch (Throwable failure) { fail(failure); }
    }
    private void finishUpload(VBox root, Upload upload, Upload.Entry a, Upload.Entry b,
                              List<Path> started, AtomicInteger cancelled, Path first, Path second,
                              CompletableFuture<Void> firstAttempt, CompletableFuture<Void> secondAttempt) {
        try {
            check(a.getProgress()==.25,"progress delivered on FX pulse");
            check(upload.abort(a) && cancelled.get()==1 && started.equals(List.of(first,second)),
                "cancellation advances queue");
            firstAttempt.complete(null); // late result from canceled generation must not mutate it
            secondAttempt.complete(null);
            var checkFinish = new PauseTransition(Duration.millis(120));
            checkFinish.setOnFinished(e -> {
                try {
                    check(a.getStatus()==Upload.Status.CANCELED && b.getStatus()==Upload.Status.COMPLETE && b.getProgress()==1,
                        "stale attempt ignored, second completes");
                    Application.setUserAgentStylesheet(testTheme(true));
                    pulse(root);
                    check(((Avatar)((HBox)root.getChildren().getFirst()).getChildren().getFirst()).getBackground()!=null
                        && ((Label)root.lookup(".plus-badge-value")).getBackground()!=null,"AtlantaFX dark style");
                    passed=true; Platform.exit();
                } catch (Throwable failure) { fail(failure); }
            });
            checkFinish.play();
        } catch (Throwable failure) { fail(failure); }
    }
    private static String testTheme(boolean dark) {
        String local = System.getProperty(dark ? "plus.probe.darkCss" : "plus.probe.lightCss");
        if (local != null) return Path.of(local).toAbsolutePath().toUri().toString();
        return dark ? new PrimerDark().getUserAgentStylesheet() : new PrimerLight().getUserAgentStylesheet();
    }
    private static void pulse(VBox root) { root.applyCss(); root.layout(); }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    private static void fail(Throwable failure) { failure.printStackTrace(); Platform.exit(); }
    @Override public void stop() throws Exception {
        if (scratch!=null) try(var files=Files.walk(scratch)) {
            for (var path:files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
        if (!passed) System.exit(1);
        System.out.println("PASS Upload + Avatar + Badge + Timeline + Statistic, dark/light real Stage, zero network");
    }
    public static void main(String[] args) { launch(args); }
}
