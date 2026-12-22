/* SPDX-License-Identifier: MIT */
package atlantafx.orders.domain;

import atlantafx.orders.domain.OrderStore.Order;
import atlantafx.orders.domain.OrderStore.Status;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.READ;
import static java.nio.file.StandardOpenOption.WRITE;

/** 履约安排与售后回访的本机记录。交接复核不直接改变订单状态或库存。 */
public final class OperationsStore {
    private static final int MAGIC = 0x504F5053; // POPS
    private static final int VERSION = 1;
    private static final long MAX_BYTES = 24L * 1024 * 1024;
    public static final LocalTime DAILY_CUTOFF = LocalTime.of(17, 0);

    public enum Priority {
        REGULAR("标准"), URGENT("加急");
        private final String label;
        Priority(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum Outcome {
        REACHED("已回访"), RETRY("未接通，待回访"), DECLINED("拒绝回访");
        private final String label;
        Outcome(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public record Plan(LocalDate date, String worker, String station, Priority priority, Instant verifiedAt,
                       Instant updatedAt) {
        public Plan {
            Objects.requireNonNull(date, "未选择履约日期。");
            if (date.getYear() < 1970 || date.getYear() > 9999) throw new IllegalArgumentException("履约年份不在支持范围。");
            worker = field(worker, "负责人", 60, true);
            station = field(station, "库位", 7, true);
            if (!station.matches("[0-9]{3}-[0-9]{3}")) throw new IllegalArgumentException("库位需为三位数字-三位数字。");
            Objects.requireNonNull(priority);
            Objects.requireNonNull(updatedAt);
            if (verifiedAt != null && verifiedAt.isAfter(updatedAt)) throw new IllegalArgumentException("交接时间无效。");
        }

        public Instant deadline(ZoneId zone) { return date.atTime(DAILY_CUTOFF).atZone(zone).toInstant(); }
    }

    public record Review(Outcome outcome, int rating, String note, Instant updatedAt) {
        public Review {
            Objects.requireNonNull(outcome, "请选择回访结果。");
            note = field(note, "回访备注", 1200, false);
            if (outcome == Outcome.REACHED ? rating < 1 || rating > 5 : rating != 0)
                throw new IllegalArgumentException("已回访需填写 1–5 星，未接通或拒绝不记录评分。");
            Objects.requireNonNull(updatedAt);
        }
    }

    public record Entry(Plan plan, Review review) {
        private static final Entry EMPTY = new Entry(null, null);
    }

    private final OrderStore orders;
    private final Path path;
    private final Path lock;
    private final Clock clock;

    public OperationsStore(OrderStore orders) { this(orders, Clock.systemDefaultZone()); }

    OperationsStore(OrderStore orders, Clock clock) {
        this.orders = Objects.requireNonNull(orders);
        this.path = pathFor(orders.path());
        this.lock = lockFor(orders.path());
        this.clock = Objects.requireNonNull(clock);
    }

    public static Path pathFor(Path orders) { return orders.resolveSibling(orders.getFileName() + ".operations"); }
    public static Path lockFor(Path orders) { return orders.resolveSibling(orders.getFileName() + ".operations.lck"); }

    /** 精确取订单标签最后四位十六进制字符；只用于减少选错订单，不用于安全认证。 */
    public static String handoffSuffix(Order order) {
        String id = Objects.requireNonNull(order).id();
        if (!id.matches(".*[0-9A-Fa-f]{4}$")) throw new IllegalArgumentException("该订单号不支持末四位复核。");
        return id.substring(id.length() - 4).toUpperCase(java.util.Locale.ROOT);
    }

    /** 读取同一时间点的运营快照；本机记录缺失时返回空映射。 */
    public Map<String, Entry> snapshot() throws IOException { return locked(() -> Map.copyOf(read())); }

    public Plan schedule(String id, Plan expected, LocalDate date, String worker, String station, Priority priority) throws IOException {
        return mutate(id, (order, current) -> {
            requireConfirmed(order);
            same(expected, current.plan);
            if (current.plan != null && current.plan.verifiedAt() != null)
                throw new IllegalStateException("已复核的交接记录不可重新安排。");
            if (date == null || date.isBefore(LocalDate.now(clock)))
                throw new IllegalArgumentException("履约安排不能早于今天。");
            return new Entry(new Plan(date, worker, station, priority, null, clock.instant()), current.review);
        }).plan();
    }

    public void withdrawSchedule(String id, Plan expected) throws IOException {
        mutate(id, (order, current) -> {
            requireConfirmed(order);
            same(expected, current.plan);
            if (current.plan == null || current.plan.verifiedAt() != null)
                throw new IllegalStateException("没有可撤销的履约安排。");
            return new Entry(null, current.review);
        });
    }

    public Plan verifyHandoff(String id, Plan expected, String suffix) throws IOException {
        return mutate(id, (order, current) -> {
            requireConfirmed(order);
            same(expected, current.plan);
            var plan = current.plan;
            if (plan == null || plan.verifiedAt() != null) throw new IllegalStateException("仅能复核尚未交接的履约安排。");
            if (!handoffSuffix(order).equalsIgnoreCase(Objects.toString(suffix, "")))
                throw new IllegalArgumentException("标签末四位不匹配，请核对实物上的订单号。");
            Instant now = clock.instant();
            return new Entry(new Plan(plan.date(), plan.worker(), plan.station(), plan.priority(), now, now), current.review);
        }).plan();
    }

    public Review saveReview(String id, Review expected, Outcome outcome, int rating, String note) throws IOException {
        return mutate(id, (order, current) -> {
            if (order.status() != Status.COMPLETED) throw new IllegalStateException("只有已完成订单可录入售后回访。");
            same(expected, current.review);
            return new Entry(current.plan, new Review(outcome, rating, note, clock.instant()));
        }).review();
    }

    private Entry mutate(String id, Mutation mutation) throws IOException {
        // 始终先锁订单快照，再锁运营记录；中途不能有其他进程为该单发货或取消。
        return orders.withCurrentOrder(id, order -> locked(() -> {
            var all = read();
            var next = mutation.update(order, all.getOrDefault(id, Entry.EMPTY));
            if (next.equals(Entry.EMPTY)) all.remove(id); else all.put(id, next);
            write(all);
            return next;
        }));
    }

    private static void requireConfirmed(Order order) {
        if (order.status() != Status.CONFIRMED) throw new IllegalStateException("只有已确认且未发货的订单可修改履约安排。");
    }

    private static void same(Object expected, Object current) {
        if (!Objects.equals(expected, current))
            throw new IllegalStateException("记录已被其他窗口修改，请先刷新再重试。");
    }

    private static String field(String raw, String label, int max, boolean required) {
        String result = raw == null ? "" : raw.strip();
        if ((required && result.isEmpty()) || result.length() > max || result.indexOf('\0') >= 0)
            throw new IllegalArgumentException(label + (required ? "不能为空，且" : "") + "不得超过 " + max + " 字。");
        return result;
    }

    @FunctionalInterface private interface Mutation { Entry update(Order order, Entry entry); }
    @FunctionalInterface private interface IO<T> { T get() throws IOException; }

    private <T> T locked(IO<T> action) throws IOException {
        try (var channel = FileChannel.open(lock, CREATE, WRITE, NOFOLLOW_LINKS)) {
            var result = channel.tryLock();
            if (result == null) throw new IOException("运营记录正被其他实例使用，请稍后重试。");
            try (result) { return action.get(); }
        } catch (OverlappingFileLockException busy) {
            throw new IOException("运营记录正被其他实例使用，请稍后重试。", busy);
        }
    }

    private LinkedHashMap<String, Entry> read() throws IOException {
        var rows = new LinkedHashMap<String, Entry>();
        BasicFileAttributes attrs;
        try { attrs = Files.readAttributes(path, BasicFileAttributes.class, NOFOLLOW_LINKS); }
        catch (NoSuchFileException absent) { return rows; }
        if (!attrs.isRegularFile() || attrs.size() > MAX_BYTES)
            throw new IOException("运营记录应为不超过 24 MiB 的普通文件。");
        try (var input = new DataInputStream(new BufferedInputStream(Files.newInputStream(path, READ, NOFOLLOW_LINKS)))) {
            if (input.readInt() != MAGIC || input.readInt() != VERSION) throw new IOException("不支持的运营记录格式。");
            int count = input.readInt();
            if (count < 0 || count > OrderStore.MAX_ORDERS) throw new IOException("运营记录数量无效。");
            for (int i = 0; i < count; i++) {
                String id = field(input.readUTF(), "单号", 80, true);
                Plan plan = input.readBoolean() ? readPlan(input) : null;
                Review review = input.readBoolean()
                    ? new Review(Outcome.valueOf(input.readUTF()), input.readInt(), input.readUTF(), instant(input))
                    : null;
                var entry = new Entry(plan, review);
                if (entry.equals(Entry.EMPTY) || rows.putIfAbsent(id, entry) != null)
                    throw new IOException("运营记录为空或单号重复。");
            }
            if (input.read() != -1) throw new IOException("运营记录含有无法识别的尾部数据。");
            return rows;
        } catch (EOFException | IllegalArgumentException | DateTimeException invalid) {
            throw new IOException("运营记录损坏，原文件未修改。", invalid);
        }
    }

    private static Plan readPlan(DataInputStream input) throws IOException {
        LocalDate date = LocalDate.ofEpochDay(input.readLong());
        String worker = input.readUTF();
        String station = input.readUTF();
        Priority priority = Priority.valueOf(input.readUTF());
        Instant verified = input.readBoolean() ? instant(input) : null;
        return new Plan(date, worker, station, priority, verified, instant(input));
    }

    private void write(Map<String, Entry> entries) throws IOException {
        if (entries.size() > OrderStore.MAX_ORDERS) throw new IOException("已达到运营记录上限。");
        var temp = Files.createTempFile(path.getParent(), ".operations-write-", ".tmp");
        try {
            try (var channel = FileChannel.open(temp, WRITE);
                 var out = new DataOutputStream(new BufferedOutputStream(Channels.newOutputStream(channel)))) {
                out.writeInt(MAGIC);
                out.writeInt(VERSION);
                out.writeInt(entries.size());
                for (var pair : entries.entrySet()) {
                    out.writeUTF(pair.getKey());
                    var plan = pair.getValue().plan();
                    out.writeBoolean(plan != null);
                    if (plan != null) {
                        out.writeLong(plan.date().toEpochDay());
                        out.writeUTF(plan.worker());
                        out.writeUTF(plan.station());
                        out.writeUTF(plan.priority().name());
                        out.writeBoolean(plan.verifiedAt() != null);
                        if (plan.verifiedAt() != null) instant(out, plan.verifiedAt());
                        instant(out, plan.updatedAt());
                    }
                    var review = pair.getValue().review();
                    out.writeBoolean(review != null);
                    if (review != null) {
                        out.writeUTF(review.outcome().name());
                        out.writeInt(review.rating());
                        out.writeUTF(review.note());
                        instant(out, review.updatedAt());
                    }
                }
                out.flush();
                if (channel.size() > MAX_BYTES) throw new IOException("运营记录超出 24 MiB，本次写入未保存。");
                channel.force(true);
            }
            try { Files.move(temp, path, ATOMIC_MOVE, REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("当前目录不支持原子提交，原运营记录未修改。", unsupported);
            }
        } finally { Files.deleteIfExists(temp); }
    }

    private static Instant instant(DataInputStream input) throws IOException {
        long seconds = input.readLong();
        int nanos = input.readInt();
        if (nanos < 0 || nanos > 999_999_999) throw new IOException("运营记录时间无效。");
        return Instant.ofEpochSecond(seconds, nanos);
    }

    private static void instant(DataOutputStream output, Instant when) throws IOException {
        output.writeLong(when.getEpochSecond());
        output.writeInt(when.getNano());
    }
}
