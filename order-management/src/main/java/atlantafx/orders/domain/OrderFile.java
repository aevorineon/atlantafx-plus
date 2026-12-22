/* SPDX-License-Identifier: MIT */
package atlantafx.orders.domain;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.nio.file.StandardOpenOption.*;

import atlantafx.orders.domain.OrderStore.*;
import static atlantafx.orders.domain.OrderStore.MAX_LINES;
import static atlantafx.orders.domain.OrderStore.MAX_ORDERS;
import static atlantafx.orders.domain.OrderStore.MAX_PRODUCTS;
import java.io.*;
import java.math.BigDecimal;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

/** 版本化本地快照，锁住读取-检查-写入整个事务，而不是仅锁写入。 */
final class OrderFile {
    private static final int MAGIC=0x504F5244; // PORD
    private static final int BASE_VERSION=1;
    private static final int CATALOG_VERSION=2;
    private static final long MAX_BYTES=32L*1024*1024;
    private final Path path;
    private final Path lockPath;

    OrderFile(Path path) {
        this.path=Objects.requireNonNull(path).toAbsolutePath().normalize();
        if(this.path.getFileName()==null) throw new IllegalArgumentException("需要指定文件，而不是文件系统根目录。");
        lockPath=this.path.resolveSibling(this.path.getFileName()+".lck");
    }
    Path path(){return path;}
    State initialize(Supplier<State> first) throws IOException {
        Files.createDirectories(path.getParent());
        return locked(() -> {
            try{return read();}
            catch(NoSuchFileException missing){var next=first.get();write(next);return next;}
        });
    }
    State load() throws IOException {return locked(this::read);}
    @FunctionalInterface interface SnapshotAction<T> { T use(State snapshot) throws IOException; }
    /** 仅用于需要在独立本地台账提交前保持订单状态不变的操作。 */
    <T> T withSnapshot(SnapshotAction<T> action) throws IOException {return locked(() -> action.use(read()));}
    record Result<T>(State state,T value){}
    <T> Result<T> update(Function<State,T> operation) throws IOException {
        return locked(() -> {
            var next=read();
            var result=operation.apply(next);
            next.validate();
            write(next);
            return new Result<>(next,result);
        });
    }
    @FunctionalInterface private interface Task<T> { T run() throws IOException; }
    private <T> T locked(Task<T> task) throws IOException {
        try(var channel=FileChannel.open(lockPath,CREATE,WRITE,NOFOLLOW_LINKS)){
            var lock=channel.tryLock();
            if(lock==null) throw new IOException("订单文件正被其他实例使用，请稍后重试。");
            try(lock){ return task.run(); }
        } catch(OverlappingFileLockException busy) {
            throw new IOException("订单文件正在使用，请稍后重试。",busy);
        }
    }
    private State read() throws IOException {
        var attrs=Files.readAttributes(path,BasicFileAttributes.class,NOFOLLOW_LINKS);
        if(!attrs.isRegularFile() || attrs.size()>MAX_BYTES) throw new IOException("订单快照必须是 32 MiB 内的普通文件。");
        try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(path,READ,NOFOLLOW_LINKS)))) {
            if(in.readInt()!=MAGIC) throw new IOException("不是订单数据文件。原文件未修改。");
            int version=in.readInt();
            if(version!=BASE_VERSION && version!=CATALOG_VERSION) throw new IOException("不支持的订单文件版本。原文件未修改。");
            var catalog=new LinkedHashMap<String,Product>();
            var records=new LinkedHashMap<String,Order>();
            for(int p=0,count=count(in,MAX_PRODUCTS);p<count;p++) {
                var product=new Product(in.readUTF(),in.readUTF(),amount(in),in.readInt(),0);
                if(catalog.putIfAbsent(product.sku(),product)!=null) throw new IOException("商品 SKU 重复。");
            }
            for(int o=0,count=count(in,MAX_ORDERS);o<count;o++) {
                String id=in.readUTF(), customer=in.readUTF(), note=in.readUTF();
                Status status=Status.valueOf(in.readUTF());
                Instant created=time(in), updated=time(in);
                var lines=new ArrayList<Line>();
                for(int j=0,len=count(in,MAX_LINES);j<len;j++)
                    lines.add(new Line(in.readUTF(),in.readUTF(),amount(in),in.readInt()));
                var order=new Order(id,customer,note,lines,status,created,updated);
                if(records.putIfAbsent(order.id(),order)!=null) throw new IOException("数据包含重复单号。");
            }
            var details=new LinkedHashMap<String,CatalogDetails>();
            if(version==CATALOG_VERSION) {
                long coverTotal=0;
                for(int i=0,n=count(in,MAX_PRODUCTS);i<n;i++) {
                    String sku=in.readUTF(),category=in.readUTF();
                    var tags=new ArrayList<String>();
                    for(int j=0,len=count(in,8);j<len;j++) tags.add(in.readUTF());
                    int threshold=in.readInt(), imageSize=count(in,CatalogDetails.MAX_COVER_BYTES);
                    coverTotal+=imageSize;
                    if(coverTotal>CatalogDetails.TOTAL_COVER_BYTES) throw new IOException("封面区超过 8 MiB。");
                    byte[] bytes=in.readNBytes(imageSize);
                    if(bytes.length!=imageSize) throw new EOFException("封面图像不完整。");
                    if(details.putIfAbsent(sku,new CatalogDetails(category,tags,threshold,bytes))!=null)
                        throw new IOException("商品详情 SKU 重复。");
                }
            }
            if(in.read()!=-1) throw new IOException("订单文件包含无法识别的尾部数据。");
            var snapshot=new State(catalog,records,details);
            snapshot.validate();
            return snapshot;
        } catch(EOFException truncated) {
            throw new IOException("订单文件不完整。原文件未修改。",truncated);
        } catch(IllegalArgumentException | ArithmeticException | DateTimeException invalid) {
            throw new IOException("订单文件存在无效记录。原文件未修改。",invalid);
        }
    }
    private void write(State state) throws IOException {
        Path temp=Files.createTempFile(path.getParent(),".order-write-",".tmp");
        try {
            try(var channel=FileChannel.open(temp,WRITE);
                var out=new DataOutputStream(new BufferedOutputStream(Channels.newOutputStream(channel)))) {
                boolean hasDetails=!state.catalogDetails().isEmpty();
                out.writeInt(MAGIC); out.writeInt(hasDetails?CATALOG_VERSION:BASE_VERSION);
                out.writeInt(state.products().size());
                for(var product:state.products().values()) {
                    out.writeUTF(product.sku()); out.writeUTF(product.name()); amount(out,product.price()); out.writeInt(product.stock());
                }
                out.writeInt(state.orders().size());
                for(var order:state.orders().values()) {
                    out.writeUTF(order.id()); out.writeUTF(order.customer()); out.writeUTF(order.note());
                    out.writeUTF(order.status().name()); time(out,order.createdAt()); time(out,order.updatedAt());
                    out.writeInt(order.lines().size());
                    for(var line:order.lines()) {
                        out.writeUTF(line.sku()); out.writeUTF(line.name()); amount(out,line.price()); out.writeInt(line.quantity());
                    }
                }
                if(hasDetails) {
                    out.writeInt(state.catalogDetails().size());
                    for(var entry:state.catalogDetails().entrySet()) {
                        var detail=entry.getValue();
                        out.writeUTF(entry.getKey()); out.writeUTF(detail.category());
                        out.writeInt(detail.tags().size());
                        for(var tag:detail.tags()) out.writeUTF(tag);
                        out.writeInt(detail.reorderPoint()); out.writeInt(detail.coverSize()); out.write(detail.cover());
                    }
                }
                out.flush();
                if(channel.size()>MAX_BYTES) throw new IOException("本地订单快照超过 32 MiB；本次写入未保存。");
                channel.force(true);
            }
            try { Files.move(temp,path,ATOMIC_MOVE,REPLACE_EXISTING); }
            catch(AtomicMoveNotSupportedException unsupported) {
                throw new IOException("当前文件系统不支持原子提交。请使用本机普通目录。",unsupported);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
    private static int count(DataInputStream in,int maximum) throws IOException {
        int value=in.readInt();
        if(value<0 || value>maximum) throw new IOException("记录数量超出允许范围。");
        return value;
    }
    private static Instant time(DataInputStream in) throws IOException {
        long seconds=in.readLong(); int nanos=in.readInt();
        if(nanos<0 || nanos>999_999_999) throw new IOException("订单时间格式无效。");
        return Instant.ofEpochSecond(seconds,nanos);
    }
    private static void time(DataOutputStream out,Instant at) throws IOException {
        out.writeLong(at.getEpochSecond()); out.writeInt(at.getNano());
    }
    private static BigDecimal amount(DataInputStream in) throws IOException {return BigDecimal.valueOf(in.readLong(),2);}
    private static void amount(DataOutputStream out,BigDecimal value) throws IOException {out.writeLong(value.movePointRight(2).longValueExact());}
}
