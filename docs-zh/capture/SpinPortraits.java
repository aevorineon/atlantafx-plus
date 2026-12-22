/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.Spin;
import atlantafx.base.theme.PrimerLight;
import atlantafx.spins.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import javax.imageio.ImageIO;

/** 在真实 JavaFX Stage 中记录各种官方加载皮肤的三个相位，用于离线组件文档。 */
public final class SpinPortraits extends Application {
    private record SkinCase(String type, String file, Function<Duration, Spin> factory) {}
    private static final List<SkinCase> CASES = List.of(
        new SkinCase("AccordionBallsSpin", "accordion-balls-spin", AccordionBallsSpin::create),
        new SkinCase("BarsEqualizerSpin", "bars-equalizer-spin", BarsEqualizerSpin::create),
        new SkinCase("BarsScaleSpin", "bars-scale-spin", BarsScaleSpin::create),
        new SkinCase("ChasingSquaresSpin", "chasing-squares-spin", ChasingSquaresSpin::create),
        new SkinCase("ClockSpin", "clock-spin", ClockSpin::create),
        new SkinCase("CoffeeCupSpin", "coffee-cup-spin", CoffeeCupSpin::create),
        new SkinCase("CometSpin", "comet-spin", CometSpin::create),
        new SkinCase("DiamondFillSpin", "diamond-fill-spin", DiamondFillSpin::create),
        new SkinCase("DoubleArcSpin", "double-arc-spin", DoubleArcSpin::create),
        new SkinCase("EclipseSpin", "eclipse-spin", EclipseSpin::create),
        new SkinCase("FlipSquareSpin", "flip-square-spin", FlipSquareSpin::create),
        new SkinCase("FourSquaresSpin", "four-squares-spin", FourSquaresSpin::create),
        new SkinCase("GearsSpin", "gears-spin", GearsSpin::create),
        new SkinCase("HourglassSpin", "hourglass-spin", HourglassSpin::create),
        new SkinCase("InnerArcSpin", "inner-arc-spin", InnerArcSpin::create),
        new SkinCase("LoupeSearchSpin", "loupe-search-spin", LoupeSearchSpin::create),
        new SkinCase("MergingBallsSpin", "merging-balls-spin", MergingBallsSpin::create),
        new SkinCase("PacmanSpin", "pacman-spin", PacmanSpin::create),
        new SkinCase("PerimeterBallSpin", "perimeter-ball-spin", PerimeterBallSpin::create),
        new SkinCase("PieFillSpin", "pie-fill-spin", PieFillSpin::create),
        new SkinCase("PlanesSpin", "planes-spin", PlanesSpin::create),
        new SkinCase("PulsatingDotsSpin", "pulsating-dots-spin", PulsatingDotsSpin::create),
        new SkinCase("PuzzleSpin", "puzzle-spin", PuzzleSpin::create),
        new SkinCase("RadiatingSpin", "radiating-spin", RadiatingSpin::create),
        new SkinCase("RippleSpin", "ripple-spin", RippleSpin::create),
        new SkinCase("RollingBallsSpin", "rolling-balls-spin", RollingBallsSpin::create),
        new SkinCase("TextDotsSpin", "text-dots-spin", TextDotsSpin::create),
        new SkinCase("TextFillSpin", "text-fill-spin", TextFillSpin::create),
        new SkinCase("TextProgressSpin", "text-progress-spin", TextProgressSpin::create),
        new SkinCase("ZebraSpin", "zebra-spin", ZebraSpin::create)
    );
    private static final int WIDTH = 672, HEIGHT = 176;
    private static volatile Throwable captureFailure;
    private static volatile boolean complete;
    private final HashSet<Integer> fullImageHashes = new HashSet<>();
    private Stage window;
    private Scene scene;
    private Path output;

    public static void main(String[] arguments) {
        launch(arguments);
        if (captureFailure != null) throw new IllegalStateException("截图失败", captureFailure);
        if (!complete) throw new IllegalStateException("截图未全部完成");
    }

    @Override
    public void start(Stage stage) throws IOException {
        if (getParameters().getRaw().size() != 1) throw new IllegalArgumentException("需要指定 PNG 输出目录");
        output = Files.createDirectories(Path.of(getParameters().getRaw().getFirst()));
        window = stage;
        var blank = new StackPane();
        scene = new Scene(blank, WIDTH, HEIGHT);
        scene.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        window.setTitle("AtlantaFX PLUS · Spins documentation capture");
        window.setScene(scene);
        window.show();
        Platform.runLater(() -> capture(0));
    }

