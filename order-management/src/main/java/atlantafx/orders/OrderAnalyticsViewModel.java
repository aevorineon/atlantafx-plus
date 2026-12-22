/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.scaffold.mvvm.UiState;
import atlantafx.orders.scaffold.mvvm.ViewModel;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** 只读分析的 ViewModel：注入数据来源和时钟，管理查询条件与结果，不依赖图表控件。 */
final class OrderAnalyticsViewModel extends ViewModel {
    static final List<Integer> RANGES = List.of(7, 30, 90);

    private final Supplier<OrderStore.AnalyticsSnapshot> read;
    private final Clock clock;
    private final ReadOnlyObjectWrapper<UiState<OrderAnalytics>> state = new ReadOnlyObjectWrapper<>(
        this, "state", UiState.idle());
    private int days = 30;

    OrderAnalyticsViewModel(Supplier<OrderStore.AnalyticsSnapshot> read, Clock clock) {
        this.read = Objects.requireNonNull(read, "read");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    int days() { return days; }
    ReadOnlyObjectProperty<UiState<OrderAnalytics>> stateProperty() { return state.getReadOnlyProperty(); }

    void onResult(Consumer<UiState<OrderAnalytics>> render) {
        Objects.requireNonNull(render, "render");
        listen(stateProperty(), (_, _, result) -> render.accept(result));
        render.accept(state.get());
    }

    void selectDays(int days) {
        if (!RANGES.contains(days)) throw new IllegalArgumentException("不支持的分析周期: " + days);
        if (isClosed() || this.days == days) return;
        this.days = days;
        refresh();
    }

    @Override protected void onRefresh() {
        // 订单仓库提供不可变内存快照；此处查询不会从磁盘重读或写入台账。
        var snapshot = read.get();
        var result = OrderAnalytics.calculate(snapshot.orders(), snapshot.products(),
            LocalDate.now(clock), clock.getZone(), days);
        state.set(UiState.success(result, result.total() == 0 && result.inventory().isEmpty()));
    }
}
