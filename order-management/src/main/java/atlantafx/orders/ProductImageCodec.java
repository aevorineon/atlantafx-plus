/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.domain.OrderStore.CatalogDetails;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** 只接受有界的本地图像；解码后缩小并重新编码，不保存源文件路径、元数据或外挂内容。 */
final class ProductImageCodec {
    static final int MAX_INPUT=4*1024*1024;
    private ProductImageCodec() {}

    static byte[] normalize(Path input) throws IOException {
        if(!Files.isRegularFile(input,LinkOption.NOFOLLOW_LINKS)) throw new IOException("请选择普通的本地图片文件。");
        byte[] bytes;
        try(var source=Files.newInputStream(input,StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS)) {
            bytes=source.readNBytes(MAX_INPUT+1);
        }
        if(bytes.length>MAX_INPUT) throw new IOException("图片不能超过 4 MiB。");
        try(var stream=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers=ImageIO.getImageReaders(stream);
            if(!readers.hasNext()) throw new IOException("无法识别图片格式。");
            var reader=readers.next();
            try {
                String format=reader.getFormatName();
                if(!"PNG".equalsIgnoreCase(format) && !"JPEG".equalsIgnoreCase(format))
                    throw new IOException("仅支持 PNG 和 JPEG。");
                reader.setInput(stream,true,true);
                int width=reader.getWidth(0),height=reader.getHeight(0);
                int longest=Math.max(width,height);
                if(width<1 || height<1 || longest>8192 || (long)width*height>24_000_000)
                    throw new IOException("图片分辨率过大。");
                var params=reader.getDefaultReadParam();
                int factor=Math.max(1,longest/384);
                params.setSourceSubsampling(factor,factor,0,0);
                var decoded=reader.read(0,params);
                return encode(decoded);
            } finally { reader.dispose(); }
        }
    }

    /** 裁切已经导入的有界封面；保持源图字节不变。 */
    static byte[] crop(byte[] existing,int x,int y,int side) throws IOException {
        if(existing.length==0 || existing.length>CatalogDetails.MAX_COVER_BYTES)
            throw new IOException("没有可裁切的封面。");
        var image=ImageIO.read(new ByteArrayInputStream(existing));
        if(image==null || side<1 || x<0 || y<0 || x>image.getWidth()-side || y>image.getHeight()-side)
            throw new IOException("裁切区域超出图片范围。");
        return encode(image.getSubimage(x,y,side,side));
    }

    private static byte[] encode(BufferedImage image) throws IOException {
        for(int size:new int[]{384,256,192,128}) {
            double ratio=Math.min(1.0,(double)size/Math.max(image.getWidth(),image.getHeight()));
            var result=new BufferedImage(Math.max(1,(int)(image.getWidth()*ratio)),
                Math.max(1,(int)(image.getHeight()*ratio)),BufferedImage.TYPE_INT_ARGB);
            var graphics=result.createGraphics();
            try {
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                graphics.drawImage(image,0,0,result.getWidth(),result.getHeight(),null);
            } finally { graphics.dispose(); }
            var out=new ByteArrayOutputStream();
            if(!ImageIO.write(result,"PNG",out)) throw new IOException("当前运行环境缺少 PNG 编码器。");
            if(out.size()<=CatalogDetails.MAX_COVER_BYTES) return out.toByteArray();
        }
        throw new IOException("无法把图片缩小到封面容量限制内。");
    }
}