    private void capture(int index) {
        if (index == CASES.size()) {
            complete = true;
            System.out.printf("SPIN_PORTRAITS_PASS %d images; validated skin, distinct PNGs and phases%n", index);
            window.close();
            return;
        }
        try {
            var entry = CASES.get(index);
            var paint = "-spin-color-primary: #175cc3; -spin-color-secondary: #5fa6e4; -spin-color-tertiary: #354d90;";
            Spin[] spins = new Spin[3];
            StackPane[] previews = new StackPane[3];
            var frames = new HBox(9);
            frames.setAlignment(Pos.CENTER);
            for (int i = 0; i < spins.length; i++) {
                var spin = entry.factory().apply(Duration.millis(1800));
                spin.autostart(false);
                spin.setText("Loading");
                spin.setStyle(switch (entry.type()) {
                    case "ClockSpin" -> "-spin-color-primary: #175cc3; -spin-color-secondary: #294466; -spin-color-tertiary: #ffffff;";
                    case "CoffeeCupSpin" -> "-spin-color-primary: #175cc3; -spin-color-secondary: #193e70;";
                    default -> paint;
                });
                spin.setAccessibleText("Loading preview " + (i + 1));
                var viewport = new StackPane(spin);
                viewport.setMinSize(196, 88);
                viewport.setPrefSize(196, 88);
                viewport.setMaxSize(196, 88);
                var phase = new Label("FRAME 0" + (i + 1));
                phase.setStyle("-fx-text-fill: #4c6583; -fx-font-family: 'SansSerif'; -fx-font-size: 9px;");
                var frame = new VBox(0, viewport, phase);
                frame.setAlignment(Pos.TOP_CENTER);
                frame.setMinSize(204, 105);
                frame.setStyle("-fx-background-color: white; -fx-background-radius: 9; -fx-border-color: #dbe6f3; -fx-border-radius: 9;");
                frames.getChildren().add(frame);
                spins[i] = spin;
                previews[i] = viewport;
            }
            var title = new Label(entry.type());
            title.setStyle("-fx-font-family: 'SansSerif'; -fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #172e4a;");
            var tag = new Label("ATLANTAFX  /  SPINS");
            tag.setStyle("-fx-font-family: 'SansSerif'; -fx-font-size: 10px; -fx-text-fill: #486986;");
            var heading = new BorderPane(null, null, tag, null, title);
            heading.setPadding(new Insets(0, 4, 0, 4));
            BorderPane.setAlignment(tag, Pos.CENTER_RIGHT);
            BorderPane.setAlignment(title, Pos.CENTER_LEFT);
            var panel = new VBox(10, heading, frames);
            panel.setAlignment(Pos.TOP_CENTER);
            panel.setPadding(new Insets(13, 16, 13, 16));
            panel.setStyle("-fx-background-color: #f3f7fc;");
            scene.setRoot(panel);
            panel.applyCss();
            panel.layout();
            var timeline = new Timeline(
                new KeyFrame(Duration.millis(60), e -> spins[2].start()),
                new KeyFrame(Duration.millis(319), e -> spins[1].start()),
                new KeyFrame(Duration.millis(571), e -> spins[0].start()),
                new KeyFrame(Duration.millis(880), e -> writeWhenReady(index, entry, spins, previews, 0))
            );
            timeline.play();
        } catch (Exception failure) {
            abort(failure);
        }
    }

    private void writeWhenReady(int index, SkinCase entry, Spin[] spins, StackPane[] previews, int attempt) {
        try {
            if (!window.isShowing()) throw new IllegalStateException("截图时窗口未显示");
            var frameHashes = new HashSet<Integer>();
            boolean allVisible = true;
            for (int i = 0; i < spins.length; i++) {
                if (!Objects.equals(entry.type(), spins[i].getSkin().getClass().getSimpleName())) {
                    throw new IllegalStateException("皮肤错误：" + entry.type());
                }
                var frame = previews[i].snapshot(null, null);
                allVisible &= hueCount(frame) >= 10;
                frameHashes.add(Arrays.hashCode(pixels(frame)));
            }
            // 个别皮肤在相位起点本应空白；GPU 忙时也可能错过首个脉冲，等待再取而不伪造画面。
            if (!allVisible || frameHashes.size() < 2) {
                if (attempt >= 16) throw new IllegalStateException("无有效相位：" + entry.type());
                var wait = new PauseTransition(Duration.millis(113));
                wait.setOnFinished(ignored -> writeWhenReady(index, entry, spins, previews, attempt + 1));
                wait.play();
                return;
            }
            var image = scene.snapshot(null);
            int[] rgb = pixels(image);
            if (!fullImageHashes.add(Arrays.hashCode(rgb))) throw new IllegalStateException("重复截图：" + entry.type());
            var raster = new BufferedImage((int) image.getWidth(), (int) image.getHeight(), BufferedImage.TYPE_INT_RGB);
            raster.setRGB(0, 0, raster.getWidth(), raster.getHeight(), rgb, 0, raster.getWidth());
            if (!ImageIO.write(raster, "png", output.resolve(entry.file() + ".png").toFile())) {
                throw new IOException("PNG 编码器不可用");
            }
            for (var spin : spins) spin.stop();
            System.out.printf("SPIN_PORTRAIT %s %dx%d %d distinct phases%n",
                entry.type(), raster.getWidth(), raster.getHeight(), frameHashes.size());
            capture(index + 1);
        } catch (Exception failure) {
            abort(failure);
        }
    }

    private static int[] pixels(WritableImage image) {
        var reader = image.getPixelReader();
        int width = (int) image.getWidth(), height = (int) image.getHeight();
        int[] rgb = new int[width * height];
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) rgb[y * width + x] = reader.getArgb(x, y);
        return rgb;
    }

    private static int hueCount(WritableImage image) {
        int result = 0;
        for (int pixel : pixels(image)) {
            int alpha = pixel >>> 24;
            int red = (pixel >>> 16) & 255;
            int blue = pixel & 255;
            if (alpha > 100 && blue > red + 28) result++;
        }
        return result;
    }

    private void abort(Throwable failure) {
        captureFailure = failure;
        window.close();
    }
}
