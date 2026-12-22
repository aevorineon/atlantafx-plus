/* SPDX-License-Identifier: MIT */
package atlantafx.orders.feature.suppliers;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * 独立本地示例仓库。无档案时读取内置样例；写入使用临时文件和原子替换。
 * 不支持原子替换的卷会明确拒绝保存，不降级覆盖旧数据。
 */
public final class FileSupplierRepository implements SupplierRepository {
    private static final int MAGIC = 0x41535031; // ASP1
    private static final int MAX_ROWS = 500;
    private static final long MAX_FILE_BYTES = 1_048_576;
    private static final List<Supplier> DEMO = List.of(
        demo(1, "SUP-001", "云帆办公用品（示例）", "林经理", 4, Supplier.Status.ACTIVE),
        demo(2, "SUP-002", "星海数码配件（示例）", "周经理", 7, Supplier.Status.ACTIVE),
        demo(3, "SUP-003", "远山仓储耗材（示例）", "许经理", 12, Supplier.Status.PAUSED)
    );

    private final Path file;
    private final Path lockFile;

    public FileSupplierRepository(Path file) {
        this.file = Objects.requireNonNull(file, "供应商数据路径不能为空").toAbsolutePath().normalize();
        if (this.file.getParent() == null || this.file.getFileName() == null) {
            throw new IllegalArgumentException("供应商数据路径必须指向文件。");
        }
        lockFile = this.file.resolveSibling(this.file.getFileName() + ".lck");
    }

    /** 只读路径，不会在查看或搜索时创建文件。 */
    @Override public List<Supplier> load() throws IOException {
        BasicFileAttributes attributes;
        try {
            attributes = Files.readAttributes(file, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        } catch (NoSuchFileException missing) {
            return DEMO;
        }
        if (!attributes.isRegularFile() || attributes.size() > MAX_FILE_BYTES) {
            throw new IOException("供应商档案类型或大小无效。");
        }
        try (var data = new DataInputStream(new BufferedInputStream(Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)))) {
            if (data.readInt() != MAGIC) throw new IOException("供应商档案格式不受支持。");
            int count = data.readInt();
            if (count < 0 || count > MAX_ROWS) throw new IOException("供应商档案行数无效。");
            var rows = new ArrayList<Supplier>(count);
            for (int i = 0; i < count; i++) {
                var id = new UUID(data.readLong(), data.readLong());
                rows.add(new Supplier(id, data.readUTF(), data.readUTF(), data.readUTF(), data.readUTF(),
                    data.readInt(), Supplier.Status.valueOf(data.readUTF()), data.readUTF()));
            }
            if (data.read() != -1) throw new IOException("供应商档案含有多余数据。");
            validateRows(rows);
            return List.copyOf(rows);
        } catch (IllegalArgumentException invalid) {
            throw new IOException("供应商档案内容无效。", invalid);
        }
    }

    @Override public List<Supplier> update(UnaryOperator<List<Supplier>> change) throws IOException {
        Objects.requireNonNull(change, "更新操作不能为空");
        Files.createDirectories(file.getParent());
        try (var channel = FileChannel.open(lockFile,
            StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var lock = channel.tryLock()) {
            if (lock == null) throw new IOException("另一个实例正在保存供应商，请稍后刷新。");
            var before = load();
            var rows = List.copyOf(change.apply(before));
            validateRows(rows);
            if (!rows.equals(before)) write(rows);
            return rows;
        } catch (OverlappingFileLockException busy) {
            throw new IOException("另一个实例正在保存供应商，请稍后刷新。", busy);
        }
    }

    private void write(List<Supplier> rows) throws IOException {
        // 同目录临时文件确保移动不会横跨文件系统。关闭后再替换，方便 Windows 共享检查。
        var pending = Files.createTempFile(file.getParent(), ".suppliers-", ".pending");
        try {
            try (var data = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(pending)))) {
                data.writeInt(MAGIC);
                data.writeInt(rows.size());
                for (var row : rows) {
                    data.writeLong(row.id().getMostSignificantBits());
                    data.writeLong(row.id().getLeastSignificantBits());
                    data.writeUTF(row.code());
                    data.writeUTF(row.name());
                    data.writeUTF(row.contact());
                    data.writeUTF(row.phone());
                    data.writeInt(row.leadDays());
                    data.writeUTF(row.status().name());
                    data.writeUTF(row.note());
                }
            }
            try (var contents = FileChannel.open(pending, StandardOpenOption.WRITE)) {
                contents.force(true);
            }
            Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    private static void validateRows(List<Supplier> rows) {
        if (rows.size() > MAX_ROWS) throw new IllegalArgumentException("本地示例最多维护 " + MAX_ROWS + " 家供应商。");
        var ids = new HashSet<UUID>();
        var codes = new HashSet<String>();
        for (var row : rows) {
            if (!ids.add(row.id()) || !codes.add(row.code())) {
                throw new IllegalArgumentException("供应商标识或编码重复。");
            }
        }
    }

    private static Supplier demo(long id, String code, String name, String contact, int leadDays, Supplier.Status status) {
        return new Supplier(new UUID(0L, id), code, name, contact, "", leadDays, status, "内置演示档案，可按需修改或删除。");
    }
}
