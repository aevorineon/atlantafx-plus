/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import static org.junit.jupiter.api.Assertions.*;

import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.CatalogDetails;
import atlantafx.orders.domain.OrderStore.Status;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 验证图片、商品详情与订单库存使用相同的原子提交。 */
final class ProductCatalogTest {
    @TempDir Path temp;

    @Test void normalizedCoverAndBusinessFieldsSurviveReopenAndOrderShipment() throws Exception {
        Path image=temp.resolve("sample.png");
        var source=new BufferedImage(800,480,BufferedImage.TYPE_INT_ARGB);
        source.setRGB(10,10,0xff3185d9);
        ImageIO.write(source,"PNG",image.toFile());
        byte[] cover=ProductImageCodec.normalize(image);
        var thumbnail=ImageIO.read(new ByteArrayInputStream(cover));
        assertEquals(384,thumbnail.getWidth());
        assertTrue(cover.length<=CatalogDetails.MAX_COVER_BYTES);
        var crop=ProductImageCodec.crop(cover,12,0,100);
        var cropped=ImageIO.read(new ByteArrayInputStream(crop));
        assertEquals(100,cropped.getWidth());
        assertEquals(100,cropped.getHeight());
        assertThrows(java.io.IOException.class,()->ProductImageCodec.crop(cover,345,0,100));
        assertEquals(384,ImageIO.read(new ByteArrayInputStream(cover)).getWidth());
        var path=temp.resolve("workspace.dat");
        var store=OrderStore.open(path);
        var details=new CatalogDetails("tech/cables",List.of("编织","USB-C"),4,cover);
        var item=store.createCatalogProduct("probe01","测试商品",new BigDecimal("9.90"),6,details);
        byte expected=details.cover()[0];
        cover[0]=0;
        assertEquals(expected,details.cover()[0]);
        var draft=store.createDraft("本地测试","",Map.of("PROBE01",3));
        store.transition(draft.id(),Status.CONFIRMED);
        store.transition(draft.id(),Status.SHIPPED);
        var reopened=OrderStore.open(path);
        var current=reopened.catalogProducts().stream().filter(p->p.product().sku().equals(item.product().sku())).findFirst().orElseThrow();
        assertEquals(details,current.details());
        assertEquals(3,current.product().stock());
        assertEquals(0,current.product().reserved());
        assertTrue(current.needsReorder());
    }

    @Test void staleCatalogOperationPreservesCurrentOrderAndSnapshotBytes() throws Exception {
        var path=temp.resolve("workspace.dat");
        var store=OrderStore.open(path);
        var original=store.catalogProducts().getFirst();
        String sku=original.product().sku();
        var second=OrderStore.open(path);
        var draft=second.createDraft("并发测试","",Map.of(sku,1));
        second.transition(draft.id(),Status.CONFIRMED);
        byte[] before=Files.readAllBytes(path);
        assertThrows(IllegalStateException.class,()->store.reviseCatalogProduct(original,"陈旧编辑",BigDecimal.ONE,25,CatalogDetails.EMPTY));
        assertThrows(IllegalStateException.class,()->store.deleteCatalogProduct(original));
        assertArrayEquals(before,Files.readAllBytes(path));
        assertEquals(1,OrderStore.open(path).products().stream().filter(p->p.sku().equals(sku)).findFirst().orElseThrow().reserved());
    }

    @Test void deletingUnusedProductAlsoDeletesMetadataAndRecreationHasNoOldTags() throws Exception {
        var path=temp.resolve("workspace.dat");
        var store=OrderStore.open(path);
        var saved=store.createCatalogProduct("temp-sku","待删除",BigDecimal.ONE,0,
            new CatalogDetails("office/id",List.of("旧关键字"),6,null));
        assertTrue(store.deleteCatalogProduct(saved));
        assertTrue(store.createProduct("temp-sku","重用 SKU",BigDecimal.ONE,0).sku().equals("TEMP-SKU"));
        var current=OrderStore.open(path).catalogProducts().stream().filter(it->it.product().sku().equals("TEMP-SKU")).findFirst().orElseThrow();
        assertEquals(CatalogDetails.EMPTY,current.details());
    }

    @Test void imageImportRejectsUnsupportedAndUnboundedInput() throws Exception {
        Path fake=temp.resolve("fake.jpg"),giant=temp.resolve("giant.png"),gif=temp.resolve("wrong.gif");
        Files.writeString(fake,"not an image");
        Files.write(giant,new byte[ProductImageCodec.MAX_INPUT+1]);
        ImageIO.write(new BufferedImage(16,16,BufferedImage.TYPE_INT_RGB),"GIF",gif.toFile());
        assertThrows(java.io.IOException.class,()->ProductImageCodec.normalize(fake));
        assertThrows(java.io.IOException.class,()->ProductImageCodec.normalize(giant));
        assertThrows(java.io.IOException.class,()->ProductImageCodec.normalize(gif));
    }
}
