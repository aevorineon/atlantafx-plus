/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Order;
import atlantafx.orders.domain.OrderStore.Status;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 按订单创建日分组，只读当前状态与订单行价格快照，不构造交易记录。 */
record OrderAnalytics(LocalDate firstDay, LocalDate lastDay, List<Bucket> buckets, Map<Status, Long> counts,
                      long total, long previousTotal, BigDecimal booked, BigDecimal previousBooked,
                      Long completed, Long previousCompleted, List<OrderStore.Product> inventory) {
    record Bucket(LocalDate firstDay, LocalDate lastDay, long orders, BigDecimal booked) {}

    static OrderAnalytics calculate(List<Order> orders, List<OrderStore.Product> products,
                                    LocalDate end, ZoneId zone, int days) {
        if (days < 1 || days > 366) throw new IllegalArgumentException("日期范围须在 1～366 天之间。");
        LocalDate start = end.minusDays(days - 1L);
        LocalDate priorStart = start.minusDays(days);
        int bucketSize = days > 45 ? 7 : (days > 14 ? 3 : 1);
        int size = (days + bucketSize - 1) / bucketSize;
        long[] volumes = new long[size];
        BigDecimal[] sums = new BigDecimal[size];
        java.util.Arrays.fill(sums, BigDecimal.ZERO);
        var states = new EnumMap<Status, Long>(Status.class);
        for (var state : Status.values()) states.put(state, 0L);
        BigDecimal booked = BigDecimal.ZERO, previousBooked = BigDecimal.ZERO;
        long total = 0, previousTotal = 0, completed = 0, previousCompleted = 0;
        for (var order : orders) {
            LocalDate created = order.createdAt().atZone(zone).toLocalDate();
            if (created.isAfter(end) || created.isBefore(priorStart)) continue;
            boolean countedAsBooked = switch (order.status()) {
                case CONFIRMED, SHIPPED, COMPLETED -> true;
                case DRAFT, CANCELLED -> false;
            };
            if (created.isBefore(start)) {
                previousTotal++;
                if (order.status() == Status.COMPLETED) previousCompleted++;
                if (countedAsBooked) previousBooked = previousBooked.add(order.total());
                continue;
            }
            int group = (int) (ChronoUnit.DAYS.between(start, created) / bucketSize);
            total++;
            volumes[group]++;
            states.merge(order.status(), 1L, Long::sum);
            if (order.status() == Status.COMPLETED) completed++;
            if (countedAsBooked) {
                BigDecimal value = order.total();
                booked = booked.add(value);
                sums[group] = sums[group].add(value);
            }
        }
        var buckets = new ArrayList<Bucket>(size);
        for (int n = 0; n < size; n++) {
            LocalDate from = start.plusDays((long) n * bucketSize);
            LocalDate to = from.plusDays(bucketSize - 1L);
            buckets.add(new Bucket(from, to.isAfter(end) ? end : to, volumes[n], sums[n]));
        }
        var inventory = products.stream().sorted(Comparator.comparingInt(OrderStore.Product::available)
            .thenComparing(OrderStore.Product::sku)).limit(10).toList();
        return new OrderAnalytics(start, end, List.copyOf(buckets), Map.copyOf(states), total, previousTotal,
            booked, previousBooked, total == 0 ? null : completed,
            previousTotal == 0 ? null : previousCompleted, inventory);
    }

    double completionRate() { return completed == null ? 0 : 100.0 * completed / total; }
    Double priorCompletionRate() { return previousCompleted == null ? null : 100.0 * previousCompleted / previousTotal; }
}
