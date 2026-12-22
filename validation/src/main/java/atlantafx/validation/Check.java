/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 代表一次验证检查.
 *
 * @param <T>       需要验证的对象的类型
 * @param must      检查成功必须满足的条件
 * @param code      如果 {@code must} 条件未满足,可选代码返回
 * @param message   如果{@code must}条件未得到满足,则返回的可选信件
 * @param condition 决定是否应当评价此检查的可选上游
 */
public record Check<T extends @Nullable Object>(Predicate<? super @Nullable T> must,
                                                int code,
                                                @Nullable MessageProvider<T> message,
                                                @Nullable Predicate<? super @Nullable T> condition) {

    /**
     * 根据检查条件测试给定对象。
     *
     * @param t the object to be tested, which may be null
     * @return true如果对象满足了检查,false否则
     */
    public boolean test(@Nullable T t) {
        if (condition != null && !condition.test(t)) {
            return true;
        }
        return must().test(t);
    }

    //*************************************************************************

    /**
     * 检查一个值是否匹配所有给定的上游。
     */
    @SafeVarargs
    public static <T> Predicate<@Nullable T> allOf(Predicate<? super T>... predicates) {
        return v -> {
            for (Predicate<? super T> p : predicates) {
                if (!p.test(v)) {
                    return false;
                }
            }
            return true;
        };
    }

    /**
     * 检查一个值是否匹配至少一个给定的上游值。
     */
    @SafeVarargs
    public static <T> Predicate<@Nullable T> anyOf(Predicate<? super T>... predicates) {
        return v -> {
            for (Predicate<? super T> p : predicates) {
                if (p.test(v)) {
                    return true;
                }
            }
            return false;
        };
    }

    /**
     * 检查一个值是否匹配任何给定的上游。
     */
    @SafeVarargs
    public static <T> Predicate<@Nullable T> noneOf(Predicate<? super T>... predicates) {
        return v -> {
            for (Predicate<? super T> p : predicates) {
                if (p.test(v)) {
                    return false;
                }
            }
            return true;
        };
    }

    /**
     * Wraps a predicate to evaluate if the input is non-null, yielding {@code true}
     * for {@code null} values.
     *
     * @param condition 用于评估输入何时出现
     * @return {@code true}如果输入是{@code null}或满足条件
     */
    public static <V> Predicate<@Nullable V> nullable(Predicate<V> condition) {
        return v -> v == null || condition.test(v);
    }

    /**
     * Wraps a predicate to require non-null input, yielding {@code false} for {@code null} values.
     *
     * @param condition 用于评估输入何时出现
     * @return {@code true} if the input is non-null and satisfies the condition
     */
    public static <V> Predicate<@Nullable V> required(Predicate<V> condition) {
        return v -> v != null && condition.test(v);
    }

    //region OBJECTS
    //*************************************************************************
    public static final class Objects {

        private Objects() {
            // utility
        }

        /**
         * 检查对象是否为 {@code null}。
         */
        public static <T> Predicate<@Nullable T> isNull() {
            return java.util.Objects::isNull;
        }

        /**
         * 检查对象是否不是 {@code null}。
         */
        public static <T> Predicate<@Nullable T> isNotNull() {
            return java.util.Objects::nonNull;
        }

        /**
         * 检查对象是否与目标值相等。
         */
        public static <T> Predicate<@Nullable T> isEqual(@Nullable T target) {
            return o -> java.util.Objects.equals(target, o);
        }

        /**
         * 检查对象是否与目标值不相等。
         */
        public static <T> Predicate<@Nullable T> isNotEqual(@Nullable T target) {
            return o -> !java.util.Objects.equals(target, o);
        }

        /**
         * 检查一个值是否与给定对象的引用相同。
         */
        public static <T> Predicate<@Nullable T> isSame(@Nullable T other) {
            return o -> o == other;
        }

        /**
         * 检查一个值是否与给定对象的引用不相同。
         */
        public static <T> Predicate<@Nullable T> isNotSame(@Nullable T other) {
            return o -> o != other;
        }

        /**
         * 检查一个值是否等于给定的值之一。
         */
        @SafeVarargs
        public static <T> Predicate<@Nullable T> oneOf(@Nullable T @Nullable... values) {
            return o -> {
                if (o == null || values == null) {
                    return false;
                }
                for (T v : values) {
                    if (java.util.Objects.equals(o, v)) {
                        return true;
                    }
                }
                return false;
            };
        }

        /**
         * 检查一个值是否等于给定的值之一。
         */
        public static <T> Predicate<@Nullable T> oneOf(@Nullable Collection<@Nullable T> values) {
            return o -> o != null && values != null && values.contains(o);
        }

        /**
         * 检查一个值是否不是给定的值。
         */
        @SafeVarargs
        public static <T> Predicate<@Nullable T> noneOf(@Nullable T @Nullable... values) {
            return o -> {
                if (values == null) {
                    return true;
                }
                if (o == null) {
                    return false;
                }
                for (T v : values) {
                    if (java.util.Objects.equals(o, v)) {
                        return false;
                    }
                }
                return true;
            };
        }

        /**
         * 检查一个值是否不是给定的值。
         */
        public static <T> Predicate<@Nullable T> noneOf(@Nullable Collection<@Nullable T> values) {
            return o -> {
                if (values == null) {
                    return true;
                }
                if (o == null) {
                    return false;
                }
                return !values.contains(o);
            };
        }

        /**
         * 检查一个值是否是给定类型的实例。
         */
        public static Predicate<@Nullable Object> isInstanceOf(@Nullable Class<?> type) {
            //noinspection PointlessNullCheck
            return o -> o != null && type != null && type.isInstance(o);
        }

        /**
         * 检查一个值是否不是给定类型的实例。
         */
        public static Predicate<@Nullable Object> isNotInstanceOf(@Nullable Class<?> type) {
            //noinspection PointlessNullCheck
            return o -> o == null || type == null || !type.isInstance(o);
        }
    }
    // endregion

    //region BOOLEANS
    //*************************************************************************

    public static final class Booleans {

        private Booleans() {
            // utility
        }

        /**
         * 检查一个值是否为 {@code true}。
         */
        public static Predicate<@Nullable Boolean> isTrue() {
            return b -> b != null && b;
        }

        /**
         * 检查一个值是否为 {@code false}。
         */
        public static Predicate<@Nullable Boolean> isFalse() {
            return b -> b != null && !b;
        }
    }
    //endregion

    //region COLLECTIONS
    //*************************************************************************

    public static final class Collections {

        private Collections() {
            // utility
        }

        /**
         * 检查收藏是否为非 null , 并且没有包含元素。
         */
        public static <C extends Collection<?>> Predicate<@Nullable C> isEmpty() {
            return c -> c != null && c.isEmpty();
        }

        /**
         * Checks if a collection is non-null and contains elements.
         */
        public static <C extends Collection<?>> Predicate<@Nullable C> isNotEmpty() {
            return c -> c != null && !c.isEmpty();
        }

        /**
         * 检查收藏是否具有给定的大小。
         */
        public static <T> Predicate<@Nullable Collection<T>> hasSize(int size) {
            return c -> c != null && c.size() == size;
        }

        /**
         * 检查收藏的大小是否严格大于给定的大小。
         */
        public static <T> Predicate<@Nullable Collection<T>> sizeGreaterThan(int size) {
            return c -> c != null && c.size() > size;
        }

        /**
         * 检查收藏的大小是否严格大于或等于给定的大小.
         */
        public static <T> Predicate<@Nullable Collection<T>> sizeGreaterOrEqual(int size) {
            return c -> c != null && c.size() >= size;
        }

        /**
         * 检查收藏的大小是否严格小于给定的大小。
         */
        public static <T> Predicate<@Nullable Collection<T>> sizeLessThan(int size) {
            return c -> c != null && c.size() < size;
        }

        /**
         * 检查收藏的大小是否严格小于或等同给定的大小.
         */
        public static <T> Predicate<@Nullable Collection<T>> sizeLessOrEqual(int size) {
            return c -> c != null && c.size() <= size;
        }

        /**
         * 检查收藏的元素计数是否在指定范围内。
         *
         * @param min 下界（包含边界值）
         * @param max 上限( 排他性)
         * @return {@code true}如果收藏大小在 [min, 最大] 之内
         */
        public static <C extends Collection<?>> Predicate<@Nullable C> sizeInside(int min, int max) {
            return c -> c != null && c.size() >= min && c.size() < max;
        }

        /**
         * 检查收藏的元素计数是否在指定范围内(包括).
         *
         * @param min 下界（包含边界值）
         * @param max 上方绑定( 包括)
         * @return {@code true}如果收藏大小在 [min, 最大] 之内
         */
        public static <C extends Collection<?>> Predicate<@Nullable C> sizeBetween(int min, int max) {
            return c -> c != null && c.size() >= min && c.size() <= max;
        }

        /**
         * 检查收藏中的所有元素是否符合条件。
         *
         * @param condition 每一要素评估的条件
         * @return {@code true} if the collection is non-null and every element matches
         */
        public static <E, C extends Collection<E>> Predicate<@Nullable C> allMatch(
            @Nullable Predicate<@Nullable E> condition) {

            return c -> {
                if (c == null || condition == null) return false;
                for (E e : c) {
                    if (!condition.test(e)) {
                        return false;
                    }
                }
                return true;
            };
        }

        /**
         * 检查收藏中至少有一个元素是否符合条件。
         *
         * @param condition 对照要素评价的条件
         * @return {@code true} if the collection is non-null and at least one element matches
         */
        public static <E, C extends Collection<E>> Predicate<@Nullable C> anyMatch(
            @Nullable Predicate<@Nullable E> condition) {

            return c -> {
                if (c == null || condition == null) return false;
                for (E e : c) {
                    if (condition.test(e)) {
                        return true;
                    }
                }
                return false;
            };
        }

        /**
         * Checks if no element of a collection matches the given predicate.
         *
         * @param predicate 不可匹配的条件
         * @return {@code true}如果没有元素与上游匹配
         */
        public static <T> Predicate<@Nullable Collection<T>> noneMatch(
            @Nullable Predicate<? super @Nullable T> predicate) {
            return c -> c != null && predicate != null && c.stream().noneMatch(predicate);
        }

        /**
         * 检查收藏是否包含给定值。
         *
         * @param value 全部必须存在的价值
         * @return {@code true}如果收藏包含值
         */
        public static <T> Predicate<@Nullable Collection<T>> contains(@Nullable T value) {
            return c -> c != null && value != null && c.contains(value);
        }

        /**
         * 检查收藏是否包含所有给定的值。
         *
         * @param values 所有必须存在的价值观
         * @return {@code true}如果收藏包含每个值
         */
        public static <T> Predicate<@Nullable Collection<T>> containsAll(@Nullable Collection<T> values) {
            return c -> c != null && values != null && c.containsAll(values);
        }

        /**
         * 检查收藏中是否没有指定值。
         *
         * @param values 绝不能存在的价值观
         * @return {@code true}如果收藏中没有包含任何值
         */
        public static <T> Predicate<@Nullable Collection<T>> containsNone(@Nullable Collection<T> values) {
            return c -> c != null && values != null && java.util.Collections.disjoint(c, values);
        }

        /**
         * Checks if all elements of a collection are distinct, by {@link Object#equals(Object)}.
         *
         * @return {@code true}如果收藏中没有重复元素
         */
        public static <T> Predicate<@Nullable Collection<T>> distinct() {
            return c -> c != null && c.size() == new HashSet<>(c).size();
        }

        /**
         * 检查一个集合的所有元素是否与给定的密钥不同,
         * 由{@code extractor}提取。
         *
         * @param extractor 用于获取每个元素的比较密钥的函数
         * @return {@code true}如果没有两个元素产生相同的密钥
         */
        public static <T, K> Predicate<@Nullable Collection<T>> distinct(
            @Nullable Function<? super T, ? extends K> extractor) {
            return c -> {
                if (c == null || extractor == null) {
                    return false;
                }
                Set<K> seen = new HashSet<>();
                for (T t : c) {
                    if (!seen.add(extractor.apply(t))) {
                        return false;
                    }
                }
                return true;
            };
        }
    }
    //endregion

    //region COMPARABLES
    //*************************************************************************

    public static final class Comparables {

        private Comparables() {
            // utility
        }

        /**
         * Checks if a value is equal to another value, by {@link Comparable#compareTo},
         * 而不是{@link Object#equals(Object)}。
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> isEqual(@Nullable T other) {
            return v -> v != null && other != null && v.compareTo(other) == 0;
        }

        /**
         * Checks if a value is not equal to another value, by {@link Comparable#compareTo},
         * 而不是{@link Object#equals(Object)}。
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> isNotEqual(@Nullable T other) {
            return v -> v != null && other != null && v.compareTo(other) != 0;
        }

        /**
         * 检查一个值是否严格在下行和上行之间。
         *
         * @param min 下界（包含边界值）
         * @param max 上限( 排他性)
         * @return {@code true}如果值大于分而小于最大
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> inside(@Nullable T min,
                                                                                      @Nullable T max) {
            return v -> v != null && min != null && max != null && v.compareTo(min) >= 0 && v.compareTo(max) < 0;
        }

        /**
         * 检查一个值是否在下行和上行(包含)之内。
         *
         * @param min 下界（包含边界值）
         * @param max 上方绑定( 包括)
         * @return {@code true}如果值大于或等于分并小于或等于最大值
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> between(@Nullable T min,
                                                                                       @Nullable T max) {
            return v -> v != null && min != null && max != null && v.compareTo(min) >= 0 && v.compareTo(max) <= 0;
        }

        /**
         * 检查一个值是否严格大于最小边界。
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> greaterThan(@Nullable T min) {
            return v -> v != null && min != null && v.compareTo(min) > 0;
        }

        /**
         * 检查一个值是否大于或等于最小边界。
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> greaterOrEqual(@Nullable T min) {
            return v -> v != null && min != null && v.compareTo(min) >= 0;
        }

        /**
         * 检查一个值是否严格小于最大边界。
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> lessThan(@Nullable T max) {
            return v -> v != null && max != null && v.compareTo(max) < 0;
        }

        /**
         * 检查一个值是否小于或等于最大边界。
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> lessOrEqual(@Nullable T max) {
            return v -> v != null && max != null && v.compareTo(max) <= 0;
        }
    }
    // endregion

    //region ENUMS
    //*************************************************************************

    public static final class Enums {

        private Enums() {
            // utility
        }

        /**
         * 检查一个值是否等于给定的 enum 常数之一。
         */
        @SafeVarargs
        public static <T extends Enum<T>> Predicate<@Nullable T> oneOf(T @Nullable... values) {
            return e -> {
                if (e == null || values == null) {
                    return false;
                }
                for (T val : values) {
                    if (e == val) {
                        return true;
                    }
                }
                return false;
            };
        }

        /**
         * 检查一个值是否等于给定的 enum 常数之一。
         */
        public static <T extends Enum<T>> Predicate<@Nullable T> oneOf(@Nullable Collection<T> values) {
            return e -> e != null && values != null && values.contains(e);
        }

        /**
         * 检查一个值的 {@link Enum#name()} 是否与给定的名称相匹配。
         */
        public static <T extends Enum<T>> Predicate<@Nullable T> oneOf(String @Nullable... names) {
            return e -> {
                if (e == null || names == null) {
                    return false;
                }
                String s = e.name();
                for (String name : names) {
                    if (java.util.Objects.equals(s, name)) {
                        return true;
                    }
                }
                return false;
            };
        }

        /**
         * 检查一个值是否不是给定的enum常数。
         */
        @SafeVarargs
        public static <T extends Enum<T>> Predicate<@Nullable T> noneOf(T @Nullable... values) {
            return e -> {
                if (e == null) {
                    return false;
                }
                if (values == null) {
                    return true;
                }
                for (T val : values) {
                    if (e == val) {
                        return false;
                    }
                }
                return true;
            };
        }

        /**
         * 检查一个值是否不是给定的enum常数。
         */
        public static <T extends Enum<T>> Predicate<@Nullable T> noneOf(@Nullable Collection<T> values) {
            return e -> e != null && (values == null || !values.contains(e));
        }

        /**
         * 检查一个值的 {@link Enum#name()} 是否不是给定的名称。
         */
        public static <T extends Enum<T>> Predicate<@Nullable T> noneOf(String @Nullable... names) {
            return e -> {
                if (e == null) {
                    return false;
                }
                if (names == null) {
                    return true;
                }
                String eName = e.name();
                for (String name : names) {
                    if (java.util.Objects.equals(eName, name)) {
                        return false;
                    }
                }
                return true;
            };
        }
    }
    //endregion

    //region MAPS
    //*************************************************************************

    public static final class Maps {

        private Maps() {
            // utility
        }

        /**
         * 检查地图是否包含给定的密钥。
         */
        public static <K, V> Predicate<@Nullable Map<K, V>> hasKey(@Nullable K key) {
            return map -> map != null && map.containsKey(key);
        }

        /**
         * 检查地图是否包含给定值。
         */
        public static <K, V> Predicate<@Nullable Map<K, V>> hasValue(@Nullable V value) {
            return map -> map != null && map.containsValue(value);
        }
    }
    //endregion

    //region NUMBERS
    //*************************************************************************

    public static final class Numbers {

        private Numbers() {
            // utility
        }

        /**
         * 检查一个数字是否严格大于零。
         */
        public static <T extends Number> Predicate<@Nullable T> isPositive() {
            return n -> n != null && n.doubleValue() > 0;
        }

        /**
         * 检查一个数字是否绝对小于零。
         */
        public static <T extends Number> Predicate<@Nullable T> isNegative() {
            return n -> n != null && n.doubleValue() < 0;
        }

        /**
         * 检查一个数字是否等于零。
         */
        public static <T extends Number> Predicate<@Nullable T> isZero() {
            return n -> n != null && n.doubleValue() == 0;
        }

        /**
         * 检查数字是否为奇数。
         *
         * <p>该值通过 {@link Number#longValue()} 评估,因此非整体类型是
         * 检查前截取.
         */
        public static <T extends Number> Predicate<@Nullable T> isOdd() {
            return n -> n != null && n.longValue() % 2 != 0;
        }

        /**
         * 检查一个数字是否为平分。
         *
         * <p>该值通过 {@link Number#longValue()} 评估,因此非整体类型是
         * 检查前截取.
         */
        public static <T extends Number> Predicate<@Nullable T> isEven() {
            return n -> n != null && n.longValue() % 2 == 0;
        }
    }
    //endregion

    //region OPTIONALS
    //*************************************************************************

    public static final class Optionals {

        private Optionals() {
            // utility
        }

        /**
         * 检查可选选项是否包含一个值。
         */
        public static <T> Predicate<@Nullable Optional<T>> isPresent() {
            return opt -> opt != null && opt.isPresent();
        }

        /**
         * 检查可选内容是否包含无值。
         */
        @SuppressWarnings("all")
        public static <T> Predicate<@Nullable Optional<@Nullable T>> isEmpty() {
            return val -> val != null && val.isEmpty();
        }

        /**
         * 检查可选选项是否在, 是否与给定值相等。
         */
        public static <T> Predicate<@Nullable Optional<@Nullable T>> isEqual(@Nullable T expected) {
            return opt -> opt != null && opt.isPresent() && java.util.Objects.equals(opt.get(), expected);
        }

        /**
         * 检查可选选项是否在, 是否与给定的值不相等。
         */
        public static <T> Predicate<@Nullable Optional<@Nullable T>> isNotEqual(@Nullable T expected) {
            return opt -> opt != null && opt.isPresent() && !java.util.Objects.equals(opt.get(), expected);
        }

        /**
         * 检查可选选项是否存在,其值是否与给定的上游匹配。
         */
        public static <T> Predicate<@Nullable Optional<@Nullable T>> matches(@Nullable Predicate<? super T> predicate) {
            return opt -> opt != null && opt.isPresent() && predicate != null && predicate.test(opt.get());
        }
    }
    //endregion

    //region STREAMS
    //*************************************************************************

    /**
     * A {@link Stream}只能被消耗一次。这些上游是打算使用。
     * 用于每次检查生成新鲜流的验证调用,而不是用于重用流
     * 跨多个上游区域。
     */
    public static final class Streams {

        private Streams() {
            // utility
        }

        /**
         * 检查溪流是否没有元素。
         */
        public static <T> Predicate<@Nullable Stream<T>> isEmpty() {
            return s -> s != null && s.findAny().isEmpty();
        }

        /**
         * 检查溪流是否有至少一个元素。
         */
        public static <T> Predicate<@Nullable Stream<T>> isNotEmpty() {
            return s -> s != null && s.findAny().isPresent();
        }

        /**
         * 检查溪流中至少有一个元素是否与给定的上游相匹配。
         */
        public static <T> Predicate<@Nullable Stream<T>> anyMatch(
            @Nullable Predicate<? super @Nullable T> predicate) {

            return s -> s != null && predicate != null && s.anyMatch(predicate);
        }

        /**
         * 检查溪流中的每个元素是否与给定的上游匹配。
         */
        public static <T> Predicate<@Nullable Stream<T>> allMatch(
            @Nullable Predicate<? super @Nullable T> predicate) {

            return s -> s != null && predicate != null && s.allMatch(predicate);
        }

        /**
         * Checks if no element of the stream matches the given predicate.
         */
        public static <T> Predicate<@Nullable Stream<T>> noneMatch(
            @Nullable Predicate<? super @Nullable T> predicate) {

            return s -> s != null && predicate != null && s.noneMatch(predicate);
        }

        /**
         * Checks if all elements of the stream are distinct, by {@link Object#equals(Object)}.
         *
         * @return {@code true}如果流中没有重复的元素
         */
        public static <T> Predicate<@Nullable Stream<T>> distinct() {
            return s -> {
                if (s == null) {
                    return false;
                }
                Set<T> seen = new HashSet<>();
                return s.allMatch(seen::add);
            };
        }
    }
    //endregion

    //region STRINGS
    //*************************************************************************

    public static final class Strings {

        private Strings() {
            // utility
        }

        /**
         * 检查字符串是 null还是空。
         */
        public static Predicate<@Nullable String> isEmpty() {
            return str -> str == null || str.isEmpty();
        }

        /**
         * 检查字符串是否不是 null 而不是空的。
         */
        public static Predicate<@Nullable String> isNotEmpty() {
            return str -> str != null && !str.isEmpty();
        }

        /**
         * 检查字符串是否为空或仅包含白空间。
         */
        public static Predicate<@Nullable String> isBlank() {
            return str -> str == null || str.isBlank();
        }

        /**
         * 检查字符串是否不是 null 而非空的,并包含非白空字符。
         */
        public static Predicate<@Nullable String> isNotBlank() {
            return str -> str != null && !str.isBlank();
        }

        /**
         * 用忽略字符大小写的目标字符串检查平等性。
         */
        public static Predicate<@Nullable String> isEqualAnyCase(@Nullable String target) {
            return str -> str != null && str.equalsIgnoreCase(target);
        }

        /**
         * 使用忽略字符大小写的目标字符串检查非等值。
         */
        public static Predicate<@Nullable String> isNotEqualAnyCase(@Nullable String target) {
            return str -> str != null && !str.equalsIgnoreCase(target);
        }

        /**
         * 检查字符串是否包含指定的子字符串。
         */
        public static Predicate<@Nullable String> contains(@Nullable String substring) {
            return str -> str != null && substring != null && str.contains(substring);
        }

        /**
         * 检查字符串是否包含给定的子字符串, 忽略大小写。
         */
        public static Predicate<@Nullable String> containsAnyCase(@Nullable String other) {
            return val -> val != null
                && other != null
                && val.toLowerCase(Locale.ROOT).contains(other.toLowerCase(Locale.ROOT));
        }

        /**
         * 检查字符串是否以指定的前缀开头。
         */
        public static Predicate<@Nullable String> startsWith(@Nullable String prefix) {
            return str -> str != null && prefix != null && str.startsWith(prefix);
        }

        /**
         * 检查字符串是否从给定的前缀开始, 忽略大小写。
         */
        public static Predicate<@Nullable String> startsWithAnyCase(@Nullable String prefix) {
            return str -> str != null
                && prefix != null
                && str.regionMatches(true, 0, prefix, 0, prefix.length());
        }

        /**
         * 检查字符串是否以指定的后缀结尾。
         */
        public static Predicate<@Nullable String> endsWith(@Nullable String suffix) {
            return str -> str != null && suffix != null && str.endsWith(suffix);
        }

        /**
         * 检查字符串是否以给定后缀结尾, 忽略大小写。
         */
        public static Predicate<@Nullable String> endsWithAnyCase(@Nullable String suffix) {
            return str -> str != null
                && suffix != null
                && str.regionMatches(true, str.length() - suffix.length(), suffix, 0, suffix.length());
        }

        /**
         * 检查字符串是否没有小写字符。
         */
        public static Predicate<@Nullable String> isUpperCase() {
            return str -> str != null && str.equals(str.toUpperCase(Locale.ROOT));
        }

        /**
         * 检查字符串是否没有大写字符。
         */
        public static Predicate<@Nullable String> isLowerCase() {
            return str -> str != null && str.equals(str.toLowerCase(Locale.ROOT));
        }

        /**
         * 检查字符串是否只包含字母字符。
         */
        public static Predicate<@Nullable String> isAlphabetic() {
            return str -> {
                if (str == null || str.isEmpty()) {
                    return false;
                }
                for (int i = 0; i < str.length(); i++) {
                    if (!Character.isAlphabetic(str.charAt(i))) {
                        return false;
                    }
                }
                return true;
            };
        }

        /**
         * 检查字符串是否只包含数字数字( 0- 9)。
         */
        public static Predicate<@Nullable String> isDigits() {
            return str -> {
                if (str == null || str.isEmpty()) {
                    return false;
                }
                for (int i = 0; i < str.length(); i++) {
                    if (!Character.isDigit(str.charAt(i))) {
                        return false;
                    }
                }
                return true;
            };
        }

        /**
         * 检查字符串中是否只包含字母数(字母或数字).
         */
        public static Predicate<@Nullable String> isAlphaNumeric() {
            return str -> {
                if (str == null || str.isEmpty()) {
                    return false;
                }
                for (int i = 0; i < str.length(); i++) {
                    if (!Character.isLetterOrDigit(str.charAt(i))) {
                        return false;
                    }
                }
                return true;
            };
        }

        /**
         * 检查字符串是否可解析为浮动点数。
         */
        public static Predicate<@Nullable String> isNumeric() {
            return str -> {
                if (str == null || str.isEmpty()) {
                    return false;
                }
                try {
                    Double.parseDouble(str);
                    return true;
                } catch (NumberFormatException e) {
                    return false;
                }
            };
        }

        /**
         * 检查字符串是否匹配正则表达式。
         */
        public static Predicate<@Nullable String> matches(@Nullable String regex) {
            if (regex == null) {
                return _ -> false;
            }
            Pattern pattern = Pattern.compile(regex);
            return str -> str != null && pattern.matcher(str).matches();
        }

        /**
         * 检查一个字符串是否完全匹配至少一个给定的图案。
         */
        public static Predicate<@Nullable String> matchesAny(@Nullable Pattern @Nullable... patterns) {
            return str -> str != null
                && patterns != null
                && Arrays.stream(patterns).anyMatch(p -> p != null && p.matcher(str).matches());
        }

        /**
         * 检查一个字符串是否与给定的图案无一相匹配。
         */
        public static Predicate<@Nullable String> matchesNone(@Nullable Pattern @Nullable... patterns) {
            return str -> str != null
                && (patterns == null || Arrays.stream(patterns).noneMatch(p -> p != null && p.matcher(str).matches()));
        }

        /**
         * 检查一个字符串长度是否匹配一个精确的大小。
         */
        public static Predicate<@Nullable String> hasLength(int size) {
            return str -> str != null && str.length() == size;
        }

        /**
         * 检查字符串长度是否属于特定范围。
         *
         * @param min 最小允许长度(包括)
         * @param max 允许的最大长度( 排他性 )
         * @return {@code true}如果字符串长度在 [min, 最大] 以内
         */
        public static Predicate<@Nullable String> lengthInside(int min, int max) {
            return str -> str != null && str.length() >= min && str.length() < max;
        }

        /**
         * 检查字符串长度是否属于特定范围(包括)。
         *
         * @param min 最小允许长度(包括)
         * @param max 最大允许长度( 包括)
         * @return {@code true}如果字符串长度在 [min, 最大] 以内
         */
        public static Predicate<@Nullable String> lengthBetween(int min, int max) {
            return str -> str != null && str.length() >= min && str.length() <= max;
        }

        /**
         * 检查字符串长度是否严格大于最小边界。
         */
        public static Predicate<@Nullable String> lengthGreaterThan(int min) {
            return str -> str != null && str.length() > min;
        }

        /**
         * 检查字符串长度是否大于或等于最小边界。
         */
        public static Predicate<@Nullable String> lengthGreaterOrEqual(int min) {
            return str -> str != null && str.length() >= min;
        }

        /**
         * 检查字符串长度是否严格小于最大边界。
         */
        public static Predicate<@Nullable String> lengthLessThan(int max) {
            return str -> str != null && str.length() < max;
        }

        /**
         * 检查字符串长度是否小于或等于最大边界。
         */
        public static Predicate<@Nullable String> lengthLessOrEqual(int max) {
            return str -> str != null && str.length() <= max;
        }
    }
    // endregion

    //region TEMPORALS
    //*************************************************************************

    /**
     * 时间类型的预测,所有时间类型都执行{@link Comparable}。
     *
     * <p>Semantically equivalent to {@link Comparables#lessThan}, {@link Comparables#greaterThan},
     * 以可读性命名。
     */
    public static final class Temporals {

        private Temporals() {
            // utility
        }

        /**
         * 检查一个值是否严格在另一个值之前。
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> isBefore(@Nullable T other) {
            return v -> v != null && other != null && v.compareTo(other) < 0;
        }

        /**
         * Checks if a value is strictly after another value.
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> isAfter(@Nullable T other) {
            return v -> v != null && other != null && v.compareTo(other) > 0;
        }

        /**
         * 检查一个值是否在另一个值之前或等值。
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> isBeforeOrEqual(@Nullable T other) {
            return v -> v != null && other != null && v.compareTo(other) <= 0;
        }

        /**
         * 检查一个值是否在后面或是否等于另一个值。
         */
        public static <T extends Comparable<? super T>> Predicate<@Nullable T> isAfterOrEqual(@Nullable T other) {
            return v -> v != null && other != null && v.compareTo(other) >= 0;
        }
    }
    // endregion
}