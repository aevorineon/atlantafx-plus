/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.mvvm;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/** 把不可变实体映射到可编辑属性：只有显式提交成功后才修改基线，取消可原样复原。 */
public final class Draft<T> {
    private final List<Field<T, ?>> fields = new ArrayList<>();
    private final ReadOnlyBooleanWrapper dirty = new ReadOnlyBooleanWrapper();
    private T base;
    private boolean restoring;

    public Draft(T starting) { base = Objects.requireNonNull(starting); }

    /** writer 返回新实例，不能修改传入的基线对象。 */
    public <V> ObjectProperty<V> field(Function<T, V> reader, BiFunction<T, V, T> writer) {
        var field = new Field<>(Objects.requireNonNull(reader), Objects.requireNonNull(writer),
                new SimpleObjectProperty<V>(reader.apply(base)));
        field.value().addListener(ignored -> changed());
        fields.add(field);
        return field.value();
    }

    public ReadOnlyBooleanProperty dirtyProperty() { return dirty.getReadOnlyProperty(); }
    public boolean dirty() { return dirty.get(); }

    public T snapshot() {
        T result = base;
        for (var field : fields) result = field.apply(result);
        return result;
    }

    public void reset() { resetTo(base); }

    /** 用已确认的实体更新基线，同时恢复或加载字段值。 */
    public void resetTo(T committed) {
        base = Objects.requireNonNull(committed);
        restoring = true;
        try { fields.forEach(field -> field.restore(base)); }
        finally { restoring = false; changed(); }
    }

    private void changed() {
        if (!restoring) dirty.set(fields.stream().anyMatch(field -> field.changed(base)));
    }

    private record Field<T, V>(Function<T, V> reader, BiFunction<T, V, T> writer, ObjectProperty<V> value) {
        T apply(T source) { return Objects.requireNonNull(writer.apply(source, value.get())); }
        void restore(T source) { value.set(reader.apply(source)); }
        boolean changed(T source) { return !Objects.equals(value.get(), reader.apply(source)); }
    }
}
