/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Objects;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

/** 只保存经过重编码的小头像，不保存文件路径、原图或图像元数据。 */
record AvatarPhoto(String encoded) {
    static final int MAX_BYTES = 4096;
    private static final int MAX_EDGE = 112;

    AvatarPhoto {
        Objects.requireNonNull(encoded);
        if (encoded.isEmpty() || encoded.length() > ((MAX_BYTES + 2) / 3) * 4) {
            throw new IllegalArgumentException("头像超出容量限制。");
        }
    }

    static AvatarPhoto crop(byte[] source, Rectangle2D selection) throws IOException {
        // 源数据只来自已通过商品图片规范化器的本地图像。
        var input = ImageIO.read(new ByteArrayInputStream(source));
        int x = (int) selection.getMinX(), y = (int) selection.getMinY(), side = (int) selection.getWidth();
        if (input == null || side < 1 || x < 0 || y < 0 || x > input.getWidth() - side || y > input.getHeight() - side) {
            throw new IOException("无法裁切这张头像。");
        }
        var square = input.getSubimage(x, y, side, side);
        for (int edge : new int[] {MAX_EDGE, 96, 80, 64}) {
            int size = Math.min(side, edge);
            // 简单图案保留透明度；复杂图片用有损编码避免超出系统偏好单值容量。
            var png = new ByteArrayOutputStream();
            if (ImageIO.write(resized(square, size, true), "PNG", png) && png.size() <= MAX_BYTES) {
                return fromBytes(png.toByteArray());
            }
            var rgb = resized(square, size, false);
            for (float quality : new float[] {.9f, .78f, .65f}) {
                var jpeg = jpeg(rgb, quality);
                if (jpeg.length <= MAX_BYTES) return fromBytes(jpeg);
            }
        }
        throw new IOException("无法把头像缩小到保存容量内。");
    }

    private static BufferedImage resized(BufferedImage source, int size, boolean alpha) {
        var result = new BufferedImage(size, size, alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        var graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            if (!alpha) {
                graphics.setColor(new Color(242, 244, 247));
                graphics.fillRect(0, 0, size, size);
            }
            graphics.drawImage(source, 0, 0, size, size, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }

    private static byte[] jpeg(BufferedImage image, float quality) throws IOException {
        var output = new ByteArrayOutputStream();
        var writers = ImageIO.getImageWritersByFormatName("JPEG");
        if (!writers.hasNext()) throw new IOException("当前环境缺少 JPEG 编码器。");
        var writer = writers.next();
        try (var stream = new MemoryCacheImageOutputStream(output)) {
            writer.setOutput(stream);
            var params = writer.getDefaultWriteParam();
            params.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(quality);
            writer.write(null, new javax.imageio.IIOImage(image, null, null), params);
            stream.flush();
        } finally {
            writer.dispose();
        }
        return output.toByteArray();
    }

    static AvatarPhoto fromBytes(byte[] bytes) throws IOException {
        if (bytes.length < 1 || bytes.length > MAX_BYTES) throw new IOException("头像超出容量限制。");
        try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IOException("无法读取头像。");
            var reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!"PNG".equalsIgnoreCase(format) && !"JPEG".equalsIgnoreCase(format)) {
                    throw new IOException("头像编码格式无效。");
                }
                reader.setInput(stream, true, true);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w != h || w < 1 || w > MAX_EDGE || reader.read(0) == null) {
                    throw new IOException("头像像素尺寸无效。");
                }
            } finally {
                reader.dispose();
            }
        }
        return new AvatarPhoto(Base64.getEncoder().encodeToString(bytes));
    }

    byte[] bytes() { return Base64.getDecoder().decode(encoded); }
    Image image() { return new Image(new ByteArrayInputStream(bytes())); }
}
