/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * 表示由起始点和终点定义的整数范围.
 *
 * @param start 区域开始
 * @param end   区域结束
 */
public record Range(int start, int end) implements Comparable<Range> {

    /**
     * 验证实例创建时的区域边界.
     *
     * @throws IllegalArgumentException 如果启动大于结束
     */
    public Range {
        if (start > end) {
            throw new IllegalArgumentException("Start (" + start + ") cannot be greater than end (" + end + ").");
        }
    }

    /**
     * 从给定的起始值和结尾值创建新范围.
     *
     * @param start 起始值
     * @param end   结束值
     */
    public static Range of(int start, int end) {
        return new Range(start, end);
    }

    /**
     * 检查值是否在范围内.
     * 包括起始绑定和排除结束绑定。
     *
     * @param value 要检查的值
     * @return true如果值在幅度内,false否则
     */
    public boolean inside(int value) {
        return value >= start && value < end;
    }

    /**
     * 检查该值是否介于起始和结尾界限之间.
     * 包括起止界限。
     *
     * @param value 要检查的值
     * @return true if the value is between start and end, false otherwise
     */
    public boolean between(int value) {
        return value >= start && value <= end;
    }

    /**
     * 检查此区域是否与其它区域重叠.
     *
     * @param other 要检查的其他范围
     * @return true如果范围相交,false否则
     */
    public boolean intersects(Range other) {
        Objects.requireNonNull(other, "Other range must not be null.");
        return this.start < other.end && other.start < this.end;
    }

    /**
     * 检查此范围是否完全包含另一个范围.
     *
     * @param other 检查范围
     * @return true if this range contains the other range, false otherwise
     */
    public boolean contains(Range other) {
        Objects.requireNonNull(other, "Other range must not be null.");
        return this.start <= other.start && this.end >= other.end;
    }

    /**
     * 计算区域长度.
     *
     * @return 结束和开始的区别
     */
    public int length() {
        return end - start;
    }

    /**
     * 检查范围是否为空.
     * 当开始等于结束时, 范围是空的。
     *
     * @return true if length is zero, false otherwise
     */
    public boolean isEmpty() {
        return start == end;
    }

    /**
     * 查找此范围与另一个区域之间的重叠区域.
     *
     * @param other 其他范围
     * @return 相交范围,或如果相相交范围不相重叠, 或 null
     */
    public @Nullable Range intersection(Range other) {
        Objects.requireNonNull(other, "Other range must not be null.");

        if (!intersects(other)) {
            return null;
        }

        int newStart = Math.max(this.start, other.start);
        int newEnd = Math.min(this.end, other.end);

        return new Range(newStart, newEnd);
    }

    /**
     * 如果接触或重叠,则将这个范围与其它范围相混合.
     *
     * @param other 要结合的范围
     * @return the combined range, or null if the ranges do not touch
     */
    public @Nullable Range union(Range other) {
        Objects.requireNonNull(other, "Other range must not be null.");

        if (this.start > other.end || other.start > this.end) {
            return null;
        }

        int newStart = Math.min(this.start, other.start);
        int newEnd = Math.max(this.end, other.end);

        return new Range(newStart, newEnd);
    }

    @Override
    public int compareTo(Range other) {
        int cmp = Integer.compare(this.start, other.start);
        return cmp != 0 ? cmp : Integer.compare(this.end, other.end);
    }
}
