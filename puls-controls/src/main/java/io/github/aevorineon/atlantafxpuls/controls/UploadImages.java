package io.github.aevorineon.atlantafxpuls.controls;

import java.io.*;
import java.nio.file.*;
import java.util.Locale;
import java.util.concurrent.*;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.image.*;
import javafx.scene.layout.StackPane;

/** 受资源限制的本地文件图片预览，不解析 URL 或外部网络资源。 */
final class UploadImages {
    private static final int MAX_BYTES=8*1024*1024;
    private static final long MAX_PIXELS=12_000_000;
    private static final ThreadPoolExecutor WORKERS=new ThreadPoolExecutor(2,2,0,TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(48),runner -> { var worker=new Thread(runner,"fx-element-upload-images"); worker.setDaemon(true); return worker; });
    private UploadImages() {}
    static boolean mayPreview(Upload.Entry entry) {
        String name=entry.getPath().getFileName().toString().toLowerCase(Locale.ROOT);
        return entry.getSize()<=MAX_BYTES && (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") ||
            name.endsWith(".bmp"));
    }
    static StackPane artwork(Upload.Entry entry,int width) {
        var artwork=new StackPane();
        artwork.getStyleClass().add("puls-upload-picture-art");
        artwork.setMinSize(width,width); artwork.setMaxSize(width,width); artwork.setPrefSize(width,width);
        var placeholder=new Label("文件");
        var image=new ImageView(); image.setPreserveRatio(true); image.setFitWidth(width); image.setFitHeight(width);
        artwork.getChildren().addAll(placeholder,image);
        if (mayPreview(entry)) load(entry,width,result -> {
            if (result!=null) {
                image.setImage(result);
                if (width>=120) {
                    double side=Math.min(result.getWidth(),result.getHeight());
                    image.setViewport(new javafx.geometry.Rectangle2D((result.getWidth()-side)/2,
                        (result.getHeight()-side)/2,side,side));
                }
                placeholder.setVisible(false);
            }
        });
        return artwork;
    }
    static void load(Upload.Entry entry,int width,Consumer<Image> result) {
        try { WORKERS.execute(() -> {
            Image image=decode(entry,width);
            Platform.runLater(() -> result.accept(image));
        }); } catch (RejectedExecutionException overloaded) { result.accept(null); }
    }
    private static Image decode(Upload.Entry entry,int width) {
        if (!mayPreview(entry)) return null;
        try (var file=Files.newInputStream(entry.getPath())) {
            byte[] bytes=file.readNBytes(MAX_BYTES+1);
            if (bytes.length>MAX_BYTES) return null;
            try (var header=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                var readers=ImageIO.getImageReaders(header);
                if (!readers.hasNext()) return null;
                var reader=readers.next();
                try {
                    reader.setInput(header,true,true);
                    String format=reader.getFormatName().toLowerCase(Locale.ROOT);
                    // 拒绝多帧动画；帧数会放大原本有界的像素预算。
                    if (!format.equals("png") && !format.equals("jpeg") && !format.equals("bmp")) return null;
                    long w=reader.getWidth(0), h=reader.getHeight(0);
                    if (w<=0 || h<=0 || w>8192 || h>8192 || w*h>MAX_PIXELS) return null;
                } finally { reader.dispose(); }
            }
            var image=new Image(new ByteArrayInputStream(bytes),width,width,true,true);
            return image.isError()?null:image;
        } catch (IOException|RuntimeException invalid) { return null; }
    }
}
