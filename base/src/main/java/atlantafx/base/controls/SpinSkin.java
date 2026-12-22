/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

/**
 * {@link Spin}基于加载指示皮肤的默认接口.
 */
public interface SpinSkin {

    /**
     * 设定动画是否在连接到场景后立即启动.
     */
    void autostart(boolean autostart);

    /**
     * 开始动画.
     */
    void start();

    /**
     * 停止动画.
     */
    void stop();

    /**
     * 返回最大皮肤宽度,这意味着皮肤的最大宽度
     * 可以在插入时使用.
     */
    double computeMaxWidth(double height);

    /**
     * 返回最大皮肤高度, 表示皮肤的最大高度
     * 可以在插入时使用.
     */
    double computeMaxHeight(double width);
}
